/*
 * BstDemo.java: prints the article's ordered-operations demo output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build BstDemo
 */
import java.util.List;

public final class BstDemo {
    private BstDemo() {
    }

    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    /** Space-separated keys with no trailing space. */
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

    public static void main(String[] args) {
        line("binary search tree, ordered operations");
        BinarySearchTree<Integer> tree = new BinarySearchTree<>();
        for (int key : new int[] {50, 30, 70, 20, 40, 60, 80, 25}) {
            tree.put(key);
        }
        line("insert 50, 30, 70, 20, 40, 60, 80, 25 -> size " + tree.size() + ", height " + tree.height());
        line("min " + tree.min() + ", max " + tree.max());
        line("contains 40 -> " + tree.contains(40) + ", contains 45 -> " + tree.contains(45));
        line("floor 45 -> " + tree.floor(45) + ", ceiling 45 -> " + tree.ceiling(45));
        int rank = tree.rank(40);
        line("rank 40 -> " + rank + ", select " + rank + " -> " + tree.select(rank));
        line("in-order: " + joined(tree.inOrder()));
        line("successor 40 -> " + tree.successor(40) + ", predecessor 40 -> " + tree.predecessor(40));
        tree.remove(20);   // one child: 25 moves up
        line("delete 20 (one child) -> size " + tree.size() + ", in-order: " + joined(tree.inOrder()));
        tree.remove(25);   // leaf
        line("delete 25 (leaf) -> size " + tree.size() + ", in-order: " + joined(tree.inOrder()));
        tree.remove(50);   // two children: the in-order successor 60 takes over
        line("delete 50 (two children) -> size " + tree.size() + ", in-order: " + joined(tree.inOrder()));
        tree.put(60);      // already present, so the size does not change
        line("insert 60 -> size " + tree.size());
    }
}
