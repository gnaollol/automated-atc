package dev.atcsim.core.airport;

import java.util.List;

public record TaxiRoute(List<String> nodes, double lengthM, int explored) {

    public TaxiRoute {
        if (nodes.isEmpty()) {
            throw new IllegalArgumentException("A route needs at least one node");
        }
        nodes = List.copyOf(nodes);
    }

    public String destination() {
        return nodes.getLast();
    }
}
