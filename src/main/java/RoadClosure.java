import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

public class RoadClosure {
    static HashMap<String, List<Main.Edge>> withoutRoad(
            HashMap<String, List<Main.Edge>> adjacency,
            String first, String second) {
        HashMap<String, List<Main.Edge>> filtered = new HashMap<>();

        for (String from : adjacency.keySet()) {
            List<Main.Edge> openEdges = new ArrayList<>();

            for (Main.Edge edge : adjacency.get(from)) {
                boolean closesRoad =
                        (from.equals(first) && edge.to().equals(second))
                        || (from.equals(second) && edge.to().equals(first));

                if (!closesRoad) {
                    openEdges.add(edge);
                }
            }

            filtered.put(from, openEdges);
        }

        return filtered;
    }
}