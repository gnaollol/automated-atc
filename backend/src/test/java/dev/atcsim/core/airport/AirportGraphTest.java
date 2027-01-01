package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class AirportGraphTest {

    private static final List<AirportNode> NODES = List.of(
            new AirportNode("START", NodeKind.RUNWAY_END, 0, 0),
            new AirportNode("EXIT", NodeKind.RUNWAY_EXIT, 0, 1000),
            new AirportNode("TAXIWAY", NodeKind.TAXI, 100, 1000),
            new AirportNode("GATE", NodeKind.GATE, 100, 900));

    private static final List<AirportEdge> EDGES = List.of(
            new AirportEdge("START", "EXIT", 1000, EdgeFlag.RUNWAY),
            new AirportEdge("EXIT", "TAXIWAY", 100, EdgeFlag.ONEWAY),
            new AirportEdge("TAXIWAY", "GATE", 100, EdgeFlag.NONE));

    private final AirportGraph graph = new AirportGraph(NODES, EDGES);

    private static AirportGraph withEdge(AirportEdge extra) {
        List<AirportEdge> edges = new ArrayList<>(EDGES);
        edges.add(extra);
        return new AirportGraph(NODES, edges);
    }

    private List<String> neighbours(String id) {
        return graph.taxiEdgesFrom(id).stream().map(AirportEdge::to).toList();
    }

    @Test
    void findsNodesByNameAndKind() {
        assertThat(graph.node("GATE").kind()).isEqualTo(NodeKind.GATE);
        assertThat(graph.nodesOfKind(NodeKind.GATE)).containsExactly(graph.node("GATE"));
        assertThat(graph.contains("GATE")).isTrue();
        assertThat(graph.contains("NOPE")).isFalse();
        assertThat(graph.nodes()).isEqualTo(NODES);
        assertThat(graph.edges()).isEqualTo(EDGES);
    }

    @Test
    void twoWayTaxiwaysWorkFromBothEnds() {
        assertThat(neighbours("TAXIWAY")).containsExactly("GATE");
        assertThat(neighbours("GATE")).containsExactly("TAXIWAY");
    }

    @Test
    void oneWayTaxiwaysCannotBeUsedBackwards() {
        assertThat(neighbours("EXIT")).containsExactly("TAXIWAY");
        assertThat(neighbours("TAXIWAY")).doesNotContain("EXIT");
    }

    @Test
    void runwaysAreNotTaxiways() {
        assertThat(neighbours("START")).isEmpty();
        assertThat(neighbours("EXIT")).doesNotContain("START");
    }

    @ParameterizedTest
    @EnumSource(EdgeFlag.class)
    void refusesToJoinTheSameNodesTwice(EdgeFlag flag) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> withEdge(new AirportEdge("EXIT", "TAXIWAY", 100, flag)))
                .withMessageContaining("EXIT").withMessageContaining("TAXIWAY");
        assertThatIllegalArgumentException()
                .isThrownBy(() -> withEdge(new AirportEdge("TAXIWAY", "EXIT", 100, flag)));
    }

    @Test
    void refusesUnknownAndRepeatedNodes() {
        assertThatIllegalArgumentException().isThrownBy(() -> graph.node("NOPE")).withMessageContaining("NOPE");
        assertThatIllegalArgumentException().isThrownBy(() -> graph.taxiEdgesFrom("NOPE"));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> withEdge(new AirportEdge("GATE", "NOPE", 50, EdgeFlag.NONE)));
        assertThatIllegalArgumentException()
                .isThrownBy(() -> new AirportGraph(List.of(NODES.get(0), NODES.get(0)), List.of()));
    }

    @Test
    void cannotBeChangedFromOutside() {
        assertThatExceptionOfType(UnsupportedOperationException.class)
                .isThrownBy(() -> graph.taxiEdgesFrom("EXIT").clear());
        List<AirportEdge> edges = new ArrayList<>(EDGES);
        AirportGraph copy = new AirportGraph(NODES, edges);
        edges.clear();
        assertThat(copy.edges()).hasSize(3);
    }

    @Test
    void theGuessIsScaledDownOnlyForEdgesShorterThanAStraightLine() {
        assertThat(graph.heuristicScale()).isEqualTo(1);
        assertThat(withEdge(new AirportEdge("EXIT", "GATE", 500, EdgeFlag.NONE)).heuristicScale()).isEqualTo(1);

        AirportNode far = new AirportNode("FAR", NodeKind.TAXI, 200, 0);
        AirportEdge rounded = new AirportEdge("START", "FAR", 190, EdgeFlag.NONE);
        assertThat(new AirportGraph(List.of(NODES.get(0), far), List.of(rounded)).heuristicScale()).isEqualTo(0.95);
    }
}
