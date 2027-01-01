package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.junit.jupiter.params.provider.Arguments.arguments;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

class GraphLoaderTest {

    private static AirportGraph load(String text) {
        return GraphLoader.load(new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void readsNodesEdgesCommentsAndBlankLines() {
        AirportGraph graph = load("""
                # NODES: id, kind, x, y
                A, GATE, 0, 0      # a gate

                B, TAXI, 30, 40
                # EDGES: from, to, length
                A, B, 50
                """);
        assertThat(graph.nodes()).hasSize(2);
        assertThat(graph.edges()).containsExactly(new AirportEdge("A", "B", 50, EdgeFlag.NONE));
    }

    @ParameterizedTest(name = "{1}")
    @MethodSource("badInputs")
    void badInputNamesTheLine(String text, String message) {
        assertThatIllegalArgumentException()
                .isThrownBy(() -> load(text))
                .withMessageStartingWith(message);
    }

    static Stream<Arguments> badInputs() {
        String twoNodes = "# NODES\nA, GATE, 0, 0\nB, TAXI, 1, 1\n# EDGES\n";
        return Stream.of(
                arguments("# NODES\nA, HANGAR, 0, 0", "Line 2: unknown NodeKind 'HANGAR'"),
                arguments("# NODES\nA, GATE, 0, 0\nA, TAXI, 1, 1", "Line 3: duplicate node 'A'"),
                arguments("# NODES\nA, GATE, zero, 0", "Line 2: 'zero' is not a number"),
                arguments("# NODES\nA, GATE, 0", "Line 2: a node needs id, kind, x, y"),
                arguments(twoNodes + "A, C, 10", "Line 5: unknown node 'C'"),
                arguments("# NODES\nA, GATE, NaN, 0", "Line 2: Coordinates must be finite"),
                arguments("# NODES\n, GATE, 0, 0", "Line 2: A node needs a name"),
                arguments(twoNodes + "A, B, 0", "Line 5: Length must be positive and finite"),
                arguments(twoNodes + "A, B, Infinity", "Line 5: Length must be positive and finite"),
                arguments(twoNodes + "A, A, 10", "Line 5: An edge must join two different nodes"),
                arguments(twoNodes + "A, B, 10, ONEWAY\nB, A, 10", "Line 6: 'B' and 'A' are already joined"),
                arguments(twoNodes + "A, B, 10, SIDEWAYS", "Line 5: unknown EdgeFlag 'SIDEWAYS'"),
                arguments(twoNodes + "A, B, 10,", "Line 5: unknown EdgeFlag ''"),
                arguments("# NODES\nA, GATE, 0, 0,", "Line 2: a node needs id, kind, x, y"),
                arguments("A, GATE, 0, 0", "Line 1: data before"));
    }

    @Test
    void refusesAMapWithoutNodes() {
        assertThatIllegalArgumentException().isThrownBy(() -> load("")).withMessage("The map has no nodes");
        assertThatIllegalArgumentException().isThrownBy(() -> load("# NODES\n# EDGES\n"));
    }
}
