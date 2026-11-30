import java.util.Objects;

/**
 * A hash map with separate chaining: one singly linked list per bucket.
 *
 * <p>The bucket array starts at 8 and doubles before an insert that would push
 * live entries above three quarters of the capacity; updating an existing key
 * never grows it. Keys are hashed with {@code hashCode} and compared with
 * {@code equals}. Null keys and null values are rejected because
 * {@link #get(Object)} returns null for a missing key.
 *
 * <p>Not thread-safe.
 */
public final class ChainMap<K, V> {
    private static final int INITIAL_CAPACITY = 8;

    private static final class Node<K, V> {
        final K key;
        V value;
        Node<K, V> next;   // the next node in the same bucket, or null at the end

        Node(K key, V value, Node<K, V> next) {
            this.key = key;
            this.value = value;
            this.next = next;
        }
    }

    private Node<K, V>[] buckets = newBuckets(INITIAL_CAPACITY);
    private int size;

    /**
     * Adds key with value, or replaces the value of an existing key. The bucket
     * array doubles when the new entry would push size above (capacity * 3) / 4.
     */
    public void put(K key, V value) {
        Objects.requireNonNull(key, "null keys are not supported");
        Objects.requireNonNull(value, "null values are not supported: get returns null for a missing key");
        int index = indexFor(key, buckets.length);
        for (Node<K, V> node = buckets[index]; node != null; node = node.next) {
            if (key.equals(node.key)) {
                node.value = value;   // an update never grows the table
                return;
            }
        }
        if (size + 1 > buckets.length * 3 / 4) {
            grow();
            index = indexFor(key, buckets.length);
        }
        buckets[index] = new Node<>(key, value, buckets[index]);
        size++;
    }

    /** Returns the value for key, or null when the key is missing. */
    public V get(K key) {
        Objects.requireNonNull(key, "null keys are not supported");
        for (Node<K, V> node = buckets[indexFor(key, buckets.length)]; node != null; node = node.next) {
            if (key.equals(node.key)) {
                return node.value;
            }
        }
        return null;
    }

    /** Removes key, returning true when it was present. */
    public boolean remove(K key) {
        Objects.requireNonNull(key, "null keys are not supported");
        int index = indexFor(key, buckets.length);
        Node<K, V> previous = null;
        for (Node<K, V> node = buckets[index]; node != null; previous = node, node = node.next) {
            if (key.equals(node.key)) {
                if (previous == null) {
                    buckets[index] = node.next;
                } else {
                    previous.next = node.next;
                }
                size--;
                return true;
            }
        }
        return false;
    }

    /** Returns true when key has a value. */
    public boolean contains(K key) {
        Objects.requireNonNull(key, "null keys are not supported");
        for (Node<K, V> node = buckets[indexFor(key, buckets.length)]; node != null; node = node.next) {
            if (key.equals(node.key)) {
                return true;
            }
        }
        return false;
    }

    /** Number of stored entries. */
    public int size() {
        return size;
    }

    /** Number of buckets, always a power of two. */
    public int capacity() {
        return buckets.length;
    }

    private static int indexFor(Object key, int capacity) {
        return key.hashCode() & (capacity - 1);   // capacity is a power of two
    }

    /** Doubles the bucket array and moves every node to its new bucket. */
    private void grow() {
        Node<K, V>[] old = buckets;
        buckets = newBuckets(old.length * 2);
        size = 0;
        for (Node<K, V> head : old) {
            for (Node<K, V> node = head; node != null; node = node.next) {
                int index = indexFor(node.key, buckets.length);
                buckets[index] = new Node<>(node.key, node.value, buckets[index]);
                size++;
            }
        }
    }

    @SuppressWarnings("unchecked")   // the array only ever holds Node<K, V> values
    private static <K, V> Node<K, V>[] newBuckets(int capacity) {
        return (Node<K, V>[]) new Node<?, ?>[capacity];
    }
}
