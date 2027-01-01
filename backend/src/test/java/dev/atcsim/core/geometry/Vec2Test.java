package dev.atcsim.core.geometry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class Vec2Test {

    @ParameterizedTest
    @CsvSource({"0, 1, 0", "1, 0, 90", "0, -1, 180", "-1, 0, 270"})
    void headingIsMeasuredClockwiseFromNorth(double x, double y, double heading) {
        assertThat(new Vec2(x, y).heading()).isEqualTo(heading);
        assertThat(Vec2.ofHeading(heading).distanceTo(new Vec2(x, y))).isLessThan(1e-12);
    }

    @ParameterizedTest
    @ValueSource(doubles = {1e-200, 1, 1e200})
    void lengthSurvivesVerySmallAndVeryLargeNumbers(double scale) {
        assertThat(new Vec2(3 * scale, 4 * scale).length() / scale).isCloseTo(5, within(1e-12));
    }

    @ParameterizedTest
    @ValueSource(doubles = {1e-310, 1, 1e200})
    void unitHasLengthOneAtAnyScale(double scale) {
        assertThat(new Vec2(scale, 0).unit()).isEqualTo(new Vec2(1, 0));
    }

    @Test
    void aZeroVectorHasNoDirection() {
        assertThatThrownBy(() -> new Vec2(0, 0).unit()).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new Vec2(0, 0).heading()).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> new Vec2(-0.0, -0.0).heading()).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void infinityAndNanAreRefusedWhereTheyAppear() {
        assertThatThrownBy(() -> new Vec2(Double.NaN, 0)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Vec2(0, Double.POSITIVE_INFINITY)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Vec2(1e308, 0).scale(10)).isInstanceOf(IllegalArgumentException.class);
    }
}
