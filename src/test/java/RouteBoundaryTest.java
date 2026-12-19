import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RouteBoundaryTest {
    @TempDir Path temp;

    @Test void checksIdentityAndUnreachableRoutes() throws IOException {
        var graph = fixture();
        var same = new Dijkstra.RouteResult(List.of("RI"), 0);
        assertEquals(same, Dijkstra.shortestRoute(graph, "RI", "RI"));
        assertEquals(same, Dijkstra.shortestRouteWithHeap(graph, "RI", "RI"));
        assertEquals(0, BellmanFord.shortestDistance(graph, "RI", "RI"));
        var closed = RoadClosure.withoutRoad(graph, "CSC", "SL");
        assertTrue(Bfs.findFewestStops(closed, "RI", "SL").isEmpty());
        assertTrue(Dijkstra.shortestRoute(closed, "RI", "SL").path().isEmpty());
        assertTrue(Dijkstra.shortestRouteWithHeap(closed, "RI", "SL").path().isEmpty());
        assertEquals(Integer.MAX_VALUE, BellmanFord.shortestDistance(closed, "RI", "SL"));
        assertEquals(225, Dijkstra.shortestRoute(graph, "RI", "SL").meters());
    }

    @Test void checksReverseRoadsAndDetour() throws IOException {
        var graph = fixture();
        checkPath(graph, Dijkstra.shortestRoute(graph, "SL", "RI"), "SL", "RI", 225);
        var closed = RoadClosure.withoutRoad(graph, "HA", "CSC");
        checkPath(closed, Dijkstra.shortestRouteWithHeap(closed, "SL", "RI"), "SL", "RI", 235);
        checkPath(graph, Dijkstra.shortestRouteWithHeap(graph, "SL", "RI"), "SL", "RI", 225);
    }

    @Test void rejectsInvalidMapData() throws IOException {
        Path roads = temp.resolve("roads.csv");
        for (String invalid : List.of("RI,XX,10", "RI,SL,-5", "RI,SL,0", "RI,SL,NaN", "RI,SL,")) {
            Files.writeString(roads, "from,to,distance_m\n" + invalid);
            var error = assertThrows(IOException.class,
                    () -> GraphLoader.loadAdjacency(roads, Set.of("RI", "SL")));
            assertTrue(error.getMessage().contains("roads.csv:2"));
        }
        Path locations = temp.resolve("locations.csv");
        Files.writeString(locations, "id,name,longitude,latitude\nRI,One,0,0\nRI,Two,0,0");
        assertThrows(IOException.class, () -> GraphLoader.loadLocationNames(locations));
    }

    @Test void heapSupportsTiesAndEmptyPoll() {
        var heap = new MinHeap();
        assertNull(heap.poll());
        heap.add("long", 7);
        heap.add("first", 2);
        heap.add("second", 2);
        assertEquals(2, heap.peek().meters());
        var tied = new HashSet<String>();
        tied.add(heap.poll().location());
        tied.add(heap.poll().location());
        assertEquals(Set.of("first", "second"), tied);
        assertEquals(new MinHeap.Entry("long", 7), heap.poll());
        assertNull(heap.poll());
    }

    @Test void checksSeededGraphsAndPathWeights() {
        for (long seed : List.of(10L, 20L, 30L)) {
            var graph = GraphGenerator.generate(15, 4, seed);
            for (String target : graph.keySet()) {
                int expected = BellmanFord.shortestDistance(graph, "V0", target);
                checkPath(graph, Dijkstra.shortestRoute(graph, "V0", target), "V0", target, expected);
                checkPath(graph, Dijkstra.shortestRouteWithHeap(graph, "V0", target),
                        "V0", target, expected);
            }
        }
    }

    private static HashMap<String, List<Main.Edge>> fixture() throws IOException {
        var path = Path.of("src/test/resources");
        var names = GraphLoader.loadLocationNames(path.resolve("locations.csv"));
        return GraphLoader.loadAdjacency(path.resolve("roads.csv"), names.keySet());
    }

    private static void checkPath(HashMap<String, List<Main.Edge>> graph,
                                  Dijkstra.RouteResult route,
                                  String start, String target, int expected) {
        assertEquals(start, route.path().getFirst());
        assertEquals(target, route.path().getLast());
        int sum = 0;
        for (int i = 1; i < route.path().size(); i++) {
            String next = route.path().get(i);
            sum += graph.get(route.path().get(i - 1)).stream()
                    .filter(edge -> edge.to().equals(next)).findFirst().orElseThrow().meters();
        }
        assertEquals(expected, route.meters());
        assertEquals(expected, sum);
    }
}
