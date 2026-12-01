/*
 * RedRootAfterInsert.java: a complete program with a deliberately broken
 * red-black tree. The insert case that recolours the grandparent never puts the
 * root back to black, so a short sequence leaves the root red and a property
 * walk catches it. Do not copy this code; the real tree is in src/RedBlackTree.java.
 *
 * Build: javac --release 17 -Xlint:all -Werror -d build pitfalls/*.java
 * Run:   java -cp build RedRootAfterInsert
 */
import java.util.ArrayList;
import java.util.List;

public final class RedRootAfterInsert {
    private static final boolean RED = true;
    private static final boolean BLACK = false;

    private RedRootAfterInsert() {
    }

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

    /** A red-black tree whose insert fixup forgets the final root-to-black step. */
    private static final class BrokenTree {
        private final Node nil = new Node(0);
        private Node root;
        private int size;

        private BrokenTree() {
            nil.red = BLACK;
            nil.left = nil;
            nil.right = nil;
            nil.parent = nil;
            root = nil;
        }

        private void insert(int key) {
            Node parent = nil;
            Node current = root;
            while (current != nil) {
                parent = current;
                if (key < current.key) {
                    current = current.left;
                } else if (key > current.key) {
                    current = current.right;
                } else {
                    return;
                }
            }
            Node node = new Node(key);
            node.left = nil;
            node.right = nil;
            node.parent = parent;
            if (parent == nil) {
                root = node;
                node.red = BLACK;   // only the very first insert paints the root
            } else {
                node.red = RED;
                if (key < parent.key) {
                    parent.left = node;
                } else {
                    parent.right = node;
                }
            }
            size++;
            insertFixup(node);
        }

        /** CLRS insert fixup with the final root-red-to-black line missing. */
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
            // BUG: root.red = BLACK is missing here.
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
        }

        private int rootValue() {
            return root.key;
        }

        /** The broken tree's property walk, the diagnostic the demo never runs. */
        private List<String> checkProperties() {
            List<String> problems = new ArrayList<>();
            if (root.red) {
                problems.add("the root is red");
            }
            int left = blackCount(root.left, problems);
            int right = blackCount(root.right, problems);
            if (left != right) {
                problems.add("black heights " + left + " and " + right + " are unequal");
            }
            return problems;
        }

        /** Black nodes below a node down to the nil sentinel, sentinel included. */
        private int blackCount(Node node, List<String> problems) {
            if (node == nil) {
                return 1;
            }
            if (node.red && (node.left.red || node.right.red)) {
                problems.add("red node " + node.key + " has a red child");
            }
            int left = blackCount(node.left, problems);
            int right = blackCount(node.right, problems);
            return left + (node.red ? 0 : 1);
        }

        private int size() {
            return size;
        }
    }

    public static void main(String[] args) {
        System.out.print("RedRootAfterInsert: the insert fixup never forces the root black\n");
        BrokenTree tree = new BrokenTree();
        for (int key : new int[] {50, 30, 70, 10}) {
            tree.insert(key);
        }
        System.out.print("insert 50, 30, 70, 10 -> root " + tree.rootValue()
                + ", root colour " + (tree.checkProperties().contains("the root is red") ? "red" : "black")
                + ", size " + tree.size() + "\n");
        List<String> problems = tree.checkProperties();
        System.out.print("property walk: " + String.join("; ", problems) + "\n");
    }
}
