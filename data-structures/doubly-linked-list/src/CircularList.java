/*
 * CircularList.java: a circular doubly linked list with one sentinel node.
 * Build: javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
 */
import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * A circular doubly linked list of generic values with one sentinel node, O(1)
 * removal through node handles, rotation and forward or reverse walks.
 *
 * <p>The sentinel is never a stored value. When the list is empty its next and
 * prev links point back at the sentinel, so no operation needs a null check for
 * a head or a tail: addFirst, addLast, removeFirst and removeLast each rewrite
 * two pointers and the sentinel links. Otherwise the sentinel sits between the
 * last node and the first node, and both walks stop when they reach it.
 *
 * <p>{@link #find} returns a {@link Node} handle. {@link #removeNode} unlinks
 * that node directly, in constant time and without searching, which is the
 * property a link cache needs. A handle stops being live as soon as its node
 * leaves the list; removeNode returns false for a handle that was already
 * removed, for a null handle and for a handle that belongs to another list.
 * Java has no dangling pointers, so a stale handle is refused instead of being
 * followed into freed memory.
 *
 * <p>The size is maintained by the list and never computed by walking. Values
 * may be null, and find and removeValue compare with Objects.equals. The class
 * is not thread-safe.
 *
 * @param <E> the value type
 */
public final class CircularList<E> {
    /**
     * An opaque handle for one linked node, returned by {@link #find}.
     *
     * <p>The value and the links are private and only the owning list can
     * create a node, so a handle cannot be forged or linked into a ring by
     * hand. The prev and next methods are package-private test hooks: the
     * dependency-free tests walk the ring and check every link.
     */
    public static final class Node<E> {
        private E value;
        private Node<E> prev;
        private Node<E> next;
        private CircularList<E> owner;

        private Node(E value) {
            this.value = value;
        }

        /** The value stored in this node. */
        public E value() {
            return value;
        }

        /** Test hook: the previous link. Package-private, not part of the API. */
        Node<E> prev() {
            return prev;
        }

        /** Test hook: the next link. Package-private, not part of the API. */
        Node<E> next() {
            return next;
        }
    }

    /** The sentinel between the last and the first node, created with the list. */
    private final Node<E> sentinel = new Node<>(null);
    private int size;

    /** Creates an empty list whose sentinel points at itself in both directions. */
    public CircularList() {
        sentinel.next = sentinel;
        sentinel.prev = sentinel;
    }

    /** Inserts value after the sentinel, so it becomes the first value. */
    public void addFirst(E value) {
        linkBetween(sentinel, sentinel.next, value);
    }

    /** Appends value before the sentinel, so it becomes the last value. */
    public void addLast(E value) {
        linkBetween(sentinel.prev, sentinel, value);
    }

    /**
     * The first value.
     *
     * @throws NoSuchElementException when the list is empty
     */
    public E front() {
        if (size == 0) {
            throw new NoSuchElementException("front on an empty list");
        }
        return sentinel.next.value;
    }

    /**
     * The last value.
     *
     * @throws NoSuchElementException when the list is empty
     */
    public E back() {
        if (size == 0) {
            throw new NoSuchElementException("back on an empty list");
        }
        return sentinel.prev.value;
    }

    /**
     * Removes and returns the first value.
     *
     * @throws NoSuchElementException when the list is empty
     */
    public E removeFirst() {
        if (size == 0) {
            throw new NoSuchElementException("removeFirst on an empty list");
        }
        return unlink(sentinel.next);
    }

    /**
     * Removes and returns the last value.
     *
     * @throws NoSuchElementException when the list is empty
     */
    public E removeLast() {
        if (size == 0) {
            throw new NoSuchElementException("removeLast on an empty list");
        }
        return unlink(sentinel.prev);
    }

    /**
     * Returns a live handle for the first node that holds value, or null when
     * no node does. The handle can be passed to {@link #removeNode}.
     */
    public Node<E> find(E value) {
        for (Node<E> node = sentinel.next; node != sentinel; node = node.next) {
            if (Objects.equals(node.value, value)) {
                return node;
            }
        }
        return null;
    }

    /**
     * Inserts newValue before the first node that holds existing, and returns
     * true. Returns false and changes nothing when existing is not present.
     */
    public boolean insertBefore(E existing, E newValue) {
        Node<E> node = find(existing);
        if (node == null) {
            return false;
        }
        linkBetween(node.prev, node, newValue);
        return true;
    }

    /**
     * Inserts newValue after the first node that holds existing, and returns
     * true. Returns false and changes nothing when existing is not present.
     */
    public boolean insertAfter(E existing, E newValue) {
        Node<E> node = find(existing);
        if (node == null) {
            return false;
        }
        linkBetween(node, node.next, newValue);
        return true;
    }

    /**
     * Removes the first node that holds value and returns true, or returns
     * false and changes nothing when no node holds it. A handle for the removed
     * node stops being live.
     */
    public boolean removeValue(E value) {
        Node<E> node = find(value);
        if (node == null) {
            return false;
        }
        unlink(node);
        return true;
    }

    /**
     * Removes a node in constant time through its handle and returns true. The
     * list is not searched. Returns false, without touching any list, when the
     * handle is null, was already removed or belongs to another list.
     */
    public boolean removeNode(Node<E> node) {
        if (node == null || node.owner != this) {
            return false;
        }
        unlink(node);
        return true;
    }

    /**
     * Moves the first k values to the end of the list. The walk to the cut
     * point takes k steps and the relinking rewrites six pointers, so a
     * rotation by one is constant time. k is reduced modulo the size, so 0 and
     * every multiple of the size change nothing.
     *
     * @throws IllegalArgumentException when k is negative
     */
    public void rotateLeft(int k) {
        if (k < 0) {
            throw new IllegalArgumentException("negative rotation: " + k);
        }
        if (size < 2) {
            return;
        }
        int shift = k % size;
        if (shift == 0) {
            return;
        }
        Node<E> oldFirst = sentinel.next;
        Node<E> newFirst = oldFirst;
        for (int step = 0; step < shift; step++) {
            newFirst = newFirst.next;
        }
        Node<E> lastMoved = newFirst.prev;
        Node<E> oldLast = sentinel.prev;
        sentinel.next = newFirst;
        newFirst.prev = sentinel;
        oldLast.next = oldFirst;
        oldFirst.prev = oldLast;
        lastMoved.next = sentinel;
        sentinel.prev = lastMoved;
    }

    /** The number of stored values, maintained by the list. */
    public int size() {
        return size;
    }

    /** True when the list holds no value. */
    public boolean isEmpty() {
        return size == 0;
    }

    /** The values from first to last, following the next links. */
    public List<E> forward() {
        List<E> values = new ArrayList<>(size);
        for (Node<E> node = sentinel.next; node != sentinel; node = node.next) {
            values.add(node.value);
        }
        return values;
    }

    /** The values from last to first, following the prev links. */
    public List<E> reverse() {
        List<E> values = new ArrayList<>(size);
        for (Node<E> node = sentinel.prev; node != sentinel; node = node.prev) {
            values.add(node.value);
        }
        return values;
    }

    /** Removes every node, invalidates every handle and leaves the empty ring. */
    public void clear() {
        Node<E> node = sentinel.next;
        while (node != sentinel) {
            Node<E> next = node.next;
            node.prev = null;
            node.next = null;
            node.owner = null;
            node = next;
        }
        sentinel.next = sentinel;
        sentinel.prev = sentinel;
        size = 0;
    }

    /**
     * Test hook: the sentinel node. Package-private so ListTest, in the same
     * default package, can walk the ring and check every link.
     */
    Node<E> sentinelForTest() {
        return sentinel;
    }

    /** Links a new node between predecessor and successor, both non-null. */
    private void linkBetween(Node<E> predecessor, Node<E> successor, E value) {
        Node<E> node = new Node<>(value);
        node.prev = predecessor;
        node.next = successor;
        predecessor.next = node;
        successor.prev = node;
        node.owner = this;
        size++;
    }

    /** Unlinks a live node and returns its value. */
    private E unlink(Node<E> node) {
        E value = node.value;
        node.prev.next = node.next;
        node.next.prev = node.prev;
        node.prev = null;
        node.next = null;
        node.owner = null;
        size--;
        return value;
    }
}
