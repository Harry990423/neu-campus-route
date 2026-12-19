import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;

public class Bfs {
   static List<String> findFewestStops(
        HashMap<String, List<Main.Edge>> adjacency,
        String start, String target) {
    ArrayDeque<String> queue = new ArrayDeque<>();
    HashSet<String> visited = new HashSet<>();
    HashMap<String, String> previous = new HashMap<>();

    queue.addLast(start);
    visited.add(start);

    while (!queue.isEmpty()) {
        String current = queue.removeFirst();

        if (current.equals(target)) {
            List<String> route = new ArrayList<>();

            while (!current.equals(start)) {
                route.add(current);
                current = previous.get(current);
            }
            route.add(start);
            Collections.reverse(route);
            return route;
        }

        for (Main.Edge edge : adjacency.get(current)) {
            String neighbor = edge.to();
            if (visited.add(neighbor)) {
                previous.put(neighbor, current);
                queue.addLast(neighbor);
            }
        }
    }

    return List.of();
}
}