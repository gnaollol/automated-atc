package dev.atcsim.core.airport;

import java.util.ArrayDeque;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;

public final class TaxiRouter {

    @FunctionalInterface
    public interface EdgeFilter {
        EdgeFilter ALL = edge -> true;

        boolean allows(AirportEdge edge);
    }

    private record Candidate(String node, double cost, double estimate) {
    }

    private final AirportGraph graph;

    public TaxiRouter(AirportGraph graph) {
        this.graph = graph;
    }

    public Optional<TaxiRoute> route(String from, String to, EdgeFilter filter) {
        AirportNode goal = graph.node(to);
        double scale = graph.heuristicScale();
        return search(from, node -> node.id().equals(to), filter,
                node -> node.position().distanceTo(goal.position()) * scale);
    }

    public Optional<TaxiRoute> nearest(String from, Predicate<AirportNode> goal, EdgeFilter filter) {
        return search(from, goal, filter, node -> 0);
    }

    private Optional<TaxiRoute> search(String from, Predicate<AirportNode> goal, EdgeFilter filter,
                                       ToDoubleFunction<AirportNode> remaining) {
        Map<String, Double> best = new HashMap<>();
        Map<String, String> cameFrom = new HashMap<>();
        Set<String> settled = new HashSet<>();
        PriorityQueue<Candidate> open = new PriorityQueue<>(
                Comparator.comparingDouble(Candidate::estimate).thenComparing(Candidate::node));

        best.put(from, 0.0);
        open.add(new Candidate(from, 0, remaining.applyAsDouble(graph.node(from))));
        while (!open.isEmpty()) {
            Candidate current = open.poll();
            if (!settled.add(current.node())) {
                continue;
            }
            AirportNode node = graph.node(current.node());
            if (goal.test(node)) {
                return Optional.of(new TaxiRoute(trace(cameFrom, node.id()), current.cost(), settled.size()));
            }
            if (node.kind() == NodeKind.GATE && !node.id().equals(from)) {
                continue;
            }
            for (AirportEdge edge : graph.taxiEdgesFrom(node.id())) {
                if (settled.contains(edge.to()) || !filter.allows(edge)) {
                    continue;
                }
                double cost = current.cost() + edge.lengthM();
                if (cost < best.getOrDefault(edge.to(), Double.POSITIVE_INFINITY)) {
                    best.put(edge.to(), cost);
                    cameFrom.put(edge.to(), node.id());
                    open.add(new Candidate(edge.to(), cost, cost + remaining.applyAsDouble(graph.node(edge.to()))));
                }
            }
        }
        return Optional.empty();
    }

    private static List<String> trace(Map<String, String> cameFrom, String end) {
        Deque<String> path = new ArrayDeque<>();
        for (String at = end; at != null; at = cameFrom.get(at)) {
            path.addFirst(at);
        }
        return List.copyOf(path);
    }
}
