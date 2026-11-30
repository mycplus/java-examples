/*
 * ArrayQueueDemo.java: prints the article's growable array queue and ring queue output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build ArrayQueueDemo
 */
public final class ArrayQueueDemo {
    private static void line(String text) {
        System.out.print(text + "\n");
    }

    private static String drainAll(ArrayQueue<Integer> queue) {
        StringBuilder drained = new StringBuilder();
        while (!queue.isEmpty()) {
            if (drained.length() > 0) {
                drained.append(' ');
            }
            drained.append(queue.pop());
        }
        return drained.toString();
    }

    private static String drainAll(RingQueue<Integer> queue) {
        StringBuilder drained = new StringBuilder();
        while (!queue.isEmpty()) {
            if (drained.length() > 0) {
                drained.append(' ');
            }
            drained.append(queue.pop());
        }
        return drained.toString();
    }

    public static void main(String[] args) {
        line("growable array queue");
        ArrayQueue<Integer> growable = new ArrayQueue<>();
        growable.push(10);
        growable.push(20);
        growable.push(30);
        line("push 10, 20, 30 -> front " + growable.front() + ", size " + growable.size());
        line("pop -> " + growable.pop() + ", front " + growable.front());
        growable.push(40);
        line("push 40 -> front " + growable.front() + ", size " + growable.size());
        line("drain -> " + drainAll(growable));
        line("empty -> " + growable.isEmpty());

        line("ring queue, capacity 8");
        RingQueue<Integer> ring = new RingQueue<>(8);
        for (int value = 1; value <= 8; value++) {
            ring.push(value);   // capacity 8, so all eight pushes succeed
        }
        line("push 1 to 8 -> full " + ring.isFull() + ", size " + ring.size()
                + ", front " + ring.front());
        line("pop -> " + ring.pop() + ", front " + ring.front() + ", size " + ring.size());
        ring.push(9);
        line("push 9 -> full " + ring.isFull() + ", size " + ring.size()
                + ", front " + ring.front());
        line("drain -> " + drainAll(ring));
        line("empty -> " + ring.isEmpty());
    }
}
