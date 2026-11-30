/*
 * GraphDemo.java: prints the article's ordered demo output for the graph.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build GraphDemo
 */
import java.util.List;

public final class GraphDemo {
    private GraphDemo() {
    }

    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    /** Space-separated vertex ids as the contract spells a traversal order. */
    private static String joined(List<Integer> vertices) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < vertices.size(); index++) {
            if (index > 0) {
                text.append(' ');
            }
            text.append(vertices.get(index));
        }
        return text.toString();
    }

    /** Space-separated distances, with -1 for a vertex that was not reached. */
    private static String joined(int[] distances) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < distances.length; index++) {
            if (index > 0) {
                text.append(' ');
            }
            text.append(distances[index]);
        }
        return text.toString();
    }

    public static void main(String[] args) {
        Graph graph = new Graph(7);
        int[][] edges = {
            {0, 1}, {0, 2}, {1, 3}, {1, 4}, {2, 5}, {3, 6}, {4, 6}, {5, 6}, {2, 4},
        };
        for (int[] edge : edges) {
            graph.addEdge(edge[0], edge[1]);
        }

        line("undirected graph: " + graph.vertexCount() + " vertices, " + graph.edgeCount() + " edges");
        line("adjacency matrix: " + graph.vertexCount() + " x " + graph.vertexCount()
                + ", " + graph.matrixOnes() + " ones");
        line("adjacency list: " + graph.vertexCount() + " lists, " + graph.listEntries() + " entries");
        line("edge 1-3: matrix " + graph.hasEdgeMatrix(1, 3) + ", list " + graph.hasEdgeList(1, 3));
        line("edge 0-3: matrix " + graph.hasEdgeMatrix(0, 3) + ", list " + graph.hasEdgeList(0, 3));

        Graph.Bfs bfs = graph.bfs(0);
        line("BFS from 0: " + joined(bfs.order()));
        line("BFS distances from 0: " + joined(bfs.distances()));
        line("DFS from 0: " + joined(graph.dfs(0)));
        line("components: " + graph.components());
    }
}
