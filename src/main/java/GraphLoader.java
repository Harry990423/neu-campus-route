import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Set;

public class GraphLoader {
    static HashMap<String, String> loadLocationNames(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file);
        requireHeader(file, lines, "id,name,longitude,latitude");

        HashMap<String, String> locationNames = new HashMap<>();

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }

            String[] fields = readFields(file, lines, i, 4);
            String id = fields[0];
            String name = fields[1];

            if (locationNames.putIfAbsent(id, name) != null) {
                throw invalidRow(file, i, "Duplicate location ID: " + id);
            }
        }

        return locationNames;
    }

    static HashMap<String, List<Main.Edge>> loadAdjacency(
            Path file, Set<String> locationIds) throws IOException {
        List<String> lines = Files.readAllLines(file);
        requireHeader(file, lines, "from,to,distance_m");

        HashMap<String, List<Main.Edge>> adjacency = new HashMap<>();
        for (String id : locationIds) {
            adjacency.put(id, new ArrayList<>());
        }

        for (int i = 1; i < lines.size(); i++) {
            if (lines.get(i).isBlank()) {
                continue;
            }

            String[] fields = readFields(file, lines, i, 3);
            String from = fields[0];
            String to = fields[1];

            if (!adjacency.containsKey(from) || !adjacency.containsKey(to)) {
                throw invalidRow(file, i, "Unknown location in road: " + from + " ↔ " + to);
            }

            int meters;
            try {
                meters = Integer.parseInt(fields[2]);
            } catch (NumberFormatException e) {
                throw invalidRow(file, i, "Distance must be a positive integer: " + fields[2]);
            }

            if (meters <= 0) {
                throw invalidRow(file, i, "Distance must be a positive integer: " + meters);
            }

            adjacency.get(from).add(new Main.Edge(to, meters));
            adjacency.get(to).add(new Main.Edge(from, meters));
        }

        return adjacency;
    }

    private static void requireHeader(Path file, List<String> lines, String expected)
            throws IOException {
        if (lines.isEmpty() || !lines.get(0).trim().equals(expected)) {
            throw invalidRow(file, 0, "Expected header: " + expected);
        }
    }

    private static String[] readFields(
            Path file, List<String> lines, int index, int expectedCount)
            throws IOException {
        String[] fields = lines.get(index).split(",", -1);

        if (fields.length != expectedCount) {
            throw invalidRow(file, index, "Expected " + expectedCount + " columns.");
        }

        for (int i = 0; i < fields.length; i++) {
            fields[i] = fields[i].trim();
            if (fields[i].isEmpty()) {
                throw invalidRow(file, index, "Missing value in column " + (i + 1));
            }
        }

        return fields;
    }

    private static IOException invalidRow(Path file, int index, String message) {
        return new IOException(file + ":" + (index + 1) + ": " + message);
    }
}