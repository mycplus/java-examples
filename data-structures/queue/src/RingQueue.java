import java.util.NoSuchElementException;

/**
 * A fixed-capacity FIFO queue in a circular array. The capacity is the number
 * of slots; a count field separates the full state from the empty state.
 * Not thread-safe.
 */
public final class RingQueue<E> {
    private final Object[] items;
    private int head;   // index of the front element
    private int count;  // number of stored elements

    /** Creates a ring with the given number of slots. */
    public RingQueue(int capacity) {
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity must be positive: " + capacity);
        }
        items = new Object[capacity];
    }

    /** Adds value at the tail, and returns false when the ring is full. */
    public boolean push(E value) {
        if (count == items.length) {
            return false;
        }
        items[physical(count)] = value;
        count++;
        return true;
    }

    /** Removes and returns the front element. */
    public E pop() {
        E value = front();
        items[head] = null;   // drop the reference so the GC can reclaim it
        head = (head + 1) % items.length;
        count--;
        return value;
    }

    /** Logical offset to array index, without the int overflow of head + offset. */
    private int physical(int offset) {
        int untilEnd = items.length - head;
        return offset < untilEnd ? head + offset : offset - untilEnd;
    }

    @SuppressWarnings("unchecked")   // only E values are ever stored
    public E front() {
        if (count == 0) {
            throw new NoSuchElementException("pop or front on an empty queue");
        }
        return (E) items[head];
    }

    public boolean isEmpty() {
        return count == 0;
    }

    public boolean isFull() {
        return count == items.length;
    }

    public int size() {
        return count;
    }

    public int capacity() {
        return items.length;
    }
}
