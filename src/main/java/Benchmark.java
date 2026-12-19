import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Random;

public class Benchmark {
    private static final int[] VERTEX_COUNTS = {100, 500, 1000, 5000};
    private static final int[] AVERAGE_DEGREES = {4, 10, 30};
    private static final int QUERY_COUNT = 30;
    private static final int ROUNDS = 5;
    private static final long GRAPH_SEED = 6205L;
    private static final long QUERY_SEED = 2026L;

    private record Query(String start, String target) {}
    private record Timing(long nanos, long distanceSum) {}

    public static void main(String[] args) throws IOException {
        Path output = Path.of(System.getProperty("benchmark.outputDir", "."), "benchmark-results.csv");

        try (BufferedWriter csv = Files.newBufferedWriter(output)) {
            csv.write("vertices,roads,average_degree,graph_seed,query_seed,"
                    + "round,queries,scan_ns,heap_ns");
            csv.newLine();

            for (int vertices : VERTEX_COUNTS) {
                Query[] queries = createQueries(vertices);

                for (int degree : AVERAGE_DEGREES) {
                    var graph = GraphGenerator.generate(vertices, degree, GRAPH_SEED);
                    int roads = graph.values().stream().mapToInt(List::size).sum() / 2;

                    // Warm up both versions and check every query before timing.
                    for (Query query : queries) {
                        int scanMeters = runQuery(graph, query, false);
                        int heapMeters = runQuery(graph, query, true);

                        if (scanMeters != heapMeters || scanMeters == Integer.MAX_VALUE) {
                            throw new IllegalStateException("Distance mismatch for " + query);
                        }
                    }

                    for (int round = 1; round <= ROUNDS; round++) {
                        // Alternate the order to reduce the effect of running first.
                        boolean heapFirst = round % 2 == 0;
                        Timing first = timeQueries(graph, queries, heapFirst);
                        Timing second = timeQueries(graph, queries, !heapFirst);

                        if (first.distanceSum() != second.distanceSum()) {
                            throw new IllegalStateException("Timed results disagree.");
                        }

                        Timing scan = heapFirst ? second : first;
                        Timing heap = heapFirst ? first : second;

                        csv.write(vertices + "," + roads + "," + degree + ","
                                + GRAPH_SEED + "," + QUERY_SEED + "," + round + ","
                                + queries.length + "," + scan.nanos() + "," + heap.nanos());
                        csv.newLine();
                    }

                    System.out.println("Finished " + vertices + " vertices, "
                            + roads + " roads.");
                }
            }
        }

        System.out.println("Saved " + output);
    }

    private static Query[] createQueries(int vertices) {
        Random random = new Random(QUERY_SEED);
        Query[] queries = new Query[QUERY_COUNT];

        for (int i = 0; i < queries.length; i++) {
            int start = random.nextInt(vertices);
            int target = (start + 1 + random.nextInt(vertices - 1)) % vertices;
            queries[i] = new Query("V" + start, "V" + target);
        }

        return queries;
    }

    private static Timing timeQueries(HashMap<String, List<Main.Edge>> graph,
                                      Query[] queries, boolean useHeap) {
        long distanceSum = 0;
        long startNanos = System.nanoTime();

        for (Query query : queries) {
            distanceSum += runQuery(graph, query, useHeap);
        }

        return new Timing(System.nanoTime() - startNanos, distanceSum);
    }

    private static int runQuery(HashMap<String, List<Main.Edge>> graph,
                                Query query, boolean useHeap) {
        return useHeap
                ? Dijkstra.shortestRouteWithHeap(graph, query.start(), query.target()).meters()
                : Dijkstra.shortestRoute(graph, query.start(), query.target()).meters();
    }
}