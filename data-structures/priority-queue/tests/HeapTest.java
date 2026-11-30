import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Dependency-free tests: run with {@code java -ea -cp build HeapTest}.
 *
 * <p>The heap is compared against a sorted {@link ArrayList} model, and the
 * private arrays are read through reflection so that the heap property and the
 * handle index map can be checked without adding test-only API to the article's
 * class.
 */
public final class HeapTest {
    private static int failures;
    private static long checks;

    private static final Field PRIORITIES = accessible("priorities");
    private static final Field HANDLES = accessible("handles");
    private static final Field SLOT_OF_HANDLE = accessible("slotOfHandle");
    private static final Field SIZE = accessible("size");

    /** xorshift64 state, the same generator the previous Java examples use. */
    private static long state = 88172645463325252L;

    private HeapTest() {
    }

    public static void main(String[] args) {
        demoContract();
        emptyHeap();
        addPollOrder();
        changePriorityBothDirections();
        duplicates();
        heapifyMatchesRepeatedAdd();
        handlesAfterManySwaps();
        differential();
        churn();
        invalidHandles();
        intExtremes();
        massDrain();
        if (failures != 0) {
            System.err.println(failures + " of " + checks + " check(s) failed");
            System.exit(1);
        }
        System.out.println("binary heap priority queue: all tests passed (" + checks + " checks)");
    }

    // ------------------------------------------------------------- the demo

    /** Every fact printed by HeapDemo, in the same order. */
    private static void demoContract() {
        MinHeap heap = new MinHeap();
        for (int priority : new int[] {42, 17, 93, 8, 55, 23, 71}) {
            heap.add(priority);
        }
        check(heap.size() == 7, "demo: seven priorities stored");
        check(heap.peek() == 8, "demo: peek is 8");
        check(drain(heap).equals(List.of(8, 17, 23, 42, 55, 71, 93)), "demo: the first drain is ascending");
        check(heap.isEmpty(), "demo: the first drain empties the heap");

        int handleOf61 = -1;
        for (int priority : new int[] {4, 61, 19, 88}) {
            int handle = heap.add(priority);
            if (priority == 61) {
                handleOf61 = handle;
            }
        }
        check(heap.peek() == 4, "demo: peek is 4");
        check(heap.changePriority(handleOf61, 2), "demo: the handle add returned for 61 is accepted");
        check(heap.peek() == 2, "demo: peek is 2 after the change");
        check(heap.size() == 4, "demo: the change keeps the size at 4");
        check(drain(heap).equals(List.of(2, 4, 19, 88)), "demo: the second drain is ascending");

        int[] unsorted = {9, 3, 7, 1, 8, 2};
        MinHeap built = MinHeap.heapify(unsorted);
        check(built.peek() == 1, "demo: heapify peek is 1");
        check(built.size() == 6, "demo: heapify size is 6");
        check(drain(built).equals(List.of(1, 2, 3, 7, 8, 9)), "demo: the heapify drain is ascending");
        check(built.isEmpty(), "demo: the heapified heap drains empty");
    }

    // ------------------------------------------------------ empty and order

    /** An empty heap has no minimum, and a polled element's handle dies with it. */
    private static void emptyHeap() {
        MinHeap heap = new MinHeap();
        check(heap.size() == 0, "empty: size 0");
        check(heap.isEmpty(), "empty: isEmpty");
        expectIllegalState(heap::peek, "empty: peek");
        expectIllegalState(heap::poll, "empty: poll");
        check(!heap.changePriority(0, 5), "empty: handle 0 is not live");
        check(!heap.changePriority(-1, 5), "empty: a negative handle is not live");

        MinHeap built = MinHeap.heapify(new int[0]);
        check(built.size() == 0 && built.isEmpty(), "empty: heapify of an empty array is empty");
        expectIllegalState(built::peek, "empty: heapified peek");
        expectIllegalState(built::poll, "empty: heapified poll");

        int handle = heap.add(5);
        check(heap.size() == 1 && !heap.isEmpty(), "empty: one element is not empty");
        check(heap.peek() == 5, "empty: peek 5");
        check(heap.poll() == 5, "empty: poll 5");
        check(heap.size() == 0 && heap.isEmpty(), "empty: empty again");
        expectIllegalState(heap::peek, "empty: peek after the last poll");
        expectIllegalState(heap::poll, "empty: poll after the last poll");
        expectRejected(heap, handle, 5, "empty: the handle of the polled element");

        MinHeap drained = new MinHeap();
        List<Integer> handles = new ArrayList<>();
        for (int index = 0; index < 10; index++) {
            handles.add(drained.add(nextInt(100)));
        }
        for (int index = 0; index < 10; index++) {
            drained.poll();
        }
        for (int drainedHandle : handles) {
            expectRejected(drained, drainedHandle, 0, "empty: handle " + drainedHandle + " after draining");
        }
    }

    /** Adds in scattered order, checks the minimum at every step and drains ascending. */
    private static void addPollOrder() {
        MinHeap heap = new MinHeap();
        List<Integer> model = new ArrayList<>();
        for (int value : new int[] {5, 3, 8, 1, 9, 2, 7, 4, 6, 0}) {
            heap.add(value);
            model.add(value);
            model.sort(null);
            check(heap.size() == model.size(), "order: size after adding " + value);
            check(heap.peek() == model.get(0), "order: peek after adding " + value);
        }
        check(drain(heap).equals(model), "order: the drain gives non-decreasing priorities");
        check(heap.isEmpty(), "order: the heap is empty after the drain");
    }

    // -------------------------------------------------------- change priority

    /** changePriority moves elements up and down, including no-op changes. */
    private static void changePriorityBothDirections() {
        MinHeap heap = new MinHeap();
        int handle10 = heap.add(10);
        int handle20 = heap.add(20);
        int handle30 = heap.add(30);
        int handle40 = heap.add(40);
        check(heap.changePriority(handle40, 5), "directions: raise the priority of 40 to 5");
        check(heap.peek() == 5, "directions: peek 5 after the raise");
        check(heap.size() == 4, "directions: a change keeps the size at 4");
        check(heap.changePriority(handle10, 100), "directions: lower the priority of 10 to 100");
        check(heap.peek() == 5, "directions: peek 5 after lowering 10 to 100");
        check(heap.changePriority(handle20, 20), "directions: setting the current priority is accepted");
        check(heap.peek() == 5, "directions: a no-op change keeps peek at 5");
        check(heap.changePriority(handle30, 1), "directions: raise the priority of 30 to 1");
        check(heap.peek() == 1, "directions: peek 1 after raising 30");
        check(heap.changePriority(handle30, 50), "directions: lower the same handle from 1 to 50");
        check(heap.peek() == 5, "directions: peek 5 after lowering the same handle");
        check(heap.size() == 4, "directions: repeated changes keep the size at 4");
        check(drain(heap).equals(List.of(5, 20, 50, 100)), "directions: the drain reflects every change");

        MinHeap extremes = new MinHeap();
        int handle = extremes.add(0);
        check(extremes.changePriority(handle, Integer.MAX_VALUE), "directions: change to MAX_VALUE");
        check(extremes.peek() == Integer.MAX_VALUE, "directions: MAX_VALUE is the minimum");
        check(extremes.changePriority(handle, Integer.MIN_VALUE), "directions: change MAX_VALUE to MIN_VALUE");
        check(extremes.peek() == Integer.MIN_VALUE, "directions: MIN_VALUE is the minimum");
        check(extremes.poll() == Integer.MIN_VALUE, "directions: the changed element is polled");
    }

    // ----------------------------------------------------------- duplicates

    /** Equal priorities are allowed, and the order among them is not asserted. */
    private static void duplicates() {
        MinHeap heap = new MinHeap();
        List<Integer> expected = new ArrayList<>();
        for (int value : new int[] {7, 3, 7, 3, 7, 3, 7, 3, 7, 3, 7, 3}) {
            heap.add(value);
            expected.add(value);
        }
        expected.sort(null);
        check(drain(heap).equals(expected), "duplicates: the drain is non-decreasing");

        MinHeap moved = new MinHeap();
        int first7 = moved.add(7);
        moved.add(7);
        moved.add(7);
        moved.add(3);
        check(moved.changePriority(first7, 0), "duplicates: one of three equal priorities is moved");
        check(moved.peek() == 0, "duplicates: the moved duplicate becomes the minimum");
        check(moved.poll() == 0, "duplicates: the moved element is polled first");
        check(moved.size() == 3, "duplicates: moving a duplicate keeps the size");

        int[] repeated = new int[200];
        for (int index = 0; index < repeated.length; index++) {
            repeated[index] = index % 4;
        }
        MinHeap built = MinHeap.heapify(repeated);
        List<Integer> drained = drain(built);
        check(drained.size() == repeated.length, "duplicates: heapify drains every element");
        boolean sorted = true;
        for (int index = 1; index < drained.size(); index++) {
            sorted &= drained.get(index - 1) <= drained.get(index);
        }
        check(sorted, "duplicates: heapify drains in non-decreasing order");

        int[] equal = new int[1_000];
        Arrays.fill(equal, 5);
        MinHeap same = MinHeap.heapify(equal);
        List<Integer> allEqual = drain(same);
        check(allEqual.size() == 1_000, "duplicates: 1,000 equal priorities drain");
        boolean everyFive = true;
        for (int value : allEqual) {
            everyFive &= value == 5;
        }
        check(everyFive, "duplicates: every drained priority is 5");
    }

    // ------------------------------------------------------------- heapify

    /** heapify from random arrays equals repeated add and leaves the input alone. */
    private static void heapifyMatchesRepeatedAdd() {
        for (int count : new int[] {0, 1, 2, 3, 4, 5, 7, 8, 15, 16, 17, 31, 100, 1_000}) {
            int[] values = new int[count];
            for (int index = 0; index < count; index++) {
                values[index] = nextInt(50);
            }
            int[] copy = values.clone();
            MinHeap built = MinHeap.heapify(values);
            check(Arrays.equals(values, copy), "heapify: the input array is not modified at " + count);
            check(built.size() == count, "heapify: size at " + count);
            verifyStructure(built, "heapify at " + count);
            List<Integer> expected = new ArrayList<>();
            for (int value : copy) {
                expected.add(value);
            }
            expected.sort(null);
            check(drain(built).equals(expected), "heapify: the drain at " + count);
            MinHeap pushed = new MinHeap();
            for (int value : copy) {
                pushed.add(value);
            }
            check(drain(pushed).equals(expected), "heapify: repeated add agrees at " + count);
        }

        // Every handle a heapified heap issues is valid and addresses its own element.
        int[] values = new int[500];
        for (int index = 0; index < values.length; index++) {
            values[index] = nextInt(1_000);
        }
        MinHeap built = MinHeap.heapify(values);
        int[] handles = snapshot(HANDLES, built);
        int[] priorities = snapshot(PRIORITIES, built);
        int[] slotOfHandle = snapshot(SLOT_OF_HANDLE, built);
        boolean[] seen = new boolean[slotOfHandle.length];
        for (int slot = 0; slot < built.size(); slot++) {
            int handle = handles[slot];
            check(handle >= 0 && handle < seen.length, "heapify handles: handle in range at slot " + slot);
            if (handle >= 0 && handle < seen.length) {
                check(!seen[handle], "heapify handles: handle " + handle + " appears twice");
                seen[handle] = true;
            }
            check(built.changePriority(handle, priorities[slot]), "heapify handles: slot " + slot + " handle is live");
        }
        check(built.size() == values.length, "heapify handles: no-op changes keep the size");
        verifyStructure(built, "heapify handles after no-op changes");

        // A large reversed array builds in one bottom-up pass and drains ascending.
        int[] large = new int[100_000];
        for (int index = 0; index < large.length; index++) {
            large[index] = large.length - index;
        }
        MinHeap big = MinHeap.heapify(large);
        check(big.size() == large.length, "heapify: 100,000 reversed priorities");
        check(big.peek() == 1, "heapify: the minimum of the large reversed array");
        verifyStructure(big, "heapify at 100,000 reversed");
        int previous = Integer.MIN_VALUE;
        for (int index = 0; index < large.length; index++) {
            int value = big.poll();
            check(value >= previous, "heapify: the large drain ascends at index " + index);
            previous = value;
        }
        check(big.isEmpty(), "heapify: the large heap drains empty");
    }

    // ------------------------------------------------------------- handles

    /** 5,000 changes in both directions leave every live handle valid after the swaps. */
    private static void handlesAfterManySwaps() {
        MinHeap heap = new MinHeap();
        Model model = new Model();
        for (int index = 0; index < 1_000; index++) {
            int priority = nextInt(100_000);
            model.add(heap.add(priority), priority);
        }
        for (int round = 0; round < 5_000; round++) {
            int handle = model.handleAt(nextInt(model.handleCount()));
            int priority = nextInt(100_000);
            check(heap.changePriority(handle, priority), "swaps: a live handle changes at round " + round);
            model.change(handle, priority);
            if (round % 500 == 0) {
                verifyAgainstModel(heap, model, "swaps at round " + round);
            }
        }
        verifyAgainstModel(heap, model, "swaps after 5,000 changes");
        for (int index = 0; index < model.handleCount(); index++) {
            int handle = model.handleAt(index);
            int priority = model.priorityOf(handle);
            check(heap.changePriority(handle, priority), "swaps: handle " + handle + " still addresses its element");
        }
        verifyAgainstModel(heap, model, "swaps after the live handle sweep");
        check(drain(heap).equals(model.sortedSnapshot()), "swaps: the drain after 5,000 changes");
    }

    // --------------------------------------------------------- differential

    /** 100,000 random add, poll and changePriority operations against the model. */
    private static void differential() {
        MinHeap heap = new MinHeap();
        Model model = new Model();
        List<Integer> deadHandles = new ArrayList<>();
        for (int operation = 0; operation < 100_000; operation++) {
            String where = "differential at operation " + operation;
            int action = nextInt(100);
            if (action < 40 || model.size() < 40) {
                int priority = nextInt(1_000);
                model.add(heap.add(priority), priority);
            } else if (action < 65) {
                pollAndCompare(heap, model, deadHandles, where);
            } else if (action < 90) {
                int handle = model.handleAt(nextInt(model.handleCount()));
                int priority = nextInt(1_000);
                check(heap.changePriority(handle, priority), where + ": change of a live handle");
                model.change(handle, priority);
            } else if (action < 95) {
                check(heap.size() == model.size(), where + ": size");
                check(heap.isEmpty() == model.isEmpty(), where + ": isEmpty");
                if (!model.isEmpty()) {
                    check(heap.peek() == model.min(), where + ": peek");
                }
            } else {
                for (int burst = 0; burst < 20 && !model.isEmpty(); burst++) {
                    pollAndCompare(heap, model, deadHandles, where + ", churn poll " + burst);
                }
                for (int burst = 0; burst < 20; burst++) {
                    int priority = nextInt(1_000);
                    model.add(heap.add(priority), priority);
                }
            }
            check(heap.size() == model.size(), where + ": size after the operation");
            if (!model.isEmpty()) {
                check(heap.peek() == model.min(), where + ": peek after the operation");
            }
            while (model.size() > 700) {
                pollAndCompare(heap, model, deadHandles, where + ", bounded poll");
            }
            if (!deadHandles.isEmpty() && operation % 500 == 0) {
                expectRejectedLight(heap, deadHandles.get(nextInt(deadHandles.size())), where + ", stale handle");
            }
            if (operation % 1_000 == 0) {
                verifyAgainstModel(heap, model, where);
            }
        }
        verifyAgainstModel(heap, model, "differential at the end");
        check(drain(heap).equals(model.sortedSnapshot()), "differential: the final drain");
        check(heap.isEmpty(), "differential: empty after the final drain");
    }

    /** 30,000 cycles that keep 400 priorities live while polling, adding and changing. */
    private static void churn() {
        final int target = 400;
        MinHeap heap = new MinHeap();
        Model model = new Model();
        List<Integer> deadHandles = new ArrayList<>();
        while (model.size() < target) {
            int priority = nextInt(1_000_000);
            model.add(heap.add(priority), priority);
        }
        for (int cycle = 0; cycle < 30_000; cycle++) {
            pollAndCompare(heap, model, deadHandles, "churn at cycle " + cycle);
            int priority = nextInt(1_000_000);
            model.add(heap.add(priority), priority);
            int handle = model.handleAt(nextInt(model.handleCount()));
            int changed = nextInt(1_000_000);
            check(heap.changePriority(handle, changed), "churn: a live handle changes at cycle " + cycle);
            model.change(handle, changed);
            check(heap.size() == target, "churn: the size stays at " + target + " at cycle " + cycle);
            if (cycle % 1_000 == 0) {
                verifyAgainstModel(heap, model, "churn at cycle " + cycle);
            }
        }
        verifyAgainstModel(heap, model, "churn at the end");
        check(drain(heap).equals(model.sortedSnapshot()), "churn: the final drain");
    }

    // ------------------------------------------------------ invalid handles

    /** Stale and unknown handles are refused and leave every array untouched. */
    private static void invalidHandles() {
        MinHeap heap = new MinHeap();
        for (int index = 0; index < 100; index++) {
            heap.add(nextInt(1_000));
        }
        verifyStructure(heap, "invalid handles: the initial heap");
        int poppedHandle = snapshot(HANDLES, heap)[0];
        heap.poll();
        expectRejected(heap, poppedHandle, 0, "invalid handles: the popped element's handle");
        expectRejected(heap, poppedHandle, -1, "invalid handles: the popped handle again");
        expectRejected(heap, -1, 5, "invalid handles: a negative handle");
        expectRejected(heap, Integer.MIN_VALUE, 5, "invalid handles: MIN_VALUE as a handle");
        expectRejected(heap, 100_000, 5, "invalid handles: a handle far beyond the issued ids");
        verifyStructure(heap, "invalid handles: after the rejections");
        check(heap.size() == 99, "invalid handles: the rejections leave the size at 99");

        MinHeap small = new MinHeap();
        small.add(4);
        small.add(6);
        int[] smallSlots = snapshot(SLOT_OF_HANDLE, small);
        for (int handle = 2; handle < smallSlots.length; handle++) {
            expectRejected(small, handle, 1, "invalid handles: never issued handle " + handle);
        }

        int liveHandle = snapshot(HANDLES, heap)[0];
        check(heap.changePriority(liveHandle, -100), "invalid handles: a live handle still changes");
        check(heap.peek() == -100, "invalid handles: the live change takes effect");
        verifyStructure(heap, "invalid handles: after the live change");

        try {
            MinHeap.heapify(null);
            check(false, "invalid handles: heapify(null) should throw NullPointerException");
        } catch (NullPointerException expected) {
            check(expected.getMessage() != null && expected.getMessage().contains("priorities"),
                    "invalid handles: heapify(null) names its argument");
        }
    }

    // ------------------------------------------------------------ extremes

    /** Integer.MIN_VALUE and Integer.MAX_VALUE pass through every operation. */
    private static void intExtremes() {
        MinHeap heap = new MinHeap();
        heap.add(Integer.MAX_VALUE);
        heap.add(0);
        heap.add(Integer.MIN_VALUE);
        check(heap.peek() == Integer.MIN_VALUE, "extremes: MIN_VALUE is the minimum");
        check(heap.poll() == Integer.MIN_VALUE, "extremes: MIN_VALUE is polled first");
        check(heap.poll() == 0, "extremes: 0 is polled second");
        check(heap.poll() == Integer.MAX_VALUE, "extremes: MAX_VALUE is polled last");
        check(heap.isEmpty(), "extremes: the extremes drain");

        MinHeap changed = new MinHeap();
        int handle = changed.add(0);
        changed.add(1);
        check(changed.changePriority(handle, Integer.MAX_VALUE), "extremes: change 0 to MAX_VALUE");
        check(changed.peek() == 1, "extremes: peek after changing to MAX_VALUE");
        check(changed.changePriority(handle, Integer.MIN_VALUE), "extremes: change MAX_VALUE to MIN_VALUE");
        check(changed.peek() == Integer.MIN_VALUE, "extremes: peek after changing to MIN_VALUE");

        MinHeap built = MinHeap.heapify(new int[] {Integer.MAX_VALUE, 0, Integer.MIN_VALUE, -1, 1});
        check(built.poll() == Integer.MIN_VALUE, "extremes: heapify MIN_VALUE first");
        check(built.poll() == -1, "extremes: heapify -1 second");
        check(built.poll() == 0, "extremes: heapify 0 third");
        check(built.poll() == 1, "extremes: heapify 1 fourth");
        check(built.poll() == Integer.MAX_VALUE, "extremes: heapify MAX_VALUE last");
    }

    // ------------------------------------------------------------- the drain

    /** 100,000 added priorities drain in non-decreasing order. */
    private static void massDrain() {
        final int count = 100_000;
        MinHeap heap = new MinHeap();
        for (int index = 0; index < count; index++) {
            heap.add(nextInt(1_000_000));
        }
        check(heap.size() == count, "mass drain: size " + count);
        int previous = Integer.MIN_VALUE;
        int drained = 0;
        while (!heap.isEmpty()) {
            int value = heap.poll();
            check(value >= previous, "mass drain: non-decreasing at index " + drained);
            previous = value;
            drained++;
        }
        check(drained == count, "mass drain: drained " + drained + " of " + count);
        expectIllegalState(heap::poll, "mass drain: poll after the drain");
    }

    // -------------------------------------------------------------- helpers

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

    /** Polls every priority and returns them in that order. */
    private static List<Integer> drain(MinHeap heap) {
        List<Integer> priorities = new ArrayList<>();
        while (!heap.isEmpty()) {
            priorities.add(heap.poll());
        }
        return priorities;
    }

    private static void pollAndCompare(MinHeap heap, Model model, List<Integer> deadHandles, String where) {
        int expected = model.min();
        int heapHandle = array(HANDLES, heap)[0];
        int actual = heap.poll();
        check(actual == expected, where + ": poll returned " + actual + " instead of " + expected);
        check(model.poll(heapHandle) == expected, where + ": the model agrees on the polled priority");
        deadHandles.add(heapHandle);
        if (deadHandles.size() > 32) {
            deadHandles.remove(0);
        }
    }

    private static void expectIllegalState(Runnable operation, String what) {
        try {
            operation.run();
            check(false, what + ": expected IllegalStateException");
        } catch (IllegalStateException expected) {
            check(expected.getMessage() != null && expected.getMessage().contains("empty"),
                    what + ": the message names the empty heap");
        }
    }

    /** A rejected handle must not change the size or any of the three arrays. */
    private static void expectRejected(MinHeap heap, int handle, int priority, String what) {
        int size = heap.size();
        int[] beforePriorities = snapshot(PRIORITIES, heap);
        int[] beforeHandles = snapshot(HANDLES, heap);
        int[] beforeSlots = snapshot(SLOT_OF_HANDLE, heap);
        boolean accepted = heap.changePriority(handle, priority);
        check(!accepted, what + ": changePriority should return false");
        check(heap.size() == size, what + ": the rejection changed the size");
        check(Arrays.equals(beforePriorities, array(PRIORITIES, heap)), what + ": the rejection changed a priority");
        check(Arrays.equals(beforeHandles, array(HANDLES, heap)), what + ": the rejection changed a handle");
        check(Arrays.equals(beforeSlots, array(SLOT_OF_HANDLE, heap)), what + ": the rejection changed the index map");
    }

    /** A cheaper rejection check for the long random runs: size and structure only. */
    private static void expectRejectedLight(MinHeap heap, int handle, String where) {
        int size = heap.size();
        check(!heap.changePriority(handle, -1), where + ": a stale or unknown handle is rejected");
        check(heap.size() == size, where + ": the rejection keeps the size");
        verifyStructure(heap, where + " after the rejection");
    }

    // --------------------------------------------------- structural checks

    private static Field accessible(String name) {
        try {
            Field field = MinHeap.class.getDeclaredField(name);
            field.setAccessible(true);
            return field;
        } catch (NoSuchFieldException e) {
            throw new IllegalStateException("MinHeap." + name + " is missing", e);
        }
    }

    private static Object read(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException(e);
        }
    }

    /** The live array itself, for read-only checks. */
    private static int[] array(Field field, MinHeap heap) {
        return (int[]) read(field, heap);
    }

    /** A copy of the array, for comparisons around a mutation. */
    private static int[] snapshot(Field field, MinHeap heap) {
        return array(field, heap).clone();
    }

    /** Checks the array layout, the index map and the parent <= child property. */
    private static void verifyStructure(MinHeap heap, String where) {
        int size = heap.size();
        int storedSize = (Integer) read(SIZE, heap);
        int[] priorities = array(PRIORITIES, heap);
        int[] handles = array(HANDLES, heap);
        int[] slotOfHandle = array(SLOT_OF_HANDLE, heap);
        check(storedSize == size, where + ": the stored size " + storedSize + " should be " + size);
        check(heap.isEmpty() == (size == 0), where + ": isEmpty disagrees with the size");
        check(size <= priorities.length && size <= handles.length && size <= slotOfHandle.length,
                where + ": " + size + " elements do not fit the arrays");
        boolean[] seen = new boolean[slotOfHandle.length];
        for (int slot = 0; slot < size; slot++) {
            int handle = handles[slot];
            check(handle >= 0 && handle < slotOfHandle.length,
                    where + ": handle " + handle + " is out of range at slot " + slot);
            if (handle >= 0 && handle < slotOfHandle.length) {
                check(!seen[handle], where + ": handle " + handle + " appears twice in the heap array");
                seen[handle] = true;
                check(slotOfHandle[handle] == slot, where + ": the index map puts handle " + handle
                        + " at slot " + slotOfHandle[handle] + " instead of " + slot);
            }
            if (slot > 0) {
                check(priorities[(slot - 1) / 2] <= priorities[slot],
                        where + ": the heap property fails at slot " + slot);
            }
        }
    }

    /** The structural checks plus every live slot's priority against the model. */
    private static void verifyAgainstModel(MinHeap heap, Model model, String where) {
        verifyStructure(heap, where);
        check(heap.size() == model.size(), where + ": the heap size should be " + model.size());
        check(model.handleCount() == heap.size(), where + ": the model holds " + model.handleCount() + " live handles");
        int[] priorities = array(PRIORITIES, heap);
        int[] handles = array(HANDLES, heap);
        for (int slot = 0; slot < heap.size(); slot++) {
            int handle = handles[slot];
            Integer expected = model.priorityOf(handle);
            check(expected != null && priorities[slot] == expected.intValue(), where + ": slot " + slot
                    + " holds " + priorities[slot] + " for handle " + handle + " but the model says " + expected);
        }
    }

    // ---------------------------------------------------------------- model

    /** A sorted ArrayList of live priorities with the handle that owns each one. */
    private static final class Model {
        private final List<Integer> sorted = new ArrayList<>();
        private final Map<Integer, Integer> priorityOfHandle = new HashMap<>();
        private final List<Integer> liveHandles = new ArrayList<>();

        void add(int handle, int priority) {
            sorted.add(lowerBound(priority), priority);
            priorityOfHandle.put(handle, priority);
            liveHandles.add(handle);
        }

        int size() {
            return sorted.size();
        }

        boolean isEmpty() {
            return sorted.isEmpty();
        }

        int min() {
            return sorted.get(0);
        }

        int handleCount() {
            return liveHandles.size();
        }

        int handleAt(int index) {
            return liveHandles.get(index);
        }

        Integer priorityOf(int handle) {
            return priorityOfHandle.get(handle);
        }

        List<Integer> sortedSnapshot() {
            return new ArrayList<>(sorted);
        }

        /** Removes the minimum and the given live handle that owns it. */
        int poll(int handle) {
            int expected = sorted.remove(0);
            Integer stored = priorityOfHandle.remove(handle);
            if (stored == null) {
                throw new IllegalStateException("the heap polled handle " + handle + " that the model does not hold");
            }
            if (stored.intValue() != expected) {
                throw new IllegalStateException("the heap polled handle " + handle + " with priority "
                        + stored + " while the model minimum is " + expected);
            }
            int index = liveHandles.indexOf(handle);
            if (index < 0) {
                throw new IllegalStateException("handle " + handle + " is missing from the model's live list");
            }
            liveHandles.set(index, liveHandles.get(liveHandles.size() - 1));
            liveHandles.remove(liveHandles.size() - 1);
            return expected;
        }

        /** Moves a live handle to a new priority in the sorted multiset. */
        void change(int handle, int priority) {
            Integer previous = priorityOfHandle.get(handle);
            if (previous == null) {
                throw new IllegalStateException("the model does not hold handle " + handle);
            }
            sorted.remove(lowerBound(previous.intValue()));
            sorted.add(lowerBound(priority), priority);
            priorityOfHandle.put(handle, priority);
        }

        private int lowerBound(int key) {
            int low = 0;
            int high = sorted.size();
            while (low < high) {
                int middle = (low + high) >>> 1;
                if (sorted.get(middle) < key) {
                    low = middle + 1;
                } else {
                    high = middle;
                }
            }
            return low;
        }
    }
}
