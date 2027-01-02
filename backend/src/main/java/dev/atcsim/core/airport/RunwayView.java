package dev.atcsim.core.airport;

public interface RunwayView {

    String id();

    Runway.Role role();

    Runway.Status status();

    boolean isClosed();

    String occupant();

    AirportNode threshold();

    AirportNode end();
}
