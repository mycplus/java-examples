/*
 * OpenDemo.java: prints the article's open addressing hash map output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build OpenDemo
 */
public final class OpenDemo {
    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    private static String lookup(OpenMap<Integer, Integer> map, int key) {
        Integer value = map.get(key);
        return value == null ? "missing" : value.toString();
    }

    public static void main(String[] args) {
        OpenMap<Integer, Integer> map = new OpenMap<>();
        line("open addressing, linear probing, capacity " + map.capacity());
        int[] keys = {3, 11, 19, 4, 12};
        for (int key : keys) {
            map.put(key, key);   // 3, 11 and 19 share a bucket and form the first cluster
        }
        line("put 3, 11, 19, 4, 12 -> size " + map.size());
        line("get 11 -> " + lookup(map, 11) + ", get 19 -> " + lookup(map, 19));
        line("remove 11 -> " + map.remove(11) + ", size " + map.size());
        line("get 19 -> " + lookup(map, 19));
        line("get 11 -> " + lookup(map, 11));
        map.put(27, 27);
        line("put 27 -> size " + map.size());
        for (int i = 0; i < 100; i++) {
            map.put(i, i);
        }
        line("put 0 to 99 -> size " + map.size() + ", capacity " + map.capacity());
        line("get 42 -> " + lookup(map, 42));
        line("get 142 -> " + lookup(map, 142));
    }
}
