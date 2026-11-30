import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Objects;

/**
 * A binary search tree with unique keys, ordered by the keys' natural ordering.
 *
 * <p>Every node stores the number of keys in its subtree, so {@link #rank} and
 * {@link #select} run in time proportional to the height of the tree. Height is
 * counted in edges: an empty tree has height -1 and a single node has height 0.
 *
 * <p>Insertion, search and removal use loops, and the in-order traversal and
 * height use an explicit stack or queue, so a tree as deep as it is large
 * cannot overflow the call stack. Not thread-safe.
 *
 * <p>Null keys are not supported. Absence is reported as {@code null}, so every
 * method that takes a key throws {@link NullPointerException} for a null
 * argument; storing null would make the two cases impossible to tell apart.
 *
 * @param <E> the key type, ordered by {@link Comparable#compareTo}
 */
public final class BinarySearchTree<E extends Comparable<E>> {
    /** One node: a key, its two children and the number of keys in its subtree. */
    private static final class Node<E> {
        E key;
        Node<E> left;    // keys that compare before key
        Node<E> right;   // keys that compare after key
        int size;        // keys in this subtree, this node included

        Node(E key) {
            this.key = key;
            this.size = 1;
        }
    }

    private Node<E> root;

    /**
     * Inserts key and returns true, or returns false without changing the tree
     * when the key is already present. A duplicate insert keeps the size.
     */
    public boolean put(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        if (root == null) {
            root = new Node<>(key);
            return true;
        }
        List<Node<E>> path = new ArrayList<>();
        Node<E> node = root;
        while (true) {
            int compare = key.compareTo(node.key);
            if (compare == 0) {
                return false;
            }
            path.add(node);
            Node<E> next = compare < 0 ? node.left : node.right;
            if (next == null) {
                if (compare < 0) {
                    node.left = new Node<>(key);
                } else {
                    node.right = new Node<>(key);
                }
                for (Node<E> ancestor : path) {
                    ancestor.size++;   // the new key joins every subtree on the path
                }
                return true;
            }
            node = next;
        }
    }

    /** Returns true when key is in the tree. */
    public boolean contains(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        Node<E> node = root;
        while (node != null) {
            int compare = key.compareTo(node.key);
            if (compare == 0) {
                return true;
            }
            node = compare < 0 ? node.left : node.right;
        }
        return false;
    }

    /**
     * Removes key and returns true, or returns false without changing the tree
     * when the key is absent. A leaf is unlinked, a node with one child is
     * replaced by that child, and a node with two children takes the key of its
     * in-order successor, whose node is then unlinked.
     */
    public boolean remove(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        List<Node<E>> path = new ArrayList<>();
        Node<E> node = root;
        while (node != null) {
            int compare = key.compareTo(node.key);
            if (compare == 0) {
                break;
            }
            path.add(node);
            node = compare < 0 ? node.left : node.right;
        }
        if (node == null) {
            return false;
        }
        if (node.left != null && node.right != null) {
            // Two children: copy the successor's key in, then unlink the successor,
            // which has no left child. This keeps the in-order sequence and the
            // subtree sizes around it correct.
            Node<E> successor = node.right;
            List<Node<E>> descent = new ArrayList<>();
            while (successor.left != null) {
                descent.add(successor);
                successor = successor.left;
            }
            node.key = successor.key;
            if (descent.isEmpty()) {
                node.right = successor.right;
            } else {
                descent.get(descent.size() - 1).left = successor.right;
            }
            for (Node<E> ancestor : path) {
                ancestor.size--;
            }
            for (Node<E> below : descent) {
                below.size--;
            }
            node.size--;
        } else {
            // Zero or one child: replace the node with its only child, or with null.
            Node<E> child = node.left != null ? node.left : node.right;
            if (path.isEmpty()) {
                root = child;
            } else {
                Node<E> parent = path.get(path.size() - 1);
                if (parent.left == node) {
                    parent.left = child;
                } else {
                    parent.right = child;
                }
            }
            for (Node<E> ancestor : path) {
                ancestor.size--;
            }
        }
        return true;
    }

    /** Smallest key, or null when the tree is empty. */
    public E min() {
        Node<E> node = root;
        if (node == null) {
            return null;
        }
        while (node.left != null) {
            node = node.left;
        }
        return node.key;
    }

    /** Largest key, or null when the tree is empty. */
    public E max() {
        Node<E> node = root;
        if (node == null) {
            return null;
        }
        while (node.right != null) {
            node = node.right;
        }
        return node.key;
    }

    /** Smallest stored key strictly greater than key, or null when there is none. */
    public E successor(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        E best = null;
        Node<E> node = root;
        while (node != null) {
            if (key.compareTo(node.key) < 0) {
                best = node.key;
                node = node.left;
            } else {
                node = node.right;
            }
        }
        return best;
    }

    /** Largest stored key strictly smaller than key, or null when there is none. */
    public E predecessor(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        E best = null;
        Node<E> node = root;
        while (node != null) {
            if (key.compareTo(node.key) > 0) {
                best = node.key;
                node = node.right;
            } else {
                node = node.left;
            }
        }
        return best;
    }

    /** Largest stored key less than or equal to key, or null when there is none. */
    public E floor(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        E best = null;
        Node<E> node = root;
        while (node != null) {
            if (key.compareTo(node.key) >= 0) {
                best = node.key;
                node = node.right;
            } else {
                node = node.left;
            }
        }
        return best;
    }

    /** Smallest stored key greater than or equal to key, or null when there is none. */
    public E ceiling(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        E best = null;
        Node<E> node = root;
        while (node != null) {
            if (key.compareTo(node.key) <= 0) {
                best = node.key;
                node = node.left;
            } else {
                node = node.right;
            }
        }
        return best;
    }

    /**
     * Number of stored keys strictly less than key. This is the rank-indexed
     * position of key: when key is present, {@code select(rank(key))} returns it.
     */
    public int rank(E key) {
        Objects.requireNonNull(key, "null values are not supported: null reports absence");
        int rank = 0;
        Node<E> node = root;
        while (node != null) {
            int compare = key.compareTo(node.key);
            if (compare < 0) {
                node = node.left;
            } else if (compare > 0) {
                rank += sizeOf(node.left) + 1;
                node = node.right;
            } else {
                return rank + sizeOf(node.left);
            }
        }
        return rank;
    }

    /**
     * The key with exactly k stored keys smaller than it, so select(0) is the
     * minimum and select(size() - 1) is the maximum; null when k is outside
     * {@code 0 .. size() - 1}.
     */
    public E select(int k) {
        if (k < 0 || k >= size()) {
            return null;
        }
        Node<E> node = root;
        int remaining = k;
        while (node != null) {
            int leftSize = sizeOf(node.left);
            if (remaining < leftSize) {
                node = node.left;
            } else if (remaining == leftSize) {
                return node.key;
            } else {
                remaining -= leftSize + 1;
                node = node.right;
            }
        }
        return null;   // unreachable: k was inside 0 .. size - 1
    }

    /** Height in edges: -1 for an empty tree, 0 for a single node. */
    public int height() {
        if (root == null) {
            return -1;
        }
        Deque<Node<E>> level = new ArrayDeque<>();
        level.add(root);
        int height = -1;
        while (!level.isEmpty()) {
            height++;
            for (int remaining = level.size(); remaining > 0; remaining--) {
                Node<E> node = level.remove();
                if (node.left != null) {
                    level.add(node.left);
                }
                if (node.right != null) {
                    level.add(node.right);
                }
            }
        }
        return height;
    }

    /** Number of stored keys. */
    public int size() {
        return sizeOf(root);
    }

    /** Every key in ascending order. */
    public List<E> inOrder() {
        List<E> keys = new ArrayList<>();
        Deque<Node<E>> stack = new ArrayDeque<>();
        Node<E> node = root;
        while (node != null || !stack.isEmpty()) {
            if (node != null) {
                stack.push(node);
                node = node.left;
            } else {
                node = stack.pop();
                keys.add(node.key);
                node = node.right;
            }
        }
        return keys;
    }

    /** Number of keys in a subtree; a null node is the empty subtree. */
    private static int sizeOf(Node<?> node) {
        return node == null ? 0 : node.size;
    }
}
