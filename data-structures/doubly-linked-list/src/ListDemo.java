/*
 * ListDemo.java: prints the article's ordered demo output for the sentinel ring.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build ListDemo
 */
import java.util.List;

public final class ListDemo {
    private ListDemo() {
    }

    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    /** Space-separated values as the contract spells a list. */
    private static String joined(List<Integer> values) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < values.size(); index++) {
            if (index > 0) {
                text.append(' ');
            }
            text.append(values.get(index));
        }
        return text.toString();
    }

    public static void main(String[] args) {
        CircularList<Integer> list = new CircularList<>();
        line("circular doubly linked list with a sentinel");

        list.addLast(30);
        list.addLast(10);
        list.addLast(20);
        line("push_back 30, 10, 20 -> size " + list.size() + ", forward: " + joined(list.forward()));

        list.addFirst(5);
        line("push_front 5 -> size " + list.size() + ", forward: " + joined(list.forward()));

        line("front " + list.front() + ", back " + list.back());

        list.removeValue(30);
        line("remove 30 -> size " + list.size() + ", forward: " + joined(list.forward())
                + ", reverse: " + joined(list.reverse()));

        list.insertBefore(10, 7);
        line("insert_before 10 value 7 -> size " + list.size() + ", forward: " + joined(list.forward()));

        line("pop_front -> " + list.removeFirst() + ", size " + list.size()
                + ", forward: " + joined(list.forward()));

        line("pop_back -> " + list.removeLast() + ", size " + list.size()
                + ", forward: " + joined(list.forward()));

        list.rotateLeft(1);
        line("rotate_left 1 -> forward: " + joined(list.forward()));

        list.clear();
        line("clear -> size " + list.size() + ", empty " + list.isEmpty());
    }
}
