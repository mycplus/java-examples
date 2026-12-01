/*
 * MapCompare.java: compares java.util.TreeMap, whose implementation is a
 * red-black tree, with the article's own red-black tree.
 *
 * Both sides insert the sorted keys 1..N for N = 100, 1,000, 10,000 and 100,000
 * and then look every key up once. The TreeMap side uses a comparator that
 * counts its calls; the article tree counts one comparison per visited node.
 * The table prints the insert comparisons, the lookup comparisons for the N
 * lookups divided by N with two decimals, and the same numbers for the article
 * tree, so the standard container and the explicit implementation are compared
 * from real counts rather than claimed to match.
 *
 * Build: javac --release 17 -Xlint:all -Werror -d build src/*.java
 * Run:   java -cp build MapCompare
 */
import java.util.Comparator;
import java.util.Locale;
import java.util.TreeMap;

public final class MapCompare {
    private static long comparatorCalls;

    private MapCompare() {
    }

    /** The counting comparator TreeMap uses; every call is one key comparison. */
    private static int compareKeys(Integer left, Integer right) {
        comparatorCalls++;
        return Integer.compare(left, right);
    }

    public static void main(String[] args) {
        int[] sizes = {100, 1000, 10000, 100000};
        boolean ok = true;

        System.out.print("TreeMap and the red-black tree, sorted insertion, lookup comparisons\n");
        System.out.print("N        map_build_cmp  map_lookup_cmp  rb_build_cmp  rb_lookup_cmp\n");

        for (int size : sizes) {
            comparatorCalls = 0;
            TreeMap<Integer, Boolean> map = new TreeMap<>(MapCompare::compareKeys);
            for (int key = 1; key <= size; key++) {
                map.put(key, Boolean.TRUE);
            }
            long mapBuild = comparatorCalls;
            for (int key = 1; key <= size; key++) {
                if (!Boolean.TRUE.equals(map.get(key))) {
                    System.err.println("N=" + size + ": TreeMap lost key " + key);
                    ok = false;
                }
            }
            long mapLookupTotal = comparatorCalls - mapBuild;

            RedBlackTree tree = new RedBlackTree();
            for (int key = 1; key <= size; key++) {
                tree.insert(key);
            }
            long rbBuild = tree.comparisons();
            for (int key = 1; key <= size; key++) {
                if (!tree.contains(key)) {
                    System.err.println("N=" + size + ": the red-black tree lost key " + key);
                    ok = false;
                }
            }
            long rbLookupTotal = tree.comparisons() - rbBuild;

            if (map.size() != size || tree.size() != size) {
                System.err.println("N=" + size + ": size mismatch, TreeMap " + map.size()
                        + " and red-black tree " + tree.size());
                ok = false;
            }
            if (!tree.checkProperties().isEmpty()) {
                System.err.println("N=" + size + ": the red-black properties do not hold");
                ok = false;
            }
            if (mapLookupTotal != rbLookupTotal) {
                System.err.println("N=" + size + ": TreeMap looked up in " + mapLookupTotal
                        + " comparisons and the red-black tree in " + rbLookupTotal);
                ok = false;
            }

            System.out.printf(Locale.ROOT, "%-9d%-15d%-16.2f%-14d%.2f\n", size, mapBuild,
                    (double) mapLookupTotal / size, rbBuild, (double) rbLookupTotal / size);
        }
        if (!ok) {
            System.err.println("map comparison: a check failed");
            System.exit(1);
        }
    }
}
