import com.phasmidsoftware.gryphon.java.ShortestPaths;
import com.phasmidsoftware.gryphon.java.WeightedEdge;
import com.phasmidsoftware.gryphon.java.WeightedGraph;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Random;
import java.util.function.Function;

public class GryphonCampusRoutes {
    private record Point(double x, double y) {
        double distanceTo(Point other) {
            return Math.hypot(x - other.x, y - other.y);
        }
    }

    public static void main(String[] args) throws IOException {
        var names = GraphLoader.loadLocationNames(Path.of("data", "locations.csv"));
        var roads = GraphLoader.loadAdjacency(
                Path.of("data", "roads.csv"), names.keySet());
        if (args.length == 1 && args[0].equals("--benchmark-generated")) {
            benchmarkGenerated();
            return;
        }
        var graph = toGryphon(roads);

        var points = new HashMap<String, Point>();
        for (String row : Files.readAllLines(Path.of("data", "locations.csv")).stream().skip(1).toList()) {
            if (row.isBlank()) {
                continue;
            }
            String[] fields = row.split(",");
            points.put(fields[0].strip(), new Point(
                    Double.parseDouble(fields[2]), Double.parseDouble(fields[3])));
        }
        double scale = heuristicScale(roads, points);

        String start = "EXP";
        if (args.length == 1 && args[0].equals("--benchmark")) {
            benchmark(graph, points, scale, start);
            return;
        }
        var tree = ShortestPaths.dijkstra(graph, start);
        for (String target : names.keySet().stream().sorted().toList()) {
            System.out.println(target + ": " + describe(tree, start, target));
        }

        String goal = "ST";
        var aStar = ShortestPaths.aStar(graph, start, goal, heuristic(points, scale, goal));
        System.out.println("A* to Stearns Center: " + describe(aStar, start, goal));
    }

    private static WeightedGraph<String, Double> toGryphon(Map<String, List<Main.Edge>> roads) {
        WeightedGraph<String, Double> graph = WeightedGraph.directedWeighted();
        roads.forEach((from, edges) -> {
            graph.addVertex(from);
            for (Main.Edge edge : edges) {
                graph.addEdge(new WeightedEdge<>(from, edge.to(), (double) edge.meters()));
            }
        });

        return graph;
    }

    private static double heuristicScale(Map<String, List<Main.Edge>> roads,
                                         Map<String, Point> points) {
        // Scale straight-line distance so it never exceeds the weight of an edge.
        return roads.entrySet().stream().flatMapToDouble(entry -> entry.getValue().stream()
                .mapToDouble(edge -> edge.meters()
                        / points.get(entry.getKey()).distanceTo(points.get(edge.to()))))
                .filter(Double::isFinite).min().orElse(0.0);

    }

    private static void benchmarkGenerated() throws IOException {
        try (var csv = Files.newBufferedWriter(Path.of(System.getProperty("benchmark.outputDir", "."), "benchmark-gryphon-generated.csv"))) {
            csv.write("vertices,roads,average_degree,graph_seed,query_seed,round,queries,dijkstra_ns,astar_ns");
            csv.newLine();
            for (int vertices : new int[] {100, 500, 1000, 5000}) {
                var points = new HashMap<String, Point>();
                for (int i = 0; i < vertices; i++) {
                    double angle = 2 * Math.PI * i / vertices;
                    points.put("V" + i, new Point(Math.cos(angle), Math.sin(angle)));
                }
                var goals = new ArrayList<String>();
                Random random = new Random(2026);
                for (int i = 0; i < 30; i++) {
                    goals.add("V" + (1 + random.nextInt(vertices - 1)));
                }
                for (int degree : new int[] {4, 10, 30}) {
                    var roads = GraphGenerator.generate(vertices, degree, 6205L);
                    int roadCount = roads.values().stream().mapToInt(List::size).sum() / 2;
                    benchmark(toGryphon(roads), points, heuristicScale(roads, points), "V0", goals,
                            "%d,%d,%d,6205,2026".formatted(vertices, roadCount, degree), csv);
                    csv.flush();
                    System.out.println("Finished " + vertices + " vertices, degree " + degree);
                }
            }
        }
    }

    private static Function<String, Double> heuristic(Map<String, Point> points,
                                                        double scale, String goal) {
        Point destination = points.get(goal);
        return vertex -> scale * points.get(vertex).distanceTo(destination);
    }

    private static void benchmark(WeightedGraph<String, Double> graph,
                                  Map<String, Point> points, double scale, String start)
            throws IOException {
        List<String> destinations = points.keySet().stream()
                .filter(id -> !id.equals(start)).sorted().toList();
        Random random = new Random(2026);
        List<String> goals = new ArrayList<>();
        goals.add("ST");
        while (goals.size() < 30) {
            goals.add(destinations.get(random.nextInt(destinations.size())));
        }

        try (var csv = Files.newBufferedWriter(Path.of(System.getProperty("benchmark.outputDir", "."), "benchmark-gryphon.csv"))) {
            csv.write("vertices,seed,round,queries,dijkstra_ns,astar_ns");
            csv.newLine();
            benchmark(graph, points, scale, start, goals, points.size() + ",2026", csv);
        }
        System.out.println("Saved benchmark-gryphon.csv");
    }

    private static void benchmark(WeightedGraph<String, Double> graph, Map<String, Point> points,
                                  double scale, String start, List<String> goals, String prefix,
                                  java.io.BufferedWriter csv) throws IOException {
        var heuristics = new HashMap<String, Function<String, Double>>();
        for (String goal : goals) {
            heuristics.put(goal, heuristic(points, scale, goal));
            var dijkstra = ShortestPaths.dijkstra(graph, start);
            var aStar = ShortestPaths.aStar(graph, start, goal, heuristics.get(goal));
            if (!Double.isFinite(distance(dijkstra, start, goal))
                    || distance(dijkstra, start, goal) != distance(aStar, start, goal)) {
                throw new IllegalStateException("Gryphon results disagree for " + goal);
            }
        }

        for (int round = 1; round <= 5; round++) {
            boolean aStarFirst = round % 2 == 0;
            long first = time(graph, start, goals, heuristics, aStarFirst);
            long second = time(graph, start, goals, heuristics, !aStarFirst);
            csv.write("%s,%d,%d,%d,%d".formatted(prefix, round, goals.size(),
                    aStarFirst ? second : first, aStarFirst ? first : second));
            csv.newLine();
        }
    }

    private static long time(WeightedGraph<String, Double> graph, String start,
                             List<String> goals, Map<String, Function<String, Double>> heuristics,
                             boolean useAStar) {
        double total = 0;
        long begin = System.nanoTime();
        for (String goal : goals) {
            var tree = useAStar
                    ? ShortestPaths.aStar(graph, start, goal, heuristics.get(goal))
                    : ShortestPaths.dijkstra(graph, start);
            total += distance(tree, start, goal);
        }
        long elapsed = System.nanoTime() - begin;
        if (!Double.isFinite(total)) {
            throw new IllegalStateException("Missing route in timed batch.");
        }
        return elapsed;
    }

    private static double distance(Map<String, WeightedEdge<String, Double>> tree,
                                   String start, String target) {
        double meters = 0;
        for (String current = target; !current.equals(start); ) {
            var edge = tree.get(current);
            if (edge == null) {
                return Double.POSITIVE_INFINITY;
            }
            meters += edge.attribute();
            current = edge.from();
        }
        return meters;
    }

    private static String describe(Map<String, WeightedEdge<String, Double>> tree,
                                   String start, String target) {
        List<String> path = new ArrayList<>();
        double meters = 0;
        String current = target;
        while (!current.equals(start)) {
            var edge = tree.get(current);
            if (edge == null) {
                return "No route found.";
            }
            path.add(current);
            meters += edge.attribute();
            current = edge.from();
        }
        path.add(start);
        Collections.reverse(path);
        return String.join(" → ", path) + " (" + Math.round(meters) + " m)";
    }
}
