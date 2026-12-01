/*
 * HeightExperiment.java: compares the red-black tree against an insert-only AVL
 * tree on the same key sequence for N = 100, 1,000, 10,000 and 100,000.
 *
 * The sorted order is 1..N ascending. The random order is the deterministic
 * Fisher-Yates permutation the AVL article uses: a 64-bit xorshift64 generator
 * seeded with 88172645463325252 whose state is carried across the four sizes in
 * ascending N. Both languages implement the same generator, so both print the
 * same table. The AVL helper lives in this file only: it is a small insert-only
 * tree with stored heights in edges, the standard LL, RR, LR and RL rotations
 * and one counter increment per single rotation, so a double rotation adds 2.
 *
 * Build: javac --release 17 -Xlint:all -Werror -d build src/*.java
 * Run:   java -cp build HeightExperiment
 */
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class HeightExperiment {
    private static final long SEED = 88172645463325252L;

    private static long state = SEED;

    private HeightExperiment() {
    }

    private static long nextRandom() {
        state ^= state << 13;
        state ^= state >>> 7;
        state ^= state << 17;
        return state;
    }

    /** Unsigned random int in {@code 0 .. bound - 1}, the same reduction as the C++ version. */
    private static int randomBelow(int bound) {
        return (int) Long.remainderUnsigned(nextRandom(), bound);
    }

    /** The keys 1..size in the deterministic pseudo-random order both versions share. */
    private static int[] shuffledKeys(int size) {
        int[] keys = new int[size];
        for (int index = 0; index < size; index++) {
            keys[index] = index + 1;
        }
        for (int index = size - 1; index > 0; index--) {
            int other = randomBelow(index + 1);
            int swap = keys[index];
            keys[index] = keys[other];
            keys[other] = swap;
        }
        return keys;
    }

    /**
     * A small insert-only AVL tree used only by this experiment. It keeps the
     * article's AVL conventions: height in edges, a leaf at 0 and the empty tree
     * at -1, the four rotation cases and one count per single rotation.
     */
    private static final class AvlTree {
        private static final class Node {
            private int key;
            private Node left;
            private Node right;
            private int height;
        }

        private Node root;
        private int size;
        private long rotations;

        private void insert(int key) {
            root = insertNode(root, key);
            size++;
        }

        private int height() {
            return root == null ? -1 : root.height;
        }

        private int size() {
            return size;
        }

        private long rotations() {
            return rotations;
        }

        private static int heightOf(Node node) {
            return node == null ? -1 : node.height;
        }

        private static void updateHeight(Node node) {
            node.height = 1 + Math.max(heightOf(node.left), heightOf(node.right));
        }

        private static Node rotateLeft(Node node) {
            Node pivot = node.right;
            node.right = pivot.left;
            pivot.left = node;
            updateHeight(node);
            updateHeight(pivot);
            return pivot;
        }

        private Node rotateLeftCounted(Node node) {
            rotations++;
            return rotateLeft(node);
        }

        private Node rotateRightCounted(Node node) {
            rotations++;
            return rotateRight(node);
        }

        private static Node rotateRight(Node node) {
            Node pivot = node.left;
            node.left = pivot.right;
            pivot.right = node;
            updateHeight(node);
            updateHeight(pivot);
            return pivot;
        }

        /** Refreshes the height and restores the AVL invariant at one node. */
        private Node rebalance(Node node) {
            updateHeight(node);
            int balance = heightOf(node.left) - heightOf(node.right);
            if (balance > 1) {
                if (heightOf(node.left.left) < heightOf(node.left.right)) {
                    node.left = rotateLeftCounted(node.left);
                }
                return rotateRightCounted(node);
            }
            if (balance < -1) {
                if (heightOf(node.right.right) < heightOf(node.right.left)) {
                    node.right = rotateRightCounted(node.right);
                }
                return rotateLeftCounted(node);
            }
            return node;
        }

        private Node insertNode(Node node, int key) {
            if (node == null) {
                Node fresh = new Node();
                fresh.key = key;
                return fresh;
            }
            if (key < node.key) {
                node.left = insertNode(node.left, key);
            } else {
                node.right = insertNode(node.right, key);
            }
            return rebalance(node);
        }

        /** Test diagnostic: every stored height and balance factor is right. */
        private boolean checkInvariants() {
            boolean[] ok = {true};
            validate(root, ok);
            return ok[0];
        }

        private static int validate(Node node, boolean[] ok) {
            if (node == null) {
                return -1;
            }
            int left = validate(node.left, ok);
            int right = validate(node.right, ok);
            int real = 1 + Math.max(left, right);
            if (node.height != real || Math.abs(left - right) > 1) {
                ok[0] = false;
            }
            return real;
        }
    }

    /** One row of the table. */
    private static final class Row {
        private final int size;
        private final String order;
        private final int rbHeight;
        private final long rbRotations;
        private final int avlHeight;
        private final long avlRotations;

        private Row(int size, String order, int rbHeight, long rbRotations,
                int avlHeight, long avlRotations) {
            this.size = size;
            this.order = order;
            this.rbHeight = rbHeight;
            this.rbRotations = rbRotations;
            this.avlHeight = avlHeight;
            this.avlRotations = avlRotations;
        }
    }

    private static void printHeader() {
        System.out.print("N        order   rb_height  rb_rotations  avl_height  avl_rotations\n");
    }

    private static void printRow(Row row) {
        System.out.printf(Locale.ROOT, "%-9d%-8s%-11d%-14d%-12d%d\n",
                row.size, row.order, row.rbHeight, row.rbRotations, row.avlHeight, row.avlRotations);
    }

    private static boolean checkTree(RedBlackTree tree, int expectedSize, String label) {
        boolean ok = true;
        if (tree.size() != expectedSize) {
            System.err.println(label + ": red-black size " + tree.size() + " expected " + expectedSize);
            ok = false;
        }
        List<String> problems = tree.checkProperties();
        if (!problems.isEmpty()) {
            System.err.println(label + ": red-black properties violated: " + problems);
            ok = false;
        }
        int bound = (int) Math.floor(2.0 * (Math.log(expectedSize + 1.0) / Math.log(2.0)));
        if (tree.height() > bound) {
            System.err.println(label + ": red-black height " + tree.height() + " exceeds " + bound);
            ok = false;
        }
        return ok;
    }

    private static boolean checkAvl(AvlTree tree, int expectedSize, String label) {
        boolean ok = true;
        if (tree.size() != expectedSize) {
            System.err.println(label + ": AVL size " + tree.size() + " expected " + expectedSize);
            ok = false;
        }
        if (!tree.checkInvariants()) {
            System.err.println(label + ": AVL heights or balance factors are wrong");
            ok = false;
        }
        return ok;
    }

    public static void main(String[] args) {
        int[] sizes = {100, 1000, 10000, 100000};
        int[] expectedAvlHeights = {6, 9, 13, 16};
        long[] expectedAvlRotations = {93, 990, 9986, 99983};
        List<Row> rows = new ArrayList<>();
        boolean ok = true;

        state = SEED;
        for (int index = 0; index < sizes.length; index++) {
            int size = sizes[index];

            RedBlackTree rbSorted = new RedBlackTree();
            AvlTree avlSorted = new AvlTree();
            for (int key = 1; key <= size; key++) {
                rbSorted.insert(key);
                avlSorted.insert(key);
            }
            ok &= checkTree(rbSorted, size, "N=" + size + " sorted");
            ok &= checkAvl(avlSorted, size, "N=" + size + " sorted");
            rows.add(new Row(size, "sorted", rbSorted.height(), rbSorted.rotations(),
                    avlSorted.height(), avlSorted.rotations()));
            if (avlSorted.height() != expectedAvlHeights[index]) {
                System.err.println("N=" + size + " sorted: AVL height " + avlSorted.height()
                        + " differs from the AVL article's " + expectedAvlHeights[index]);
                ok = false;
            }
            if (avlSorted.rotations() != expectedAvlRotations[index]) {
                System.err.println("N=" + size + " sorted: AVL rotations " + avlSorted.rotations()
                        + " differ from the AVL article's " + expectedAvlRotations[index]);
                ok = false;
            }

            int[] order = shuffledKeys(size);
            RedBlackTree rbRandom = new RedBlackTree();
            AvlTree avlRandom = new AvlTree();
            for (int key : order) {
                rbRandom.insert(key);
                avlRandom.insert(key);
            }
            ok &= checkTree(rbRandom, size, "N=" + size + " random");
            ok &= checkAvl(avlRandom, size, "N=" + size + " random");
            rows.add(new Row(size, "random", rbRandom.height(), rbRandom.rotations(),
                    avlRandom.height(), avlRandom.rotations()));
        }

        printHeader();
        for (Row row : rows) {
            printRow(row);
        }
        if (!ok) {
            System.err.println("height experiment: a check failed");
            System.exit(1);
        }
    }
}
