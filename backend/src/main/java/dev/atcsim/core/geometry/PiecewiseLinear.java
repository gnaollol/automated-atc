package dev.atcsim.core.geometry;

import java.util.ArrayList;
import java.util.List;

public final class PiecewiseLinear {

    private final double[] xs;
    private final double[] ys;

    private PiecewiseLinear(double[] xs, double[] ys) {
        this.xs = xs;
        this.ys = ys;
    }

    public static PiecewiseLinear constant(double y) {
        return startingAt(0, y).build();
    }

    public static Builder startingAt(double x, double y) {
        return new Builder().to(x, y);
    }

    public double at(double x) {
        if (Double.isNaN(x)) {
            throw new IllegalArgumentException("x is not a number");
        }
        if (x <= xs[0]) {
            return ys[0];
        }
        for (int i = 1; i < xs.length; i++) {
            if (x <= xs[i]) {
                double t = (x - xs[i - 1]) / (xs[i] - xs[i - 1]);
                return ys[i - 1] + t * (ys[i] - ys[i - 1]);
            }
        }
        return ys[ys.length - 1];
    }

    public static final class Builder {
        private final List<double[]> points = new ArrayList<>();

        private Builder() {
        }

        public Builder to(double x, double y) {
            if (!Double.isFinite(x) || !Double.isFinite(y)) {
                throw new IllegalArgumentException("Points must be finite: " + x + ", " + y);
            }
            if (points.isEmpty() || x > points.getLast()[0]) {
                points.add(new double[] {x, y});
            }
            return this;
        }

        public PiecewiseLinear build() {
            return new PiecewiseLinear(
                    points.stream().mapToDouble(p -> p[0]).toArray(),
                    points.stream().mapToDouble(p -> p[1]).toArray());
        }
    }
}
