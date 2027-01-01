package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AirportEdgeTest {

    @Test
    void reversingSwapsOnlyTheEnds() {
        AirportEdge edge = new AirportEdge("A", "B", 50, EdgeFlag.NONE);
        assertThat(edge.reversed()).isEqualTo(new AirportEdge("B", "A", 50, EdgeFlag.NONE));
        assertThat(edge.reversed().reversed()).isEqualTo(edge);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -5, Double.NaN, Double.POSITIVE_INFINITY})
    void refusesLengthsThatMakeNoSense(double bad) {
        assertThatIllegalArgumentException().isThrownBy(() -> new AirportEdge("A", "B", bad, EdgeFlag.NONE));
    }

    @Test
    void mustJoinTwoDifferentNodes() {
        assertThatIllegalArgumentException().isThrownBy(() -> new AirportEdge("A", "A", 50, EdgeFlag.NONE));
    }

    @Test
    void needsBothEndsAndAFlag() {
        assertThatNullPointerException().isThrownBy(() -> new AirportEdge(null, "B", 50, EdgeFlag.NONE));
        assertThatNullPointerException().isThrownBy(() -> new AirportEdge("A", null, 50, EdgeFlag.NONE));
        assertThatNullPointerException().isThrownBy(() -> new AirportEdge("A", "B", 50, null));
    }
}
