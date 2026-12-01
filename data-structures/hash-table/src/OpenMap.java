import java.util.Arrays;
import java.util.Objects;

/**
 * A hash map with open addressing: one entry per slot, linear probing, and a
 * tombstone in every slot that a removal frees.
 *
 * <p>The slot array starts at 8 and doubles before an insert that would push
 * live entries above three quarters of the capacity; updating an existing key
 * never grows it. Tombstones count toward the same threshold: when live entries
 * plus tombstones would pass it, the table is rebuilt at the same size, so an
 * empty slot always ends a probe. Rehashing keeps the live entries and drops
 * every tombstone.
 *
 * <p>Keys are hashed with {@code hashCode} and compared with {@code equals}.
 * Null keys and null values are rejected because {@link #get(Object)} returns
 * null for a missing key. Not thread-safe.
 */
public final class OpenMap<K, V> {
    private static final int INITIAL_CAPACITY = 8;

    /** What a slot holds: nothing, a live entry, or a removed entry's marker. */
    private enum State { EMPTY, OCCUPIED, TOMBSTONE }

    private K[] keys = newArray(INITIAL_CAPACITY);
    private V[] values = newArray(INITIAL_CAPACITY);
    private State[] states = emptyStates(INITIAL_CAPACITY);
    private int size;
    private int tombstones;

    /**
     * Adds key with value, or replaces the value of an existing key. The slot
     * array doubles when the new entry would push size above (capacity * 3) / 4.
     */
    public void put(K key, V value) {
        Objects.requireNonNull(key, "null keys are not supported");
        Objects.requireNonNull(value, "null values are not supported: get returns null for a missing key");
        int existing = findSlot(key);
        if (existing >= 0) {
            values[existing] = value;   // an update never grows the table
            return;
        }
        // Tombstones count toward the threshold too: double when the live
        // entries need it, otherwise rebuild at the same size to drop them.
        int limit = states.length * 3 / 4;
        if (size + 1 > limit) {
            rehash(states.length * 2);
        } else if (size + tombstones + 1 > limit) {
            rehash(states.length);
        }
        insert(key, value);
    }

    /** Returns the value for key, or null when the key is missing. */
    public V get(K key) {
        Objects.requireNonNull(key, "null keys are not supported");
        int slot = findSlot(key);
        return slot < 0 ? null : values[slot];
    }

    /** Removes key, returning true when it was present. */
    public boolean remove(K key) {
        Objects.requireNonNull(key, "null keys are not supported");
        int slot = findSlot(key);
        if (slot < 0) {
            return false;
        }
        keys[slot] = null;   // drop the references so the GC can reclaim them
        values[slot] = null;
        states[slot] = State.TOMBSTONE;
        size--;
        tombstones++;
        return true;
    }

    /** Returns true when key has a value. */
    public boolean contains(K key) {
        Objects.requireNonNull(key, "null keys are not supported");
        return findSlot(key) >= 0;
    }

    /** Number of stored entries. */
    public int size() {
        return size;
    }

    /** Number of slots, always a power of two. */
    public int capacity() {
        return states.length;
    }

    /** Number of tombstone slots, used by the tests to check reuse and rehashing. */
    int tombstones() {
        return tombstones;
    }

    /**
     * Returns the slot that holds key, or -1. The scan stops at an empty slot,
     * because an insert never passes one; it is bounded by the capacity so a
     * table with no empty slot and a missing key still ends.
     */
    private int findSlot(K key) {
        int index = key.hashCode() & (states.length - 1);
        for (int step = 0; step < states.length; step++) {
            if (states[index] == State.EMPTY) {
                return -1;
            }
            if (states[index] == State.OCCUPIED && keys[index].equals(key)) {
                return index;
            }
            index = (index + 1) & (states.length - 1);   // wrap modulo the capacity
        }
        return -1;   // every slot was a tombstone or another key
    }

    /** Places a key that is not in the table, reusing the first tombstone on its probe path. */
    private void insert(K key, V value) {
        int index = key.hashCode() & (states.length - 1);
        int target = -1;
        for (int step = 0; step < states.length; step++) {
            if (states[index] != State.OCCUPIED) {
                target = index;   // an empty slot ends the probe, and a tombstone is reused
                break;
            }
            index = (index + 1) & (states.length - 1);
        }
        if (target < 0) {
            throw new IllegalStateException("hash table is full");
        }
        if (states[target] == State.TOMBSTONE) {
            tombstones--;
        }
        keys[target] = key;
        values[target] = value;
        states[target] = State.OCCUPIED;
        size++;
    }

    /** Rebuilds at newCapacity, reinserting the live entries and dropping all tombstones. */
    private void rehash(int newCapacity) {
        K[] oldKeys = keys;
        V[] oldValues = values;
        State[] oldStates = states;
        keys = newArray(newCapacity);
        values = newArray(newCapacity);
        states = emptyStates(newCapacity);
        size = 0;
        tombstones = 0;
        for (int slot = 0; slot < oldStates.length; slot++) {
            if (oldStates[slot] == State.OCCUPIED) {
                insert(oldKeys[slot], oldValues[slot]);   // recompute the index from the key
            }
        }
    }

    private static State[] emptyStates(int capacity) {
        State[] array = new State[capacity];
        Arrays.fill(array, State.EMPTY);
        return array;
    }

    @SuppressWarnings("unchecked")   // the arrays only ever hold K and V values
    private static <T> T[] newArray(int capacity) {
        return (T[]) new Object[capacity];
    }
}
