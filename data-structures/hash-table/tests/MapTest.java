import java.util.HashMap;
import java.util.Map;
import java.util.function.IntFunction;
import java.util.function.Supplier;

/** Dependency-free tests: run with {@code java -ea -cp build MapTest}. */
public final class MapTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        if (!ok) {
            System.err.println("CHECK failed: " + what);
            failures++;
        }
    }

    private static long state = 88172645463325252L;

    private static long nextRand() {
        state ^= state << 13;
        state ^= state >>> 7;
        state ^= state << 17;
        return state;
    }

    /** Returns true when both values are missing or hold the same int. */
    private static boolean sameValue(Integer expected, Integer actual) {
        return expected == null ? actual == null : actual != null && expected.intValue() == actual.intValue();
    }

    /** A key with equality on id and one hash code for every instance. */
    private static final class Key {
        private final int id;

        Key(int id) {
            this.id = id;
        }

        @Override
        public int hashCode() {
            return 7;   // every key lands in one bucket or one probe cluster
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Key && ((Key) other).id == id;
        }
    }

    /** The map operations the differential tests compare with java.util.HashMap. */
    private interface IntMap<K> {
        void put(K key, int value);
        Integer get(K key);
        boolean remove(K key);
        boolean contains(K key);
        int size();
        int capacity();
    }

    private static final class ChainIntMap<K> implements IntMap<K> {
        private final ChainMap<K, Integer> map = new ChainMap<>();

        public void put(K key, int value) { map.put(key, value); }
        public Integer get(K key) { return map.get(key); }
        public boolean remove(K key) { return map.remove(key); }
        public boolean contains(K key) { return map.contains(key); }
        public int size() { return map.size(); }
        public int capacity() { return map.capacity(); }
    }

    private static final class OpenIntMap<K> implements IntMap<K> {
        private final OpenMap<K, Integer> map = new OpenMap<>();

        public void put(K key, int value) { map.put(key, value); }
        public Integer get(K key) { return map.get(key); }
        public boolean remove(K key) { return map.remove(key); }
        public boolean contains(K key) { return map.contains(key); }
        public int size() { return map.size(); }
        public int capacity() { return map.capacity(); }
    }

    private static void emptyMaps() {
        IntMap<String> chain = new ChainIntMap<>();
        check(chain.size() == 0, "ChainMap: a new map has size 0");
        check(chain.capacity() == 8, "ChainMap: a new map has capacity 8, got " + chain.capacity());
        check(chain.get("missing") == null, "ChainMap: get on an empty map returns null");
        check(!chain.contains("missing"), "ChainMap: contains on an empty map is false");
        check(!chain.remove("missing"), "ChainMap: remove on an empty map is false");
        check(chain.size() == 0, "ChainMap: a failed removal leaves the map empty");

        IntMap<String> open = new OpenIntMap<>();
        check(open.size() == 0, "OpenMap: a new map has size 0");
        check(open.capacity() == 8, "OpenMap: a new map has capacity 8, got " + open.capacity());
        check(open.get("missing") == null, "OpenMap: get on an empty map returns null");
        check(!open.contains("missing"), "OpenMap: contains on an empty map is false");
        check(!open.remove("missing"), "OpenMap: remove on an empty map is false");
        check(open.size() == 0, "OpenMap: a failed removal leaves the map empty");
    }

    /** Capacity the policy requires after the given number of entries, from the same rule. */
    private static int capacityAfter(int entries) {
        int capacity = 8;
        for (int live = 0; live < entries; live++) {
            if (live + 1 > capacity * 3 / 4) {
                capacity *= 2;
            }
        }
        return capacity;
    }

    /** 97 inserts double the capacity five times to 256; updates never grow the map. */
    private static void growthPolicy(String name, Supplier<IntMap<Integer>> make) {
        IntMap<Integer> map = make.get();
        int resizes = 0;
        int previousCapacity = map.capacity();
        for (int key = 0; key < 97; key++) {
            map.put(key, key);
            check(map.size() == key + 1, name + ": size after insert " + key + ", got " + map.size());
            check(map.capacity() == capacityAfter(key + 1),
                    name + ": capacity after insert " + key + ", got " + map.capacity());
            check(map.size() <= map.capacity() * 3 / 4, name + ": live entries stay at or below 0.75 of capacity");
            if (map.capacity() != previousCapacity) {
                resizes++;
                previousCapacity = map.capacity();
            }
        }
        check(map.capacity() == 256, name + ": 97 entries give capacity 256, got " + map.capacity());
        check(resizes == 5, name + ": five doublings from 8 to 256, got " + resizes);
        for (int key = 0; key < 97; key++) {
            Integer value = map.get(key);
            check(value != null && value == key, name + ": get after growth, key " + key);
        }

        IntMap<Integer> small = make.get();
        for (int key = 0; key < 6; key++) {
            small.put(key, key);
        }
        check(small.capacity() == 8, name + ": six entries fit in capacity 8, got " + small.capacity());
        for (int key = 0; key < 6; key++) {
            small.put(key, key * 10);   // updates only
        }
        check(small.capacity() == 8, name + ": updating six keys does not grow the map");
        check(small.size() == 6, name + ": updating does not change the size");
        check(small.get(3) == 30, name + ": an update replaces the value");
        small.put(6, 6);   // the seventh entry crosses the load factor
        check(small.capacity() == 16, name + ": the seventh entry doubles the capacity, got " + small.capacity());
        check(small.size() == 7, name + ": the seventh entry increments the size");
    }

    /** 100,000 random put, get, remove and contains operations against java.util.HashMap. */
    private static <K> void differential(String name, IntFunction<K> keyAt, int keyCount,
            Supplier<IntMap<K>> make) {
        IntMap<K> map = make.get();
        Map<K, Integer> model = new HashMap<>();
        for (int operation = 0; operation < 100_000; operation++) {
            K key = keyAt.apply((int) Long.remainderUnsigned(nextRand(), keyCount));
            int value = (int) Long.remainderUnsigned(nextRand(), 1_000_000) - 500_000;
            switch ((int) Long.remainderUnsigned(nextRand(), 4)) {
                case 0, 1 -> {   // two puts in four operations, so the table fills and collides
                    map.put(key, value);
                    model.put(key, value);
                    Integer stored = map.get(key);
                    check(stored != null && stored == value, name + ": put at operation " + operation);
                    check(map.contains(key), name + ": contains after put at operation " + operation);
                }
                case 2 -> check(sameValue(model.get(key), map.get(key)),
                        name + ": get at operation " + operation);
                default -> {
                    boolean removed = map.remove(key);
                    Integer previous = model.remove(key);
                    check(removed == (previous != null), name + ": remove at operation " + operation);
                }
            }
            check(map.size() == model.size(), name + ": size at operation " + operation);
            check(map.capacity() * 3 / 4 >= map.size(), name + ": load factor at operation " + operation);
            check((map.capacity() & (map.capacity() - 1)) == 0, name + ": capacity is a power of two");
        }
        check(map.size() == model.size(), name + ": final size");
        for (Map.Entry<K, Integer> entry : model.entrySet()) {
            Integer value = map.get(entry.getKey());
            check(value != null && value.intValue() == entry.getValue().intValue(),
                    name + ": every live key is found at the end");
            check(map.contains(entry.getKey()), name + ": contains every live key at the end");
        }
        for (int index = 0; index < keyCount; index++) {
            K key = keyAt.apply(index);
            if (model.get(key) == null) {
                check(map.get(key) == null, name + ": a removed or absent key is missing at the end");
                check(!map.contains(key), name + ": contains is false for a missing key at the end");
            }
        }
    }

    /** The article's capacity 8 tombstone sequence, reuse of a tombstone and a full table. */
    private static void tombstonesAndReuse() {
        OpenMap<Integer, Integer> map = new OpenMap<>();
        for (int key : new int[] {3, 11, 19, 4, 12}) {
            map.put(key, key);
        }
        check(map.capacity() == 8, "OpenMap tombstones: five keys fit in capacity 8");
        check(map.remove(11), "OpenMap tombstones: remove 11");
        check(map.size() == 4, "OpenMap tombstones: size after removing 11");
        check(map.tombstones() == 1, "OpenMap tombstones: one removal marks one tombstone");
        check(map.get(19).intValue() == 19, "OpenMap tombstones: 19 is found behind the tombstone of 11");
        check(!map.remove(11), "OpenMap tombstones: removing 11 again is false");
        check(map.size() == 4, "OpenMap tombstones: a failed removal leaves the size unchanged");
        check(map.get(4).intValue() == 4 && map.get(12).intValue() == 12,
                "OpenMap tombstones: keys after the tombstone are found");
        check(map.get(27) == null, "OpenMap tombstones: a missing key behind the tombstones");
        check(map.remove(19), "OpenMap tombstones: remove 19");
        check(map.get(4).intValue() == 4, "OpenMap tombstones: 4 is found behind two tombstones");
        map.put(27, 27);
        check(map.size() == 4, "OpenMap tombstones: insert after two removals");
        check(map.tombstones() == 1, "OpenMap tombstones: the insert reused the first tombstone");
        check(map.get(27).intValue() == 27, "OpenMap tombstones: the reused slot holds the new key");
        map.put(19, 19);
        check(map.size() == 5 && map.tombstones() == 0,
                "OpenMap tombstones: the second insert reuses the last tombstone");
        check(map.get(19).intValue() == 19 && map.get(3).intValue() == 3,
                "OpenMap tombstones: all keys are found after the tombstones are gone");

        // Tombstones count toward the threshold: 3 live entries plus 3 tombstones
        // in 8 slots, so the next new key (7 > 6) rebuilds at the same size.
        OpenMap<Integer, Integer> crowded = new OpenMap<>();
        for (int key = 0; key < 6; key++) {
            crowded.put(key, key);
        }
        for (int key = 0; key < 3; key++) {
            check(crowded.remove(key), "OpenMap crowded: remove " + key);
        }
        check(crowded.size() == 3 && crowded.tombstones() == 3, "OpenMap crowded: three live, three tombstones");
        crowded.put(6, 6);
        check(crowded.capacity() == 8, "OpenMap crowded: rebuilt in place, not doubled, got " + crowded.capacity());
        check(crowded.size() == 4 && crowded.tombstones() == 0, "OpenMap crowded: the rebuild dropped the tombstones");
        for (int key = 7; key < 9; key++) {
            crowded.put(key, key);
        }
        check(crowded.size() == 6 && crowded.capacity() == 8, "OpenMap crowded: six live entries at capacity 8");
        crowded.put(9, 9);   // live + 1 = 7 > 6, so this insert doubles the table
        check(crowded.capacity() == 16, "OpenMap crowded: the seventh live entry doubles the capacity");
        for (int key = 3; key < 10; key++) {
            Integer value = crowded.get(key);
            check(value != null && value == key, "OpenMap crowded: get after the rehash, key " + key);
        }
        check(crowded.get(0) == null && crowded.get(2) == null, "OpenMap crowded: removed keys are missing");

        // Removing one key and inserting a different one, 10,000 times at a fixed
        // live count, keeps live entries plus tombstones at or under 3/4.
        OpenMap<Integer, Integer> churn = new OpenMap<>();
        for (int key = 0; key < 5; key++) {
            churn.put(key, key);
        }
        boolean bounded = true;
        for (int key = 5; key < 10005; key++) {
            churn.remove(key - 5);
            churn.put(key, key);
            bounded &= (churn.size() + churn.tombstones()) * 4 <= churn.capacity() * 3;
        }
        check(bounded, "OpenMap churn: live entries plus tombstones stay at or under 3/4");
        check(churn.capacity() == 8 && churn.size() == 5, "OpenMap churn: capacity 8 and five live entries");
        check(churn.get(0) == null && churn.get(10004) == 10004, "OpenMap churn: old key missing, newest key found");
    }

    /** Keys with one hash code stay distinct, updates replace, and unlinking keeps the chain. */
    private static void collisionChains() {
        ChainMap<Key, Integer> chain = new ChainMap<>();
        for (int id = 0; id < 100; id++) {
            chain.put(new Key(id), id);
        }
        check(chain.size() == 100, "ChainMap collisions: size after 100 colliding keys");
        check(chain.capacity() == 256, "ChainMap collisions: capacity 256 after 100 colliding keys");
        for (int id = 0; id < 100; id++) {
            Integer value = chain.get(new Key(id));
            check(value != null && value.intValue() == id, "ChainMap collisions: get key " + id);
        }
        chain.put(new Key(50), 500);
        check(chain.size() == 100, "ChainMap collisions: an equal key replaces its value");
        check(chain.get(new Key(50)).intValue() == 500, "ChainMap collisions: the updated value is visible");
        for (int id = 0; id < 50; id++) {
            check(chain.remove(new Key(id)), "ChainMap collisions: remove key " + id);
        }
        check(chain.size() == 50, "ChainMap collisions: size after removing half");
        for (int id = 0; id < 100; id++) {
            Integer value = chain.get(new Key(id));
            if (id < 50) {
                check(value == null, "ChainMap collisions: removed key " + id + " is missing");
            } else {
                int expected = id == 50 ? 500 : id;
                check(value != null && value.intValue() == expected,
                        "ChainMap collisions: remaining key " + id);
            }
        }
        check(chain.capacity() == 256, "ChainMap collisions: removals do not change the capacity");

        OpenMap<Key, Integer> open = new OpenMap<>();
        for (int id = 0; id < 100; id++) {
            open.put(new Key(id), id);
        }
        check(open.size() == 100, "OpenMap collisions: size after 100 colliding keys");
        check(open.capacity() == 256, "OpenMap collisions: capacity 256 after 100 colliding keys");
        for (int id = 0; id < 100; id++) {
            Integer value = open.get(new Key(id));
            check(value != null && value.intValue() == id, "OpenMap collisions: get key " + id);
        }
        open.put(new Key(50), 500);
        check(open.size() == 100, "OpenMap collisions: an equal key replaces its value");
        for (int id = 0; id < 50; id++) {
            check(open.remove(new Key(id)), "OpenMap collisions: remove key " + id);
        }
        check(open.size() == 50, "OpenMap collisions: size after removing half");
        check(open.tombstones() == 50, "OpenMap collisions: one tombstone per removal");
        for (int id = 0; id < 100; id++) {
            Integer value = open.get(new Key(id));
            if (id < 50) {
                check(value == null, "OpenMap collisions: removed key " + id + " is missing");
            } else {
                int expected = id == 50 ? 500 : id;
                check(value != null && value.intValue() == expected,
                        "OpenMap collisions: remaining key " + id);
            }
        }
        open.put(new Key(1000), 1000);
        check(open.size() == 51 && open.tombstones() == 49,
                "OpenMap collisions: an insert reuses one of the tombstones");
        check(open.get(new Key(51)).intValue() == 51, "OpenMap collisions: a key behind the tombstone is found");
    }

    /** 100,000 remove-and-reinsert cycles at capacity 256, then a rehash that drops every tombstone. */
    private static void tombstoneChurn() {
        OpenMap<Integer, Integer> map = new OpenMap<>();
        Map<Integer, Integer> model = new HashMap<>();
        int resizes = 0;
        int previousCapacity = map.capacity();
        for (int key = 0; key < 97; key++) {
            map.put(key, key);
            model.put(key, key);
            if (map.capacity() != previousCapacity) {
                resizes++;
                previousCapacity = map.capacity();
            }
        }
        check(map.capacity() == 256, "churn: capacity 256 after 97 inserts, got " + map.capacity());
        check(map.size() == 97, "churn: size 97 after the fill");
        check(map.tombstones() == 0, "churn: the fill leaves no tombstones");
        check(resizes == 5, "churn: five doublings while filling to 97 entries, got " + resizes);

        boolean rebuilt = false;
        for (int cycle = 0; cycle < 100_000; cycle++) {
            int removedKey = cycle < 97 ? cycle : 1000 + (cycle - 97);
            int insertedKey = 1000 + cycle;
            boolean removed = map.remove(removedKey);
            Integer modelRemoved = model.remove(removedKey);
            check(removed && modelRemoved != null, "churn: remove a live key at cycle " + cycle);
            map.put(insertedKey, insertedKey);
            model.put(insertedKey, insertedKey);
            Integer stored = map.get(insertedKey);
            check(stored != null && stored.intValue() == insertedKey,
                    "churn: get the key inserted at cycle " + cycle);
            check(map.get(removedKey) == null, "churn: the removed key is missing at cycle " + cycle);
            check(map.size() == 97 && model.size() == 97, "churn: size stays 97 at cycle " + cycle);
            check(map.capacity() == 256, "churn: capacity stays 256 at cycle " + cycle);
            check(map.capacity() * 3 / 4 >= map.size(), "churn: load factor invariant at cycle " + cycle);
            int tombstones = map.tombstones();
            check((map.size() + tombstones) * 4 <= map.capacity() * 3,
                    "churn: live entries plus tombstones stay at or under 3/4 at cycle " + cycle);
            if (cycle > 0 && tombstones == 0) {
                rebuilt = true;   // a same-size rebuild dropped the tombstones
            }
        }
        check(rebuilt, "churn: tombstones trigger a same-size rebuild instead of filling the free slots");
        for (Map.Entry<Integer, Integer> entry : model.entrySet()) {
            Integer value = map.get(entry.getKey());
            check(value != null && value.intValue() == entry.getValue().intValue(),
                    "churn: every live key is found after 100,000 cycles");
        }
        check(map.get(0) == null, "churn: a key removed in the first cycle stays missing");

        // 96 more inserts cross the load factor and rehash the table
        for (int key = 200_000; key < 200_096; key++) {
            map.put(key, key);
            model.put(key, key);
        }
        check(map.size() == 193, "churn: size after the extra inserts");
        check(map.capacity() == 512, "churn: the extra inserts double the capacity to 512, got " + map.capacity());
        check(map.tombstones() == 0, "churn: rehashing drops every tombstone");
        for (Map.Entry<Integer, Integer> entry : model.entrySet()) {
            Integer value = map.get(entry.getKey());
            check(value != null && value.intValue() == entry.getValue().intValue(),
                    "churn: every live key is found after the rehash");
        }
        check(map.get(123_456) == null, "churn: a missing key after the rehash");
    }

    private static void expectNullPointer(Runnable operation, String what) {
        try {
            operation.run();
            check(false, what + ": expected NullPointerException");
        } catch (NullPointerException e) {
            check(e.getMessage() != null && e.getMessage().contains("null"), what + ": exception message");
        }
    }

    /** null keys and null values are rejected because null means missing. */
    private static void nullContract() {
        ChainMap<String, Integer> chain = new ChainMap<>();
        chain.put("a", 1);
        expectNullPointer(() -> chain.put(null, 2), "ChainMap.put(null, 2)");
        expectNullPointer(() -> chain.put("b", null), "ChainMap.put(\"b\", null)");
        expectNullPointer(() -> chain.get(null), "ChainMap.get(null)");
        expectNullPointer(() -> chain.contains(null), "ChainMap.contains(null)");
        expectNullPointer(() -> chain.remove(null), "ChainMap.remove(null)");
        check(chain.size() == 1 && chain.get("a") == 1, "ChainMap: rejected operations leave the map unchanged");

        OpenMap<String, Integer> open = new OpenMap<>();
        open.put("a", 1);
        expectNullPointer(() -> open.put(null, 2), "OpenMap.put(null, 2)");
        expectNullPointer(() -> open.put("b", null), "OpenMap.put(\"b\", null)");
        expectNullPointer(() -> open.get(null), "OpenMap.get(null)");
        expectNullPointer(() -> open.contains(null), "OpenMap.contains(null)");
        expectNullPointer(() -> open.remove(null), "OpenMap.remove(null)");
        check(open.size() == 1 && open.get("a") == 1, "OpenMap: rejected operations leave the map unchanged");
    }

    public static void main(String[] args) {
        emptyMaps();
        growthPolicy("ChainMap", ChainIntMap::new);
        growthPolicy("OpenMap", OpenIntMap::new);
        differential("ChainMap", index -> "key" + index, 500, ChainIntMap::new);
        differential("OpenMap", index -> index * 1000, 500, OpenIntMap::new);
        tombstonesAndReuse();
        collisionChains();
        tombstoneChurn();
        nullContract();
        if (failures != 0) {
            System.err.println(failures + " check(s) failed");
            System.exit(1);
        }
        System.out.println("hash tables: all tests passed");
    }
}
