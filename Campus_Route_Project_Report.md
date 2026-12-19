# Campus Route Planning and Shortest-Path Algorithm Comparison

**Yue Hou · INFO 6205 Algorithms**

## 1. Problem and campus model

The project finds pedestrian routes between locations on a schematic map of Northeastern University's Boston campus. It supports two objectives, minimizing the number of road segments and minimizing total distance. It also recomputes routes after simulated road closures.

The campus graph contains 86 vertices and 93 bidirectional road segments. The vertices cover all 80 active entries in the course’s BuildingLoader, plus Dana Research Center, EXP Research Center, and four walkway junctions. A location file stores identifiers, names and coordinates. A separate road file stores one record per physical segment, with a positive integer weight in meters. The adjacency list stores each road in both directions. Building names and coordinates were adapted from the course's BuildingLoader source. The campus map and a walkthrough description of the route from Richards Hall to Snell Library informed the schematic layout. Segment lengths and junction coordinates are estimates. The 63 added locations were connected iteratively by the shortest straight-line link between a previously connected vertex and an unconnected building. Each link has an estimated length rounded up to a whole meter. These schematic links have not been verified as pedestrian paths. Each added branch attaches to the original network at a single point, so closing its only connection disconnects that branch. The application models pedestrian routing and closure scenarios for the course project.

## 2. Algorithms and implementation

Breadth-first search (BFS) uses a queue to explore vertices in order of their distance from the source in edge count. The predecessor map records the first discovery of each vertex. Following the predecessors back from the destination and reversing the result yields a route with the fewest segments. With adjacency lists, the worst-case traversal time is O(V + E), where E counts bidirectional roads.

Array-scan Dijkstra maps vertex IDs to integer indexes and stores tentative distances, predecessor indexes, and settled flags in arrays. Each iteration scans the arrays for the unsettled vertex with the smallest distance, then relaxes its outgoing edges. The worst-case time is O(V² + E).

Heap Dijkstra uses a custom binary min-heap to select the next candidate. A shorter distance inserts a new entry. If a popped priority differs from the current distance, the implementation skips the stale entry. Both versions stop when they reach the destination with its final distance. In the worst case, the heap can hold O(E) entries, and a bound on running time is O(V + E + E log(E + 1)).

Bellman–Ford supplies an independent shortest-distance implementation for the project's positive-weight data. It repeatedly relaxes all directed adjacency entries and stops early when a pass makes no changes. Its worst-case time is O(VE) for a connected graph. The project uses Bellman–Ford to cross-check distances and does not expose negative-weight routing.

The Swing application calls the same BFS and Dijkstra implementations as the command-line application. It displays the graph and highlights the selected path. A set records closed roads, and each query uses a graph with both directions of those roads removed. Reopening one road leaves the other closures in effect.

## 3. Correctness and closure behavior

The JUnit suite uses a fixed four-vertex graph. Its hand-calculated checks include the fewest-segment route, a 225 m shortest route, and a 235 m detour after closure. Gryphon 1.16.0 independently checks the BFS predecessor chain and the Dijkstra and Bellman–Ford distances for the modeled closure. A fresh Maven build ran eight JUnit test methods with zero failures and errors.

On the 86-vertex campus graph, the shortest route from Richards Hall East Exit to Snell Library is RI → J_RI → J_MID → J_LIB → SL, totaling 170 m. Closing J_MID ↔ J_LIB produces RI → J_RI → J_MID → CH → J_LIB → SL, totaling 210 m. A final command-line run reproduced both distances.

The expanded JUnit suite also checks reverse travel, closure recovery, disconnected destinations, zero-distance identity queries, invalid CSV rows, and heap ties. It independently verifies the edges and total weight in returned paths on seeded small graphs, using Bellman–Ford to check the expected distances.

## 4. Performance method

The benchmark covers 100, 500, 1,000, and 5,000 vertices at average degrees of 4, 10, and 30. Each synthetic graph starts as a cycle to ensure connectivity, then adds distinct random roads until reaching the target density. Edge weights range from 10 to 200 m. The graph seed is 6205 and the query seed is 2026.

Each configuration uses 30 fixed source–destination pairs for both implementations. An untimed pass warms up the code and checks every pair for exact distance agreement. Five subsequent batches are measured per configuration, alternating which implementation runs first. Batch time includes route reconstruction. Graph generation and CSV output occur outside the measured interval. Operation counts are collected in a separate pass using the same 30 pairs. Each counted scan examines one vertex ID, and each relaxation attempt examines one adjacency entry. Heap pops include stale entries that were subsequently skipped.

## 5. Part 1 results

Times are milliseconds per batch of 30 queries. Each cell contains the median and the minimum–maximum range of five batches.

| Vertices | Roads | Degree | Array scan ms | Binary heap ms |
|---:|---:|---:|---:|---:|
| 100 | 200 | 4 | 0.903 (0.875–0.963) | 1.472 (0.699–1.739) |
| 100 | 500 | 10 | 0.934 (0.857–1.294) | 0.773 (0.712–1.860) |
| 100 | 1,500 | 30 | 1.286 (1.262–1.340) | 1.174 (1.158–1.265) |
| 500 | 1,000 | 4 | 11.441 (11.250–13.362) | 2.025 (1.872–2.849) |
| 500 | 2,500 | 10 | 9.025 (6.696–9.775) | 3.464 (3.394–3.803) |
| 500 | 7,500 | 30 | 8.494 (8.402–8.774) | 5.996 (5.748–6.218) |
| 1,000 | 2,000 | 4 | 21.165 (21.067–21.276) | 4.001 (3.968–4.067) |
| 1,000 | 5,000 | 10 | 19.216 (19.133–20.091) | 5.274 (5.104–5.309) |
| 1,000 | 15,000 | 30 | 27.684 (27.442–27.890) | 11.799 (11.234–12.134) |
| 5,000 | 10,000 | 4 | 482.895 (480.422–490.761) | 23.523 (22.593–24.569) |
| 5,000 | 25,000 | 10 | 539.841 (532.871–557.347) | 39.873 (36.363–43.400) |
| 5,000 | 75,000 | 30 | 549.352 (511.005–558.719) | 76.017 (60.227–85.885) |

![Part 1 median batch times](part1-timings.svg)

Across the tested configurations, the array-scan median divided by the heap median ranged from 0.61× to 20.53×. At 5,000 vertices and degree 30, the scan checked 346,415,000 vertex candidates over 30 queries. The scan and heap attempted 2,113,427 and 2,122,728 edge relaxations, respectively. The heap made 332,230 pushes and 81,032 pops. These counts show how changing the selection mechanism affects the work independently of edge relaxation.

## 6. Part 2 Gryphon Dijkstra and A*

Gryphon 1.16.0 reads the same campus adjacency data through its Java API. Dijkstra supplies shortest routes from EXP to every location. For the selected destination, A* and Dijkstra both found EXP → EC → DA → NI → ST, a modeled distance of 405 m.

The A* heuristic multiplies straight-line coordinate distance by the smallest ratio of edge weight to coordinate length among the graph's edges. Thus the scaled coordinate length of each edge is bounded by its weight. The triangle inequality then gives a consistent heuristic. The synthetic graphs use unit-circle positions assigned by vertex ID. These positions provide a reproducible heuristic and have no geographic interpretation.

The campus benchmark uses 30 fixed destinations including Stearns, all queried from EXP. The generated graphs use the same configurations and graph seed as Part 1. Each generated configuration uses 30 destinations sampled with seed 2026 from a fixed source V0. Both algorithms receive the same destinations. The untimed pass checks distance agreement, and the five timed rounds alternate algorithm order. The timed work includes extracting the chosen destination's distance from the returned tree and excludes graph generation. Unlike the two custom implementations, the Gryphon Dijkstra call computes a full source tree on every query, while Gryphon A* stops at its goal.

On the campus graph, the median batch time was 9.761 (6.383–15.648) ms for Gryphon Dijkstra and 5.380 (3.872–9.105) ms for A*.

| Vertices | Roads | Degree | Gryphon Dijkstra ms | Gryphon A* ms |
|---:|---:|---:|---:|---:|
| 100 | 200 | 4 | 20.252 (14.688–30.277) | 9.882 (8.611–15.572) |
| 100 | 500 | 10 | 41.056 (40.249–43.198) | 23.683 (23.337–25.181) |
| 100 | 1,500 | 30 | 196.453 (196.003–218.550) | 124.093 (123.932–125.034) |
| 500 | 1,000 | 4 | 74.767 (73.585–79.713) | 50.315 (49.431–51.544) |
| 500 | 2,500 | 10 | 267.569 (265.470–273.996) | 151.948 (150.473–154.076) |
| 500 | 7,500 | 30 | 1,181.142 (1,179.163–1,185.135) | 671.211 (663.353–676.296) |
| 1,000 | 2,000 | 4 | 175.388 (173.635–179.794) | 106.913 (106.360–108.326) |
| 1,000 | 5,000 | 10 | 591.629 (587.031–597.055) | 306.645 (303.990–308.695) |
| 1,000 | 15,000 | 30 | 2,541.735 (2,524.381–2,640.403) | 1,343.149 (1,338.578–1,356.552) |
| 5,000 | 10,000 | 4 | 1,205.934 (1,202.450–1,268.362) | 751.514 (750.199–754.263) |
| 5,000 | 25,000 | 10 | 3,958.416 (3,838.989–4,007.356) | 1,996.539 (1,990.030–2,047.619) |
| 5,000 | 75,000 | 30 | 17,267.159 (17,227.588–17,291.552) | 7,472.950 (7,432.547–7,649.764) |

![Part 2 median batch times](part2-timings.svg)

For generated graphs, the Dijkstra median divided by the A* median ranged from 1.49× to 2.31×. These ratios compare single-target queries under the chosen library API. For a workload that needs many destinations from the same source, a single reusable Dijkstra tree may be preferable to repeated A* calls.

## 7. Limitations and conclusion

The timings describe one machine, one graph seed, and one set of queries per size. Additional seeds and longer warm-up would improve generalizability. The campus map is schematic, including estimated junctions and edge weights, and excludes live closures and accessibility constraints. The application supports both segment-count and distance objectives, and demonstrates how excluding one or more roads changes the available route.

## Sources

- Northeastern University, [Boston campus map](https://bpb-us-e1.wpmucdn.com/sites.northeastern.edu/dist/c/4989/files/2023/07/Northeastern-University-Campus-Map.pdf).
- INFO 6205 course repository, `BuildingLoader.java`, building names and coordinates supplied by Robin Hillyard.
- Robin Hillyard, [Gryphon](https://github.com/rchillyard/Gryphon), Java API, version 1.16.0.
- Project measurements, `benchmark-results.csv` `benchmark-operations.csv`, `benchmark-gryphon.csv`, and `benchmark-gryphon-generated.csv`.
