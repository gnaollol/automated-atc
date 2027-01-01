package dev.atcsim.core.airport;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Supplier;

public final class GraphLoader {

    private enum Section { NONE, NODES, EDGES }

    private GraphLoader() {
    }

    public static AirportGraph load(InputStream in) {
        List<AirportNode> nodes = new ArrayList<>();
        List<AirportEdge> edges = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        Set<Set<String>> joined = new HashSet<>();
        Section section = Section.NONE;

        try (var reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String raw;
            for (int line = 1; (raw = reader.readLine()) != null; line++) {
                String header = raw.strip().toUpperCase(Locale.ROOT);
                if (header.startsWith("# NODES")) {
                    section = Section.NODES;
                } else if (header.startsWith("# EDGES")) {
                    section = Section.EDGES;
                }
                int comment = raw.indexOf('#');
                String text = (comment < 0 ? raw : raw.substring(0, comment)).strip();
                if (text.isEmpty()) {
                    continue;
                }
                String[] fields = Arrays.stream(text.split(",", -1)).map(String::strip).toArray(String[]::new);
                switch (section) {
                    case NODES -> nodes.add(parseNode(fields, ids, line));
                    case EDGES -> edges.add(parseEdge(fields, ids, joined, line));
                    case NONE -> throw error(line, "data before a '# NODES' or '# EDGES' header");
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (nodes.isEmpty()) {
            throw new IllegalArgumentException("The map has no nodes");
        }
        return new AirportGraph(nodes, edges);
    }

    private static AirportNode parseNode(String[] f, Set<String> ids, int line) {
        if (f.length != 4) {
            throw error(line, "a node needs id, kind, x, y");
        }
        if (!ids.add(f[0])) {
            throw error(line, "duplicate node '" + f[0] + "'");
        }
        NodeKind kind = parseEnum(NodeKind.class, f[1], line);
        double x = number(f[2], line);
        double y = number(f[3], line);
        return atLine(line, () -> new AirportNode(f[0], kind, x, y));
    }

    private static AirportEdge parseEdge(String[] f, Set<String> ids, Set<Set<String>> joined, int line) {
        if (f.length != 3 && f.length != 4) {
            throw error(line, "an edge needs from, to, length and an optional flag");
        }
        for (String id : List.of(f[0], f[1])) {
            if (!ids.contains(id)) {
                throw error(line, "unknown node '" + id + "'");
            }
        }
        double length = number(f[2], line);
        EdgeFlag flag = f.length == 4 ? parseEnum(EdgeFlag.class, f[3], line) : EdgeFlag.NONE;
        AirportEdge edge = atLine(line, () -> new AirportEdge(f[0], f[1], length, flag));
        if (!joined.add(Set.of(f[0], f[1]))) {
            throw error(line, "'" + f[0] + "' and '" + f[1] + "' are already joined");
        }
        return edge;
    }

    private static <T> T atLine(int line, Supplier<T> create) {
        try {
            return create.get();
        } catch (IllegalArgumentException e) {
            throw error(line, e.getMessage());
        }
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String text, int line) {
        try {
            return Enum.valueOf(type, text);
        } catch (IllegalArgumentException e) {
            throw error(line, "unknown " + type.getSimpleName() + " '" + text + "'");
        }
    }

    private static double number(String text, int line) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw error(line, "'" + text + "' is not a number");
        }
    }

    private static IllegalArgumentException error(int line, String message) {
        return new IllegalArgumentException("Line " + line + ": " + message);
    }
}
