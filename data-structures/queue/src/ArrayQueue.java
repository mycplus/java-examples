import java.util.NoSuchElementException;

/**
 * A growable FIFO queue in a circular array: a head index plus a count,
 * with the array doubled when it fills. Not thread-safe.
 */
public final class ArrayQueue<E> {
    private static final int INITIAL_CAPACITY = 8;
    // OpenJDK's conservative "soft maximum" array length: HotSpot can refuse
    // arrays closer to Integer.MAX_VALUE even when heap is available.
    private static final int MAX_CAPACITY = Integer.MAX_VALUE - 8;

    private Object[] items = new Object[INITIAL_CAPACITY];
    private int head;   // index of the front element
    private int count;  // number of stored elements

    /** Adds value at the tail. The array grows when it is full. */
    public void push(E value) {
        if (count == items.length) {
            grow();
        }
        items[(head + count) % items.length] = value;
        count++;
    }

    /** Removes and returns the front element. */
    public E pop() {
        E value = front();
        items[head] = null;   // drop the reference so the GC can reclaim it
        head = (head + 1) % items.length;
        count--;
        return value;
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

    public int size() {
        return count;
    }

    /** Doubles the array and copies the two wrapped runs into one run from index 0. */
    private void grow() {
        if (items.length == MAX_CAPACITY) {
            throw new IllegalStateException("queue is full");
        }
        int newLength = (int) Math.min(2L * items.length, MAX_CAPACITY);
        Object[] bigger = new Object[newLength];
        for (int i = 0; i < count; i++) {
            bigger[i] = items[(head + i) % items.length];
        }
        items = bigger;
        head = 0;
    }
}
