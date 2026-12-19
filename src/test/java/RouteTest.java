import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

public class RouteTest {
    @Test
    void checksRoutesBeforeAndAfterClosure() throws IOException {
        Path testData = Path.of("src", "test", "resources");
        var locations = GraphLoader.loadLocationNames(
                testData.resolve("locations.csv"));
        var graph = GraphLoader.loadAdjacency(
                testData.resolve("roads.csv"), locations.keySet());

        assertEquals(List.of("RI", "CSC", "SL"),
                Bfs.findFewestStops(graph, "RI", "SL"),
                "BFS route");

        assertEquals(225,
                Dijkstra.shortestRoute(graph, "RI", "SL").meters(),
                "Scan Dijkstra distance");

        assertEquals(225,
                Dijkstra.shortestRouteWithHeap(graph, "RI", "SL").meters(),
                "Heap Dijkstra distance");

        var closedGraph = RoadClosure.withoutRoad(graph, "HA", "CSC");

        assertEquals(new Dijkstra.RouteResult(List.of("RI", "CSC", "SL"), 235),
                Dijkstra.shortestRouteWithHeap(closedGraph, "RI", "SL"),
                "Heap Dijkstra route and distance after closure");

        assertEquals(235,
                BellmanFord.shortestDistance(closedGraph, "RI", "SL"),
                "Bellman-Ford distance after closure");

        assertEquals(225,
                Dijkstra.shortestRouteWithHeap(graph, "RI", "SL").meters(),
                "Original graph still gives 225 m");
    }
}