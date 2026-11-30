/*
 * HeapDemo.java: prints the article's ordered priority queue demo output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build HeapDemo
 */
public final class HeapDemo {
    private HeapDemo() {
    }

    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    /** Comma-separated priorities as the contract spells the input lists. */
    private static String listed(int[] priorities) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < priorities.length; index++) {
            if (index > 0) {
                text.append(", ");
            }
            text.append(priorities[index]);
        }
        return text.toString();
    }

    /** Polls the heap until it is empty and returns the priorities in that order. */
    private static String drain(MinHeap heap) {
        StringBuilder text = new StringBuilder();
        while (!heap.isEmpty()) {
            if (text.length() > 0) {
                text.append(' ');
            }
            text.append(heap.poll());
        }
        return text.toString();
    }

    public static void main(String[] args) {
        line("binary heap priority queue, smaller number is higher priority");

        MinHeap heap = new MinHeap();
        int[] first = {42, 17, 93, 8, 55, 23, 71};
        for (int priority : first) {
            heap.add(priority);
        }
        line("push " + listed(first) + " -> size " + heap.size() + ", peek " + heap.peek());
        line("pop until empty: " + drain(heap) + " -> size " + heap.size());

        int[] second = {4, 61, 19, 88};
        int handleOf61 = -1;
        for (int priority : second) {
            int handle = heap.add(priority);
            if (priority == 61) {
                handleOf61 = handle;   // the demo uses the handle add returned, it never searches
            }
        }
        line("push " + listed(second) + " -> peek " + heap.peek());
        heap.changePriority(handleOf61, 2);
        line("change 61 to 2 -> peek " + heap.peek() + ", size " + heap.size());
        line("pop until empty: " + drain(heap) + " -> size " + heap.size());

        int[] unsorted = {9, 3, 7, 1, 8, 2};
        MinHeap built = MinHeap.heapify(unsorted);
        line("heapify " + listed(unsorted) + " -> peek " + built.peek() + ", size " + built.size());
        line("pop until empty: " + drain(built) + " -> size " + built.size());
    }
}
