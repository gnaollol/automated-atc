package dev.atcsim.core.airport;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.Comparator;
import java.util.List;

public final class Airport {

    public static final double RUNWAY_CLEAR_DISTANCE = 90;

    private final String code;
    private final String name;
    private final AirportGraph graph;
    private final TaxiRouter router;

    private Airport(String code, String name, AirportGraph graph) {
        this.code = code;
        this.name = name;
        this.graph = graph;
        this.router = new TaxiRouter(graph);
    }

    public static Airport sacramento() {
        try (InputStream in = Airport.class.getResourceAsStream("/airport/smf-graph.txt")) {
            if (in == null) {
                throw new IllegalStateException("smf-graph.txt is missing from the classpath");
            }
            return new Airport("SMF", "Sacramento International", GraphLoader.load(in));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public String code() {
        return code;
    }

    public String name() {
        return name;
    }

    public AirportGraph graph() {
        return graph;
    }

    public TaxiRouter router() {
        return router;
    }

    public List<String> gateIds() {
        return graph.nodesOfKind(NodeKind.GATE).stream().map(AirportNode::id).toList();
    }

    public Runway newLandingRunway() {
        return new Runway("35L", "17R/35L", Runway.Role.LANDING, graph.node("RWY35L_THR"), graph.node("RWY35L_END"));
    }

    public Runway newTakeoffRunway() {
        return new Runway("35R", "17L/35R", Runway.Role.TAKEOFF, graph.node("RWY35R_THR"), graph.node("RWY35R_END"));
    }

    public List<AirportNode> landingExits() {
        AirportNode threshold = graph.node("RWY35L_THR");
        return graph.nodesOfKind(NodeKind.RUNWAY_EXIT).stream()
                .sorted(Comparator.comparingDouble(n -> n.position().distanceTo(threshold.position())))
                .toList();
    }

    public AirportNode takeoffHoldShort() {
        return graph.node("HOLD_35R");
    }

    public AirportNode takeoffEntry() {
        return graph.node("RWY35R_ENTRY");
    }
}
