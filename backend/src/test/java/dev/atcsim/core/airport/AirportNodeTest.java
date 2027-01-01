package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import dev.atcsim.core.geometry.Vec2;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AirportNodeTest {

    @Test
    void givesItsPositionAsAVector() {
        assertThat(new AirportNode("B4", NodeKind.GATE, 179, 72).position()).isEqualTo(new Vec2(179, 72));
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void refusesCoordinatesThatAreNotRealPlaces(double bad) {
        assertThatIllegalArgumentException().isThrownBy(() -> new AirportNode("A", NodeKind.TAXI, bad, 0));
        assertThatIllegalArgumentException().isThrownBy(() -> new AirportNode("A", NodeKind.TAXI, 0, bad));
    }

    @Test
    void needsANameAndAKind() {
        assertThatIllegalArgumentException().isThrownBy(() -> new AirportNode(" ", NodeKind.TAXI, 0, 0));
        assertThatNullPointerException().isThrownBy(() -> new AirportNode(null, NodeKind.TAXI, 0, 0));
        assertThatNullPointerException().isThrownBy(() -> new AirportNode("A", null, 0, 0));
    }
}
