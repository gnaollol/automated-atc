package dev.atcsim.core.airport;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class AirportGraph {

    private final Map<String, AirportNode> nodes;
    private final List<AirportEdge> edges;
    private final Map<String, List<AirportEdge>> taxiAdjacency;
    private final double heuristicScale;

    public AirportGraph(List<AirportNode> nodes, List<AirportEdge> edges) {
        Map<String, AirportNode> byId = new LinkedHashMap<>();
        for (AirportNode node : nodes) {
            if (byId.putIfAbsent(node.id(), node) != null) {
                throw new IllegalArgumentException("Duplicate node: " + node.id());
            }
        }
        this.nodes = byId;
        this.edges = List.copyOf(edges);

        Map<String, List<AirportEdge>> adjacency = new LinkedHashMap<>();
        byId.keySet().forEach(id -> adjacency.put(id, new ArrayList<>()));
        Set<Set<String>> joined = new HashSet<>();
        double scale = 1;
        for (AirportEdge edge : edges) {
            double straightLine = node(edge.from()).position().distanceTo(node(edge.to()).position());
            if (!joined.add(Set.of(edge.from(), edge.to()))) {
                throw new IllegalArgumentException(
                        "'" + edge.from() + "' and '" + edge.to() + "' are already joined");
            }
            if (edge.flag() == EdgeFlag.RUNWAY) {
                continue;
            }
            if (straightLine > 0) {
                scale = Math.min(scale, edge.lengthM() / straightLine);
            }
            adjacency.get(edge.from()).add(edge);
            if (edge.flag() != EdgeFlag.ONEWAY) {
                adjacency.get(edge.to()).add(edge.reversed());
            }
        }
        adjacency.replaceAll((id, list) -> List.copyOf(list));
        this.taxiAdjacency = adjacency;
        this.heuristicScale = scale;
    }

    public AirportNode node(String id) {
        AirportNode node = nodes.get(id);
        if (node == null) {
            throw new IllegalArgumentException("Unknown node: " + id);
        }
        return node;
    }

    public boolean contains(String id) {
        return nodes.containsKey(id);
    }

    public List<AirportNode> nodes() {
        return List.copyOf(nodes.values());
    }

    public List<AirportEdge> edges() {
        return edges;
    }

    public List<AirportNode> nodesOfKind(NodeKind kind) {
        return nodes.values().stream().filter(n -> n.kind() == kind).toList();
    }

    public List<AirportEdge> taxiEdgesFrom(String id) {
        node(id);
        return taxiAdjacency.get(id);
    }

    public double heuristicScale() {
        return heuristicScale;
    }
}
