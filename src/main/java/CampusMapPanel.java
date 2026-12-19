import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiPredicate;

import javax.swing.JPanel;

public class CampusMapPanel extends JPanel {
    private record Coordinate(double longitude, double latitude) {}

    private final Map<String, Coordinate> coordinates = new LinkedHashMap<>();
    private final Map<String, List<Main.Edge>> graph;
    private final BiPredicate<String, String> isClosed;
    private List<String> route = List.of();

    public CampusMapPanel(
            Path locationsFile,
            Map<String, List<Main.Edge>> graph,
            BiPredicate<String, String> isClosed) throws IOException {
        this.graph = graph;
        this.isClosed = isClosed;

        List<String> rows = Files.readAllLines(locationsFile);
        for (int i = 1; i < rows.size(); i++) {
            if (rows.get(i).isBlank()) {
                continue;
            }

            String[] fields = rows.get(i).split(",", -1);
            try {
                double longitude = Double.parseDouble(fields[2].trim());
                double latitude = Double.parseDouble(fields[3].trim());
                if (!Double.isFinite(longitude) || !Double.isFinite(latitude)) {
                    throw new NumberFormatException();
                }
                coordinates.put(fields[0].trim(), new Coordinate(longitude, latitude));
            } catch (NumberFormatException e) {
                throw new IOException(
                        locationsFile + ":" + (i + 1) + ": Invalid map coordinates.", e);
            }
        }

        setBackground(new Color(248, 249, 251));
        setPreferredSize(new Dimension(640, 420));
    }

    public void setRoute(List<String> route) {
        this.route = List.copyOf(route);
        repaint();
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        if (coordinates.isEmpty()) {
            return;
        }

        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.setRenderingHint(
                    RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Map<String, Point> points = screenPoints();

            for (var entry : graph.entrySet()) {
                String from = entry.getKey();

                for (Main.Edge edge : entry.getValue()) {
                    String to = edge.to();
                    if (from.compareTo(to) >= 0) {
                        continue;
                    }

                    boolean closed = isClosed.test(from, to);
                    g.setColor(closed ? new Color(107, 114, 128) : new Color(186, 195, 205));
                    g.setStroke(closed
                            ? new BasicStroke(2.5f, BasicStroke.CAP_BUTT,
                                    BasicStroke.JOIN_ROUND, 1f, new float[] {6f, 5f}, 0f)
                            : new BasicStroke(2f));
                    drawSegment(g, points.get(from), points.get(to));
                }
            }

            g.setColor(new Color(192, 35, 54));
            g.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            for (int i = 1; i < route.size(); i++) {
                drawSegment(g, points.get(route.get(i - 1)), points.get(route.get(i)));
            }

            for (var entry : points.entrySet()) {
                Point point = entry.getValue();
                boolean onRoute = route.contains(entry.getKey());
                g.setColor(onRoute ? new Color(192, 35, 54) : new Color(55, 65, 81));
                g.fillOval(point.x - 4, point.y - 4, 8, 8);
                g.drawString(entry.getKey(), point.x + 7, point.y - 7);
            }
        } finally {
            g.dispose();
        }
    }

    private Map<String, Point> screenPoints() {
        double minLon = Double.POSITIVE_INFINITY;
        double maxLon = Double.NEGATIVE_INFINITY;
        double minLat = Double.POSITIVE_INFINITY;
        double maxLat = Double.NEGATIVE_INFINITY;

        for (Coordinate point : coordinates.values()) {
            minLon = Math.min(minLon, point.longitude());
            maxLon = Math.max(maxLon, point.longitude());
            minLat = Math.min(minLat, point.latitude());
            maxLat = Math.max(maxLat, point.latitude());
        }

        double longitudeScale = Math.cos(Math.toRadians((minLat + maxLat) / 2));
        double width = (maxLon - minLon) * longitudeScale;
        double height = maxLat - minLat;
        int padding = 36;

        double scale = Math.min(
                Math.max(1, getWidth() - 2 * padding) / Math.max(width, 0.000001),
                Math.max(1, getHeight() - 2 * padding) / Math.max(height, 0.000001));

        double left = (getWidth() - width * scale) / 2;
        double top = (getHeight() - height * scale) / 2;

        Map<String, Point> points = new LinkedHashMap<>();
        for (var entry : coordinates.entrySet()) {
            Coordinate coordinate = entry.getValue();
            int x = (int) Math.round(
                    left + (coordinate.longitude() - minLon) * longitudeScale * scale);
            int y = (int) Math.round(top + (maxLat - coordinate.latitude()) * scale);
            points.put(entry.getKey(), new Point(x, y));
        }

        return points;
    }

    private static void drawSegment(Graphics2D g, Point from, Point to) {
        if (from != null && to != null) {
            g.drawLine(from.x, from.y, to.x, to.y);
        }
    }
}