/*
 * RedBlackTreeDemo.java: prints the article's ten-line ordered demo output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build RedBlackTreeDemo
 */
import java.util.List;

public final class RedBlackTreeDemo {
    private RedBlackTreeDemo() {
    }

    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    /** Space-separated keys as the contract spells the in-order walk. */
    private static String joined(List<Integer> keys) {
        StringBuilder text = new StringBuilder();
        for (int index = 0; index < keys.size(); index++) {
            if (index > 0) {
                text.append(' ');
            }
            text.append(keys.get(index));
        }
        return text.toString();
    }

    /** Root, height in edges and the rotation counter, the three demo diagnostics. */
    private static String state(RedBlackTree tree) {
        return "root " + tree.rootKey().getAsInt() + ", height " + tree.height()
                + ", rotations " + tree.rotations();
    }

    public static void main(String[] args) {
        RedBlackTree tree = new RedBlackTree();
        line("red-black tree: insert, delete and rotations");

        tree.insert(10);
        tree.insert(20);
        tree.insert(30);
        line("insert 10, 20, 30 -> " + state(tree));

        tree.insert(40);
        tree.insert(50);
        line("insert 40, 50 -> " + state(tree));

        tree.insert(25);
        line("insert 25 -> " + state(tree));

        line("inorder: " + joined(tree.keys()));

        tree.erase(25);
        line("delete 25 -> root " + tree.rootKey().getAsInt() + ", height " + tree.height()
                + ", size " + tree.size());

        tree.erase(50);
        line("delete 50 -> root " + tree.rootKey().getAsInt() + ", height " + tree.height()
                + ", size " + tree.size());

        line("inorder: " + joined(tree.keys()));

        line("search 30 -> " + tree.contains(30) + ", search 25 -> " + tree.contains(25));

        line("final height " + tree.height() + ", size " + tree.size()
                + ", rotations " + tree.rotations());
    }
}
