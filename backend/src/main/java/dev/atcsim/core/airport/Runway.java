package dev.atcsim.core.airport;

import java.util.Objects;

public final class Runway implements RunwayView {

    public enum Role { LANDING, TAKEOFF }

    public enum Status { OPEN, OCCUPIED, CLOSED }

    private final String id;
    private final String strip;
    private final Role role;
    private final AirportNode threshold;
    private final AirportNode end;
    private boolean closed;
    private String occupant;

    public Runway(String id, String strip, Role role, AirportNode threshold, AirportNode end) {
        this.id = id;
        this.strip = strip;
        this.role = role;
        this.threshold = threshold;
        this.end = end;
    }

    @Override
    public String id() {
        return id;
    }

    public String strip() {
        return strip;
    }

    @Override
    public Role role() {
        return role;
    }

    @Override
    public AirportNode threshold() {
        return threshold;
    }

    @Override
    public AirportNode end() {
        return end;
    }

    public double heading() {
        return end.position().minus(threshold.position()).heading();
    }

    @Override
    public boolean isClosed() {
        return closed;
    }

    public void setClosed(boolean closed) {
        this.closed = closed;
    }

    @Override
    public String occupant() {
        return occupant;
    }

    public void occupy(String callsign) {
        Objects.requireNonNull(callsign, "callsign");
        if (occupant != null && !occupant.equals(callsign)) {
            throw new IllegalStateException("Runway " + id + " is held by " + occupant + ", not " + callsign);
        }
        if (closed && occupant == null) {
            throw new IllegalStateException("Runway " + id + " is closed");
        }
        occupant = callsign;
    }

    public void release(String callsign) {
        if (callsign.equals(occupant)) {
            occupant = null;
        }
    }

    @Override
    public Status status() {
        return closed ? Status.CLOSED : occupant != null ? Status.OCCUPIED : Status.OPEN;
    }
}
