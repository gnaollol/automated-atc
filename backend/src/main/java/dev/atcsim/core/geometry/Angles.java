package dev.atcsim.core.geometry;

public final class Angles {

    private Angles() {
    }

    public static double normalize(double degrees) {
        double d = degrees % 360;
        if (d < 0) {
            d += 360;
        }
        return d >= 360 ? 0 : d;
    }

    public static double difference(double from, double to) {
        double d = normalize(to - from);
        return d > 180 ? d - 360 : d;
    }

    public static double turnToward(double from, double to, double maxStep) {
        double d = difference(from, to);
        return Math.abs(d) <= maxStep ? normalize(to) : normalize(from + Math.signum(d) * maxStep);
    }
}
