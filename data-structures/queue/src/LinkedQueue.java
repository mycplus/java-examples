import java.util.NoSuchElementException;

/**
 * A FIFO queue built on a singly linked list with head and tail pointers,
 * so push and pop are both constant time. Not thread-safe.
 */
public final class LinkedQueue<E> {
    private static final class Node<E> {
        final E value;
        Node<E> next;   // the node behind this one, or null at the tail

        Node(E value, Node<E> next) {
            this.value = value;
            this.next = next;
        }
    }

    private Node<E> head;   // the node pop() returns
    private Node<E> tail;   // the node push() extends
    private int size;

    /** Adds value at the tail. */
    public void push(E value) {
        Node<E> node = new Node<>(value, null);
        if (tail == null) {
            head = node;
        } else {
            tail.next = node;
        }
        tail = node;
        size++;
    }

    /** Removes and returns the front element. */
    public E pop() {
        E value = front();
        head = head.next;
        if (head == null) {
            tail = null;
        }
        size--;
        return value;
    }

    public E front() {
        if (head == null) {
            throw new NoSuchElementException("pop or front on an empty queue");
        }
        return head.value;
    }

    public boolean isEmpty() {
        return head == null;
    }

    public int size() {
        return size;
    }
}
