import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * Dependency-free tests: run with {@code java -ea -cp build BstTest}.
 *
 * <p>The ordered operations are compared against a sorted {@link ArrayList}
 * model, and the private node class is read through reflection so the stored
 * subtree sizes can be checked without adding test-only API to the article's
 * class.
 */
public final class BstTest {
    private static int failures;
    private static long checks;
    private static long state = 88172645463325252L;

    private BstTest() {
    }

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) {
            System.err.println("CHECK failed: " + what);
            failures++;
        }
    }

    private static long nextRand() {
        state ^= state << 13;
        state ^= state >>> 7;
        state ^= state << 17;
        return state;
    }

    /** Uniform int in {@code 0 .. bound - 1}. */
    private static int nextInt(int bound) {
        return (int) Long.remainderUnsigned(nextRand(), bound);
    }

    private static void checkInteger(Integer actual, int expected, String what) {
        check(actual != null && actual.intValue() == expected, what + ", got " + actual);
    }

    private static void checkSame(Integer actual, Integer expected, String what) {
        check(expected == null ? actual == null : actual != null && expected.intValue() == actual.intValue(),
                what + ", got " + actual);
    }

    // ---------------------------------------------------------------- the model

    /** First index whose key is not less than key, in a sorted list. */
    private static int lowerBound(List<Integer> keys, int key) {
        int low = 0;
        int high = keys.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (keys.get(middle).intValue() < key) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    /** First index whose key is greater than key, in a sorted list. */
    private static int upperBound(List<Integer> keys, int key) {
        int low = 0;
        int high = keys.size();
        while (low < high) {
            int middle = (low + high) >>> 1;
            if (keys.get(middle).intValue() <= key) {
                low = middle + 1;
            } else {
                high = middle;
            }
        }
        return low;
    }

    private static boolean modelInsert(List<Integer> keys, int key) {
        int at = lowerBound(keys, key);
        if (at < keys.size() && keys.get(at).intValue() == key) {
            return false;
        }
        keys.add(at, key);
        return true;
    }

    private static boolean modelRemove(List<Integer> keys, int key) {
        int at = lowerBound(keys, key);
        if (at < keys.size() && keys.get(at).intValue() == key) {
            keys.remove(at);
            return true;
        }
        return false;
    }

    private static boolean modelContains(List<Integer> keys, int key) {
        int at = lowerBound(keys, key);
        return at < keys.size() && keys.get(at).intValue() == key;
    }

    // --------------------------------------------------- the augmented node walk

    private static final Field ROOT;
    private static final Field LEFT;
    private static final Field RIGHT;
    private static final Field SIZE;

    static {
        try {
            Class<?> nodeClass = Class.forName(BinarySearchTree.class.getName() + "$Node");
            ROOT = accessible(BinarySearchTree.class, "root");
            LEFT = accessible(nodeClass, "left");
            RIGHT = accessible(nodeClass, "right");
            SIZE = accessible(nodeClass, "size");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("BinarySearchTree.Node is missing", e);
        }
    }

    private static Field accessible(Class<?> owner, String name) {
        try {
            Field field = owner.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException(owner.getName() + "." + name + " is missing", e);
        }
    }

    private static Object read(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /**
     * Walks the real nodes and returns {subtree size, height in edges}, checking
     * every stored subtree size on the way. Called on random trees only, whose
     * height is far below the default stack size.
     */
    private static int[] verifyNode(Object node, String where) {
        if (node == null) {
            return new int[] {0, -1};
        }
        int[] left = verifyNode(read(LEFT, node), where);
        int[] right = verifyNode(read(RIGHT, node), where);
        int expected = left[0] + right[0] + 1;
        int stored = (Integer) read(SIZE, node);
        check(stored == expected, where + ": stored subtree size " + stored + " should be " + expected);
        return new int[] {expected, Math.max(left[1], right[1]) + 1};
    }

    /** Compares order, stored sizes, height, rank and select with the sorted model. */
    private static void verifyTree(BinarySearchTree<Integer> tree, List<Integer> model, String where) {
        check(tree.size() == model.size(), where + ": size " + tree.size() + " should be " + model.size());
        check(tree.inOrder().equals(model), where + ": in-order output differs from the model");
        int[] root = verifyNode(read(ROOT, tree), where);
        check(root[0] == tree.size(), where + ": node count " + root[0] + " should be " + tree.size());
        check(root[1] == tree.height(), where + ": height " + tree.height() + " should be " + root[1]);
        for (int index = 0; index < model.size(); index++) {
            int key = model.get(index);
            check(tree.rank(key) == index, where + ": rank(" + key + ") should be " + index);
            Integer selected = tree.select(index);
            check(selected != null && selected.intValue() == key,
                    where + ": select(" + index + ") should be " + key + ", got " + selected);
        }
    }

    private static void expectNullPointer(Runnable operation, String what) {
        try {
            operation.run();
            check(false, what + ": expected NullPointerException");
        } catch (NullPointerException e) {
            check(e.getMessage() != null && e.getMessage().contains("null"), what + ": message names null");
        }
    }

    // ------------------------------------------------------------------ scenarios

    /** Every fact printed by BstDemo, plus the augmented sizes of its final tree. */
    private static void demoContract() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        for (int key : new int[] {50, 30, 70, 20, 40, 60, 80, 25}) {
            check(tree.put(key), "demo: insert " + key);
        }
        check(tree.size() == 8 && tree.height() == 3,
                "demo: size 8 and height 3, got " + tree.size() + " and " + tree.height());
        checkInteger(tree.min(), 20, "demo: min");
        checkInteger(tree.max(), 80, "demo: max");
        check(tree.contains(40), "demo: contains 40");
        check(!tree.contains(45), "demo: contains 45");
        checkInteger(tree.floor(45), 40, "demo: floor 45");
        checkInteger(tree.ceiling(45), 50, "demo: ceiling 45");
        check(tree.rank(40) == 3, "demo: rank 40, got " + tree.rank(40));
        checkInteger(tree.select(3), 40, "demo: select 3");
        check(tree.inOrder().equals(List.of(20, 25, 30, 40, 50, 60, 70, 80)), "demo: in-order output");
        checkInteger(tree.successor(40), 50, "demo: successor 40");
        checkInteger(tree.predecessor(40), 30, "demo: predecessor 40");
        verifyTree(tree, List.of(20, 25, 30, 40, 50, 60, 70, 80), "demo tree");

        check(tree.remove(20), "demo: delete 20, a node with one child");
        check(tree.size() == 7 && tree.height() == 2,
                "demo: size 7 and height 2 after deleting 20, got " + tree.size() + " and " + tree.height());
        check(tree.inOrder().equals(List.of(25, 30, 40, 50, 60, 70, 80)), "demo: in-order after deleting 20");
        check(tree.remove(25), "demo: delete 25, a leaf");
        check(tree.size() == 6 && tree.height() == 2,
                "demo: size 6 and height 2 after deleting 25, got " + tree.size() + " and " + tree.height());
        check(tree.inOrder().equals(List.of(30, 40, 50, 60, 70, 80)), "demo: in-order after deleting 25");
        check(tree.remove(50), "demo: delete 50, a node with two children");
        check(tree.size() == 5 && tree.height() == 2,
                "demo: size 5 and height 2 after deleting 50, got " + tree.size() + " and " + tree.height());
        check(tree.inOrder().equals(List.of(30, 40, 60, 70, 80)), "demo: in-order after deleting 50");
        checkInteger(tree.successor(40), 60, "demo: the two-child delete used the in-order successor");
        check(!tree.put(60), "demo: the second insert of 60 is a duplicate");
        check(tree.size() == 5, "demo: a duplicate insert leaves the size at 5");
        verifyTree(tree, List.of(30, 40, 60, 70, 80), "demo tree after the deletes");
        check(!tree.remove(55), "demo: removing an absent key is false");
        check(tree.size() == 5, "demo: a failed removal leaves the size at 5");
    }

    /** Empty tree behaviour, then the first key and its duplicate. */
    private static void emptyTree() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        check(tree.size() == 0, "empty: size 0");
        check(tree.height() == -1, "empty: height -1");
        check(tree.min() == null, "empty: min is absent");
        check(tree.max() == null, "empty: max is absent");
        check(tree.successor(5) == null, "empty: successor is absent");
        check(tree.predecessor(5) == null, "empty: predecessor is absent");
        check(tree.floor(5) == null, "empty: floor is absent");
        check(tree.ceiling(5) == null, "empty: ceiling is absent");
        check(tree.rank(5) == 0, "empty: rank is 0, got " + tree.rank(5));
        check(tree.select(-1) == null, "empty: select(-1) is absent");
        check(tree.select(0) == null, "empty: select(0) is absent");
        check(tree.select(1) == null, "empty: select(1) is absent");
        check(!tree.contains(5), "empty: contains is false");
        check(!tree.remove(5), "empty: remove is false");
        check(tree.inOrder().isEmpty(), "empty: in-order is empty");
        verifyTree(tree, List.of(), "empty tree");

        check(tree.put(5), "empty: insert 5");
        check(tree.size() == 1 && tree.height() == 0, "empty: one node has size 1 and height 0");
        check(!tree.put(5), "empty: the duplicate insert returns false");
        check(tree.size() == 1, "empty: the duplicate insert leaves the size at 1");
        checkInteger(tree.select(0), 5, "empty: select(0) is the only key");
        check(tree.select(1) == null, "empty: select(1) is absent");
        check(tree.remove(5), "empty: remove the only key");
        check(tree.size() == 0 && tree.height() == -1, "empty: removing the last key empties the tree");
    }

    /** The three delete cases, including a successor that is not the right child. */
    private static void deleteCases() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        for (int key : new int[] {50, 30, 70, 20, 40, 60, 80, 25}) {
            check(tree.put(key), "delete cases: insert " + key);
        }
        check(tree.remove(50), "delete cases: remove the root, which has two children");
        check(tree.inOrder().equals(List.of(20, 25, 30, 40, 60, 70, 80)), "delete cases: in-order after the root delete");
        checkInteger(tree.min(), 20, "delete cases: min after the root delete");
        checkInteger(tree.max(), 80, "delete cases: max after the root delete");
        check(tree.height() == 3, "delete cases: height after the root delete, got " + tree.height());
        verifyTree(tree, List.of(20, 25, 30, 40, 60, 70, 80), "delete cases: after the root delete");

        BinarySearchTree<Integer> successorBelow = new BinarySearchTree<>();
        for (int key : new int[] {50, 30, 70, 20, 40, 60, 80, 65}) {
            check(successorBelow.put(key), "delete cases: insert " + key + " for the nested successor tree");
        }
        check(successorBelow.height() == 3, "delete cases: nested tree height, got " + successorBelow.height());
        check(successorBelow.remove(70), "delete cases: remove 70, whose successor 65 is below its right child");
        check(successorBelow.inOrder().equals(List.of(20, 30, 40, 50, 60, 65, 80)),
                "delete cases: in-order after the nested delete");
        checkInteger(successorBelow.select(5), 65, "delete cases: select after the nested delete");
        checkInteger(successorBelow.successor(60), 65, "delete cases: successor after the nested delete");
        verifyTree(successorBelow, List.of(20, 30, 40, 50, 60, 65, 80), "delete cases: nested successor tree");

        BinarySearchTree<Integer> rootOneChild = new BinarySearchTree<>();
        check(rootOneChild.put(5) && rootOneChild.put(3), "delete cases: build a two-node tree");
        check(rootOneChild.remove(5), "delete cases: remove the root of a two-node tree");
        check(rootOneChild.size() == 1 && rootOneChild.height() == 0, "delete cases: the child becomes the root");
        checkInteger(rootOneChild.min(), 3, "delete cases: the remaining key is 3");

        BinarySearchTree<Integer> rootLeaf = new BinarySearchTree<>();
        check(rootLeaf.put(7), "delete cases: build a one-node tree");
        check(rootLeaf.remove(7), "delete cases: remove the only node");
        check(rootLeaf.size() == 0 && rootLeaf.height() == -1, "delete cases: a one-node tree empties");
    }

    /** rank below and above the key range, select outside it, and absent-key lookups. */
    private static void rankSelectBoundaries() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        for (int key : new int[] {10, 20, 30}) {
            check(tree.put(key), "boundaries: insert " + key);
        }
        check(tree.rank(0) == 0, "boundaries: rank below the minimum, got " + tree.rank(0));
        check(tree.rank(10) == 0, "boundaries: rank of the minimum, got " + tree.rank(10));
        check(tree.rank(15) == 1, "boundaries: rank of an absent key, got " + tree.rank(15));
        check(tree.rank(20) == 1, "boundaries: rank of the middle key, got " + tree.rank(20));
        check(tree.rank(25) == 2, "boundaries: rank above the middle key, got " + tree.rank(25));
        check(tree.rank(30) == 2, "boundaries: rank of the maximum, got " + tree.rank(30));
        check(tree.rank(31) == 3, "boundaries: rank above the maximum, got " + tree.rank(31));

        check(tree.select(-1) == null, "boundaries: select(-1) is absent");
        check(tree.select(-1_000) == null, "boundaries: select far below the range is absent");
        checkInteger(tree.select(0), 10, "boundaries: select(0) is the minimum");
        checkInteger(tree.select(1), 20, "boundaries: select(1) is the middle key");
        checkInteger(tree.select(2), 30, "boundaries: select(2) is the maximum");
        check(tree.select(3) == null, "boundaries: select(size) is absent");
        check(tree.select(1_000) == null, "boundaries: select far above the range is absent");
        for (int k = 0; k < 3; k++) {
            check(tree.rank(tree.select(k)) == k, "boundaries: rank(select(" + k + ")) is " + k);
        }

        checkInteger(tree.successor(5), 10, "boundaries: successor below the minimum");
        checkInteger(tree.successor(10), 20, "boundaries: successor of the minimum");
        checkInteger(tree.successor(15), 20, "boundaries: successor of an absent key");
        checkInteger(tree.successor(25), 30, "boundaries: successor of an absent key below the maximum");
        check(tree.successor(30) == null, "boundaries: successor of the maximum is absent");
        check(tree.successor(35) == null, "boundaries: successor above the maximum is absent");
        check(tree.predecessor(5) == null, "boundaries: predecessor below the minimum is absent");
        check(tree.predecessor(10) == null, "boundaries: predecessor of the minimum is absent");
        checkInteger(tree.predecessor(15), 10, "boundaries: predecessor of an absent key");
        checkInteger(tree.predecessor(25), 20, "boundaries: predecessor of an absent key above the middle");
        checkInteger(tree.predecessor(30), 20, "boundaries: predecessor of the maximum");
        checkInteger(tree.predecessor(35), 30, "boundaries: predecessor above the maximum");
        check(tree.floor(5) == null, "boundaries: floor below the minimum is absent");
        checkInteger(tree.floor(10), 10, "boundaries: floor of a present key is itself");
        checkInteger(tree.floor(15), 10, "boundaries: floor of an absent key");
        checkInteger(tree.floor(19), 10, "boundaries: floor of a value just below a key");
        checkInteger(tree.floor(30), 30, "boundaries: floor of the maximum");
        checkInteger(tree.floor(35), 30, "boundaries: floor above the maximum");
        checkInteger(tree.ceiling(5), 10, "boundaries: ceiling below the minimum");
        checkInteger(tree.ceiling(10), 10, "boundaries: ceiling of a present key is itself");
        checkInteger(tree.ceiling(11), 20, "boundaries: ceiling of an absent key");
        checkInteger(tree.ceiling(30), 30, "boundaries: ceiling of the maximum");
        check(tree.ceiling(35) == null, "boundaries: ceiling above the maximum is absent");
    }

    /** Integer.MIN_VALUE and Integer.MAX_VALUE through every operation. */
    private static void intExtremes() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        check(tree.put(Integer.MIN_VALUE), "extremes: insert MIN_VALUE");
        check(tree.put(Integer.MAX_VALUE), "extremes: insert MAX_VALUE");
        check(tree.put(0), "extremes: insert 0");
        check(!tree.put(0), "extremes: the duplicate insert of 0 returns false");
        check(tree.size() == 3 && tree.height() == 2,
                "extremes: size 3 and height 2, got " + tree.size() + " and " + tree.height());
        checkInteger(tree.min(), Integer.MIN_VALUE, "extremes: min");
        checkInteger(tree.max(), Integer.MAX_VALUE, "extremes: max");
        check(tree.contains(Integer.MIN_VALUE) && tree.contains(Integer.MAX_VALUE) && tree.contains(0),
                "extremes: all three keys are present");
        checkInteger(tree.successor(Integer.MIN_VALUE), 0, "extremes: successor of MIN_VALUE");
        checkInteger(tree.successor(0), Integer.MAX_VALUE, "extremes: successor of 0");
        check(tree.successor(Integer.MAX_VALUE) == null, "extremes: successor of MAX_VALUE is absent");
        check(tree.predecessor(Integer.MIN_VALUE) == null, "extremes: predecessor of MIN_VALUE is absent");
        checkInteger(tree.predecessor(Integer.MAX_VALUE), 0, "extremes: predecessor of MAX_VALUE");
        checkInteger(tree.floor(Integer.MIN_VALUE), Integer.MIN_VALUE, "extremes: floor of MIN_VALUE");
        checkInteger(tree.floor(-1), Integer.MIN_VALUE, "extremes: floor of -1");
        checkInteger(tree.ceiling(1), Integer.MAX_VALUE, "extremes: ceiling of 1");
        checkInteger(tree.ceiling(Integer.MAX_VALUE), Integer.MAX_VALUE, "extremes: ceiling of MAX_VALUE");
        checkInteger(tree.floor(Integer.MAX_VALUE), Integer.MAX_VALUE, "extremes: floor of MAX_VALUE");
        checkInteger(tree.ceiling(Integer.MIN_VALUE), Integer.MIN_VALUE, "extremes: ceiling of MIN_VALUE");
        check(tree.rank(Integer.MIN_VALUE) == 0, "extremes: rank of MIN_VALUE, got " + tree.rank(Integer.MIN_VALUE));
        check(tree.rank(-1) == 1, "extremes: rank of -1, got " + tree.rank(-1));
        check(tree.rank(1) == 2, "extremes: rank of 1, got " + tree.rank(1));
        check(tree.rank(Integer.MAX_VALUE) == 2,
                "extremes: rank of MAX_VALUE, got " + tree.rank(Integer.MAX_VALUE));
        checkInteger(tree.select(0), Integer.MIN_VALUE, "extremes: select(0)");
        checkInteger(tree.select(1), 0, "extremes: select(1)");
        checkInteger(tree.select(2), Integer.MAX_VALUE, "extremes: select(2)");
        check(tree.select(3) == null, "extremes: select(3) is absent");
        verifyTree(tree, List.of(Integer.MIN_VALUE, 0, Integer.MAX_VALUE), "extremes");

        check(tree.remove(Integer.MIN_VALUE), "extremes: remove MIN_VALUE");
        checkInteger(tree.min(), 0, "extremes: min after removing MIN_VALUE");
        check(tree.remove(Integer.MAX_VALUE), "extremes: remove MAX_VALUE");
        checkInteger(tree.max(), 0, "extremes: max after removing MAX_VALUE");
        check(tree.remove(0), "extremes: remove 0");
        check(tree.size() == 0 && tree.height() == -1, "extremes: every key is gone");
    }

    /** The class is generic over any naturally ordered type. */
    private static void stringsAndGenerics() {
        BinarySearchTree<String> words = new BinarySearchTree<>();
        for (String word : new String[] {"pear", "apple", "fig", "kiwi"}) {
            check(words.put(word), "strings: insert " + word);
        }
        check(!words.put("fig"), "strings: the duplicate insert returns false");
        check(words.size() == 4 && words.height() == 3,
                "strings: size 4 and height 3, got " + words.size() + " and " + words.height());
        check(words.inOrder().equals(List.of("apple", "fig", "kiwi", "pear")), "strings: in-order output");
        check("apple".equals(words.min()), "strings: min");
        check("pear".equals(words.max()), "strings: max");
        check("kiwi".equals(words.successor("fig")), "strings: successor");
        check("fig".equals(words.predecessor("kiwi")), "strings: predecessor");
        check("kiwi".equals(words.floor("m")), "strings: floor");
        check("pear".equals(words.ceiling("m")), "strings: ceiling");
        check(words.rank("kiwi") == 2, "strings: rank");
        check("kiwi".equals(words.select(2)), "strings: select");
        check(words.remove("fig"), "strings: remove");
        check(words.inOrder().equals(List.of("apple", "kiwi", "pear")), "strings: in-order after the removal");
    }

    /** A sorted insertion order keeps every node on the right, so the tree degenerates. */
    private static void sortedChain() {
        final int count = 10_000;
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        for (int key = 0; key < count; key++) {
            check(tree.put(key), "sorted chain: insert " + key);
        }
        check(tree.size() == count, "sorted chain: size " + tree.size());
        check(tree.height() == count - 1, "sorted chain: height, got " + tree.height());
        checkInteger(tree.min(), 0, "sorted chain: min");
        checkInteger(tree.max(), count - 1, "sorted chain: max");
        check(tree.rank(count / 2) == count / 2, "sorted chain: rank of the middle key");
        checkInteger(tree.select(count / 2), count / 2, "sorted chain: select of the middle key");
        checkInteger(tree.successor(count / 2), count / 2 + 1, "sorted chain: successor of the middle key");
        checkInteger(tree.predecessor(count / 2), count / 2 - 1, "sorted chain: predecessor of the middle key");
        check(tree.inOrder().size() == count, "sorted chain: in-order visits every key");
        check(tree.contains(count / 3), "sorted chain: contains");
        check(tree.remove(count - 1), "sorted chain: remove the largest leaf");
        check(tree.height() == count - 2, "sorted chain: height after removing the largest leaf, got " + tree.height());
        check(tree.remove(0), "sorted chain: remove the smallest leaf");
        check(tree.height() == count - 3, "sorted chain: height after removing the smallest leaf, got " + tree.height());
        check(tree.size() == count - 2, "sorted chain: size after both removals");
        checkInteger(tree.min(), 1, "sorted chain: min after both removals");
        checkInteger(tree.max(), count - 2, "sorted chain: max after both removals");
    }

    /** 100,000 mixed operations against the sorted ArrayList model, with churn and size checks. */
    private static void differential() {
        final int keyCount = 4_000;
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        List<Integer> model = new ArrayList<>();
        for (int operation = 0; operation < 100_000; operation++) {
            int key = nextInt(keyCount) * 3 - 6_000;
            switch (nextInt(13)) {
                case 0, 1 -> {
                    check(tree.put(key) == modelInsert(model, key), "differential: put at operation " + operation);
                    check(tree.contains(key), "differential: contains after a put at operation " + operation);
                }
                case 2, 3 -> check(tree.remove(key) == modelRemove(model, key),
                        "differential: remove at operation " + operation);
                case 4 -> check(tree.contains(key) == modelContains(model, key),
                        "differential: contains at operation " + operation);
                case 5 -> checkSame(tree.min(), model.isEmpty() ? null : model.get(0),
                        "differential: min at operation " + operation);
                case 6 -> checkSame(tree.max(), model.isEmpty() ? null : model.get(model.size() - 1),
                        "differential: max at operation " + operation);
                case 7 -> {
                    int at = upperBound(model, key);
                    checkSame(tree.successor(key), at < model.size() ? model.get(at) : null,
                            "differential: successor at operation " + operation);
                }
                case 8 -> {
                    int at = lowerBound(model, key);
                    checkSame(tree.predecessor(key), at > 0 ? model.get(at - 1) : null,
                            "differential: predecessor at operation " + operation);
                }
                case 9 -> {
                    int at = upperBound(model, key);
                    checkSame(tree.floor(key), at > 0 ? model.get(at - 1) : null,
                            "differential: floor at operation " + operation);
                }
                case 10 -> {
                    int at = lowerBound(model, key);
                    checkSame(tree.ceiling(key), at < model.size() ? model.get(at) : null,
                            "differential: ceiling at operation " + operation);
                }
                case 11 -> check(tree.rank(key) == lowerBound(model, key),
                        "differential: rank at operation " + operation);
                default -> {
                    int k = nextInt(model.size() + 1);
                    checkSame(tree.select(k), k < model.size() ? model.get(k) : null,
                            "differential: select(" + k + ") at operation " + operation);
                }
            }
            if (operation % 97 == 0 && !model.isEmpty()) {
                int present = model.get(nextInt(model.size()));
                check(tree.remove(present) && modelRemove(model, present),
                        "differential: churn remove at operation " + operation);
                check(tree.put(present) && modelInsert(model, present),
                        "differential: churn reinsert at operation " + operation);
            }
            check(tree.size() == model.size(), "differential: size at operation " + operation);
            if (operation % 1_000 == 0) {
                verifyTree(tree, model, "differential at operation " + operation);
            }
        }
        verifyTree(tree, model, "differential at the end");
    }

    /** 100,000 cycles that keep 500 keys live, one removal and one insertion each. */
    private static void churn() {
        final int target = 500;
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        List<Integer> model = new ArrayList<>();
        while (model.size() < target) {
            int key = nextInt(4_000_000);
            if (tree.put(key)) {
                modelInsert(model, key);
            }
        }
        for (int cycle = 0; cycle < 100_000; cycle++) {
            int removedKey = model.get(nextInt(model.size()));
            check(tree.remove(removedKey), "churn: remove a live key at cycle " + cycle);
            check(modelRemove(model, removedKey), "churn: the model removes the same key at cycle " + cycle);
            int insertedKey;
            do {
                insertedKey = nextInt(4_000_000);
            } while (tree.contains(insertedKey));
            check(tree.put(insertedKey), "churn: insert an absent key at cycle " + cycle);
            check(modelInsert(model, insertedKey), "churn: the model inserts the same key at cycle " + cycle);
            check(tree.size() == target && model.size() == target,
                    "churn: the size stays at " + target + " at cycle " + cycle);
            if (cycle % 1_000 == 0) {
                verifyTree(tree, model, "churn at cycle " + cycle);
            }
        }
        verifyTree(tree, model, "churn at the end");
        check(tree.height() >= 1 && tree.height() <= target - 1, "churn: a random tree has a sane height");
        for (int index = 0; index < model.size(); index++) {
            check(tree.contains(model.get(index)), "churn: every live model key is present at the end");
        }
    }

    /** A null key is rejected everywhere, because null reports absence. */
    private static void nullContract() {
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        check(tree.put(5), "null contract: insert 5");
        expectNullPointer(() -> tree.put(null), "put(null)");
        expectNullPointer(() -> tree.contains(null), "contains(null)");
        expectNullPointer(() -> tree.remove(null), "remove(null)");
        expectNullPointer(() -> tree.successor(null), "successor(null)");
        expectNullPointer(() -> tree.predecessor(null), "predecessor(null)");
        expectNullPointer(() -> tree.floor(null), "floor(null)");
        expectNullPointer(() -> tree.ceiling(null), "ceiling(null)");
        expectNullPointer(() -> tree.rank(null), "rank(null)");
        check(tree.size() == 1 && tree.contains(5), "null contract: rejected calls leave the tree unchanged");
        check(tree.successor(5) == null && tree.predecessor(5) == null, "null contract: absence is null");
        check(!tree.contains(6) && !tree.remove(6), "null contract: a missing key is absent");

        List<Integer> snapshot = tree.inOrder();
        check(snapshot.equals(List.of(5)), "null contract: the only key is 5");
        snapshot.clear();
        check(tree.inOrder().equals(List.of(5)), "null contract: inOrder returns a fresh list");
    }

    public static void main(String[] args) {
        demoContract();
        emptyTree();
        deleteCases();
        rankSelectBoundaries();
        intExtremes();
        stringsAndGenerics();
        sortedChain();
        differential();
        churn();
        nullContract();
        if (failures != 0) {
            System.err.println(failures + " of " + checks + " check(s) failed");
            System.exit(1);
        }
        System.out.println("binary search trees: all tests passed (" + checks + " checks)");
    }
}
