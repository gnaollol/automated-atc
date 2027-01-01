package dev.atcsim.core.airport;

import dev.atcsim.core.geometry.Vec2;
import java.util.Objects;

public record AirportNode(String id, NodeKind kind, double x, double y) {

    public AirportNode {
        Objects.requireNonNull(kind, "kind");
        if (id.isBlank()) {
            throw new IllegalArgumentException("A node needs a name");
        }
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Coordinates must be finite: " + x + ", " + y);
        }
    }

    public Vec2 position() {
        return new Vec2(x, y);
    }
}
