# Graph Data Structure in Java

[![graph-data-structure](https://github.com/mycplus/java-examples/actions/workflows/graph-data-structure.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/graph-data-structure.yml)

Companion code for [Graph Data Structure: Adjacency Matrix and Adjacency List, BFS and DFS in C, C++, Java, Python and C#](https://www.mycplus.com/computer-science/data-structures/graph-data-structure/) on MYCPLUS.

| File | What it is |
| --- | --- |
| `src/Graph.java` | A simple undirected graph stored as both a dense `int[][]` adjacency matrix and `List<List<Integer>>` adjacency lists, with BFS order and distances, iterative DFS, components and the two representation counts |
| `src/GraphDemo.java` | The article's ordered demo: 7 vertices, 9 edges, a matrix lookup compared with a list search, then the BFS and DFS output and the component count |
| `tests/GraphTest.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/ordered.txt` | The exact demo output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

`Graph` keeps both representations in step. The matrix is a `V` by `V` `int` array where `matrix[u][v]` is 1 when `u-v` is an edge, and it costs `V * V` ints whatever the edge count. The adjacency lists hold the neighbours of every vertex, one entry per directed edge, which is `2E` entries for a simple undirected graph. `matrixOnes()` and `listEntries()` return the two totals, both equal to `2 * edgeCount()`, and `vertexCount()` and `edgeCount()` return `V` and `E`. The dense matrix is why this class is practical only for graphs of a few thousand vertices: 5,000 vertices already need a 25,000,000-cell matrix, about 100 MB before Java's row overhead. One million vertices would need about 4 TB, so the million-vertex test below runs the iterative DFS on adjacency lists directly instead of building the full two-representation graph.

`addEdge(u, v)` adds the undirected edge once and returns true. A self-loop (`u == v`) or an edge that is already present, in either direction, returns false and changes nothing. `hasEdgeMatrix` reads the matrix, `hasEdgeList` runs a binary search in the adjacency list, and the tests compare the two answers over random graphs and every ordered pair. A vertex id outside `0` to `V - 1` throws `IndexOutOfBoundsException`, and a negative vertex count throws `IllegalArgumentException`.

The adjacency lists are kept in ascending order as edges arrive, so both traversals read neighbours in ascending id order without sorting first. `bfs` returns a `Bfs` result with the visit order and a distance array: a vertex is marked and its distance recorded when it is enqueued, and a vertex in another component keeps distance `-1`. `dfs` pushes neighbours from the highest id down so the lowest id is popped first, and marks a vertex when it is popped, so its preorder equals the recursive preorder while an explicit stack holds the work. `components()` walks the lists to count connected components, and every vertex of the empty graph is a separate component.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
java -ea -cp build GraphTest
java -cp build GraphDemo
java -cp build GraphDemo | diff --strip-trailing-cr - tests/expected/ordered.txt
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- The demo prints exactly the output shown in the article, byte for byte: the counts, the two membership comparisons, the BFS order and distances from 0, the DFS order from 0 and the component count.
- 100,000 random add and query operations agree with a model that keeps one sorted `TreeSet` per vertex: both membership methods match the model, and the edge count, the matrix ones and the list entries agree after every operation, with a full membership sweep every 10,000 operations.
- BFS from every source of 500 random graphs matches a reference queue traversal in both order and distance, including the `-1` distances of vertices in another component.
- DFS from every source of 1,000 random graphs matches a recursive preorder over the same sorted model.
- Connected components match union-find on 500 random graphs, checked after the graph is created and after every edge insertion, and on the empty graph, one vertex, eight isolated vertices, a path, a cycle and the complete graph on five vertices.
- A self-loop, a duplicate edge and the reversed duplicate are ignored and leave the counts and both representations unchanged.
- Edges inserted in descending id order still produce the contract's BFS order, BFS distances and DFS order.
- The iterative DFS visits a 1,000,000-vertex path in order from 0 to 999999 through the adjacency lists alone, with no recursion and no dense matrix.
- A vertex id outside the range throws `IndexOutOfBoundsException`, a negative vertex count throws `IllegalArgumentException`, and rejected calls leave the graph unchanged.

The build does not measure timings or heap use; the sorted model, the reference traversals, union-find and the byte comparison above are the whole contract.
