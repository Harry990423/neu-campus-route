import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Arrays;
import java.util.List;
import java.util.Set;

public class Dijkstra {
    record RouteResult(List<String> path, int meters) {}

    static class OperationCounts {
        long verticesScanned;
        long relaxationAttempts;
        long heapPushes;
        long heapPops;
    }

    static HashMap<String, Integer> initializeDistances(
            Set<String> locations, String start) {
        HashMap<String, Integer> distance = new HashMap<>();

        for (String id : locations) {
            distance.put(id, Integer.MAX_VALUE);
        }
        distance.put(start, 0);
        return distance;
    }

    static RouteResult shortestRoute(
            HashMap<String, List<Main.Edge>> adjacency,
            String start, String target) {
        return shortestRoute(adjacency, start, target, null);
    }

    static RouteResult shortestRoute(
            HashMap<String, List<Main.Edge>> adjacency,
            String start, String target, OperationCounts counts) {
        String[] ids = adjacency.keySet().toArray(String[]::new);
        var indexes = new HashMap<String, Integer>();
        for (int i = 0; i < ids.length; i++) {
            indexes.put(ids[i], i);
        }
        int source = indexes.get(start);
        int goal = indexes.get(target);
        int[] distance = new int[ids.length];
        int[] previous = new int[ids.length];
        boolean[] settled = new boolean[ids.length];
        Arrays.fill(distance, Integer.MAX_VALUE);
        distance[source] = 0;

        while (true) {
            int closest = -1;
            int bestDistance = Integer.MAX_VALUE;
            for (int i = 0; i < ids.length; i++) {
                if (counts != null) {
                    counts.verticesScanned++;
                }
                if (!settled[i] && distance[i] < bestDistance) {
                    closest = i;
                    bestDistance = distance[i];
                }
            }

            if (closest < 0) {
                return new RouteResult(List.of(), Integer.MAX_VALUE);
            }
            if (closest == goal) {
                List<String> path = new ArrayList<>();
                for (int step = goal; step != source; step = previous[step]) {
                    path.add(ids[step]);
                }
                path.add(start);
                Collections.reverse(path);
                return new RouteResult(path, bestDistance);
            }

            settled[closest] = true;
            for (Main.Edge edge : adjacency.get(ids[closest])) {
                if (counts != null) {
                    counts.relaxationAttempts++;
                }
                int neighbor = indexes.get(edge.to());
                long candidate = (long) bestDistance + edge.meters();
                if (candidate < distance[neighbor]) {
                    distance[neighbor] = (int) candidate;
                    previous[neighbor] = closest;
                }
            }
        }
    }

    static RouteResult shortestRouteWithHeap(
            HashMap<String, List<Main.Edge>> adjacency,
            String start, String target) {
        return shortestRouteWithHeap(adjacency, start, target, null);
    }

    static RouteResult shortestRouteWithHeap(
            HashMap<String, List<Main.Edge>> adjacency,
            String start, String target, OperationCounts counts) {
        var distance = initializeDistances(adjacency.keySet(), start);
        var previous = new HashMap<String, String>();
        MinHeap heap = new MinHeap();

        heap.add(start, 0);
        if (counts != null) {
            counts.heapPushes++;
        }

        MinHeap.Entry entry;
        while ((entry = heap.poll()) != null) {
            if (counts != null) {
                counts.heapPops++;
            }

            String current = entry.location();
            int currentMeters = entry.meters();

            if (currentMeters != distance.get(current)) {
                continue;
            }
            if (current.equals(target)) {
                return new RouteResult(buildPath(previous, start, target), currentMeters);
            }

            for (Main.Edge edge : adjacency.get(current)) {
                if (counts != null) {
                    counts.relaxationAttempts++;
                }

                long candidate = (long) currentMeters + edge.meters();
                if (candidate < distance.get(edge.to())) {
                    distance.put(edge.to(), (int) candidate);
                    previous.put(edge.to(), current);
                    heap.add(edge.to(), (int) candidate);

                    if (counts != null) {
                        counts.heapPushes++;
                    }
                }
            }
        }

        return new RouteResult(List.of(), Integer.MAX_VALUE);
    }

    private static List<String> buildPath(
            HashMap<String, String> previous, String start, String target) {
        List<String> path = new ArrayList<>();
        String current = target;

        while (!current.equals(start)) {
            path.add(current);
            current = previous.get(current);
        }

        path.add(start);
        Collections.reverse(path);
        return path;
    }
}