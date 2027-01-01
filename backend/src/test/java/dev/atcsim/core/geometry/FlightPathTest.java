package dev.atcsim.core.geometry;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class FlightPathTest {

    private static void assertSmooth(FlightPath path) {
        double step = 10;
        for (double d = step; d <= path.length(); d += step) {
            assertThat(path.pointAt(d).distanceTo(path.pointAt(d - step))).isLessThanOrEqualTo(step + 1e-6);
            assertThat(Math.abs(Angles.difference(path.headingAt(d - step), path.headingAt(d)))).isLessThan(2);
        }
    }

    @Test
    void roundsCornersAndStillReachesTheEnd() {
        FlightPath path = FlightPath.through(
                List.of(new Vec2(0, 0), new Vec2(0, 10_000), new Vec2(10_000, 10_000)), 1_000);
        assertThat(path.length()).isCloseTo(18_000 + Math.PI / 2 * 1_000, within(1e-6));
        assertThat(path.pointAt(path.length()).distanceTo(new Vec2(10_000, 10_000))).isLessThan(1e-6);
        assertSmooth(path);
    }

    @Test
    void turnsFromAnyHeadingTowardTheFirstWaypoint() {
        Random random = new Random(1);
        for (int i = 0; i < 500; i++) {
            Vec2 target = new Vec2(random.nextDouble(-20_000, 20_000), random.nextDouble(8_000, 20_000));
            double heading = random.nextDouble(360);
            FlightPath path = FlightPath.fromPose(new Vec2(0, 0), heading, List.of(target), 1_800);
            assertThat(path.pointAt(0).length()).isLessThan(1e-6);
            assertThat(Math.abs(Angles.difference(heading, path.headingAt(0)))).isLessThan(0.01);
            assertThat(path.pointAt(path.length()).distanceTo(target)).isLessThan(1e-6);
            assertSmooth(path);
        }
    }

    @Test
    void aRacetrackEndsWhereItBegan() {
        FlightPath oval = FlightPath.racetrack(new Vec2(500, 500), 180, 3_000, 1_400, true);
        assertThat(oval.length()).isCloseTo(2 * 3_000 + 2 * Math.PI * 1_400, within(1e-6));
        assertThat(oval.pointAt(oval.length()).distanceTo(oval.pointAt(0))).isLessThan(1e-6);
        assertThat(oval.headingAt(0)).isCloseTo(180, within(1e-6));
        assertSmooth(oval);
    }

    @Test
    void headingsAreCompassHeadings() {
        assertThat(new Vec2(0, 1).heading()).isEqualTo(0);
        assertThat(new Vec2(1, 0).heading()).isEqualTo(90);
        assertThat(new Vec2(-1, 0).heading()).isEqualTo(270);
        assertThat(Angles.difference(350, 10)).isEqualTo(20);
        assertThat(Angles.difference(10, 350)).isEqualTo(-20);
    }

    @ParameterizedTest
    @ValueSource(doubles = {0, -1_000, Double.NaN, Double.POSITIVE_INFINITY})
    void refusesSizesThatMakeNoSense(double bad) {
        Vec2 origin = new Vec2(0, 0);
        List<Vec2> corner = List.of(origin, new Vec2(0, 10_000), new Vec2(10_000, 10_000));
        FlightPath line = FlightPath.through(corner, 1_000);

        assertThatThrownBy(() -> FlightPath.through(corner, bad)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FlightPath.fromPose(origin, 90, corner.subList(1, 3), bad))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FlightPath.racetrack(origin, 0, 5_000, bad, true))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> FlightPath.racetrack(origin, 0, bad, 1_000, true))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> line.sample(bad)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void hasNoHeadingAtNan() {
        FlightPath line = FlightPath.through(List.of(new Vec2(0, 0), new Vec2(0, 10_000)), 1_000);
        assertThatThrownBy(() -> line.headingAt(Double.NaN)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void refusesToTurnStraightBack() {
        List<Vec2> thereAndBack = List.of(new Vec2(0, 0), new Vec2(0, 10_000), new Vec2(0, 2_000));
        assertThatThrownBy(() -> FlightPath.through(thereAndBack, 1_000))
                .isInstanceOf(IllegalArgumentException.class).hasMessageContaining("straight back");
    }
}
