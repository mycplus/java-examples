import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;

/**
 * Dependency-free tests: run with {@code java -ea -cp build ListTest}.
 *
 * <p>The list is compared against an {@link ArrayList} model that keeps the
 * values in order. The model is the reference for every operation, including
 * the first occurrence that insertBefore, insertAfter, removeValue and find
 * must act on. The ring itself is checked through the package-private link test
 * hooks: both walks must pass through exactly size nodes and close at the
 * sentinel, every next link must point back with prev, and vice versa. Handles
 * are checked for constant-time removal, for refusal after removal, after a
 * clear and across lists.
 *
 * <p>The random tests use the xorshift64 seed 88172645463325252, the same
 * generator as the previous Java examples.
 */
public final class ListTest {
    private static int failures;
    private static long checks;

    /** xorshift64 state, the same generator the previous Java examples use. */
    private static long state = 88172645463325252L;

    private ListTest() {
    }

    public static void main(String[] args) {
        demoContract();
        emptyList();
        oneValue();
        insertAround();
        firstOccurrence();
        nodeHandles();
        rotation();
        nullValues();
        forwardReverseAgreement();
        differential();
        millionNodes();
        if (failures != 0) {
            System.err.println(failures + " of " + checks + " check(s) failed");
            System.exit(1);
        }
        System.out.print("circular doubly linked list: all tests passed (" + checks + " checks)\n");
    }

    // ------------------------------------------------------------- the demo

    /** Every fact printed by ListDemo, in the same order. */
    private static void demoContract() {
        CircularList<Integer> list = new CircularList<>();
        check(list.isEmpty() && list.size() == 0, "demo: the list starts empty");

        list.addLast(30);
        list.addLast(10);
        list.addLast(20);
        check(list.size() == 3, "demo: three values after push_back");
        check(list.forward().equals(List.of(30, 10, 20)), "demo: forward is 30 10 20");

        list.addFirst(5);
        check(list.size() == 4, "demo: four values after push_front");
        check(list.forward().equals(List.of(5, 30, 10, 20)), "demo: forward is 5 30 10 20");
        check(list.front() == 5 && list.back() == 20, "demo: front 5 and back 20");

        check(list.removeValue(30), "demo: remove 30 succeeds");
        check(list.size() == 3, "demo: three values after remove 30");
        check(list.forward().equals(List.of(5, 10, 20)), "demo: forward is 5 10 20");
        check(list.reverse().equals(List.of(20, 10, 5)), "demo: reverse is 20 10 5");

        check(list.insertBefore(10, 7), "demo: insert_before 10 value 7 succeeds");
        check(list.size() == 4, "demo: four values after insert_before");
        check(list.forward().equals(List.of(5, 7, 10, 20)), "demo: forward is 5 7 10 20");

        check(list.removeFirst() == 5, "demo: pop_front returns 5");
        check(list.size() == 3, "demo: three values after pop_front");
        check(list.forward().equals(List.of(7, 10, 20)), "demo: forward is 7 10 20");

        check(list.removeLast() == 20, "demo: pop_back returns 20");
        check(list.size() == 2, "demo: two values after pop_back");
        check(list.forward().equals(List.of(7, 10)), "demo: forward is 7 10");

        list.rotateLeft(1);
        check(list.forward().equals(List.of(10, 7)), "demo: rotate_left 1 gives 10 7");

        list.clear();
        check(list.size() == 0 && list.isEmpty(), "demo: clear leaves size 0 and empty");
        checkRing(list, "demo after clear");
    }

    // ------------------------------------------------------- empty list

    /** Every read and removal on the empty ring is defined and refuses quietly. */
    private static void emptyList() {
        CircularList<String> list = new CircularList<>();
        check(list.size() == 0, "empty: size 0");
        check(list.isEmpty(), "empty: isEmpty");
        check(list.forward().isEmpty(), "empty: forward is empty");
        check(list.reverse().isEmpty(), "empty: reverse is empty");
        check(list.find("x") == null, "empty: find returns null");
        check(!list.removeValue("x"), "empty: removeValue returns false");
        check(!list.insertBefore("x", "y"), "empty: insertBefore returns false");
        check(!list.insertAfter("x", "y"), "empty: insertAfter returns false");
        check(!list.removeNode(null), "empty: removeNode(null) returns false");
        checkRing(list, "empty");

        list.rotateLeft(0);
        check(list.isEmpty(), "empty: rotateLeft(0) changes nothing");
        list.rotateLeft(5);
        check(list.isEmpty(), "empty: rotateLeft(5) changes nothing");
        checkRing(list, "empty after rotations");

        list.clear();
        check(list.isEmpty() && list.size() == 0, "empty: clear leaves the empty ring");
        checkRing(list, "empty after clear");

        expectNoSuchElement(list::front, "empty: front");
        expectNoSuchElement(list::back, "empty: back");
        expectNoSuchElement(list::removeFirst, "empty: removeFirst");
        expectNoSuchElement(list::removeLast, "empty: removeLast");
    }

    // ------------------------------------------------------- one value

    /** The sentinel makes one value the first and the last at the same time. */
    private static void oneValue() {
        CircularList<Integer> list = new CircularList<>();
        list.addLast(7);
        check(list.size() == 1 && !list.isEmpty(), "one: size and isEmpty after addLast");
        check(list.front() == 7 && list.back() == 7, "one: front and back are the value");
        check(list.forward().equals(List.of(7)), "one: forward holds the value");
        check(list.reverse().equals(List.of(7)), "one: reverse holds the value");
        checkRing(list, "one");

        list.rotateLeft(4);
        check(list.forward().equals(List.of(7)), "one: rotation leaves a one-value list unchanged");
        checkRing(list, "one after rotation");

        check(list.removeFirst() == 7, "one: removeFirst returns the value");
        check(list.isEmpty(), "one: the list is empty after removeFirst");
        checkRing(list, "one after removeFirst");

        list.addFirst(9);
        check(list.front() == 9 && list.back() == 9, "one: addFirst on the empty ring");
        check(list.removeLast() == 9, "one: removeLast returns the value");
        check(list.isEmpty(), "one: the list is empty after removeLast");

        list.addLast(1);
        list.addFirst(2);
        check(list.forward().equals(List.of(2, 1)), "one: addFirst and addLast keep the order");
        check(list.removeLast() == 1 && list.removeFirst() == 2, "one: removals return the ends");
        check(list.isEmpty(), "one: both removals leave the empty ring");
        checkRing(list, "one at the end");
    }

    // ----------------------------------------------- insert around a value

    /** insertBefore and insertAfter act on the first match and otherwise change nothing. */
    private static void insertAround() {
        CircularList<Integer> list = new CircularList<>();
        check(!list.insertBefore(1, 0), "insert: insertBefore on the empty ring returns false");
        check(!list.insertAfter(1, 2), "insert: insertAfter on the empty ring returns false");

        list.addLast(2);
        list.addLast(4);
        check(list.insertBefore(2, 1), "insert: insertBefore the first node");
        check(list.forward().equals(List.of(1, 2, 4)), "insert: insertBefore the first node order");
        check(list.insertAfter(4, 5), "insert: insertAfter the last node");
        check(list.forward().equals(List.of(1, 2, 4, 5)), "insert: insertAfter the last node order");
        check(list.insertAfter(2, 3), "insert: insertAfter a middle node");
        check(list.forward().equals(List.of(1, 2, 3, 4, 5)), "insert: insertAfter a middle node order");
        check(list.size() == 5, "insert: size counts every insertion");
        checkRing(list, "insert after the middle insertion");

        check(list.insertBefore(5, 4), "insert: insertBefore a duplicate value");
        check(list.forward().equals(List.of(1, 2, 3, 4, 4, 5)),
                "insert: insertBefore acts on the first node that holds the value");
        check(!list.insertBefore(99, 0), "insert: insertBefore a missing value returns false");
        check(!list.insertAfter(99, 0), "insert: insertAfter a missing value returns false");
        check(list.forward().equals(List.of(1, 2, 3, 4, 4, 5)),
                "insert: the failed insertions changed nothing");
        check(list.front() == 1 && list.back() == 5, "insert: the sentinel links still name both ends");
        checkRing(list, "insert");
    }

    // --------------------------------------------- first occurrence rules

    /** find, removeValue, insertBefore and insertAfter all use the first match. */
    private static void firstOccurrence() {
        CircularList<Integer> list = new CircularList<>();
        for (int value : new int[] {5, 7, 5, 9, 5}) {
            list.addLast(value);
        }
        CircularList.Node<Integer> five = list.find(5);
        check(five != null && five.value() == 5, "first: find returns a handle for 5");
        check(list.removeNode(five), "first: removeNode removes the handle");
        check(list.forward().equals(List.of(7, 5, 9, 5)),
                "first: removeNode removed the first occurrence of 5");
        check(list.removeValue(5), "first: removeValue removes a value");
        check(list.forward().equals(List.of(7, 9, 5)),
                "first: removeValue removed the new first occurrence of 5");
        check(list.insertBefore(5, 6), "first: insertBefore a value");
        check(list.forward().equals(List.of(7, 9, 6, 5)), "first: insertBefore inserted before the only 5");
        check(list.insertAfter(7, 8), "first: insertAfter a value");
        check(list.forward().equals(List.of(7, 8, 9, 6, 5)), "first: insertAfter inserted after the first 7");
        check(list.find(42) == null, "first: find a missing value returns null");
        check(list.find(5).value() == 5, "first: find still locates the remaining 5");
        checkRing(list, "first");
    }

    // ------------------------------------------------------- node handles

    /** A handle removes one node in place and is refused once it is dead. */
    private static void nodeHandles() {
        CircularList<Integer> list = new CircularList<>();
        for (int value = 0; value < 10; value++) {
            list.addLast(value);
        }
        CircularList.Node<Integer> eight = list.find(8);
        check(eight != null, "handles: find(8) returns a handle");
        check(list.removeNode(eight), "handles: removeNode removes the handle");
        check(list.size() == 9 && list.forward().equals(List.of(0, 1, 2, 3, 4, 5, 6, 7, 9)),
                "handles: the node left the ring");
        checkRing(list, "handles after removing 8");
        check(!list.removeNode(eight), "handles: a removed handle is refused");
        check(!list.removeNode(null), "handles: a null handle is refused");

        CircularList.Node<Integer> first = list.find(0);
        check(first != null && list.removeFirst() == 0, "handles: removeFirst removes the first value");
        check(!list.removeNode(first), "handles: removeFirst invalidates the first handle");

        CircularList<Integer> other = new CircularList<>();
        other.addLast(8);
        CircularList.Node<Integer> foreign = other.find(8);
        check(foreign != null, "handles: the other list has a handle");
        check(!list.removeNode(foreign), "handles: a handle from another list is refused");
        check(other.size() == 1 && list.size() == 8, "handles: the refused handle changed nothing");

        CircularList.Node<Integer> three = list.find(3);
        check(three != null && list.removeNode(three), "handles: remove a middle handle");
        check(!list.forward().contains(3), "handles: the middle value left the ring");
        checkRing(list, "handles after the middle removal");

        int removed = 0;
        while (!list.isEmpty()) {
            CircularList.Node<Integer> node = list.find(list.front());
            check(node != null, "handles: every remaining value has a handle");
            check(list.removeNode(node), "handles: removeNode removes the value");
            removed++;
        }
        check(removed == 7, "handles: removing every node through handles emptied the list");
        check(!list.removeValue(1), "handles: removeValue on the empty ring returns false");
        checkRing(list, "handles at the end");

        CircularList<Integer> cleared = new CircularList<>();
        cleared.addLast(1);
        cleared.addLast(2);
        CircularList.Node<Integer> stale = cleared.find(1);
        cleared.clear();
        check(stale != null && !cleared.removeNode(stale), "handles: clear invalidates handles");
        check(cleared.isEmpty(), "handles: the cleared list stays empty");
    }

    // ----------------------------------------------------------- rotation

    /** Rotation by k equals k single rotations, and a multiple of the size does nothing. */
    private static void rotation() {
        CircularList<Integer> list = new CircularList<>();
        for (int value = 0; value < 8; value++) {
            list.addLast(value);
        }
        list.rotateLeft(3);
        check(list.forward().equals(List.of(3, 4, 5, 6, 7, 0, 1, 2)), "rotation: rotateLeft 3 on 0 to 7");
        checkRing(list, "rotation after 3");
        List<Integer> before = list.forward();
        list.rotateLeft(0);
        check(list.forward().equals(before), "rotation: 0 changes nothing");
        list.rotateLeft(8);
        check(list.forward().equals(before), "rotation: the size changes nothing");
        list.rotateLeft(16);
        check(list.forward().equals(before), "rotation: twice the size changes nothing");
        list.rotateLeft(80);
        check(list.forward().equals(before), "rotation: ten times the size changes nothing");
        check(list.front() == 3 && list.back() == 2, "rotation: the sentinel links follow the rotation");
        expectIllegalArgument(() -> list.rotateLeft(-1), "rotation: a negative k is refused");
        check(list.forward().equals(before), "rotation: the refused call changed nothing");

        for (int trial = 0; trial < 200; trial++) {
            String where = "rotation trial " + trial;
            CircularList<Integer> actual = new CircularList<>();
            List<Integer> expected = new ArrayList<>();
            int length = nextInt(41);
            for (int index = 0; index < length; index++) {
                int value = nextInt(100);
                actual.addLast(value);
                expected.add(value);
            }
            int k = nextInt(2 * length + 3);
            for (int step = 0; step < k; step++) {
                rotateLeftOnce(expected);
            }
            actual.rotateLeft(k);
            check(actual.forward().equals(expected),
                    where + ": rotateLeft " + k + " equals " + k + " single rotations");
            checkRing(actual, where);
        }
    }

    // --------------------------------------------------------- null values

    /** Values may be null, and null is found and removed like any other value. */
    private static void nullValues() {
        CircularList<String> list = new CircularList<>();
        list.addLast("a");
        list.addLast(null);
        list.addLast("b");
        check(list.size() == 3, "null: a null value is stored");
        check(list.forward().equals(Arrays.asList("a", null, "b")), "null: forward keeps the null value");

        CircularList.Node<String> handle = list.find(null);
        check(handle != null && handle.value() == null, "null: find(null) returns the node");
        check(list.removeNode(handle), "null: removeNode removes the null value");
        check(list.size() == 2, "null: the null value left the ring");
        check(list.insertBefore("b", null), "null: insertBefore accepts a null new value");
        check(list.forward().equals(Arrays.asList("a", null, "b")), "null: the inserted null is in place");
        check(list.removeValue(null), "null: removeValue(null) removes it");
        check(list.forward().equals(List.of("a", "b")), "null: the null value is gone");
        checkRing(list, "null");
    }

    // -------------------------------------------- forward and reverse walks

    /** The reverse walk is the forward walk read backwards on 500 random lists. */
    private static void forwardReverseAgreement() {
        for (int trial = 0; trial < 500; trial++) {
            String where = "forward/reverse trial " + trial;
            CircularList<Integer> list = new CircularList<>();
            int length = nextInt(31);
            for (int index = 0; index < length; index++) {
                list.addLast(nextInt(10));
            }
            List<Integer> forward = list.forward();
            List<Integer> reverse = list.reverse();
            check(forward.size() == length, where + ": forward length");
            check(reverse.size() == length, where + ": reverse length");
            boolean mirrored = true;
            for (int index = 0; index < length; index++) {
                if (!Objects.equals(reverse.get(index), forward.get(length - 1 - index))) {
                    mirrored = false;
                }
            }
            check(mirrored, where + ": reverse is the forward walk backwards");
            if (trial % 50 == 0) {
                checkRing(list, where);
            }
        }

        CircularList<Integer> palindrome = new CircularList<>();
        for (int value : new int[] {1, 2, 3, 2, 1}) {
            palindrome.addLast(value);
        }
        check(palindrome.forward().equals(palindrome.reverse()),
                "forward/reverse: a palindrome reads the same in both directions");
    }

    // ------------------------------------------------ random differential

    /** 100,000 random operations agree with the ordered model after every step. */
    private static void differential() {
        CircularList<Integer> list = new CircularList<>();
        List<Integer> model = new ArrayList<>();
        int largest = 0;
        for (int operation = 0; operation < 100_000; operation++) {
            String where = "differential at operation " + operation;
            int action = nextInt(12);
            if (model.size() > 500) {
                action = 4;   // keep the random walk and the model bounded
            }
            int value = nextInt(100);
            if (action == 0) {
                list.addLast(value);
                model.add(value);
            } else if (action == 1) {
                list.addFirst(value);
                model.add(0, value);
            } else if (action == 2 || action == 3) {
                int target = nextInt(100);
                int index = model.indexOf(target);
                boolean expected = index >= 0;
                if (action == 2) {
                    check(list.insertBefore(target, value) == expected, where + ": insertBefore " + target);
                    if (expected) {
                        model.add(index, value);
                    }
                } else {
                    check(list.insertAfter(target, value) == expected, where + ": insertAfter " + target);
                    if (expected) {
                        model.add(index + 1, value);
                    }
                }
            } else if (action == 4) {
                if (!model.isEmpty()) {
                    check(list.removeFirst() == model.get(0).intValue(), where + ": removeFirst value");
                    model.remove(0);
                }
            } else if (action == 5) {
                if (!model.isEmpty()) {
                    int last = model.size() - 1;
                    check(list.removeLast() == model.get(last).intValue(), where + ": removeLast value");
                    model.remove(last);
                }
            } else if (action == 6) {
                boolean expected = model.remove(Integer.valueOf(value));
                check(list.removeValue(value) == expected, where + ": removeValue " + value);
            } else if (action == 7) {
                CircularList.Node<Integer> node = list.find(value);
                boolean expected = model.contains(value);
                check((node != null) == expected, where + ": find " + value + " presence");
                if (node != null) {
                    check(node.value() == value, where + ": find " + value + " returns the value");
                    check(list.removeNode(node), where + ": removeNode " + value);
                    model.remove(Integer.valueOf(value));
                }
            } else if (action == 8) {
                int k = model.isEmpty() ? 0 : nextInt(2 * model.size() + 1);
                list.rotateLeft(k);
                for (int step = 0; step < k % Math.max(model.size(), 1); step++) {
                    rotateLeftOnce(model);
                }
            } else if (action == 9) {
                if (!model.isEmpty()) {
                    check(list.front() == model.get(0).intValue(), where + ": front");
                    check(list.back() == model.get(model.size() - 1).intValue(), where + ": back");
                }
            } else if (action == 10) {
                check(list.size() == model.size(), where + ": size");
                check(list.isEmpty() == model.isEmpty(), where + ": isEmpty");
                check(list.find(-1) == null, where + ": find a value that is never stored");
            } else {
                if (model.size() >= 300) {
                    list.clear();
                    model.clear();
                } else {
                    list.rotateLeft(1);
                    rotateLeftOnce(model);
                }
            }
            check(list.size() == model.size(), where + ": size after the operation");
            check(list.isEmpty() == model.isEmpty(), where + ": isEmpty after the operation");
            check(list.forward().equals(model), where + ": forward after the operation");
            if (list.size() > largest) {
                largest = list.size();
            }
            if (operation % 1_000 == 0) {
                checkRing(list, where);
                check(list.reverse().equals(reversed(model)), where + ": reverse after the checkpoint");
            }
            if (operation == 50_000) {
                list.clear();
                model.clear();
                checkRing(list, where + ": after the midpoint clear");
            }
        }
        check(largest > 0, "differential: the random walk built at least one list");
        checkRing(list, "differential at the end");
        check(list.reverse().equals(reversed(model)), "differential: reverse at the end");
        check(list.forward().equals(model), "differential: forward at the end");
        list.clear();
        check(list.isEmpty() && list.size() == 0, "differential: clear at the end");
        check(list.forward().isEmpty() && list.reverse().isEmpty(),
                "differential: both walks are empty at the end");
        checkRing(list, "differential after clear");
    }

    /** A million nodes are linked and then cleared through the sentinel ring. */
    private static void millionNodes() {
        final int nodes = 1_000_000;
        CircularList<Integer> list = new CircularList<>();
        for (int index = 0; index < nodes; index++) {
            list.addLast(index & 0x7F);   // cached Integer values keep the memory in the nodes
        }
        check(list.size() == nodes, "million: size is 1,000,000");
        check(!list.isEmpty(), "million: the list is not empty");
        check(list.front() == 0, "million: front is 0");
        check(list.back() == ((nodes - 1) & 0x7F), "million: back is the last value");
        checkRing(list, "million before clear");

        list.clear();
        check(list.size() == 0, "million: clear resets the size");
        check(list.isEmpty(), "million: the cleared list is empty");
        check(list.forward().isEmpty() && list.reverse().isEmpty(),
                "million: both walks are empty after the clear");
        checkRing(list, "million after clear");

        list.addFirst(5);
        check(list.size() == 1 && list.front() == 5 && list.back() == 5,
                "million: the cleared ring still accepts a value");
        list.clear();
        checkRing(list, "million at the end");
    }

    // -------------------------------------------------------------- ring

    /**
     * Checks both rings: forward from sentinel.next and backward from
     * sentinel.prev must each pass through size nodes, close at the sentinel,
     * and agree link by link.
     */
    private static <E> void checkRing(CircularList<E> list, String where) {
        CircularList.Node<E> sentinel = list.sentinelForTest();
        CircularList.Node<E> first = sentinel.next();
        CircularList.Node<E> last = sentinel.prev();
        boolean ok = first != null && last != null
                && first.prev() == sentinel
                && last.next() == sentinel;
        int forwardCount = 0;
        CircularList.Node<E> previous = sentinel;
        CircularList.Node<E> node = first;
        while (ok && node != null && node != sentinel) {
            CircularList.Node<E> next = node.next();
            if (node.prev() != previous || next == null || next.prev() != node) {
                ok = false;
                break;
            }
            forwardCount++;
            if (forwardCount > list.size()) {
                ok = false;
                break;
            }
            previous = node;
            node = next;
        }
        check(ok && node == sentinel && forwardCount == list.size(),
                where + ": the forward links form one ring of size nodes");

        boolean reverseOk = first != null && last != null;
        int reverseCount = 0;
        CircularList.Node<E> nextBack = sentinel;
        CircularList.Node<E> back = last;
        while (reverseOk && back != null && back != sentinel) {
            CircularList.Node<E> previousBack = back.prev();
            if (back.next() != nextBack || previousBack == null || previousBack.next() != back) {
                reverseOk = false;
                break;
            }
            reverseCount++;
            if (reverseCount > list.size()) {
                reverseOk = false;
                break;
            }
            nextBack = back;
            back = previousBack;
        }
        check(reverseOk && back == sentinel && reverseCount == list.size(),
                where + ": the reverse links form one ring of size nodes");
    }

    // ----------------------------------------------------------- helpers

    private static void check(boolean ok, String what) {
        checks++;
        if (!ok) {
            System.err.println("CHECK failed: " + what);
            failures++;
        }
    }

    private static void expectNoSuchElement(Runnable operation, String what) {
        try {
            operation.run();
            check(false, what + ": expected NoSuchElementException");
        } catch (NoSuchElementException expected) {
            check(expected.getMessage() != null && expected.getMessage().contains("empty"),
                    what + ": the message names the empty list");
        }
    }

    private static void expectIllegalArgument(Runnable operation, String what) {
        try {
            operation.run();
            check(false, what + ": expected IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage() != null && expected.getMessage().contains("negative"),
                    what + ": the message names the negative rotation");
        }
    }

    /** Removes the first model value and appends it, the model's rotate-left-by-one. */
    private static <E> void rotateLeftOnce(List<E> values) {
        if (!values.isEmpty()) {
            values.add(values.remove(0));
        }
    }

    private static List<Integer> reversed(List<Integer> values) {
        List<Integer> copy = new ArrayList<>(values);
        Collections.reverse(copy);
        return copy;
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
}
