/*
 * DeleteSiblingMissing.java: a complete program with a deliberately broken
 * red-black tree. The delete fixup handles only the black-sibling case and
 * ignores the red-sibling case, so deleting a black leaf whose sibling is red
 * leaves two black heights that do not match. Do not copy this code; the real
 * tree is in src/RedBlackTree.java.
 *
 * Build: javac --release 17 -Xlint:all -Werror -d build pitfalls/*.java
 * Run:   java -cp build DeleteSiblingMissing
 */
import java.util.ArrayList;
import java.util.List;

public final class DeleteSiblingMissing {
    private static final boolean RED = true;
    private static final boolean BLACK = false;

    private DeleteSiblingMissing() {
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

    /** A red-black tree whose delete fixup only handles the black-sibling cases. */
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
            node.red = parent != nil;
            if (parent == nil) {
                root = node;
            } else if (key < parent.key) {
                parent.left = node;
            } else {
                parent.right = node;
            }
            size++;
            insertFixup(node);
        }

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

        private void erase(int key) {
            Node node = find(key);
            if (node == nil) {
                return;
            }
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

        /**
         * The broken fixup: only "the sibling is black" is handled, and only its
         * black-children recolour. The red-sibling rotation and the red-child
         * cases are missing, so a red sibling is left alone and the black-height
         * violation survives.
         */
        private void deleteFixup(Node node) {
            if (node != root && !node.red) {
                Node sibling = node == node.parent.left ? node.parent.right : node.parent.left;
                if (!sibling.red && !sibling.left.red && !sibling.right.red) {
                    sibling.red = RED;
                    node = node.parent;
                }
                // BUG: the red-sibling and red-child sibling cases are missing.
            }
            node.red = BLACK;
        }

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

        private Node find(int key) {
            Node node = root;
            while (node != nil) {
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

        private int size() {
            return size;
        }

        private int height() {
            return heightOf(root);
        }

        private int heightOf(Node node) {
            if (node == nil) {
                return -1;
            }
            int left = heightOf(node.left);
            int right = heightOf(node.right);
            return 1 + Math.max(left, right);
        }

        /** Black nodes below the root on one side, down to the nil sentinel. */
        private int blackCount(Node node) {
            if (node == nil) {
                return 1;
            }
            return (node.red ? 0 : 1) + blackCount(node.left);
        }

        private List<String> checkProperties() {
            List<String> problems = new ArrayList<>();
            if (root.red) {
                problems.add("the root is red");
            }
            int left = blackCount(root.left);
            int right = blackCount(root.right);
            if (left != right) {
                problems.add("black heights " + left + " and " + right + " are unequal");
            }
            return problems;
        }
    }

    public static void main(String[] args) {
        System.out.print("DeleteSiblingMissing: the delete fixup handles only the black-sibling case\n");
        BrokenTree tree = new BrokenTree();
        for (int key : new int[] {20, 10, 30, 40, 50, 25}) {
            tree.insert(key);
        }
        int before = tree.size();
        tree.erase(10);
        System.out.print("delete 10 from " + before + " keys -> root " + tree.rootValue()
                + ", height " + tree.height() + ", size " + tree.size() + "\n");
        List<String> problems = tree.checkProperties();
        System.out.print("property walk: " + String.join("; ", problems) + "\n");
    }
}
