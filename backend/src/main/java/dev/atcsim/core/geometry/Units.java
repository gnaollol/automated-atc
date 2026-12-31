package dev.atcsim.core.geometry;

public final class Units {

    public static final double METRES_PER_NM = 1852;
    public static final double FEET_PER_METRE = 3.28084;

    private Units() {
    }

    public static double knotsToMetresPerSecond(double knots) {
        return knots * METRES_PER_NM / 3600;
    }

    public static double metresPerSecondToKnots(double mps) {
        return mps * 3600 / METRES_PER_NM;
    }
}
