import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class Main {
    record Edge(String to, int meters) {}

    public static void main(String[] args) throws IOException {
        boolean list = args.length == 1 && args[0].equalsIgnoreCase("list");
        if (!list && args.length != 0 && args.length != 2 && args.length != 4) {
            System.out.println("Usage: Main list | [start target [closedFrom closedTo]]");
            return;
        }

        var locationNames =
                GraphLoader.loadLocationNames(Path.of("data", "locations.csv"));
        var graph = GraphLoader.loadAdjacency(
                Path.of("data", "roads.csv"), locationNames.keySet());

        if (list) {
            graph.keySet().stream().sorted().forEach(id -> {
                List<String> roads = graph.get(id).stream()
                        .map(edge -> locationNames.get(edge.to()) + " (" + edge.to()
                                + ", " + edge.meters() + " m)")
                        .toList();
                System.out.println(locationNames.get(id) + " (" + id + "): "
                        + String.join(", ", roads));
            });
            return;
        }

        String start = args.length == 0 ? "RI" : locationId(locationNames, args[0]);
        String target = args.length == 0 ? "SL" : locationId(locationNames, args[1]);
        if (start == null || target == null) {
            System.out.println("Unknown start or destination. Run Main list for available locations.");
            return;
        }

        System.out.println("Query: " + locationNames.get(start)
                + " → " + locationNames.get(target));

        List<String> bfsRoute = Bfs.findFewestStops(graph, start, target);
        if (bfsRoute.isEmpty()) {
            System.out.println("BFS: No route found.");
        } else {
            System.out.println("BFS: " + String.join(" → ", bfsRoute)
                    + " (" + (bfsRoute.size() - 1) + " segments)");
        }

        printRoute("Scan Dijkstra", Dijkstra.shortestRoute(graph, start, target));
        printRoute("Heap Dijkstra", Dijkstra.shortestRouteWithHeap(graph, start, target));

        int bellmanFordMeters = BellmanFord.shortestDistance(graph, start, target);
        System.out.println("Bellman-Ford: " + (bellmanFordMeters == Integer.MAX_VALUE
                ? "No route found." : bellmanFordMeters + " m"));

        if (args.length == 2) {
            return;
        }

        String closedFrom = args.length == 0
                ? "J_MID" : locationId(locationNames, args[2]);
        String closedTo = args.length == 0
                ? "J_LIB" : locationId(locationNames, args[3]);

        if (closedFrom == null || closedTo == null) {
            System.out.println("Unknown road endpoint. Run Main list for available locations.");
            return;
        }

        boolean roadExists = graph.getOrDefault(closedFrom, List.of()).stream()
                .anyMatch(edge -> edge.to().equals(closedTo));
        String closedRoad = closedFrom + " ↔ " + closedTo;

        if (!roadExists) {
            System.out.println("Road not found: " + closedRoad);
            return;
        }

        var closedGraph = RoadClosure.withoutRoad(graph, closedFrom, closedTo);
        printRoute("After closing " + closedRoad,
                Dijkstra.shortestRouteWithHeap(closedGraph, start, target));
    }

    private static String locationId(Map<String, String> names, String input) {
        String value = input.strip();
        String id = value.toUpperCase(Locale.ROOT);
        if (names.containsKey(id)) {
            return id;
        }
        return names.entrySet().stream()
                .filter(entry -> entry.getValue().equalsIgnoreCase(value))
                .map(Map.Entry::getKey)
                .findFirst()
                .orElse(null);
    }

    private static void printRoute(String label, Dijkstra.RouteResult result) {
        if (result.path().isEmpty()) {
            System.out.println(label + ": No route found.");
        } else {
            System.out.println(label + ": " + String.join(" → ", result.path())
                    + " (" + result.meters() + " m)");
        }
    }
}