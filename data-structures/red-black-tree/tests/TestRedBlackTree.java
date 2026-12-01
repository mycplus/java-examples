/*
 * TestRedBlackTree.java: dependency-free tests for RedBlackTree, run with
 * {@code java -ea -cp build TestRedBlackTree}. The program prints one summary
 * line with an explicit LF and exits non-zero on the first failed check.
 */
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

public final class TestRedBlackTree {
    private static int failures;
    private static long checks;
    private static long state = 88172645463325252L;

    private TestRedBlackTree() {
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

    /** Uniform int in {@code 0 .. bound - 1}, the generator the earlier articles use. */
    private static int nextInt(int bound) {
        return (int) Long.remainderUnsigned(nextRand(), bound);
    }

    private static double log2(double value) {
        return Math.log(value) / Math.log(2.0);
    }

    private static void checkProperties(RedBlackTree tree, String label) {
        List<String> problems = tree.checkProperties();
        check(problems.isEmpty(), label + ": red-black properties hold, got " + problems);
    }

    /** Checks the in-order sequence, the size, the diagnostics and the properties. */
    private static void checkModel(RedBlackTree tree, TreeSet<Integer> model, String label) {
        List<Integer> expected = new ArrayList<>(model);
        check(tree.size() == model.size(),
                label + ": size " + tree.size() + " expected " + model.size());
        check(tree.isEmpty() == model.isEmpty(), label + ": isEmpty agrees with the model");
        check(tree.keys().equals(expected), label + ": in-order sequence " + tree.keys());
        checkProperties(tree, label);
        if (model.isEmpty()) {
            check(tree.height() == -1, label + ": empty height is -1, got " + tree.height());
            check(tree.blackHeight() == 0, label + ": empty black height is 0, got " + tree.blackHeight());
            check(tree.rootKey().isEmpty(), label + ": an empty tree has no root key");
            return;
        }
        int bound = (int) Math.floor(2.0 * log2(model.size() + 1.0));
        check(tree.height() >= 0 && tree.height() <= bound,
                label + ": height " + tree.height() + " is inside the 2 log2(n + 1) bound");
        check(tree.blackHeight() >= 0 && tree.blackHeight() <= tree.height(),
                label + ": black height " + tree.blackHeight() + " fits the height " + tree.height());
        check(tree.rootKey().isPresent(), label + ": a non-empty tree has a root key");
    }

    private static void checkKeys(RedBlackTree tree, String label, int... expected) {
        List<Integer> keys = tree.keys();
        check(keys.size() == expected.length,
                label + ": " + keys.size() + " keys, expected " + expected.length);
        boolean same = keys.size() == expected.length;
        if (same) {
            for (int index = 0; index < expected.length; index++) {
                if (keys.get(index).intValue() != expected[index]) {
                    same = false;
                    break;
                }
            }
        }
        check(same, label + ": the in-order sequence is " + keys);
    }

    private static void checkRange(RedBlackTree tree, int first, int last, String label) {
        List<Integer> keys = tree.keys();
        check(keys.size() == last - first + 1,
                label + ": " + keys.size() + " keys for the range " + first + ".." + last);
        boolean consecutive = keys.size() == last - first + 1;
        if (consecutive) {
            for (int index = 0; index < keys.size(); index++) {
                if (keys.get(index).intValue() != first + index) {
                    consecutive = false;
                    break;
                }
            }
        }
        check(consecutive, label + ": the in-order sequence is " + first + ".." + last);
    }

    private static void emptyTree() {
        RedBlackTree tree = new RedBlackTree();
        check(tree.size() == 0, "empty: size is 0");
        check(tree.isEmpty(), "empty: isEmpty is true");
        check(tree.height() == -1, "empty: height is -1, got " + tree.height());
        check(tree.blackHeight() == 0, "empty: black height is 0, got " + tree.blackHeight());
        check(!tree.contains(7), "empty: contains is false");
        check(!tree.erase(7), "empty: erase is false");
        check(tree.keys().isEmpty(), "empty: the in-order sequence is empty");
        check(tree.rotations() == 0, "empty: no rotations, got " + tree.rotations());
        check(tree.comparisons() == 0, "empty: no comparisons, got " + tree.comparisons());
        check(tree.rootKey().isEmpty(), "empty: no root key");
        checkProperties(tree, "empty");
    }

    private static void singleKey() {
        RedBlackTree tree = new RedBlackTree();
        check(tree.insert(42), "single: insert returns true");
        check(!tree.insert(42), "single: a duplicate insert returns false");
        check(tree.size() == 1, "single: size is 1, got " + tree.size());
        check(!tree.isEmpty(), "single: the tree is not empty");
        check(tree.height() == 0, "single: height is 0, got " + tree.height());
        check(tree.blackHeight() == 0, "single: black height is 0, got " + tree.blackHeight());
        check(tree.rootKey().getAsInt() == 42, "single: root is 42");
        check(tree.contains(42), "single: contains 42");
        check(!tree.contains(41), "single: does not contain 41");
        checkKeys(tree, "single", 42);
        check(tree.rotations() == 0, "single: no rotations, got " + tree.rotations());
        checkProperties(tree, "single");
        check(tree.erase(42), "single: erase returns true");
        check(!tree.erase(42), "single: a second erase returns false");
        checkModel(tree, new TreeSet<>(), "single after erase");
    }

    private static void demoContract() {
        RedBlackTree tree = new RedBlackTree();
        check(tree.insert(10), "demo: insert 10");
        check(tree.insert(20), "demo: insert 20");
        check(tree.insert(30), "demo: insert 30");
        check(tree.rootKey().getAsInt() == 20, "demo: root after 10, 20, 30 is 20");
        check(tree.height() == 1, "demo: height after 10, 20, 30 is 1, got " + tree.height());
        check(tree.rotations() == 1, "demo: one rotation after 10, 20, 30, got " + tree.rotations());
        check(tree.blackHeight() == 0, "demo: black height after 10, 20, 30 is 0");

        check(tree.insert(40), "demo: insert 40");
        check(tree.height() == 2, "demo: height after 40 is 2, got " + tree.height());
        check(tree.rotations() == 1, "demo: insert 40 needs no rotation, got " + tree.rotations());
        check(tree.blackHeight() == 1, "demo: black height after 40 is 1");
        check(tree.insert(50), "demo: insert 50");
        check(tree.rootKey().getAsInt() == 20, "demo: root after 40, 50 is 20");
        check(tree.height() == 2, "demo: height after 40, 50 is 2, got " + tree.height());
        check(tree.rotations() == 2, "demo: two rotations after 40, 50, got " + tree.rotations());

        check(tree.insert(25), "demo: insert 25");
        check(tree.rootKey().getAsInt() == 20, "demo: root after 25 is 20");
        check(tree.height() == 3, "demo: height after 25 is 3, got " + tree.height());
        check(tree.rotations() == 2, "demo: insert 25 needs no rotation, got " + tree.rotations());
        check(tree.blackHeight() == 1, "demo: black height after 25 is 1");
        check(tree.keys().equals(List.of(10, 20, 25, 30, 40, 50)),
                "demo: in-order is 10 20 25 30 40 50, got " + tree.keys());
        checkProperties(tree, "demo after 25");

        check(tree.erase(25), "demo: delete 25 returns true");
        check(tree.rootKey().getAsInt() == 20, "demo: root after delete 25 is 20");
        check(tree.height() == 2, "demo: height after delete 25 is 2, got " + tree.height());
        check(tree.size() == 5, "demo: size after delete 25 is 5, got " + tree.size());
        check(tree.rotations() == 2, "demo: delete 25 needs no rotation, got " + tree.rotations());
        checkProperties(tree, "demo after delete 25");

        check(tree.erase(50), "demo: delete 50 returns true");
        check(tree.rootKey().getAsInt() == 20, "demo: root after delete 50 is 20");
        check(tree.height() == 2, "demo: height after delete 50 is 2, got " + tree.height());
        check(tree.size() == 4, "demo: size after delete 50 is 4, got " + tree.size());
        check(tree.rotations() == 2, "demo: delete 50 needs no rotation, got " + tree.rotations());
        check(tree.keys().equals(List.of(10, 20, 30, 40)),
                "demo: in-order is 10 20 30 40, got " + tree.keys());
        checkProperties(tree, "demo after delete 50");

        check(tree.contains(30), "demo: contains 30");
        check(!tree.contains(25), "demo: does not contain 25");
        check(tree.height() == 2, "demo: final height is 2, got " + tree.height());
        check(tree.size() == 4, "demo: final size is 4, got " + tree.size());
        check(tree.rotations() == 2, "demo: final rotations is 2, got " + tree.rotations());
    }

    private static void insertionCases() {
        RedBlackTree leftLeft = new RedBlackTree();
        leftLeft.insert(30);
        leftLeft.insert(20);
        leftLeft.insert(10);
        check(leftLeft.rootKey().getAsInt() == 20, "insert LL: root is 20, got " + leftLeft.rootKey());
        check(leftLeft.height() == 1, "insert LL: height is 1, got " + leftLeft.height());
        check(leftLeft.rotations() == 1, "insert LL: one rotation, got " + leftLeft.rotations());
        checkKeys(leftLeft, "insert LL", 10, 20, 30);
        checkProperties(leftLeft, "insert LL");

        RedBlackTree rightRight = new RedBlackTree();
        rightRight.insert(10);
        rightRight.insert(20);
        rightRight.insert(30);
        check(rightRight.rootKey().getAsInt() == 20, "insert RR: root is 20, got " + rightRight.rootKey());
        check(rightRight.height() == 1, "insert RR: height is 1, got " + rightRight.height());
        check(rightRight.rotations() == 1, "insert RR: one rotation, got " + rightRight.rotations());
        checkKeys(rightRight, "insert RR", 10, 20, 30);
        checkProperties(rightRight, "insert RR");

        RedBlackTree leftRight = new RedBlackTree();
        leftRight.insert(30);
        leftRight.insert(10);
        leftRight.insert(20);
        check(leftRight.rootKey().getAsInt() == 20, "insert LR: root is 20, got " + leftRight.rootKey());
        check(leftRight.height() == 1, "insert LR: height is 1, got " + leftRight.height());
        check(leftRight.rotations() == 2, "insert LR: a double rotation counts 2, got " + leftRight.rotations());
        checkKeys(leftRight, "insert LR", 10, 20, 30);
        checkProperties(leftRight, "insert LR");

        RedBlackTree rightLeft = new RedBlackTree();
        rightLeft.insert(10);
        rightLeft.insert(30);
        rightLeft.insert(20);
        check(rightLeft.rootKey().getAsInt() == 20, "insert RL: root is 20, got " + rightLeft.rootKey());
        check(rightLeft.height() == 1, "insert RL: height is 1, got " + rightLeft.height());
        check(rightLeft.rotations() == 2, "insert RL: a double rotation counts 2, got " + rightLeft.rotations());
        checkKeys(rightLeft, "insert RL", 10, 20, 30);
        checkProperties(rightLeft, "insert RL");

        RedBlackTree uncleRed = new RedBlackTree();
        uncleRed.insert(10);
        uncleRed.insert(20);
        uncleRed.insert(30);
        uncleRed.insert(40);
        check(uncleRed.rootKey().getAsInt() == 20, "insert uncle: root stays 20, got " + uncleRed.rootKey());
        check(uncleRed.rotations() == 1, "insert uncle: a red uncle only recolours, got " + uncleRed.rotations());
        checkProperties(uncleRed, "insert uncle");
    }

    private static void deletionShapes() {
        RedBlackTree leaf = new RedBlackTree();
        leaf.insert(10);
        leaf.insert(20);
        leaf.insert(30);
        check(leaf.erase(10), "delete red leaf: erase returns true");
        check(leaf.size() == 2, "delete red leaf: size is 2, got " + leaf.size());
        check(leaf.rootKey().getAsInt() == 20, "delete red leaf: root is 20");
        check(leaf.height() == 1, "delete red leaf: height is 1, got " + leaf.height());
        checkProperties(leaf, "delete red leaf");
        checkKeys(leaf, "delete red leaf", 20, 30);

        RedBlackTree oneChild = new RedBlackTree();
        oneChild.insert(10);
        oneChild.insert(20);
        check(oneChild.erase(10), "delete one-child: erase returns true");
        check(oneChild.size() == 1, "delete one-child: size is 1, got " + oneChild.size());
        check(oneChild.rootKey().getAsInt() == 20, "delete one-child: spare root is 20");
        check(oneChild.height() == 0, "delete one-child: height is 0, got " + oneChild.height());
        check(oneChild.blackHeight() == 0, "delete one-child: black height is 0, got " + oneChild.blackHeight());
        checkKeys(oneChild, "delete one-child", 20);
        checkProperties(oneChild, "delete one-child");

        RedBlackTree twoChildren = new RedBlackTree();
        for (int key : new int[] {20, 10, 30, 5, 15, 25, 35}) {
            twoChildren.insert(key);
        }
        check(twoChildren.erase(20), "delete two-children: erase returns true");
        check(twoChildren.size() == 6, "delete two-children: size is 6, got " + twoChildren.size());
        check(twoChildren.rootKey().getAsInt() == 25,
                "delete two-children: the in-order successor 25 takes the root, got " + twoChildren.rootKey());
        check(twoChildren.keys().equals(List.of(5, 10, 15, 25, 30, 35)),
                "delete two-children: in-order is 5 10 15 25 30 35, got " + twoChildren.keys());
        checkProperties(twoChildren, "delete two-children");

        RedBlackTree rootTwoChildren = new RedBlackTree();
        for (int key : new int[] {50, 30, 70, 20, 40, 60, 80}) {
            rootTwoChildren.insert(key);
        }
        check(rootTwoChildren.erase(50), "delete root two-children: erase returns true");
        check(rootTwoChildren.rootKey().getAsInt() == 60,
                "delete root two-children: the successor 60 is the root, got " + rootTwoChildren.rootKey());
        check(rootTwoChildren.keys().equals(List.of(20, 30, 40, 60, 70, 80)),
                "delete root two-children: in-order is 20 30 40 60 70 80, got " + rootTwoChildren.keys());
        check(rootTwoChildren.height() == 2, "delete root two-children: height is 2, got " + rootTwoChildren.height());
        checkProperties(rootTwoChildren, "delete root two-children");

        RedBlackTree absent = new RedBlackTree();
        absent.insert(15);
        absent.insert(5);
        absent.insert(25);
        long comparisons = absent.comparisons();
        check(!absent.erase(99), "delete absent: erase returns false");
        check(absent.size() == 3, "delete absent: size is 3, got " + absent.size());
        check(absent.comparisons() > comparisons, "delete absent: the search is counted");
        checkProperties(absent, "delete absent");
    }

    private static void blackHeightKnownValues() {
        RedBlackTree tree = new RedBlackTree();
        check(tree.insert(20), "black height: insert 20");
        check(tree.blackHeight() == 0, "black height: a single black node reports 0, got " + tree.blackHeight());
        check(tree.insert(10), "black height: insert 10");
        check(tree.blackHeight() == 0, "black height: a black root with a red child reports 0, got " + tree.blackHeight());
        check(tree.insert(30), "black height: insert 30");
        check(tree.blackHeight() == 0, "black height: two red children report 0, got " + tree.blackHeight());
        check(tree.rotations() == 0, "black height: 20, 10, 30 need no rotation, got " + tree.rotations());
        check(tree.insert(5), "black height: insert 5");
        check(tree.blackHeight() == 1, "black height: after the red-uncle recolour reports 1, got " + tree.blackHeight());
        check(tree.rotations() == 0, "black height: the red-uncle case does not rotate, got " + tree.rotations());
        checkProperties(tree, "black height known values");
        check(tree.insert(1), "black height: insert 1");
        check(tree.rotations() == 1, "black height: inserting 1 rotates once, got " + tree.rotations());
        check(tree.blackHeight() == 1, "black height: after the rotation still reports 1, got " + tree.blackHeight());
        checkProperties(tree, "black height known values after rotate");

        RedBlackTree single = new RedBlackTree();
        single.insert(1);
        check(single.blackHeight() == 0, "black height: one black node is 0");
        check(single.height() == 0, "black height: one black node has height 0");
    }

    private static void comparisonCounter() {
        RedBlackTree tree = new RedBlackTree();
        check(tree.insert(10), "comparisons: insert 10");
        check(tree.comparisons() == 0, "comparisons: the first insert visits no node, got " + tree.comparisons());
        check(tree.insert(20), "comparisons: insert 20");
        check(tree.comparisons() == 1, "comparisons: insert 20 visits one node, got " + tree.comparisons());
        check(tree.insert(30), "comparisons: insert 30");
        check(tree.comparisons() == 3, "comparisons: insert 30 visits two nodes, got " + tree.comparisons());
        check(tree.contains(10), "comparisons: contains 10");
        check(tree.comparisons() == 5, "comparisons: contains 10 visits two nodes, got " + tree.comparisons());
        check(!tree.contains(99), "comparisons: contains 99 is false");
        check(tree.comparisons() == 7, "comparisons: contains 99 visits two nodes, got " + tree.comparisons());
        check(!tree.contains(50), "comparisons: 50 is absent");
    }

    private static void duplicateInsert() {
        RedBlackTree tree = new RedBlackTree();
        for (int key : new int[] {8, 4, 12, 2, 6, 10, 14}) {
            check(tree.insert(key), "duplicate: insert " + key);
        }
        long rotations = tree.rotations();
        check(!tree.insert(12), "duplicate: insert 12 returns false");
        check(!tree.insert(4), "duplicate: insert 4 returns false");
        check(tree.size() == 7, "duplicate: size stays 7, got " + tree.size());
        check(tree.rotations() == rotations, "duplicate: a rejected insert does not rotate");
        checkKeys(tree, "duplicate", 2, 4, 6, 8, 10, 12, 14);
        checkProperties(tree, "duplicate");
    }

    private static void deleteAllShapes() {
        RedBlackTree tree = new RedBlackTree();
        TreeSet<Integer> model = new TreeSet<>();
        for (int key = 1; key <= 64; key++) {
            check(tree.insert(key), "delete all: insert " + key);
            model.add(key);
        }
        checkModel(tree, model, "delete all after build");
        for (int key = 1; key <= 64; key++) {
            check(tree.erase(key), "delete all: erase " + key);
            model.remove(key);
            check(tree.size() == model.size(), "delete all: size after erasing " + key);
            if (key % 8 == 0) {
                checkProperties(tree, "delete all after erasing " + key);
            }
        }
        checkModel(tree, model, "delete all at the end");

        RedBlackTree stress = new RedBlackTree();
        for (int key = 1; key <= 500; key++) {
            stress.insert(key);
        }
        for (int key = 500; key >= 1; key--) {
            check(stress.erase(key), "delete all descending: erase " + key);
            if (key % 125 == 0) {
                checkProperties(stress, "delete all descending at " + key);
            }
        }
        check(stress.isEmpty(), "delete all descending: the tree is empty");
        check(stress.height() == -1, "delete all descending: height is -1, got " + stress.height());
    }

    private static void randomDifferential() {
        RedBlackTree tree = new RedBlackTree();
        TreeSet<Integer> model = new TreeSet<>();
        state = 88172645463325252L;
        for (int operation = 0; operation < 6000; operation++) {
            int kind = nextInt(3);
            int key = nextInt(1000);
            if (kind == 0) {
                boolean inserted = model.add(key);
                check(tree.insert(key) == inserted, "random: insert " + key + " agrees at operation " + operation);
            } else if (kind == 1) {
                boolean removed = model.remove(key);
                check(tree.erase(key) == removed, "random: erase " + key + " agrees at operation " + operation);
            } else {
                check(tree.contains(key) == model.contains(key),
                        "random: contains " + key + " agrees at operation " + operation);
            }
            check(tree.size() == model.size(), "random: size agrees at operation " + operation);
            if (operation % 97 == 0) {
                checkModel(tree, model, "random operation " + operation);
            }
        }
        checkModel(tree, model, "random differential end");
    }

    private static void heightBound() {
        state = 88172645463325252L;
        for (int size : new int[] {1, 2, 3, 4, 5, 10, 100, 1000, 10000}) {
            List<Integer> keys = new ArrayList<>(size);
            for (int key = 1; key <= size; key++) {
                keys.add(key);
            }
            for (int index = size - 1; index > 0; index--) {
                int other = nextInt(index + 1);
                Integer swap = keys.get(index);
                keys.set(index, keys.get(other));
                keys.set(other, swap);
            }
            RedBlackTree tree = new RedBlackTree();
            for (int key : keys) {
                check(tree.insert(key), "height bound: insert " + key);
            }
            check(tree.size() == size, "height bound N=" + size + ": size " + tree.size());
            checkProperties(tree, "height bound N=" + size);
            int bound = (int) Math.floor(2.0 * log2(size + 1.0));
            int minimum = (int) Math.ceil(log2(size + 1.0)) - 1;
            check(tree.height() <= bound, "height bound N=" + size + ": height " + tree.height() + " <= " + bound);
            check(tree.height() >= minimum, "height bound N=" + size + ": height " + tree.height() + " >= " + minimum);
            checkRange(tree, 1, size, "height bound N=" + size);
        }
    }

    private static void ascendingStress() {
        int size = 10000;
        RedBlackTree tree = new RedBlackTree();
        for (int key = 1; key <= size; key++) {
            check(tree.insert(key), "ascending: insert " + key);
        }
        check(tree.size() == size, "ascending: size is " + size + ", got " + tree.size());
        check(tree.height() <= (int) Math.floor(2.0 * log2(size + 1.0)),
                "ascending: height " + tree.height() + " is inside the red-black bound");
        check(tree.rotations() > 0, "ascending: the build rotates, got " + tree.rotations());
        check(tree.blackHeight() >= 0, "ascending: black height is " + tree.blackHeight());
        checkRange(tree, 1, size, "ascending");
        checkProperties(tree, "ascending");
        for (int key = 1; key <= size; key++) {
            check(tree.erase(key), "ascending: erase " + key);
            if (key % 1000 == 0) {
                checkProperties(tree, "ascending after erasing " + key);
                check(tree.size() == size - key, "ascending: size after erasing " + key);
            }
        }
        check(tree.isEmpty(), "ascending: the tree is empty at the end");
        check(tree.height() == -1, "ascending: the empty height is -1");
    }

    public static void main(String[] args) {
        emptyTree();
        singleKey();
        demoContract();
        insertionCases();
        deletionShapes();
        blackHeightKnownValues();
        comparisonCounter();
        duplicateInsert();
        deleteAllShapes();
        randomDifferential();
        heightBound();
        ascendingStress();
        if (failures > 0) {
            System.err.println("red-black tree: " + failures + " checks failed");
            System.exit(1);
        }
        System.out.print("red-black tree: all tests passed (" + checks + " checks)\n");
    }
}
