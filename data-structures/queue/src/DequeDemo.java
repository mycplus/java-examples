import java.util.ArrayDeque;

/*
 * DequeDemo.java: java.util.ArrayDeque operations and monotonic deque sliding-window maxima.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build DequeDemo
 */
public final class DequeDemo {
    private static void line(String text) {
        System.out.print(text + "\n");
    }

    /** Maxima of every window of k values, computed once per value with a monotonic deque. */
    static int[] slidingWindowMax(int[] values, int k) {
        if (k <= 0 || k > values.length) {
            throw new IllegalArgumentException("k must be between 1 and the array length");
        }
        ArrayDeque<Integer> window = new ArrayDeque<>();   // indexes, values strictly decreasing
        int[] maxima = new int[values.length - k + 1];
        for (int i = 0; i < values.length; i++) {
            while (!window.isEmpty() && window.peekFirst() <= i - k) {
                window.removeFirst();          // that index has left the window
            }
            while (!window.isEmpty() && values[window.peekLast()] <= values[i]) {
                window.removeLast();           // values[i] dominates the tail
            }
            window.addLast(i);
            if (i >= k - 1) {
                maxima[i - k + 1] = values[window.peekFirst()];
            }
        }
        return maxima;
    }

    private static String join(int[] values) {
        StringBuilder text = new StringBuilder();
        for (int value : values) {
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(value);
        }
        return text.toString();
    }

    public static void main(String[] args) {
        line("deque");
        ArrayDeque<Integer> deque = new ArrayDeque<>();
        deque.addFirst(2);
        deque.addLast(3);
        line("push_front 2, push_back 3 -> front " + deque.getFirst()
                + ", back " + deque.getLast() + ", size " + deque.size());
        deque.addFirst(1);
        deque.addLast(4);
        line("push_front 1, push_back 4 -> front " + deque.getFirst()
                + ", back " + deque.getLast() + ", size " + deque.size());
        int front = deque.removeFirst();
        int back = deque.removeLast();
        line("pop_front -> " + front + ", pop_back -> " + back + ", size " + deque.size());

        int[] values = {1, 3, -1, -3, 5, 3, 6, 7};
        line("sliding window max, k = 3: " + join(slidingWindowMax(values, 3)));
    }
}
