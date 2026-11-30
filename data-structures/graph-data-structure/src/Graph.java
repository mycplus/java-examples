import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.List;

/**
 * A simple undirected, unweighted graph over vertex ids 0 to V - 1.
 *
 * <p>The graph stores every edge twice: a dense V by V int adjacency matrix
 * and V adjacency lists. The matrix costs V * V ints whatever the edge count,
 * while the lists cost one entry per directed edge, which is 2E for a simple
 * undirected graph. {@link #addEdge} keeps both representations in step.
 *
 * <p>A self-loop or a duplicate edge is an input error that is ignored:
 * {@link #addEdge} returns false and changes nothing. A vertex id outside
 * 0 to V - 1 throws {@link IndexOutOfBoundsException}.
 *
 * <p>Every traversal visits neighbours in ascending id order. The adjacency
 * lists are kept sorted, so BFS and DFS iterate them as they are. BFS marks a
 * vertex when it is enqueued and records its distance at the same moment, with
 * a distance of -1 meaning unreachable. DFS uses an explicit stack, pushes
 * neighbours from the highest id down so the lowest id is popped first, and
 * marks a vertex when it is popped, so the visit order equals the recursive
 * preorder without using the call stack.
 *
 * <p>Not thread-safe.
 */
public final class Graph {
    private final int vertices;                // V, the ids run from 0 to V - 1
    private final int[][] matrix;              // matrix[u][v] is 1 when u-v is an edge
    private final List<List<Integer>> adjacency;   // ascending neighbour ids per vertex
    private int edges;                         // E

    /** The visit order and the distance array of one breadth-first traversal. */
    public record Bfs(List<Integer> order, int[] distances) {
    }

    /** Creates an empty graph with vertex ids 0 to vertices - 1 and both representations ready. */
    public Graph(int vertices) {
        if (vertices < 0) {
            throw new IllegalArgumentException("negative vertex count: " + vertices);
        }
        this.vertices = vertices;
        this.matrix = new int[vertices][vertices];
        this.adjacency = new ArrayList<>(vertices);
        for (int vertex = 0; vertex < vertices; vertex++) {
            adjacency.add(new ArrayList<>());
        }
    }

    /**
     * Adds the undirected edge u-v and returns true. Returns false and changes
     * nothing when u equals v (a self-loop) or the edge is already present.
     */
    public boolean addEdge(int u, int v) {
        checkVertex(u);
        checkVertex(v);
        if (u == v || matrix[u][v] != 0) {
            return false;
        }
        matrix[u][v] = 1;
        matrix[v][u] = 1;
        insertSorted(adjacency.get(u), v);
        insertSorted(adjacency.get(v), u);
        edges++;
        return true;
    }

    /** Matrix lookup: true when u-v is an edge. */
    public boolean hasEdgeMatrix(int u, int v) {
        checkVertex(u);
        checkVertex(v);
        return matrix[u][v] != 0;
    }

    /** List search: true when v sits in the adjacency list of u. */
    public boolean hasEdgeList(int u, int v) {
        checkVertex(u);
        checkVertex(v);
        return containsSorted(adjacency.get(u), v);
    }

    /**
     * Breadth-first search from source. Returns the visit order and the
     * distance of every vertex from source, with -1 for vertices that source
     * cannot reach.
     */
    public Bfs bfs(int source) {
        checkVertex(source);
        List<Integer> order = new ArrayList<>();
        int[] distances = new int[vertices];
        Arrays.fill(distances, -1);
        Deque<Integer> queue = new ArrayDeque<>();
        distances[source] = 0;      // the distance array doubles as the visited marker
        queue.add(source);
        while (!queue.isEmpty()) {
            int vertex = queue.remove();
            order.add(vertex);
            for (int neighbour : adjacency.get(vertex)) {
                if (distances[neighbour] < 0) {
                    distances[neighbour] = distances[vertex] + 1;
                    queue.add(neighbour);
                }
            }
        }
        return new Bfs(order, distances);
    }

    /**
     * Iterative depth-first preorder from source. The order equals the
     * recursive preorder over the same ascending adjacency lists.
     */
    public List<Integer> dfs(int source) {
        checkVertex(source);
        return depthFirstOrder(adjacency, source);
    }

    /**
     * The iterative DFS loop over a set of ascending adjacency lists.
     * Package-private so the tests can run this exact loop on a graph held in
     * adjacency lists only: the dense matrix for one million vertices would
     * need 1000000 * 1000000 * 4 bytes, about 4 TB.
     */
    static List<Integer> depthFirstOrder(List<List<Integer>> adjacency, int source) {
        List<Integer> order = new ArrayList<>();
        boolean[] visited = new boolean[adjacency.size()];
        Deque<Integer> stack = new ArrayDeque<>();
        stack.push(source);
        while (!stack.isEmpty()) {
            int vertex = stack.pop();
            if (visited[vertex]) {
                continue;               // a cycle may have queued the vertex twice
            }
            visited[vertex] = true;
            order.add(vertex);
            List<Integer> neighbours = adjacency.get(vertex);
            for (int index = neighbours.size() - 1; index >= 0; index--) {
                stack.push(neighbours.get(index));   // reverse order: lowest id on top
            }
        }
        return order;
    }

    /** Number of connected components: every vertex of an empty graph is its own component. */
    public int components() {
        boolean[] visited = new boolean[vertices];
        int count = 0;
        Deque<Integer> stack = new ArrayDeque<>();
        for (int start = 0; start < vertices; start++) {
            if (visited[start]) {
                continue;
            }
            count++;
            visited[start] = true;
            stack.push(start);
            while (!stack.isEmpty()) {
                int vertex = stack.pop();
                for (int neighbour : adjacency.get(vertex)) {
                    if (!visited[neighbour]) {
                        visited[neighbour] = true;
                        stack.push(neighbour);
                    }
                }
            }
        }
        return count;
    }

    /** V, the number of vertices. */
    public int vertexCount() {
        return vertices;
    }

    /** E, the number of undirected edges. */
    public int edgeCount() {
        return edges;
    }

    /** Set cells in the adjacency matrix: 2E for a simple undirected graph. */
    public int matrixOnes() {
        int ones = 0;
        for (int[] row : matrix) {
            for (int value : row) {
                if (value != 0) {
                    ones++;
                }
            }
        }
        return ones;
    }

    /** Entries across all adjacency lists: 2E for a simple undirected graph. */
    public int listEntries() {
        int entries = 0;
        for (List<Integer> neighbours : adjacency) {
            entries += neighbours.size();
        }
        return entries;
    }

    /** Throws IndexOutOfBoundsException unless vertex is a valid id. */
    private void checkVertex(int vertex) {
        if (vertex < 0 || vertex >= vertices) {
            throw new IndexOutOfBoundsException(
                    "vertex " + vertex + " is outside 0 .. " + (vertices - 1));
        }
    }

    /** Inserts vertex into an ascending list at the position that keeps it sorted. */
    private static void insertSorted(List<Integer> neighbours, int vertex) {
        int low = 0;
        int high = neighbours.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (neighbours.get(middle) < vertex) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        neighbours.add(low, vertex);
    }

    /** Binary search in an ascending list. */
    private static boolean containsSorted(List<Integer> neighbours, int vertex) {
        int low = 0;
        int high = neighbours.size() - 1;
        while (low <= high) {
            int middle = (low + high) >>> 1;
            int value = neighbours.get(middle);
            if (value < vertex) {
                low = middle + 1;
            } else if (value > vertex) {
                high = middle - 1;
            } else {
                return true;
            }
        }
        return false;
    }
}
