package dev.atcsim.core.airport;

import java.util.Objects;

public record AirportEdge(String from, String to, double lengthM, EdgeFlag flag) {

    public AirportEdge {
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(flag, "flag");
        if (from.equals(to)) {
            throw new IllegalArgumentException("An edge must join two different nodes: " + from);
        }
        if (!(lengthM > 0) || !Double.isFinite(lengthM)) {
            throw new IllegalArgumentException("Length must be positive and finite: " + lengthM);
        }
    }

    AirportEdge reversed() {
        return new AirportEdge(to, from, lengthM, flag);
    }
}
