import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

public class OperationBenchmark {
    private static final int[] VERTEX_COUNTS = {100, 500, 1000, 5000};
    private static final int[] AVERAGE_DEGREES = {4, 10, 30};
    private static final int QUERY_COUNT = 30;
    private static final long GRAPH_SEED = 6205L;
    private static final long QUERY_SEED = 2026L;

    public static void main(String[] args) throws IOException {
        Path output = Path.of(System.getProperty("benchmark.outputDir", "."), "benchmark-operations.csv");

        try (BufferedWriter csv = Files.newBufferedWriter(output)) {
            csv.write("vertices,roads,average_degree,graph_seed,query_seed,queries,"
                    + "scan_vertices_examined,scan_relaxation_attempts,"
                    + "heap_relaxation_attempts,heap_pushes,heap_pops");
            csv.newLine();

            for (int vertices : VERTEX_COUNTS) {
                for (int degree : AVERAGE_DEGREES) {
                    var graph = GraphGenerator.generate(vertices, degree, GRAPH_SEED);
                    int roads = graph.values().stream().mapToInt(List::size).sum() / 2;
                    Random random = new Random(QUERY_SEED);

                    var scanCounts = new Dijkstra.OperationCounts();
                    var heapCounts = new Dijkstra.OperationCounts();

                    for (int i = 0; i < QUERY_COUNT; i++) {
                        int startIndex = random.nextInt(vertices);
                        int targetIndex = (startIndex + 1
                                + random.nextInt(vertices - 1)) % vertices;

                        String start = "V" + startIndex;
                        String target = "V" + targetIndex;

                        int scanMeters = Dijkstra.shortestRoute(
                                graph, start, target, scanCounts).meters();
                        int heapMeters = Dijkstra.shortestRouteWithHeap(
                                graph, start, target, heapCounts).meters();

                        if (scanMeters != heapMeters || scanMeters == Integer.MAX_VALUE) {
                            throw new IllegalStateException(
                                    "Unexpected distance for " + start + " → " + target);
                        }
                    }

                    csv.write(vertices + "," + roads + "," + degree + ","
                            + GRAPH_SEED + "," + QUERY_SEED + "," + QUERY_COUNT + ","
                            + scanCounts.verticesScanned + ","
                            + scanCounts.relaxationAttempts + ","
                            + heapCounts.relaxationAttempts + ","
                            + heapCounts.heapPushes + "," + heapCounts.heapPops);
                    csv.newLine();
                }
            }
        }

        System.out.println("Saved " + output);
    }
}