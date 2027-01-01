package dev.atcsim.core.geometry;

public record Vec2(double x, double y) {

    public Vec2 {
        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException("Coordinates must be finite: " + x + ", " + y);
        }
    }

    public Vec2 plus(Vec2 o) {
        return new Vec2(x + o.x, y + o.y);
    }

    public Vec2 minus(Vec2 o) {
        return new Vec2(x - o.x, y - o.y);
    }

    public Vec2 scale(double k) {
        return new Vec2(x * k, y * k);
    }

    public double length() {
        return StrictMath.hypot(x, y);
    }

    public double distanceTo(Vec2 o) {
        return minus(o).length();
    }

    public Vec2 unit() {
        double len = length();
        if (len == 0) {
            throw new IllegalStateException("A zero-length vector has no direction");
        }
        return new Vec2(x / len, y / len);
    }

    public Vec2 lerp(Vec2 o, double t) {
        return new Vec2(x + (o.x - x) * t, y + (o.y - y) * t);
    }

    public double heading() {
        if (x == 0 && y == 0) {
            throw new IllegalStateException("A zero-length vector has no heading");
        }
        return Angles.normalize(StrictMath.toDegrees(StrictMath.atan2(x, y)));
    }

    public static Vec2 ofHeading(double degrees) {
        double r = StrictMath.toRadians(degrees);
        return new Vec2(StrictMath.sin(r), StrictMath.cos(r));
    }
}
