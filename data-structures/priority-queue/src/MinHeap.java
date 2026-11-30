import java.util.Arrays;
import java.util.Objects;

/**
 * A minimum-priority queue stored as a binary heap in a 0-based array.
 *
 * <p>A smaller priority is a higher priority, so {@link #peek} and {@link #poll}
 * return the smallest stored priority. The heap is a complete binary tree in an
 * array: the children of slot {@code i} are slots {@code 2 * i + 1} and
 * {@code 2 * i + 2}, and the parent of slot {@code i} is {@code (i - 1) / 2}.
 * A child never has a smaller priority than its parent.
 *
 * <p>{@link #add} returns a stable {@code int} handle for the new element. The
 * handle stays valid until that element is polled and lets
 * {@link #changePriority} move the element to a new priority in either
 * direction without searching the heap. A separate index map from handle to
 * heap slot is updated on every swap, so change of priority costs O(log n)
 * rather than O(n). Handles are never reused: once an element is polled its
 * handle is invalid, and the index map is sized by the number of elements ever
 * added, not by the number still stored.
 *
 * <p>Equal priorities are allowed, but the order among equal priorities is
 * unspecified. {@link #heapify} builds a heap from an existing array in O(n) by
 * repairing the tree bottom up.
 *
 * <p>Not thread-safe. Null arrays are rejected with
 * {@link NullPointerException}.
 */
public final class MinHeap {
    private int[] priorities;      // heap slots, priorities[0] is the minimum
    private int[] handles;         // heap slots, the element handle at each slot
    private int[] slotOfHandle;    // element handle -> heap slot, -1 when not live
    private int size;              // priorities stored
    private int nextHandle;        // handles issued so far, never reused

    /** Creates an empty heap. */
    public MinHeap() {
        priorities = new int[4];
        handles = new int[4];
        slotOfHandle = new int[4];
        Arrays.fill(slotOfHandle, -1);
    }

    /**
     * Builds a heap from a copy of priorities in O(n) by repairing the tree
     * bottom up. The input array is not modified.
     */
    public static MinHeap heapify(int[] priorities) {
        Objects.requireNonNull(priorities, "priorities");
        MinHeap heap = new MinHeap();
        heap.ensureSlotCapacity(priorities.length);
        heap.ensureHandleCapacity(priorities.length);
        System.arraycopy(priorities, 0, heap.priorities, 0, priorities.length);
        for (int slot = 0; slot < priorities.length; slot++) {
            heap.handles[slot] = slot;
            heap.slotOfHandle[slot] = slot;
        }
        heap.nextHandle = priorities.length;
        heap.size = priorities.length;
        for (int slot = priorities.length / 2 - 1; slot >= 0; slot--) {
            heap.siftDown(slot);
        }
        return heap;
    }

    /** Inserts a priority and returns the element's stable handle. */
    public int add(int priority) {
        ensureSlotCapacity(size + 1);
        ensureHandleCapacity(nextHandle + 1);
        int handle = nextHandle++;
        priorities[size] = priority;
        handles[size] = handle;
        slotOfHandle[handle] = size;
        size++;
        siftUp(size - 1);
        return handle;
    }

    /** The smallest priority, or {@link IllegalStateException} when empty. */
    public int peek() {
        if (size == 0) {
            throw new IllegalStateException("peek from an empty heap");
        }
        return priorities[0];
    }

    /** Removes and returns the smallest priority, or {@link IllegalStateException} when empty. */
    public int poll() {
        if (size == 0) {
            throw new IllegalStateException("poll from an empty heap");
        }
        int minimum = priorities[0];
        slotOfHandle[handles[0]] = -1;   // the popped element's handle stops being valid
        size--;
        if (size > 0) {
            priorities[0] = priorities[size];
            handles[0] = handles[size];
            slotOfHandle[handles[0]] = 0;
            siftDown(0);
        }
        return minimum;
    }

    /**
     * Moves the element with this handle to a new priority, in either
     * direction, and returns true. Returns false for a handle that is not
     * live, including a handle whose element was already polled.
     */
    public boolean changePriority(int handle, int priority) {
        if (handle < 0 || handle >= slotOfHandle.length) {
            return false;
        }
        int slot = slotOfHandle[handle];
        if (slot < 0) {
            return false;
        }
        int previous = priorities[slot];
        priorities[slot] = priority;
        if (priority < previous) {
            siftUp(slot);
        } else if (priority > previous) {
            siftDown(slot);
        }
        return true;
    }

    /** Number of stored priorities. */
    public int size() {
        return size;
    }

    /** True when nothing is stored. */
    public boolean isEmpty() {
        return size == 0;
    }

    /** Moves a smaller priority up until the parent is not larger. */
    private void siftUp(int slot) {
        while (slot > 0) {
            int parent = (slot - 1) / 2;
            if (priorities[slot] >= priorities[parent]) {
                return;
            }
            swap(slot, parent);
            slot = parent;
        }
    }

    /** Moves a larger priority down until neither child is smaller. */
    private void siftDown(int slot) {
        while (true) {
            int left = 2 * slot + 1;
            if (left >= size) {
                return;
            }
            int smallest = left;
            int right = left + 1;
            if (right < size && priorities[right] < priorities[left]) {
                smallest = right;
            }
            if (priorities[smallest] >= priorities[slot]) {
                return;
            }
            swap(slot, smallest);
            slot = smallest;
        }
    }

    /** Swaps two heap slots and keeps the index map pointing at them. */
    private void swap(int first, int second) {
        int priority = priorities[first];
        priorities[first] = priorities[second];
        priorities[second] = priority;
        int handle = handles[first];
        handles[first] = handles[second];
        handles[second] = handle;
        slotOfHandle[handles[first]] = first;
        slotOfHandle[handles[second]] = second;
    }

    /** Grows the priority and handle arrays so they can hold at least needed slots. */
    private void ensureSlotCapacity(int needed) {
        if (needed <= priorities.length) {
            return;
        }
        int capacity = Math.max(needed, priorities.length * 2);
        priorities = Arrays.copyOf(priorities, capacity);
        handles = Arrays.copyOf(handles, capacity);
    }

    /** Grows the index map so it can hold handle ids below needed, filling new entries with -1. */
    private void ensureHandleCapacity(int needed) {
        if (needed <= slotOfHandle.length) {
            return;
        }
        int oldLength = slotOfHandle.length;
        int capacity = Math.max(needed, oldLength * 2);
        slotOfHandle = Arrays.copyOf(slotOfHandle, capacity);
        Arrays.fill(slotOfHandle, oldLength, capacity, -1);
    }
}
