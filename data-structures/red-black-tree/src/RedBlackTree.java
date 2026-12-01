/*
 * RedBlackTree.java: a CLRS red-black tree over unique int keys.
 * Build: javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
 */
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

/**
 * A red-black tree over unique {@code int} keys, implemented with the CLRS
 * insert and delete algorithms and one shared {@code nil} sentinel in place of
 * every null child link.
 *
 * <p>Every node is red or black and the sentinel is always black. The tree keeps
 * the four red-black properties: the root is black, every nil leaf is black, a
 * red node has two black children, and every path from a node down to a nil leaf
 * holds the same number of black nodes. {@link #insert} and {@link #erase}
 * restore the properties with the CLRS recolouring loops and the left and right
 * rotations, and every single rotation raises {@link #rotations}. Inserting an
 * existing key and erasing an absent key both change nothing and return false.
 *
 * <p>{@link #height} is the real height in edges, so an empty tree reports -1 and
 * a single node reports 0. {@link #blackHeight} is the black-height diagnostic:
 * the number of black nodes on the path from the root down to the nil sentinel,
 * excluding the root and the sentinel. An empty tree and a single black node
 * both report 0.
 * {@link #keys} is the ascending in-order sequence. {@link #comparisons} counts
 * every key comparison the search, insert and erase walks make, one per visited
 * node, which is the number the standard-map comparison experiment uses.
 *
 * <p>{@link #checkProperties} is the test-only property walk. It recomputes the
 * in-order sequence, the parent links, the red rule and the black-height rule
 * and returns every violation it finds, so an empty list means the tree is a
 * valid red-black tree. It is deterministic and never changes the tree. The
 * class is not thread-safe.
 */
public final class RedBlackTree {
    private static final boolean RED = true;
    private static final boolean BLACK = false;

    /** One tree node, or the shared sentinel when the key is not stored. */
    private static final class Node {
        private final int key;
        private Node left;
        private Node right;
        private Node parent;
        private boolean red;

        private Node(int key) {
            this.key = key;
        }
    }

    private final Node nil;
    private Node root;
    private int size;
    private long rotations;
    private long comparisons;

    /** Creates an empty tree with the shared black nil sentinel. */
    public RedBlackTree() {
        nil = new Node(0);
        nil.red = BLACK;
        nil.left = nil;
        nil.right = nil;
        nil.parent = nil;
        root = nil;
    }

    /** Number of stored keys. */
    public int size() {
        return size;
    }

    /** True when the tree stores no keys. */
    public boolean isEmpty() {
        return size == 0;
    }

    /** Single left and right rotations performed since construction. */
    public long rotations() {
        return rotations;
    }

    /** Key comparisons made by insert, erase and contains, one per visited node. */
    public long comparisons() {
        return comparisons;
    }

    /**
     * Inserts a key. Returns false and changes nothing when the key is already
     * in the tree. The new node is red and the CLRS insert fixup recolours and
     * rotates until no red node has a red child and the root is black.
     */
    public boolean insert(int key) {
        Node parent = nil;
        Node current = root;
        while (current != nil) {
            comparisons++;
            parent = current;
            if (key < current.key) {
                current = current.left;
            } else if (key > current.key) {
                current = current.right;
            } else {
                return false;   // the key is already in the tree
            }
        }
        Node node = new Node(key);
        node.left = nil;
        node.right = nil;
        node.parent = parent;
        node.red = RED;
        if (parent == nil) {
            root = node;
        } else if (key < parent.key) {
            parent.left = node;
        } else {
            parent.right = node;
        }
        size++;
        insertFixup(node);
        return true;
    }

    /**
     * Removes a key. Returns false and changes nothing when the key is absent.
     * The CLRS delete hands the removed node's place to its child, or replaces a
     * node with two children by its in-order successor, and then runs the fixup
     * loop when the removed node was black.
     */
    public boolean erase(int key) {
        Node node = find(key);
        if (node == nil) {
            return false;
        }
        delete(node);
        return true;
    }

    /** Ordinary search. */
    public boolean contains(int key) {
        return find(key) != nil;
    }

    /** Height in edges: -1 for an empty tree, 0 for a single node. */
    public int height() {
        return heightOf(root);
    }

    /**
     * Black-height diagnostic: black nodes on the root-to-nil path below the
     * root, excluding the root and excluding the nil sentinel itself. An empty
     * tree and a single black node both report 0, and a black root with a black
     * child reports 1.
     */
    public int blackHeight() {
        if (root == nil) {
            return 0;
        }
        int black = 0;
        for (Node node = root; node != nil; node = node.left) {
            if (!node.red) {
                black++;
            }
        }
        return black - 1;   // do not count the root itself
    }

    /** Every key in ascending order. */
    public List<Integer> keys() {
        List<Integer> result = new ArrayList<>(size);
        ArrayDeque<Node> stack = new ArrayDeque<>();
        Node node = root;
        while (node != nil || !stack.isEmpty()) {
            while (node != nil) {
                stack.push(node);
                node = node.left;
            }
            node = stack.pop();
            result.add(node.key);
            node = node.right;
        }
        return result;
    }

    /** The key at the root, which is what the insert and delete fixups can move. */
    public OptionalInt rootKey() {
        if (root == nil) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(root.key);
    }

    /**
     * Test diagnostic: walks the tree, recomputes the in-order sequence, the
     * parent links, the red rule and the black-height rule, and returns every
     * violation found. An empty list means the red-black properties hold.
     */
    public List<String> checkProperties() {
        List<String> problems = new ArrayList<>();
        if (nil.red) {
            problems.add("the nil sentinel is red");
        }
        if (root == nil) {
            if (size != 0) {
                problems.add("an empty tree reports size " + size);
            }
            return problems;
        }
        if (root.red) {
            problems.add("the root is red");
        }
        if (root.parent != nil) {
            problems.add("the root does not use the nil sentinel as its parent");
        }
        int nodes = 0;
        Integer previous = null;
        ArrayDeque<Node> stack = new ArrayDeque<>();
        Node node = root;
        while (node != nil || !stack.isEmpty()) {
            while (node != nil) {
                stack.push(node);
                node = node.left;
            }
            node = stack.pop();
            nodes++;
            if (previous != null && previous.intValue() >= node.key) {
                problems.add("the in-order sequence is not strictly ascending at " + node.key);
            }
            previous = node.key;
            if (node.red && (node.left.red || node.right.red)) {
                problems.add("red node " + node.key + " has a red child");
            }
            if (node.left != nil && node.left.parent != node) {
                problems.add("the left child of " + node.key + " has the wrong parent");
            }
            if (node.right != nil && node.right.parent != node) {
                problems.add("the right child of " + node.key + " has the wrong parent");
            }
            node = node.right;
        }
        if (nodes != size) {
            problems.add("the tree reports size " + size + " but holds " + nodes + " nodes");
        }
        blackDepth(root, problems);
        return problems;
    }

    /** Black count of the paths below a node, checking that both sides agree. */
    private int blackDepth(Node node, List<String> problems) {
        if (node == nil) {
            return 1;   // the nil sentinel is black
        }
        int left = blackDepth(node.left, problems);
        int right = blackDepth(node.right, problems);
        if (left != right) {
            problems.add("black-height mismatch at node " + node.key + ": " + left + " and " + right);
        }
        return left + (node.red ? 0 : 1);
    }

    /** The node holding key, or the nil sentinel when the key is absent. */
    private Node find(int key) {
        Node node = root;
        while (node != nil) {
            comparisons++;
            if (key < node.key) {
                node = node.left;
            } else if (key > node.key) {
                node = node.right;
            } else {
                return node;
            }
        }
        return nil;
    }

    private int heightOf(Node node) {
        if (node == nil) {
            return -1;
        }
        int left = heightOf(node.left);
        int right = heightOf(node.right);
        return 1 + (left > right ? left : right);
    }

    /** CLRS insert fixup: recolour, then rotate while the parent is red. */
    private void insertFixup(Node node) {
        while (node.parent.red) {
            if (node.parent == node.parent.parent.left) {
                Node uncle = node.parent.parent.right;
                if (uncle.red) {
                    node.parent.red = BLACK;
                    uncle.red = BLACK;
                    node.parent.parent.red = RED;
                    node = node.parent.parent;
                } else {
                    if (node == node.parent.right) {
                        node = node.parent;
                        rotateLeft(node);
                    }
                    node.parent.red = BLACK;
                    node.parent.parent.red = RED;
                    rotateRight(node.parent.parent);
                }
            } else {
                Node uncle = node.parent.parent.left;
                if (uncle.red) {
                    node.parent.red = BLACK;
                    uncle.red = BLACK;
                    node.parent.parent.red = RED;
                    node = node.parent.parent;
                } else {
                    if (node == node.parent.left) {
                        node = node.parent;
                        rotateRight(node);
                    }
                    node.parent.red = BLACK;
                    node.parent.parent.red = RED;
                    rotateLeft(node.parent.parent);
                }
            }
        }
        root.red = BLACK;
    }

    /** CLRS delete of a node that is known to be in the tree. */
    private void delete(Node node) {
        Node removed = node;
        boolean removedRed = removed.red;
        Node child;
        if (node.left == nil) {
            child = node.right;
            transplant(node, node.right);
        } else if (node.right == nil) {
            child = node.left;
            transplant(node, node.left);
        } else {
            removed = minimum(node.right);
            removedRed = removed.red;
            child = removed.right;
            if (removed.parent == node) {
                child.parent = removed;
            } else {
                transplant(removed, removed.right);
                removed.right = node.right;
                removed.right.parent = removed;
            }
            transplant(node, removed);
            removed.left = node.left;
            removed.left.parent = removed;
            removed.red = node.red;
        }
        if (!removedRed) {
            deleteFixup(child);
        }
        size--;
    }

    /** CLRS delete fixup: moves the extra black up until it reaches a red node or the root. */
    private void deleteFixup(Node node) {
        while (node != root && !node.red) {
            if (node == node.parent.left) {
                Node sibling = node.parent.right;
                if (sibling.red) {
                    sibling.red = BLACK;
                    node.parent.red = RED;
                    rotateLeft(node.parent);
                    sibling = node.parent.right;
                }
                if (!sibling.left.red && !sibling.right.red) {
                    sibling.red = RED;
                    node = node.parent;
                } else {
                    if (!sibling.right.red) {
                        sibling.left.red = BLACK;
                        sibling.red = RED;
                        rotateRight(sibling);
                        sibling = node.parent.right;
                    }
                    sibling.red = node.parent.red;
                    node.parent.red = BLACK;
                    sibling.right.red = BLACK;
                    rotateLeft(node.parent);
                    node = root;
                }
            } else {
                Node sibling = node.parent.left;
                if (sibling.red) {
                    sibling.red = BLACK;
                    node.parent.red = RED;
                    rotateRight(node.parent);
                    sibling = node.parent.left;
                }
                if (!sibling.right.red && !sibling.left.red) {
                    sibling.red = RED;
                    node = node.parent;
                } else {
                    if (!sibling.left.red) {
                        sibling.right.red = BLACK;
                        sibling.red = RED;
                        rotateLeft(sibling);
                        sibling = node.parent.left;
                    }
                    sibling.red = node.parent.red;
                    node.parent.red = BLACK;
                    sibling.left.red = BLACK;
                    rotateRight(node.parent);
                    node = root;
                }
            }
        }
        node.red = BLACK;
    }

    /** CLRS transplant: replaces the subtree rooted at oldRoot by newRoot. */
    private void transplant(Node oldRoot, Node newRoot) {
        if (oldRoot.parent == nil) {
            root = newRoot;
        } else if (oldRoot == oldRoot.parent.left) {
            oldRoot.parent.left = newRoot;
        } else {
            oldRoot.parent.right = newRoot;
        }
        newRoot.parent = oldRoot.parent;
    }

    private Node minimum(Node node) {
        while (node.left != nil) {
            node = node.left;
        }
        return node;
    }

    private void rotateLeft(Node node) {
        Node pivot = node.right;
        node.right = pivot.left;
        if (pivot.left != nil) {
            pivot.left.parent = node;
        }
        pivot.parent = node.parent;
        if (node.parent == nil) {
            root = pivot;
        } else if (node == node.parent.left) {
            node.parent.left = pivot;
        } else {
            node.parent.right = pivot;
        }
        pivot.left = node;
        node.parent = pivot;
        rotations++;
    }

    private void rotateRight(Node node) {
        Node pivot = node.left;
        node.left = pivot.right;
        if (pivot.right != nil) {
            pivot.right.parent = node;
        }
        pivot.parent = node.parent;
        if (node.parent == nil) {
            root = pivot;
        } else if (node == node.parent.right) {
            node.parent.right = pivot;
        } else {
            node.parent.left = pivot;
        }
        pivot.right = node;
        node.parent = pivot;
        rotations++;
    }
}
