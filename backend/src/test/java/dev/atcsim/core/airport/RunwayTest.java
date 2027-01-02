package dev.atcsim.core.airport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;
import static org.assertj.core.api.Assertions.assertThatNullPointerException;

import dev.atcsim.core.airport.Runway.Status;
import org.junit.jupiter.api.Test;

class RunwayTest {

    private final Runway runway = new Runway("09", "09/27", Runway.Role.LANDING,
            new AirportNode("WEST", NodeKind.RUNWAY_END, 0, 0),
            new AirportNode("EAST", NodeKind.RUNWAY_END, 2000, 0));

    @Test
    void pointsFromTheThresholdToTheEnd() {
        assertThat(runway.heading()).isEqualTo(90);
    }

    @Test
    void isHeldByOneAircraftAtATime() {
        assertThat(runway.status()).isEqualTo(Status.OPEN);
        runway.occupy("UAL1");
        runway.occupy("UAL1");
        assertThat(runway.status()).isEqualTo(Status.OCCUPIED);
        assertThatIllegalStateException().isThrownBy(() -> runway.occupy("SWA2")).withMessageContaining("UAL1");
        assertThat(runway.occupant()).isEqualTo("UAL1");
    }

    @Test
    void onlyItsHolderCanReleaseIt() {
        runway.occupy("UAL1");
        runway.release("SWA2");
        assertThat(runway.occupant()).isEqualTo("UAL1");
        runway.release("UAL1");
        assertThat(runway.status()).isEqualTo(Status.OPEN);
    }

    @Test
    void cannotBeClaimedWhileClosed() {
        runway.setClosed(true);
        assertThatIllegalStateException().isThrownBy(() -> runway.occupy("UAL1")).withMessageContaining("closed");
        runway.setClosed(false);
        runway.occupy("UAL1");
        assertThat(runway.status()).isEqualTo(Status.OCCUPIED);
    }

    @Test
    void closingItDoesNotForgetWhoIsOnIt() {
        runway.occupy("UAL1");
        runway.setClosed(true);
        assertThat(runway.status()).isEqualTo(Status.CLOSED);
        assertThat(runway.occupant()).isEqualTo("UAL1");
        runway.setClosed(false);
        assertThat(runway.status()).isEqualTo(Status.OCCUPIED);
    }

    @Test
    void needsACallsign() {
        assertThatNullPointerException().isThrownBy(() -> runway.occupy(null));
    }
}
