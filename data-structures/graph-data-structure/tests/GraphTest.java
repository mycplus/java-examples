import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;
import java.util.TreeSet;

/**
 * Dependency-free tests: run with {@code java -ea -cp build GraphTest}.
 *
 * <p>The graph is compared against a model that keeps one {@link TreeSet} of
 * sorted neighbours per vertex. BFS is checked against a reference queue
 * traversal, DFS against a recursive preorder over the same sorted model, and
 * components against union-find. The million-vertex path runs the article's
 * iterative DFS loop on adjacency lists only, because the dense matrix for one
 * million vertices would need one million million ints; that is the sparsity
 * point the demo graph cannot show.
 */
public final class GraphTest {
    private static int failures;
    private static long checks;

    /** xorshift64 state, the same generator the previous Java examples use. */
    private static long state = 88172645463325252L;

    private GraphTest() {
    }

    public static void main(String[] args) {
        demoContract();
        emptyAndSingleVertex();
        disconnectedAndIsolated();
        duplicateAndSelfLoop();
        insertionOrderDoesNotMatter();
        bfsMatchesReference();
        dfsMatchesRecursivePreorder();
        componentsMatchUnionFind();
        outOfRangeRejected();
        differential();
        millionVertexPath();
        if (failures != 0) {
            System.err.println(failures + " of " + checks + " check(s) failed");
            System.exit(1);
        }
        System.out.print("simple undirected graph: all tests passed (" + checks + " checks)\n");
    }

    // ------------------------------------------------------------- the demo

    /** Every fact printed by GraphDemo, in the same order. */
    private static void demoContract() {
        Graph graph = demoGraph();
        check(graph.vertexCount() == 7, "demo: 7 vertices");
        check(graph.edgeCount() == 9, "demo: 9 edges");
        check(graph.matrixOnes() == 18, "demo: the matrix has 18 ones");
        check(graph.listEntries() == 18, "demo: the lists hold 18 entries");
        check(graph.hasEdgeMatrix(1, 3), "demo: matrix has edge 1-3");
        check(graph.hasEdgeList(1, 3), "demo: list has edge 1-3");
        check(!graph.hasEdgeMatrix(0, 3), "demo: matrix has no edge 0-3");
        check(!graph.hasEdgeList(0, 3), "demo: list has no edge 0-3");

        Graph.Bfs bfs = graph.bfs(0);
        check(bfs.order().equals(List.of(0, 1, 2, 3, 4, 5, 6)), "demo: BFS order from 0");
        check(Arrays.equals(bfs.distances(), new int[] {0, 1, 1, 2, 2, 2, 3}),
                "demo: BFS distances from 0");
        check(graph.dfs(0).equals(List.of(0, 1, 3, 6, 4, 2, 5)), "demo: DFS order from 0");
        check(graph.components() == 1, "demo: one component");
    }

    /** The demo graph: 7 vertices with the 9 edges from the contract. */
    private static Graph demoGraph() {
        Graph graph = new Graph(7);
        int[][] edges = {
            {0, 1}, {0, 2}, {1, 3}, {1, 4}, {2, 5}, {3, 6}, {4, 6}, {5, 6}, {2, 4},
        };
        for (int[] edge : edges) {
            if (!graph.addEdge(edge[0], edge[1])) {
                throw new IllegalStateException("demo edge " + edge[0] + "-" + edge[1] + " was rejected");
            }
        }
        return graph;
    }

    // ------------------------------------------------- empty and one vertex

    /** The empty graph has no vertices, and one vertex is one component. */
    private static void emptyAndSingleVertex() {
        Graph none = new Graph(0);
        check(none.vertexCount() == 0, "empty: vertexCount 0");
        check(none.edgeCount() == 0, "empty: edgeCount 0");
        check(none.matrixOnes() == 0, "empty: no matrix ones");
        check(none.listEntries() == 0, "empty: no list entries");
        check(none.components() == 0, "empty: no components");
        expectOutOfRange(() -> none.bfs(0), "empty: bfs from 0");
        expectOutOfRange(() -> none.dfs(0), "empty: dfs from 0");
        expectOutOfRange(() -> none.addEdge(0, 1), "empty: an edge needs two vertices");

        Graph one = new Graph(1);
        check(one.vertexCount() == 1, "one vertex: vertexCount 1");
        check(one.edgeCount() == 0, "one vertex: edgeCount 0");
        check(one.components() == 1, "one vertex: one component");
        Graph.Bfs bfs = one.bfs(0);
        check(bfs.order().equals(List.of(0)), "one vertex: bfs order");
        check(Arrays.equals(bfs.distances(), new int[] {0}), "one vertex: bfs distances");
        check(one.dfs(0).equals(List.of(0)), "one vertex: dfs order");
        check(!one.addEdge(0, 0), "one vertex: a self-loop is ignored");
        check(one.edgeCount() == 0, "one vertex: the self-loop added nothing");
        check(one.matrixOnes() == 0, "one vertex: the self-loop left the matrix empty");
        check(one.listEntries() == 0, "one vertex: the self-loop left the lists empty");
        check(!one.hasEdgeMatrix(0, 0), "one vertex: matrix has no self-loop");
        check(!one.hasEdgeList(0, 0), "one vertex: list has no self-loop");
    }

    // ------------------------------------------- disconnected and isolated

    /** Two components of different sizes and one isolated vertex. */
    private static void disconnectedAndIsolated() {
        Graph graph = new Graph(6);
        check(graph.addEdge(0, 1), "disconnected: add 0-1");
        check(graph.addEdge(1, 2), "disconnected: add 1-2");
        check(graph.addEdge(3, 4), "disconnected: add 3-4");
        check(graph.components() == 3, "disconnected: three components");
        check(graph.edgeCount() == 3, "disconnected: three edges");
        check(graph.matrixOnes() == 6, "disconnected: six matrix ones");
        check(graph.listEntries() == 6, "disconnected: six list entries");

        Graph.Bfs fromTwo = graph.bfs(2);
        check(fromTwo.order().equals(List.of(2, 1, 0)), "disconnected: bfs order from 2");
        check(Arrays.equals(fromTwo.distances(), new int[] {2, 1, 0, -1, -1, -1}),
                "disconnected: bfs distances from 2 leave the other component at -1");
        check(graph.dfs(2).equals(List.of(2, 1, 0)), "disconnected: dfs order from 2");

        Graph.Bfs fromFive = graph.bfs(5);
        check(fromFive.order().equals(List.of(5)), "isolated: bfs order is only the source");
        check(Arrays.equals(fromFive.distances(), new int[] {-1, -1, -1, -1, -1, 0}),
                "isolated: only the source has distance 0");
        check(graph.dfs(5).equals(List.of(5)), "isolated: dfs order is only the source");
    }

    // ------------------------------------------------- duplicates and loops

    /** A duplicate edge, in either direction, and a self-loop are all ignored. */
    private static void duplicateAndSelfLoop() {
        Graph graph = new Graph(5);
        check(graph.addEdge(0, 1), "duplicate: the first 0-1 is added");
        check(!graph.addEdge(0, 1), "duplicate: the same 0-1 is ignored");
        check(!graph.addEdge(1, 0), "duplicate: the reversed 1-0 is ignored");
        check(!graph.addEdge(2, 2), "loop: 2-2 is ignored");
        check(!graph.addEdge(4, 4), "loop: 4-4 is ignored");
        check(graph.addEdge(2, 3), "duplicate: 2-3 is added");
        check(graph.edgeCount() == 2, "duplicate: two edges remain");
        check(graph.matrixOnes() == 4, "duplicate: four matrix ones");
        check(graph.listEntries() == 4, "duplicate: four list entries");
        check(graph.hasEdgeMatrix(0, 1) && graph.hasEdgeList(0, 1), "duplicate: 0-1 exists once");
        check(!graph.hasEdgeMatrix(2, 2) && !graph.hasEdgeList(2, 2), "loop: 2-2 exists nowhere");
        check(graph.bfs(2).order().equals(List.of(2, 3)), "loop: BFS from 2 does not revisit 2");
        check(graph.components() == 3, "duplicate: components after the ignored inputs");
    }

    // ------------------------------------------------- insertion ordering

    /** Edges added in descending id order still produce the sorted-neighbour orders. */
    private static void insertionOrderDoesNotMatter() {
        Graph graph = new Graph(7);
        int[][] edges = {
            {5, 6}, {4, 6}, {2, 4}, {3, 6}, {2, 5}, {1, 4}, {1, 3}, {0, 2}, {0, 1},
        };
        for (int[] edge : edges) {
            check(graph.addEdge(edge[0], edge[1]),
                    "ordering: add " + edge[0] + "-" + edge[1] + " in descending order");
        }
        Graph.Bfs bfs = graph.bfs(0);
        check(bfs.order().equals(List.of(0, 1, 2, 3, 4, 5, 6)),
                "ordering: BFS from 0 is ascending by distance, then by id");
        check(Arrays.equals(bfs.distances(), new int[] {0, 1, 1, 2, 2, 2, 3}),
                "ordering: BFS distances from 0");
        check(graph.dfs(0).equals(List.of(0, 1, 3, 6, 4, 2, 5)),
                "ordering: DFS from 0 equals the recursive preorder");
        check(graph.components() == 1, "ordering: one component");
    }

    // ---------------------------------------------------------- reference BFS

    /** BFS order and distances match a reference queue traversal on random graphs. */
    private static void bfsMatchesReference() {
        for (int iteration = 0; iteration < 500; iteration++) {
            int vertices = nextInt(11);
            Graph graph = new Graph(vertices);
            Model model = new Model(vertices);
            int attempts = vertices == 0 ? 0 : nextInt(3 * vertices + 1);
            for (int attempt = 0; attempt < attempts; attempt++) {
                int u = nextInt(vertices);
                int v = nextInt(vertices);
                check(graph.addEdge(u, v) == model.add(u, v),
                        "bfs: graph " + iteration + " add " + u + "-" + v);
            }
            for (int source = 0; source < vertices; source++) {
                Graph.Bfs actual = graph.bfs(source);
                ReferenceBfs expected = model.bfs(source);
                check(actual.order().equals(expected.order()),
                        "bfs: graph " + iteration + " order from " + source);
                check(Arrays.equals(actual.distances(), expected.distances()),
                        "bfs: graph " + iteration + " distances from " + source);
            }
            check(graph.components() == model.components(),
                    "bfs: graph " + iteration + " components");
        }
    }

    // ------------------------------------------------------ reference DFS

    /** Iterative DFS equals the recursive preorder on 1,000 random graphs. */
    private static void dfsMatchesRecursivePreorder() {
        for (int iteration = 0; iteration < 1_000; iteration++) {
            int vertices = nextInt(15);
            Graph graph = new Graph(vertices);
            Model model = new Model(vertices);
            int attempts = vertices == 0 ? 0 : nextInt(3 * vertices + 1);
            for (int attempt = 0; attempt < attempts; attempt++) {
                int u = nextInt(vertices);
                int v = nextInt(vertices);
                check(graph.addEdge(u, v) == model.add(u, v),
                        "dfs: graph " + iteration + " add " + u + "-" + v);
            }
            for (int source = 0; source < vertices; source++) {
                check(graph.dfs(source).equals(model.dfs(source)),
                        "dfs: graph " + iteration + " preorder from " + source);
            }
        }
    }

    // ---------------------------------------------- components and union-find

    /** Connected components count the same as union-find, before and after every insertion. */
    private static void componentsMatchUnionFind() {
        Graph isolated = new Graph(8);
        check(isolated.components() == 8, "components: eight isolated vertices");
        Graph path = new Graph(5);
        for (int vertex = 0; vertex + 1 < 5; vertex++) {
            check(path.addEdge(vertex, vertex + 1), "components: path edge " + vertex);
        }
        check(path.components() == 1, "components: a path is one component");
        Graph cycle = new Graph(4);
        check(cycle.addEdge(0, 1) && cycle.addEdge(1, 2)
                && cycle.addEdge(2, 3) && cycle.addEdge(3, 0), "components: cycle edges");
        check(cycle.components() == 1, "components: a cycle is one component");

        for (int iteration = 0; iteration < 500; iteration++) {
            int vertices = nextInt(41);
            Graph graph = new Graph(vertices);
            Model model = new Model(vertices);
            check(graph.components() == vertices,
                    "components: a fresh graph of " + vertices + " has that many components");
            int attempts = vertices == 0 ? 0 : nextInt(3 * vertices + 1);
            for (int attempt = 0; attempt < attempts; attempt++) {
                int u = nextInt(vertices);
                int v = nextInt(vertices);
                check(graph.addEdge(u, v) == model.add(u, v),
                        "components: graph " + iteration + " add " + u + "-" + v);
                check(graph.components() == model.components(),
                        "components: graph " + iteration + " after " + u + "-" + v);
            }
        }

        Graph complete = new Graph(5);
        for (int u = 0; u < 5; u++) {
            for (int v = u + 1; v < 5; v++) {
                check(complete.addEdge(u, v), "components: complete edge " + u + "-" + v);
            }
        }
        check(complete.edgeCount() == 10, "components: the complete graph has 10 edges");
        check(complete.components() == 1, "components: the complete graph is one component");
    }

    // ------------------------------------------------------- invalid inputs

    /** A vertex id outside 0 to V - 1 is refused without changing the graph. */
    private static void outOfRangeRejected() {
        Graph graph = new Graph(3);
        check(graph.addEdge(0, 1), "range: the valid edge is added");
        expectOutOfRange(() -> graph.addEdge(-1, 0), "range: addEdge with a negative endpoint");
        expectOutOfRange(() -> graph.addEdge(0, 3), "range: addEdge with an endpoint at V");
        expectOutOfRange(() -> graph.addEdge(3, 0), "range: addEdge from V");
        expectOutOfRange(() -> graph.hasEdgeMatrix(3, 0), "range: matrix lookup at V");
        expectOutOfRange(() -> graph.hasEdgeMatrix(0, -1), "range: matrix lookup at -1");
        expectOutOfRange(() -> graph.hasEdgeList(0, 3), "range: list search at V");
        expectOutOfRange(() -> graph.hasEdgeList(-1, 0), "range: list search at -1");
        expectOutOfRange(() -> graph.bfs(3), "range: BFS from V");
        expectOutOfRange(() -> graph.bfs(-1), "range: BFS from -1");
        expectOutOfRange(() -> graph.dfs(3), "range: DFS from V");
        expectOutOfRange(() -> graph.dfs(-1), "range: DFS from -1");
        check(graph.edgeCount() == 1, "range: the rejected calls added nothing");
        check(graph.matrixOnes() == 2, "range: the rejected calls left two matrix ones");

        try {
            new Graph(-1);
            check(false, "range: a negative vertex count should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage() != null && expected.getMessage().contains("negative"),
                    "range: the message names the negative count");
        }
    }

    // ------------------------------------------------ random differential

    /** 100,000 random add and query operations agree with the sorted model. */
    private static void differential() {
        final int vertices = 120;
        Graph graph = new Graph(vertices);
        Model model = new Model(vertices);
        for (int operation = 0; operation < 100_000; operation++) {
            String where = "differential at operation " + operation;
            int action = nextInt(100);
            if (action < 35) {
                int u = nextInt(vertices);
                int v = nextInt(vertices);
                check(graph.addEdge(u, v) == model.add(u, v), where + ": addEdge " + u + "-" + v);
            } else if (action < 80) {
                int u = nextInt(vertices);
                int v = nextInt(vertices);
                boolean expected = model.has(u, v);
                check(graph.hasEdgeMatrix(u, v) == expected, where + ": matrix membership " + u + "-" + v);
                check(graph.hasEdgeList(u, v) == expected, where + ": list membership " + u + "-" + v);
            } else if (action < 90) {
                check(graph.vertexCount() == vertices, where + ": vertexCount");
                check(graph.edgeCount() == model.edgeCount(), where + ": edgeCount");
                check(graph.matrixOnes() == 2 * model.edgeCount(), where + ": matrixOnes");
            } else if (action < 98) {
                check(graph.listEntries() == 2 * model.edgeCount(), where + ": listEntries");
            } else {
                check(graph.components() == model.components(), where + ": components");
            }
            check(graph.edgeCount() == model.edgeCount(), where + ": edgeCount after the operation");
            if (operation % 10_000 == 0) {
                sweepMembership(graph, model, vertices, where);
                check(graph.matrixOnes() == graph.listEntries(),
                        where + ": the matrix ones and the list entries agree");
                check(graph.components() == model.components(),
                        where + ": components at the checkpoint");
            }
        }
        check(graph.matrixOnes() == 2 * model.edgeCount(), "differential: matrix ones at the end");
        check(graph.listEntries() == 2 * model.edgeCount(), "differential: list entries at the end");
        check(graph.components() == model.components(), "differential: components at the end");
        sweepMembership(graph, model, vertices, "differential at the end");
    }

    /** Compares both membership methods against the model for every ordered pair. */
    private static void sweepMembership(Graph graph, Model model, int vertices, String where) {
        for (int u = 0; u < vertices; u++) {
            for (int v = 0; v < vertices; v++) {
                boolean expected = model.has(u, v);
                check(graph.hasEdgeMatrix(u, v) == expected, where + ": sweep matrix " + u + "-" + v);
                check(graph.hasEdgeList(u, v) == expected, where + ": sweep list " + u + "-" + v);
            }
        }
    }

    // ------------------------------------------------- million-vertex path

    /**
     * The iterative DFS visits a 1,000,000-vertex path in preorder without
     * overflowing the call stack. The path uses adjacency lists only; the
     * matrix for one million vertices cannot be allocated in any language.
     */
    private static void millionVertexPath() {
        final int vertices = 1_000_000;
        List<List<Integer>> adjacency = new ArrayList<>(vertices);
        for (int vertex = 0; vertex < vertices; vertex++) {
            List<Integer> neighbours = new ArrayList<>(2);
            if (vertex > 0) {
                neighbours.add(vertex - 1);
            }
            if (vertex + 1 < vertices) {
                neighbours.add(vertex + 1);
            }
            adjacency.add(neighbours);
        }
        List<Integer> order = Graph.depthFirstOrder(adjacency, 0);
        check(order.size() == vertices, "million: every vertex is visited once");
        check(order.get(0) == 0, "million: the preorder starts at the source");
        check(order.get(vertices - 1) == vertices - 1, "million: the preorder ends at the far end");
        boolean ascending = true;
        for (int index = 0; index < vertices; index++) {
            if (order.get(index) != index) {
                ascending = false;
                break;
            }
        }
        check(ascending, "million: the preorder follows the path from 0 to 999999 in order");
    }

    // -------------------------------------------------------------- helpers

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) {
            System.err.println("CHECK failed: " + what);
            failures++;
        }
    }

    private static long nextRand() {
        state ^= state << 13;
        state ^= state >>> 7;
        state ^= state << 17;
        return state;
    }

    /** Uniform int in {@code 0 .. bound - 1}. */
    private static int nextInt(int bound) {
        return (int) Long.remainderUnsigned(nextRand(), bound);
    }

    private static void expectOutOfRange(Runnable operation, String what) {
        try {
            operation.run();
            check(false, what + ": expected IndexOutOfBoundsException");
        } catch (IndexOutOfBoundsException expected) {
            check(expected.getMessage() != null && expected.getMessage().contains("outside"),
                    what + ": the message names the valid range");
        }
    }

    // ---------------------------------------------------------------- model

    /** One reference BFS result: visit order and distances. */
    private record ReferenceBfs(List<Integer> order, int[] distances) {
    }

    /** A sorted adjacency model with its own BFS, recursive DFS and union-find. */
    private static final class Model {
        private final int vertices;
        private final List<TreeSet<Integer>> neighbours;
        private final Dsu dsu;
        private int edges;

        Model(int vertices) {
            this.vertices = vertices;
            this.neighbours = new ArrayList<>(vertices);
            for (int vertex = 0; vertex < vertices; vertex++) {
                neighbours.add(new TreeSet<>());
            }
            this.dsu = new Dsu(vertices);
        }

        /** Adds the edge to the sorted sets and returns whether it was new. */
        boolean add(int u, int v) {
            if (u == v || neighbours.get(u).contains(v)) {
                return false;
            }
            neighbours.get(u).add(v);
            neighbours.get(v).add(u);
            edges++;
            dsu.union(u, v);
            return true;
        }

        boolean has(int u, int v) {
            return neighbours.get(u).contains(v);
        }

        int edgeCount() {
            return edges;
        }

        int components() {
            return dsu.components();
        }

        /** Reference BFS: queue, ascending neighbours, mark and distance on enqueue. */
        ReferenceBfs bfs(int source) {
            List<Integer> order = new ArrayList<>();
            int[] distances = new int[vertices];
            Arrays.fill(distances, -1);
            Deque<Integer> queue = new ArrayDeque<>();
            distances[source] = 0;
            queue.add(source);
            while (!queue.isEmpty()) {
                int vertex = queue.remove();
                order.add(vertex);
                for (int neighbour : neighbours.get(vertex)) {
                    if (distances[neighbour] < 0) {
                        distances[neighbour] = distances[vertex] + 1;
                        queue.add(neighbour);
                    }
                }
            }
            return new ReferenceBfs(order, distances);
        }

        /** Recursive preorder over the same ascending neighbours. */
        List<Integer> dfs(int source) {
            List<Integer> order = new ArrayList<>();
            recursiveDfs(source, new boolean[vertices], order);
            return order;
        }

        private void recursiveDfs(int vertex, boolean[] visited, List<Integer> order) {
            visited[vertex] = true;
            order.add(vertex);
            for (int neighbour : neighbours.get(vertex)) {
                if (!visited[neighbour]) {
                    recursiveDfs(neighbour, visited, order);
                }
            }
        }
    }

    /** Union-find with union by size and path halving, counting components. */
    private static final class Dsu {
        private final int[] parent;
        private final int[] size;
        private int components;

        Dsu(int vertices) {
            parent = new int[vertices];
            size = new int[vertices];
            for (int vertex = 0; vertex < vertices; vertex++) {
                parent[vertex] = vertex;
                size[vertex] = 1;
            }
            components = vertices;
        }

        int find(int vertex) {
            while (parent[vertex] != vertex) {
                parent[vertex] = parent[parent[vertex]];
                vertex = parent[vertex];
            }
            return vertex;
        }

        void union(int first, int second) {
            int rootFirst = find(first);
            int rootSecond = find(second);
            if (rootFirst == rootSecond) {
                return;
            }
            if (size[rootFirst] < size[rootSecond]) {
                int swap = rootFirst;
                rootFirst = rootSecond;
                rootSecond = swap;
            }
            parent[rootSecond] = rootFirst;
            size[rootFirst] += size[rootSecond];
            components--;
        }

        int components() {
            return components;
        }
    }
}
