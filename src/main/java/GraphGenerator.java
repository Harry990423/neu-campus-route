import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

public class GraphGenerator {
    static HashMap<String, List<Main.Edge>> generate(
            int vertices, int averageDegree, long seed) {
        long targetRoads = (long) vertices * averageDegree / 2;
        if (vertices < 3 || averageDegree < 2 || averageDegree >= vertices) {
            throw new IllegalArgumentException(
                    "Require at least 3 vertices and 2 <= averageDegree < vertices.");
        }

        var graph = new HashMap<String, List<Main.Edge>>();
        for (int i = 0; i < vertices; i++) {
            graph.put("V" + i, new ArrayList<>());
        }

        Random random = new Random(seed);
        Set<Long> roads = new HashSet<>();

        // Connect every vertex before adding random roads.
        for (int i = 0; i < vertices; i++) {
            addRoad(graph, roads, i, (i + 1) % vertices, random);
        }

        while (roads.size() < targetRoads) {
            int first = random.nextInt(vertices);
            int second = random.nextInt(vertices);

            if (first != second) {
                addRoad(graph, roads, first, second, random);
            }
        }

        return graph;
    }

    private static void addRoad(
            HashMap<String, List<Main.Edge>> graph, Set<Long> roads,
            int first, int second, Random random) {
        int low = Math.min(first, second);
        int high = Math.max(first, second);
        long roadId = ((long) low << 32) | high;

        if (roads.add(roadId)) {
            int meters = 10 + random.nextInt(191);
            graph.get("V" + first).add(new Main.Edge("V" + second, meters));
            graph.get("V" + second).add(new Main.Edge("V" + first, meters));
        }
    }
}