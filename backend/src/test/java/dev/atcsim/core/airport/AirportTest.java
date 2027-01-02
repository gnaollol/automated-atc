package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import dev.atcsim.core.airport.TaxiRouter.EdgeFilter;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class AirportTest {

    private final Airport airport = Airport.sacramento();

    @Test
    void landsOnTheWestRunwayAndTakesOffFromTheEast() {
        Runway landing = airport.newLandingRunway();
        Runway takeoff = airport.newTakeoffRunway();
        assertThat(landing.role()).isEqualTo(Runway.Role.LANDING);
        assertThat(takeoff.role()).isEqualTo(Runway.Role.TAKEOFF);
        assertThat(landing.threshold().x()).isLessThan(takeoff.threshold().x());
    }

    @Test
    void bothRunwaysPointNorthAndAreAboutTwoPointSixKilometresLong() {
        assertThat(Stream.of(airport.newLandingRunway(), airport.newTakeoffRunway())).allSatisfy(runway -> {
            assertThat(runway.heading()).isCloseTo(0, within(1.0));
            assertThat(runway.threshold().position().distanceTo(runway.end().position())).isBetween(2600.0, 2620.0);
        });
    }

    @Test
    void everyRunGetsItsOwnRunways() {
        airport.newLandingRunway().occupy("UAL1");
        assertThat(airport.newLandingRunway().occupant()).isNull();
    }

    @Test
    void listsLandingExitsInTheOrderAnAircraftPassesThem() {
        assertThat(airport.landingExits()).extracting(AirportNode::id).containsExactly("RWY35L_A8", "RWY35L_A3");
    }

    @Test
    void departuresWaitJustOutsideTheTakeoffRunway() {
        assertThat(airport.takeoffHoldShort().kind()).isEqualTo(NodeKind.HOLD_SHORT);
        assertThat(airport.takeoffEntry().kind()).isEqualTo(NodeKind.RUNWAY_ENTRY);
        assertThat(airport.graph().taxiEdgesFrom(airport.takeoffHoldShort().id()))
                .extracting(AirportEdge::to).contains(airport.takeoffEntry().id());
    }

    @Test
    void canRouteFromEveryGateToTheTakeoffRunway() {
        assertThat(airport.gateIds()).hasSize(9).allSatisfy(gate -> assertThat(
                airport.router().route(gate, airport.takeoffHoldShort().id(), EdgeFilter.ALL)).isPresent());
    }
}
