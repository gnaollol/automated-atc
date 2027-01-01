package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

import dev.atcsim.core.airport.TaxiRouter.EdgeFilter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TaxiRouterTest {

    private final AirportGraph sacramento =
            GraphLoader.load(TaxiRouterTest.class.getResourceAsStream("/airport/smf-graph.txt"));
    private final TaxiRouter router = new TaxiRouter(sacramento);

    private static Optional<TaxiRoute> dijkstra(TaxiRouter router, String from, String to) {
        return router.nearest(from, node -> node.id().equals(to), EdgeFilter.ALL);
    }

    @ParameterizedTest
    @CsvSource({
            "RWY35L_A8, B20, 610",
            "RWY35L_A8, B4, 1250",
            "B4, HOLD_35R, 2285",
            "B20, HOLD_35R, 2765"
    })
    void findsTheShortestRoute(String from, String to, double metres) {
        assertThat(router.route(from, to, EdgeFilter.ALL).orElseThrow().lengthM()).isEqualTo(metres);
    }

    @Test
    void isNeverBeatenByASeparateMethod() {
        assertEveryRouteIsShortest(sacramento);
        Random random = new Random(1);
        for (int i = 0; i < 200; i++) {
            assertEveryRouteIsShortest(randomAirport(random));
        }
    }

    @Test
    void aStarExploresLessThanDijkstra() {
        int aStar = 0;
        int dijkstra = 0;
        for (AirportNode from : sacramento.nodes()) {
            for (AirportNode to : sacramento.nodes()) {
                aStar += router.route(from.id(), to.id(), EdgeFilter.ALL).map(TaxiRoute::explored).orElse(0);
                dijkstra += dijkstra(router, from.id(), to.id()).map(TaxiRoute::explored).orElse(0);
            }
        }
        assertThat(aStar).isLessThan(dijkstra);
    }

    @Test
    void routesAroundAClosedTaxiway() {
        TaxiRoute usual = router.route("B4", "HOLD_35R", EdgeFilter.ALL).orElseThrow();
        assertThat(usual.nodes()).contains("C1_Y2");
        TaxiRoute detour = router.route("B4", "HOLD_35R",
                e -> !Set.of("C1_Y2", "Y1_C1").contains(e.to())).orElseThrow();
        assertThat(detour.nodes()).contains("D_W").doesNotContain("C1_Y2", "Y1_C1");
        assertThat(detour.lengthM()).isGreaterThan(usual.lengthM());
    }

    @Test
    void reportsWhenThereIsNoWay() {
        assertThat(router.route("B4", "HOLD_35R", e -> !e.to().equals("D_SOUTH"))).isEmpty();
        assertThat(router.route("HOLD_35R", "RWY35L_THR", EdgeFilter.ALL)).isEmpty();
        assertThatIllegalArgumentException().isThrownBy(() -> router.route("B4", "NOPE", EdgeFilter.ALL));
    }

    @Test
    void findsTheNearestFreeGateInOneSearch() {
        Set<String> taken = Set.of("B20", "B18");
        TaxiRoute route = router.nearest("RWY35L_A8",
                n -> n.kind() == NodeKind.GATE && !taken.contains(n.id()), EdgeFilter.ALL).orElseThrow();
        assertThat(route.destination()).isEqualTo("B16");
    }

    @Test
    void aRouteHasAtLeastOneNodeAndCannotChange() {
        assertThatIllegalArgumentException().isThrownBy(() -> new TaxiRoute(List.of(), 0, 0));
        List<String> nodes = new ArrayList<>(List.of("A", "B"));
        TaxiRoute route = new TaxiRoute(nodes, 50, 2);
        nodes.clear();
        assertThat(route.nodes()).containsExactly("A", "B");
    }

    private static void assertEveryRouteIsShortest(AirportGraph graph) {
        Map<String, Map<String, Double>> shortest = floydWarshall(graph);
        TaxiRouter router = new TaxiRouter(graph);
        for (AirportNode from : graph.nodes()) {
            for (AirportNode to : graph.nodes()) {
                Double expected = shortest.get(from.id()).get(to.id());
                for (Optional<TaxiRoute> found : List.of(
                        router.route(from.id(), to.id(), EdgeFilter.ALL), dijkstra(router, from.id(), to.id()))) {
                    assertThat(found.isPresent()).isEqualTo(expected != null);
                    found.ifPresent(route -> {
                        assertThat(route.lengthM()).isCloseTo(expected, within(1e-6));
                        assertThat(route.nodes()).startsWith(from.id()).endsWith(to.id());
                        assertThat(lengthAlong(graph, route.nodes())).isCloseTo(expected, within(1e-6));
                    });
                }
            }
        }
    }

    private static double lengthAlong(AirportGraph graph, List<String> nodes) {
        double length = 0;
        for (int i = 1; i < nodes.size(); i++) {
            String next = nodes.get(i);
            length += graph.taxiEdgesFrom(nodes.get(i - 1)).stream()
                    .filter(edge -> edge.to().equals(next)).findFirst().orElseThrow().lengthM();
        }
        return length;
    }

    private static Map<String, Map<String, Double>> floydWarshall(AirportGraph graph) {
        Map<String, Map<String, Double>> shortest = new HashMap<>();
        for (AirportNode node : graph.nodes()) {
            Map<String, Double> row = new HashMap<>();
            graph.taxiEdgesFrom(node.id()).forEach(edge -> row.put(edge.to(), edge.lengthM()));
            row.put(node.id(), 0.0);
            shortest.put(node.id(), row);
        }
        for (AirportNode via : graph.nodes()) {
            if (via.kind() == NodeKind.GATE) {
                continue;
            }
            for (Map<String, Double> row : shortest.values()) {
                Double toVia = row.get(via.id());
                if (toVia != null) {
                    Map.copyOf(shortest.get(via.id())).forEach((to, rest) -> row.merge(to, toVia + rest, Math::min));
                }
            }
        }
        return shortest;
    }

    private static AirportGraph randomAirport(Random random) {
        List<AirportNode> nodes = new ArrayList<>();
        int size = 5 + random.nextInt(15);
        for (int i = 0; i < size; i++) {
            NodeKind kind = random.nextInt(4) == 0 ? NodeKind.GATE : NodeKind.TAXI;
            nodes.add(new AirportNode("N" + i, kind, random.nextInt(2000), random.nextInt(2000)));
        }
        List<AirportEdge> edges = new ArrayList<>();
        Set<Set<String>> joined = new HashSet<>();
        for (int i = 0; i < size * 2; i++) {
            AirportNode a = nodes.get(random.nextInt(size));
            AirportNode b = nodes.get(random.nextInt(size));
            if (a != b && joined.add(Set.of(a.id(), b.id()))) {
                double length = 1 + a.position().distanceTo(b.position()) * (0.9 + random.nextDouble() / 2);
                edges.add(new AirportEdge(a.id(), b.id(), length,
                        random.nextBoolean() ? EdgeFlag.NONE : EdgeFlag.ONEWAY));
            }
        }
        return new AirportGraph(nodes, edges);
    }
}
