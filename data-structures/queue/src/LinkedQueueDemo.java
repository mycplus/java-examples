/*
 * LinkedQueueDemo.java: prints the article's linked queue output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build LinkedQueueDemo
 */
public final class LinkedQueueDemo {
    private static void line(String text) {
        System.out.print(text + "\n");
    }

    private static String drainAll(LinkedQueue<Integer> queue) {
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
        line("linked queue");
        LinkedQueue<Integer> queue = new LinkedQueue<>();
        queue.push(10);
        queue.push(20);
        queue.push(30);
        line("push 10, 20, 30 -> front " + queue.front() + ", size " + queue.size());
        line("pop -> " + queue.pop() + ", front " + queue.front());
        queue.push(40);
        line("push 40 -> front " + queue.front() + ", size " + queue.size());
        line("drain -> " + drainAll(queue));
        line("empty -> " + queue.isEmpty());
    }
}
