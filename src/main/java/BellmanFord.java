import java.util.HashMap;
import java.util.List;

public class BellmanFord {
    static int shortestDistance(
            HashMap<String, List<Main.Edge>> adjacency,
            String start, String target) {
        HashMap<String, Integer> distance =
                Dijkstra.initializeDistances(adjacency.keySet(), start);

        for (int pass = 1; pass < adjacency.size(); pass++) {
            boolean updated = false;

            for (String from : adjacency.keySet()) {
                int fromDistance = distance.get(from);
                if (fromDistance == Integer.MAX_VALUE) {
                    continue;
                }

                for (Main.Edge edge : adjacency.get(from)) {
                    int candidate = fromDistance + edge.meters();

                    if (candidate < distance.get(edge.to())) {
                        distance.put(edge.to(), candidate);
                        updated = true;
                    }
                }
            }

            if (!updated) {
                break;
            }
        }

        return distance.get(target);
    }
}