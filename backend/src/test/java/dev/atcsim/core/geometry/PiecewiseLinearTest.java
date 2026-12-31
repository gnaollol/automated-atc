package dev.atcsim.core.geometry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class PiecewiseLinearTest {

    private static final PiecewiseLinear DESCENT =
            PiecewiseLinear.startingAt(1_000, 7_000).to(5_000, 3_000).to(6_000, 0).build();

    @ParameterizedTest
    @CsvSource({"0, 7000", "1000, 7000", "3000, 5000", "5000, 3000", "5500, 1500", "6000, 0", "9000, 0"})
    void joinsThePointsAndStaysFlatOutsideThem(double x, double y) {
        assertThat(DESCENT.at(x)).isEqualTo(y);
    }

    @Test
    void aConstantIsTheSameEverywhere() {
        assertThat(PiecewiseLinear.constant(200).at(-1_000)).isEqualTo(200);
        assertThat(PiecewiseLinear.constant(200).at(1_000)).isEqualTo(200);
    }

    @Test
    void dropsAPointThatDoesNotMoveForward() {
        PiecewiseLinear line = PiecewiseLinear.startingAt(0, 10).to(0, 99).to(10, 20).to(5, 99).build();
        assertThat(line.at(0)).isEqualTo(10);
        assertThat(line.at(5)).isEqualTo(15);
        assertThat(line.at(20)).isEqualTo(20);
    }

    @ParameterizedTest
    @ValueSource(doubles = {Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY})
    void refusesPointsThatAreNotFinite(double bad) {
        assertThatThrownBy(() -> PiecewiseLinear.constant(bad)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PiecewiseLinear.startingAt(0, 1).to(bad, 1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> PiecewiseLinear.startingAt(0, 1).to(1, bad))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hasNoValueAtNan() {
        assertThatThrownBy(() -> DESCENT.at(Double.NaN)).isInstanceOf(IllegalArgumentException.class);
    }
}
