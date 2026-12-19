import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import com.phasmidsoftware.gryphon.java.ShortestPaths;
import com.phasmidsoftware.gryphon.java.WeightedEdge;
import com.phasmidsoftware.gryphon.java.WeightedGraph;
import org.junit.jupiter.api.Test;
import com.phasmidsoftware.gryphon.java.Graph;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

public class GryphonRouteTest {
    @Test
    void checksDistanceBeforeAndAfterClosure() throws IOException {
        Path testData = Path.of("src", "test", "resources");
        var locations = GraphLoader.loadLocationNames(
                testData.resolve("locations.csv"));
        var graph = GraphLoader.loadAdjacency(
                testData.resolve("roads.csv"), locations.keySet());
        var closedGraph = RoadClosure.withoutRoad(graph, "HA", "CSC");

        assertEquals(225.0, gryphonDistance(graph, "RI", "SL", false),
                0.001, "Gryphon Dijkstra before closure");
        assertEquals(235.0, gryphonDistance(closedGraph, "RI", "SL", false),
                0.001, "Gryphon Dijkstra after closure");

        assertEquals(225.0, gryphonDistance(graph, "RI", "SL", true),
                0.001, "Gryphon Bellman-Ford before closure");
        assertEquals(235.0, gryphonDistance(closedGraph, "RI", "SL", true),
                0.001, "Gryphon Bellman-Ford after closure");
    }

    @Test
    void checksFewestRoadSegments() throws IOException {
        Path testData = Path.of("src", "test", "resources");
        var locations = GraphLoader.loadLocationNames(
            testData.resolve("locations.csv"));
        var adjacency = GraphLoader.loadAdjacency(
            testData.resolve("roads.csv"), locations.keySet());

        Graph<String> graph = Graph.directed();

        for (var location : adjacency.entrySet()) {
        for (Main.Edge edge : location.getValue()) {
            graph.addEdge(location.getKey(), edge.to());
        }
        }

        Map<String, String> previous = graph.bfs("RI");

        assertEquals("CSC", previous.get("SL"), "Stop before Snell Library");
        assertEquals("RI", previous.get("CSC"), "Stop before Curry Student Center");
    }

    private static double gryphonDistance(
            Map<String, List<Main.Edge>> adjacency,
            String start, String target, boolean useBellmanFord) {
        WeightedGraph<String, Double> graph = WeightedGraph.directedWeighted();

        for (var location : adjacency.entrySet()) {
            for (Main.Edge edge : location.getValue()) {
                graph.addEdge(new WeightedEdge<>(
                        location.getKey(), edge.to(), (double) edge.meters()));
            }
        }

        Map<String, WeightedEdge<String, Double>> previous = useBellmanFord
                ? ShortestPaths.bellmanFord(graph, start).orElseThrow()
                : ShortestPaths.dijkstra(graph, start);

        double meters = 0.0;
        String current = target;

        while (!current.equals(start)) {
            WeightedEdge<String, Double> edge = previous.get(current);
            assertNotNull(edge, "Missing Gryphon predecessor for " + current);
            meters += edge.attribute();
            current = edge.from();
        }

        return meters;
    }
}