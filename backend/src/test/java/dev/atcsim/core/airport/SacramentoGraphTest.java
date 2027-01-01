package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SacramentoGraphTest {

    private final AirportGraph graph =
            GraphLoader.load(SacramentoGraphTest.class.getResourceAsStream("/airport/smf-graph.txt"));

    private List<String> neighbours(String id) {
        return graph.taxiEdgesFrom(id).stream().map(AirportEdge::to).toList();
    }

    private Set<String> reachableFrom(String start) {
        Set<String> seen = new HashSet<>(Set.of(start));
        Deque<String> queue = new ArrayDeque<>(seen);
        while (!queue.isEmpty()) {
            for (String next : neighbours(queue.remove())) {
                if (seen.add(next)) {
                    queue.add(next);
                }
            }
        }
        return seen;
    }

    private List<String> idsOf(NodeKind kind) {
        return graph.nodesOfKind(kind).stream().map(AirportNode::id).toList();
    }

    @Test
    void hasEveryNodeAndEdgeInTheFile() {
        assertThat(graph.nodes()).hasSize(38);
        assertThat(graph.edges()).hasSize(42);
        assertThat(idsOf(NodeKind.GATE)).hasSize(9);
        assertThat(graph.node("B4")).isEqualTo(new AirportNode("B4", NodeKind.GATE, 179, 72));
    }

    @Test
    void lengthsMatchThePositionsToTheNearestFiveMetres() {
        assertThat(graph.edges()).allSatisfy(edge -> {
            double straightLine = graph.node(edge.from()).position().distanceTo(graph.node(edge.to()).position());
            assertThat(edge.lengthM()).isCloseTo(straightLine, within(2.5));
        });
    }

    @Test
    void everyGateCanBeReachedFromEveryRunwayExit() {
        assertThat(idsOf(NodeKind.RUNWAY_EXIT)).hasSize(2)
                .allSatisfy(exit -> assertThat(reachableFrom(exit)).containsAll(idsOf(NodeKind.GATE)));
    }

    @Test
    void everyGateCanReachTheTakeoffRunway() {
        assertThat(idsOf(NodeKind.GATE)).allSatisfy(gate -> assertThat(reachableFrom(gate)).contains("RWY35R_ENTRY"));
    }

    @Test
    void nobodyCanTaxiOntoTheLandingRunway() {
        assertThat(neighbours("RWY35L_A8")).containsExactly("A_Y");
        assertThat(idsOf(NodeKind.GATE)).allSatisfy(gate ->
                assertThat(reachableFrom(gate)).doesNotContainAnyElementsOf(idsOf(NodeKind.RUNWAY_EXIT)));
    }
}
