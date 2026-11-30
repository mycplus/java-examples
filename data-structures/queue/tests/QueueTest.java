import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.NoSuchElementException;
import java.util.function.Supplier;

/** Dependency-free tests: run with {@code java -ea -cp build QueueTest}. */
public final class QueueTest {
    private static int failures;

    private static void check(boolean ok, String what) {
        if (!ok) {
            System.err.println("CHECK failed: " + what);
            failures++;
        }
    }

    /** Adapts the growable and linked queues to one interface for the shared tests. */
    private interface IntQueue {
        void push(int value);
        int pop();
        int front();
        boolean isEmpty();
        int size();
    }

    private static IntQueue wrap(ArrayQueue<Integer> queue) {
        return new IntQueue() {
            public void push(int value) { queue.push(value); }
            public int pop() { return queue.pop(); }
            public int front() { return queue.front(); }
            public boolean isEmpty() { return queue.isEmpty(); }
            public int size() { return queue.size(); }
        };
    }

    private static IntQueue wrap(LinkedQueue<Integer> queue) {
        return new IntQueue() {
            public void push(int value) { queue.push(value); }
            public int pop() { return queue.pop(); }
            public int front() { return queue.front(); }
            public boolean isEmpty() { return queue.isEmpty(); }
            public int size() { return queue.size(); }
        };
    }

    private static long state = 88172645463325252L;

    private static long nextRand() {
        state ^= state << 13;
        state ^= state >>> 7;
        state ^= state << 17;
        return state;
    }

    /** Random pushes, pops and front checks against java.util.ArrayDeque. */
    private static void differential(String name, Supplier<IntQueue> make) {
        IntQueue queue = make.get();
        Deque<Integer> model = new ArrayDeque<>();
        for (int i = 0; i < 100_000; i++) {
            long r = nextRand();
            if (Long.remainderUnsigned(r, 3) != 0) {
                int value = (int) Long.remainderUnsigned(r, 1_000_000) - 500_000;
                queue.push(value);
                model.addLast(value);
            } else if (model.isEmpty()) {
                check(queue.isEmpty(), name + ": empty when model is empty");
            } else {
                check(queue.pop() == model.removeFirst(), name + ": pop order");
            }
            check(queue.size() == model.size(), name + ": size");
            if (!model.isEmpty()) {
                check(queue.front() == model.peekFirst(), name + ": front");
            }
        }
        while (!model.isEmpty()) {
            check(queue.pop() == model.removeFirst(), name + ": final drain order");
        }
        check(queue.isEmpty(), name + ": final drain empties the queue");
    }

    /** Capacity is the number of slots, and a full ring returns false from push. */
    private static void ringCapacityAndWrap() {
        RingQueue<Integer> ring = new RingQueue<>(8);
        check(ring.capacity() == 8, "RingQueue: capacity is the number of slots");
        check(ring.isEmpty() && ring.size() == 0, "RingQueue: a new ring is empty");
        for (int value = 1; value <= 8; value++) {
            check(ring.push(value), "RingQueue: push below capacity");
        }
        check(ring.isFull() && ring.size() == 8, "RingQueue: full after 8 pushes");
        check(!ring.push(9), "RingQueue: push returns false when full");
        check(ring.size() == 8, "RingQueue: a failed push does not change size");
        check(ring.front() == 1, "RingQueue: front is the oldest value");
        for (int expect = 1; expect <= 4; expect++) {
            check(ring.pop() == expect, "RingQueue: FIFO order before the wrap");
        }
        check(!ring.isFull() && ring.size() == 4, "RingQueue: not full after 4 pops");
        for (int value = 9; value <= 12; value++) {
            check(ring.push(value), "RingQueue: push into the freed slots");
        }
        check(ring.isFull() && ring.front() == 5, "RingQueue: full and wrapped");
        for (int expect = 5; expect <= 12; expect++) {
            check(ring.pop() == expect, "RingQueue: FIFO order across the wrap");
        }
        check(ring.isEmpty(), "RingQueue: empty after the drain");
    }

    /** 100,000 operations keep the ring's FIFO order, size and full flag intact. */
    private static void ringWrapUnderLoad() {
        RingQueue<Integer> ring = new RingQueue<>(8);
        Deque<Integer> model = new ArrayDeque<>();
        for (int i = 0; i < 100_000; i++) {
            long r = nextRand();
            if (model.size() < 8 && (model.isEmpty() || Long.remainderUnsigned(r, 5) != 0)) {
                int value = (int) Long.remainderUnsigned(r, 1_000_000);
                check(ring.push(value), "RingQueue: push below capacity under load");
                model.addLast(value);
            } else if (!model.isEmpty()) {
                int popped = ring.pop();
                int expected = model.removeFirst();
                check(popped == expected, "RingQueue: pop order under load");
            }
            check(ring.size() == model.size(), "RingQueue: size under load");
            check(ring.isFull() == (model.size() == 8), "RingQueue: full flag under load");
            if (!model.isEmpty()) {
                int front = ring.front();
                int expected = model.peekFirst();
                check(front == expected, "RingQueue: front under load");
            }
        }
        while (!model.isEmpty()) {
            int popped = ring.pop();
            int expected = model.removeFirst();
            check(popped == expected, "RingQueue: final drain under load");
        }
        check(ring.isEmpty(), "RingQueue: empty after the load drain");
    }

    /** The bug this pins down: growth that copies physical order loses FIFO order after a wrap. */
    private static void growthAfterWrap() {
        ArrayQueue<Integer> queue = new ArrayQueue<>();   // initial capacity is 8
        for (int value = 1; value <= 8; value++) {
            queue.push(value);
        }
        for (int expect = 1; expect <= 4; expect++) {
            check(queue.pop() == expect, "growth after wrap: drain before the wrap");
        }
        for (int value = 9; value <= 12; value++) {
            queue.push(value);   // the tail wraps to the start of the array here
        }
        check(queue.size() == 8, "growth after wrap: full before growth");
        queue.push(13);          // the ninth value forces the array to double
        check(queue.size() == 9, "growth after wrap: size after growth");
        StringBuilder drained = new StringBuilder();
        while (!queue.isEmpty()) {
            if (drained.length() > 0) {
                drained.append(' ');
            }
            drained.append(queue.pop());
        }
        check("5 6 7 8 9 10 11 12 13".equals(drained.toString()),
                "growth after wrap: FIFO order preserved, got " + drained);
    }

    private static void expectNoSuchElement(Supplier<Integer> operation, String what) {
        try {
            operation.get();
            check(false, what + ": expected NoSuchElementException");
        } catch (NoSuchElementException e) {
            check("pop or front on an empty queue".equals(e.getMessage()),
                    what + ": exception message");
        }
    }

    private static void emptyErrors() {
        ArrayQueue<Integer> array = new ArrayQueue<>();
        check(array.isEmpty() && array.size() == 0, "ArrayQueue: a new queue is empty");
        expectNoSuchElement(array::pop, "ArrayQueue.pop");
        expectNoSuchElement(array::front, "ArrayQueue.front");
        check(array.isEmpty() && array.size() == 0, "ArrayQueue: a failed pop leaves it empty");

        LinkedQueue<Integer> linked = new LinkedQueue<>();
        check(linked.isEmpty() && linked.size() == 0, "LinkedQueue: a new queue is empty");
        expectNoSuchElement(linked::pop, "LinkedQueue.pop");
        expectNoSuchElement(linked::front, "LinkedQueue.front");
        check(linked.isEmpty() && linked.size() == 0, "LinkedQueue: a failed pop leaves it empty");

        RingQueue<Integer> ring = new RingQueue<>(4);
        check(ring.isEmpty() && ring.size() == 0, "RingQueue: a new ring is empty");
        expectNoSuchElement(ring::pop, "RingQueue.pop");
        expectNoSuchElement(ring::front, "RingQueue.front");

        try {
            new RingQueue<Integer>(0);
            check(false, "RingQueue: capacity 0 is rejected");
        } catch (IllegalArgumentException e) {
            check(e.getMessage().startsWith("capacity must be positive"),
                    "RingQueue: capacity exception message");
        }
        try {
            new RingQueue<Integer>(-1);
            check(false, "RingQueue: a negative capacity is rejected");
        } catch (IllegalArgumentException e) {
            check(e.getMessage().startsWith("capacity must be positive"),
                    "RingQueue: negative capacity exception message");
        }
    }

    /** Extreme int values pass through both queues in FIFO order. */
    private static void extremes() {
        int[] values = {Integer.MIN_VALUE, -1, 0, 1, Integer.MAX_VALUE};
        ArrayQueue<Integer> array = new ArrayQueue<>();
        LinkedQueue<Integer> linked = new LinkedQueue<>();
        for (int value : values) {
            array.push(value);
            linked.push(value);
        }
        for (int value : values) {
            check(array.pop() == value, "ArrayQueue: extreme value order");
            check(linked.pop() == value, "LinkedQueue: extreme value order");
        }
    }

    /** null is an ordinary storable value, unlike java.util.ArrayDeque. */
    private static void nulls() {
        ArrayQueue<String> array = new ArrayQueue<>();
        array.push(null);
        check(array.size() == 1 && array.front() == null, "ArrayQueue: stores null");
        check(array.pop() == null && array.isEmpty(), "ArrayQueue: pops null");
        LinkedQueue<String> linked = new LinkedQueue<>();
        linked.push(null);
        check(linked.size() == 1 && linked.front() == null, "LinkedQueue: stores null");
        check(linked.pop() == null && linked.isEmpty(), "LinkedQueue: pops null");
    }

    /** A million elements drain in order, through both dynamic queues. */
    private static void millionElementDrain() {
        ArrayQueue<Integer> array = new ArrayQueue<>();
        LinkedQueue<Integer> linked = new LinkedQueue<>();
        for (int i = 0; i < 1_000_000; i++) {
            array.push(i);
            linked.push(i);
        }
        check(array.size() == 1_000_000, "ArrayQueue: size with 1,000,000 elements");
        check(linked.size() == 1_000_000, "LinkedQueue: size with 1,000,000 elements");
        for (int i = 0; i < 1_000_000; i++) {
            if (array.pop() != i) {
                check(false, "ArrayQueue: 1,000,000-element drain at index " + i);
                break;
            }
            if (linked.pop() != i) {
                check(false, "LinkedQueue: 1,000,000-element drain at index " + i);
                break;
            }
        }
        check(array.isEmpty() && linked.isEmpty(), "1,000,000-element drain empties both queues");
    }

    private static int[] bruteForceMax(int[] values, int k) {
        int[] maxima = new int[values.length - k + 1];
        for (int i = 0; i + k <= values.length; i++) {
            int max = Integer.MIN_VALUE;
            for (int j = i; j < i + k; j++) {
                max = Math.max(max, values[j]);
            }
            maxima[i] = max;
        }
        return maxima;
    }

    /** The monotonic deque behind the demo matches a nested loop for every window size. */
    private static void slidingWindowMaxima() {
        int[] sample = {1, 3, -1, -3, 5, 3, 6, 7};
        check(Arrays.equals(new int[] {3, 3, 5, 5, 6, 7},
                DequeDemo.slidingWindowMax(sample, 3)), "DequeDemo: the article's sample maxima");
        int[] values = new int[100];
        for (int i = 0; i < values.length; i++) {
            values[i] = (int) nextRand();
        }
        for (int k = 1; k <= values.length; k++) {
            check(Arrays.equals(bruteForceMax(values, k), DequeDemo.slidingWindowMax(values, k)),
                    "DequeDemo: maxima match a nested loop for k = " + k);
        }
        try {
            DequeDemo.slidingWindowMax(sample, 0);
            check(false, "DequeDemo: window size 0 is rejected");
        } catch (IllegalArgumentException e) {
            check(e.getMessage().startsWith("k must be between"), "DequeDemo: window exception message");
        }
    }

    public static void main(String[] args) {
        differential("ArrayQueue", () -> wrap(new ArrayQueue<>()));
        differential("LinkedQueue", () -> wrap(new LinkedQueue<>()));
        ringCapacityAndWrap();
        ringWrapUnderLoad();
        growthAfterWrap();
        emptyErrors();
        extremes();
        nulls();
        millionElementDrain();
        slidingWindowMaxima();
        if (failures != 0) {
            System.err.println(failures + " check(s) failed");
            System.exit(1);
        }
        System.out.println("queues: all tests passed");
    }
}
