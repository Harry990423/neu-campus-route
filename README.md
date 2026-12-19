# NEU Campus Route Planner

The campus graph covers all 80 active building entries in the course’s BuildingLoader. With Dana Research Center, EXP Research Center, and four walkway junctions, it contains 86 vertices and 93 segments. The 63 added segments are schematic surface connections estimated from coordinates. They have not been verified as pedestrian paths.

Requires JDK 21 or later and Maven 3.6.3 or later. Run all commands from this directory.

```sh
mvn test
java -cp target/classes Main list
java -cp target/classes Main 'Richards Hall East Exit' 'Snell Library' J_MID J_LIB
java -cp target/classes CampusRouteApp
```

The CLI accepts IDs or full location names. The Swing window supports route visualization and road closures. The campus map uses estimated walkway distances. The EXP and Stearns connections are schematic estimates.

```sh
java -cp target/classes Benchmark
java -cp target/classes OperationBenchmark
mvn dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java -cp "target/classes:$(cat target/classpath.txt)" GryphonCampusRoutes
java -cp "target/classes:$(cat target/classpath.txt)" GryphonCampusRoutes --benchmark
java -cp "target/classes:$(cat target/classpath.txt)" GryphonCampusRoutes --benchmark-generated
```

The Gryphon entry point prints shortest paths from EXP to all map locations and the A* route to Stearns Center. Both algorithms return 405 m for EXP to Stearns on the schematic map.

The benchmark compares 30 fixed EXP-to-destination queries over five timed rounds, after an untimed verification pass. It writes batch times in nanoseconds to benchmark-gryphon.csv. Gryphon Dijkstra builds a full shortest-path tree for each query. Gryphon A* searches for the selected destination. The A* heuristic uses straight-line distance scaled by the minimum ratio of edge weight to edge length on the schematic map. This keeps the heuristic consistent even when the coordinates and estimated edge lengths differ.

The generated Gryphon benchmark uses the same 12 graph configurations as Part 1, with V0 as the fixed source and 30 seeded destination queries. It writes `benchmark-gryphon-generated.csv`. See [the project report](Campus_Route_Project_Report.md) for the results and figures.

## Demonstration

1. Run `mvn test` to compile the application and verify the route checks.
2. Run `java -cp target/classes Main list` to show the imported locations and adjacent roads.
3. Launch `java -cp target/classes CampusRouteApp`. Compare the route from Richards Hall East Exit to Snell Library using scan and heap Dijkstra.
4. Close the road between J_MID and J_LIB. The highlighted route changes from 170 m to 210 m. Reopen it to restore the original route.
5. Run the Gryphon entry point to show the EXP shortest-path tree and the 405 m A* route to Stearns Center.

## Running from a synced folder

If the project is on OneDrive or another synced volume, set the benchmark output directory to an existing local folder. The benchmark commands normally write to the current directory.

```sh
mvn test dependency:build-classpath -Dmdep.outputFile=target/classpath.txt
java -Dbenchmark.outputDir=/tmp -cp target/classes Benchmark
java -Dbenchmark.outputDir=/tmp -cp target/classes OperationBenchmark
java -Dbenchmark.outputDir=/tmp -cp "target/classes:$(cat target/classpath.txt)" GryphonCampusRoutes --benchmark
```

To run the generated-graph Gryphon benchmark, replace `--benchmark` with `--benchmark-generated`.

## Repository history

The separately supplied Git bundle contains the preserved project snapshots and the campus graph expansion. To inspect it, run `git clone neu-campus-route-expanded-history.bundle neu-campus-route-git` in the directory containing the bundle.
