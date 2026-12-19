import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

public class CampusRouteApp {
    private record Location(String id, String name) {
        @Override
        public String toString() {
            return name + " (" + id + ")";
        }
    }

    private record Road(String from, String to) {
        @Override
        public String toString() {
            return from + " ↔ " + to;
        }
    }

    private final Set<Road> closedRoads = new LinkedHashSet<>();

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                new CampusRouteApp().showWindow();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(
                        null, e.getMessage(), "Could not load campus map",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }

    private void showWindow() throws IOException {
        Path locationsFile = Path.of("data", "locations.csv");
        var names = GraphLoader.loadLocationNames(locationsFile);
        var graph = GraphLoader.loadAdjacency(
                Path.of("data", "roads.csv"), names.keySet());

        CampusMapPanel mapPanel = new CampusMapPanel(
                locationsFile, graph,
                (from, to) -> closedRoads.contains(new Road(from, to)));
        mapPanel.setBorder(BorderFactory.createTitledBorder("Campus map"));

        Location[] locations = names.keySet().stream()
                .sorted()
                .map(id -> new Location(id, names.get(id)))
                .toArray(Location[]::new);

        JComboBox<Location> start = new JComboBox<>(locations);
        JComboBox<Location> target = new JComboBox<>(locations);
        start.setSelectedItem(new Location("RI", names.get("RI")));
        target.setSelectedItem(new Location("SL", names.get("SL")));

        JComboBox<String> algorithm = new JComboBox<>(new String[] {
            "Heap Dijkstra", "Scan Dijkstra", "BFS"
        });

        Road[] roads = graph.keySet().stream()
                .sorted()
                .flatMap(from -> graph.get(from).stream()
                        .map(Main.Edge::to)
                        .filter(to -> from.compareTo(to) < 0)
                        .distinct()
                        .sorted()
                        .map(to -> new Road(from, to)))
                .toArray(Road[]::new);

        JComboBox<Road> roadPicker = new JComboBox<>(roads);
        roadPicker.setSelectedItem(new Road("J_LIB", "J_MID"));

        JButton findRoute = new JButton("Find route");
        JButton closeRoad = new JButton("Close road");
        JButton reopenRoad = new JButton("Reopen road");

        JTextArea result = new JTextArea(5, 42);
        result.setEditable(false);
        result.setLineWrap(true);
        result.setWrapStyleWord(true);

        JTextArea closureList = new JTextArea(6, 22);
        closureList.setEditable(false);

        Runnable updateRoute = () -> {
            Location from = (Location) start.getSelectedItem();
            Location to = (Location) target.getSelectedItem();

            if (from == null || to == null) {
                result.setText("Choose a starting point and destination.");
                mapPanel.setRoute(List.of());
                return;
            }

            var activeGraph = graph;
            for (Road road : closedRoads) {
                activeGraph = RoadClosure.withoutRoad(
                        activeGraph, road.from(), road.to());
            }

            if (algorithm.getSelectedIndex() == 2) {
                List<String> path = Bfs.findFewestStops(
                        activeGraph, from.id(), to.id());

                mapPanel.setRoute(path);
                result.setText(path.isEmpty()
                        ? "No route found."
                        : String.join(" → ", path)
                                + "\nRoad segments: " + (path.size() - 1));
                return;
            }

            Dijkstra.RouteResult route = algorithm.getSelectedIndex() == 0
                    ? Dijkstra.shortestRouteWithHeap(activeGraph, from.id(), to.id())
                    : Dijkstra.shortestRoute(activeGraph, from.id(), to.id());

            mapPanel.setRoute(route.path());
            result.setText(route.path().isEmpty()
                    ? "No route found."
                    : String.join(" → ", route.path())
                            + "\nRoad segments: " + (route.path().size() - 1)
                            + "\nDistance: " + route.meters() + " m");
        };

        Runnable refreshClosureControls = () -> {
            Road selected = (Road) roadPicker.getSelectedItem();
            boolean selectedIsClosed = closedRoads.contains(selected);

            closeRoad.setEnabled(selected != null && !selectedIsClosed);
            reopenRoad.setEnabled(selectedIsClosed);

            List<String> labels = closedRoads.stream()
                    .map(Road::toString)
                    .toList();

            closureList.setText(labels.isEmpty()
                    ? "All roads open"
                    : String.join("\n", labels));
        };

        findRoute.addActionListener(event -> updateRoute.run());
        roadPicker.addActionListener(event -> refreshClosureControls.run());

        closeRoad.addActionListener(event -> {
            Road selected = (Road) roadPicker.getSelectedItem();

            if (selected != null && closedRoads.add(selected)) {
                refreshClosureControls.run();
                updateRoute.run();
            }
        });

        reopenRoad.addActionListener(event -> {
            Road selected = (Road) roadPicker.getSelectedItem();

            if (closedRoads.remove(selected)) {
                refreshClosureControls.run();
                updateRoute.run();
            }
        });

        JPanel controls = new JPanel(new GridLayout(0, 2, 8, 8));
        controls.add(new JLabel("Start"));
        controls.add(start);
        controls.add(new JLabel("Destination"));
        controls.add(target);
        controls.add(new JLabel("Algorithm"));
        controls.add(algorithm);
        controls.add(new JLabel("Road segment"));
        controls.add(roadPicker);
        controls.add(closeRoad);
        controls.add(reopenRoad);

        JScrollPane routePane = new JScrollPane(result);
        routePane.setBorder(BorderFactory.createTitledBorder("Route"));

        JScrollPane closurePane = new JScrollPane(closureList);
        closurePane.setBorder(BorderFactory.createTitledBorder("Closed roads"));

        JPanel routeAndMap = new JPanel(new BorderLayout(0, 8));
        routeAndMap.add(mapPanel, BorderLayout.CENTER);
        routeAndMap.add(routePane, BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(8, 12));
        content.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        content.add(controls, BorderLayout.NORTH);
        content.add(routeAndMap, BorderLayout.CENTER);
        content.add(closurePane, BorderLayout.EAST);
        content.add(findRoute, BorderLayout.SOUTH);

        JFrame window = new JFrame("NEU Campus Route Planner");
        window.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        window.setContentPane(content);
        window.pack();
        window.setLocationRelativeTo(null);

        refreshClosureControls.run();
        updateRoute.run();
        window.setVisible(true);
    }
}