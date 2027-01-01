package dev.atcsim.core.geometry;

import java.util.ArrayList;
import java.util.List;

public final class FlightPath {

    private static final double FULL_TURN = 2 * Math.PI;
    private static final double EPSILON = 1e-6;
    private static final double NO_TURN = 1e-4;

    private sealed interface Segment permits Line, Arc {
        double length();

        Vec2 pointAt(double d);

        double headingAt(double d);
    }

    private record Line(Vec2 from, Vec2 to) implements Segment {
        @Override
        public double length() {
            return from.distanceTo(to);
        }

        @Override
        public Vec2 pointAt(double d) {
            return from.lerp(to, d / length());
        }

        @Override
        public double headingAt(double d) {
            return to.minus(from).heading();
        }
    }

    private record Arc(Vec2 centre, double radius, double start, double sweep) implements Segment {
        @Override
        public double length() {
            return radius * Math.abs(sweep);
        }

        @Override
        public Vec2 pointAt(double d) {
            double a = start + Math.signum(sweep) * d / radius;
            return new Vec2(centre.x() + radius * StrictMath.cos(a), centre.y() + radius * StrictMath.sin(a));
        }

        @Override
        public double headingAt(double d) {
            double a = start + Math.signum(sweep) * d / radius;
            double dir = Math.signum(sweep);
            return new Vec2(-StrictMath.sin(a) * dir, StrictMath.cos(a) * dir).heading();
        }
    }

    private final List<Segment> segments;
    private final double[] startOf;
    private final double length;

    private FlightPath(List<Segment> segments) {
        if (segments.isEmpty()) {
            throw new IllegalArgumentException("A path needs at least one segment");
        }
        this.segments = List.copyOf(segments);
        this.startOf = new double[segments.size()];
        double total = 0;
        for (int i = 0; i < segments.size(); i++) {
            startOf[i] = total;
            total += segments.get(i).length();
        }
        this.length = total;
    }

    public double length() {
        return length;
    }

    public Vec2 pointAt(double distance) {
        int i = indexAt(distance);
        return segments.get(i).pointAt(within(i, distance));
    }

    public double headingAt(double distance) {
        int i = indexAt(distance);
        return segments.get(i).headingAt(within(i, distance));
    }

    public List<Vec2> sample(double spacing) {
        requirePositive(spacing, "spacing");
        List<Vec2> points = new ArrayList<>();
        for (double d = 0; d < length; d += spacing) {
            points.add(pointAt(d));
        }
        points.add(pointAt(length));
        return points;
    }

    private int indexAt(double distance) {
        if (Double.isNaN(distance)) {
            throw new IllegalArgumentException("distance is not a number");
        }
        for (int i = segments.size() - 1; i > 0; i--) {
            if (distance >= startOf[i]) {
                return i;
            }
        }
        return 0;
    }

    private double within(int i, double distance) {
        return Math.clamp(distance - startOf[i], 0, segments.get(i).length());
    }

    public static FlightPath through(List<Vec2> waypoints, double radius) {
        requirePositive(radius, "radius");
        List<Segment> out = new ArrayList<>();
        appendRounded(out, waypoints, radius);
        return new FlightPath(out);
    }

    public static FlightPath fromPose(Vec2 position, double heading, List<Vec2> waypoints, double radius) {
        requirePositive(radius, "radius");
        List<Segment> out = new ArrayList<>();
        Vec2 target = waypoints.getFirst();
        Arc left = turnToward(position, heading, target, radius, true);
        Arc right = turnToward(position, heading, target, radius, false);
        Arc turn = left == null ? right : right == null || left.length() <= right.length() ? left : right;

        List<Vec2> rest = new ArrayList<>();
        if (turn != null && turn.length() > EPSILON) {
            out.add(turn);
            rest.add(turn.pointAt(turn.length()));
        } else {
            rest.add(position);
        }
        rest.addAll(waypoints);
        appendRounded(out, rest, radius);
        return new FlightPath(out);
    }

    public static FlightPath racetrack(Vec2 fix, double inboundHeading, double legLength, double radius,
                                       boolean leftTurns) {
        requirePositive(legLength, "legLength");
        requirePositive(radius, "radius");
        Vec2 ahead = Vec2.ofHeading(inboundHeading);
        Vec2 side = leftTurns ? new Vec2(-ahead.y(), ahead.x()) : new Vec2(ahead.y(), -ahead.x());
        double sweep = leftTurns ? Math.PI : -Math.PI;

        Vec2 firstCentre = fix.plus(side.scale(radius));
        Vec2 outboundStart = fix.plus(side.scale(2 * radius));
        Vec2 outboundEnd = outboundStart.minus(ahead.scale(legLength));
        Vec2 secondCentre = outboundEnd.minus(side.scale(radius));
        Vec2 inboundStart = fix.minus(ahead.scale(legLength));
        return new FlightPath(List.of(
                new Arc(firstCentre, radius, angleOf(fix.minus(firstCentre)), sweep),
                new Line(outboundStart, outboundEnd),
                new Arc(secondCentre, radius, angleOf(outboundEnd.minus(secondCentre)), sweep),
                new Line(inboundStart, fix)));
    }

    private static Arc turnToward(Vec2 position, double heading, Vec2 target, double radius, boolean left) {
        Vec2 ahead = Vec2.ofHeading(heading);
        Vec2 side = left ? new Vec2(-ahead.y(), ahead.x()) : new Vec2(ahead.y(), -ahead.x());
        Vec2 centre = position.plus(side.scale(radius));
        Vec2 toTarget = target.minus(centre);
        double distance = toTarget.length();
        if (distance <= radius) {
            return null;
        }
        double start = angleOf(position.minus(centre));
        double offset = StrictMath.acos(radius / distance);
        double end = left ? angleOf(toTarget) - offset : angleOf(toTarget) + offset;
        double sweep = positive(left ? end - start : start - end);
        if (sweep > FULL_TURN - EPSILON) {
            sweep = 0;
        }
        return new Arc(centre, radius, start, left ? sweep : -sweep);
    }

    private static void appendRounded(List<Segment> out, List<Vec2> points, double radius) {
        Vec2 from = points.getFirst();
        for (int i = 1; i < points.size() - 1; i++) {
            Vec2 corner = points.get(i);
            Vec2 next = points.get(i + 1);
            Vec2 in = corner.minus(from).unit();
            Vec2 on = next.minus(corner).unit();
            double cross = in.x() * on.y() - in.y() * on.x();
            double turn = StrictMath.atan2(cross, in.x() * on.x() + in.y() * on.y());
            if (Math.abs(turn) < NO_TURN) {
                addLine(out, from, corner);
                from = corner;
                continue;
            }
            if (Math.PI - Math.abs(turn) < NO_TURN) {
                throw new IllegalArgumentException("A path cannot turn straight back at " + corner);
            }
            double tan = StrictMath.tan(Math.abs(turn) / 2);
            double cut = Math.min(radius * tan,
                    Math.min(from.distanceTo(corner), corner.distanceTo(next) / 2));
            double r = cut / tan;
            Vec2 arcStart = corner.minus(in.scale(cut));
            Vec2 side = turn > 0 ? new Vec2(-in.y(), in.x()) : new Vec2(in.y(), -in.x());
            Vec2 centre = arcStart.plus(side.scale(r));
            addLine(out, from, arcStart);
            out.add(new Arc(centre, r, angleOf(arcStart.minus(centre)), turn));
            from = corner.plus(on.scale(cut));
        }
        addLine(out, from, points.getLast());
    }

    private static void addLine(List<Segment> out, Vec2 from, Vec2 to) {
        if (from.distanceTo(to) > EPSILON) {
            out.add(new Line(from, to));
        }
    }

    private static void requirePositive(double value, String name) {
        if (!(value > 0) || Double.isInfinite(value)) {
            throw new IllegalArgumentException(name + " must be positive and finite: " + value);
        }
    }

    private static double angleOf(Vec2 v) {
        return StrictMath.atan2(v.y(), v.x());
    }

    private static double positive(double angle) {
        double a = angle % FULL_TURN;
        return a < 0 ? a + FULL_TURN : a;
    }
}
