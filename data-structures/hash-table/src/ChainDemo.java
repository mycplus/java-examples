/*
 * ChainDemo.java: prints the article's separate chaining hash map output.
 * Build and run: javac --release 17 -d build src/*.java && java -cp build ChainDemo
 */
public final class ChainDemo {
    private static void line(String text) {
        System.out.print(text + "\n");   // explicit LF, the same bytes on every platform
    }

    private static String lookup(ChainMap<String, Integer> map, String key) {
        Integer value = map.get(key);
        return value == null ? "missing" : value.toString();
    }

    public static void main(String[] args) {
        line("chaining hash table");
        ChainMap<String, Integer> map = new ChainMap<>();
        map.put("alice", 1);
        map.put("bob", 2);
        map.put("carol", 3);
        map.put("dave", 4);
        map.put("eve", 5);
        line("put alice 1, bob 2, carol 3, dave 4, eve 5 -> size " + map.size());
        line("get bob -> " + lookup(map, "bob"));
        line("get frank -> " + lookup(map, "frank"));
        map.put("bob", 20);
        line("put bob 20 -> size " + map.size());
        line("get bob -> " + lookup(map, "bob"));
        line("remove carol -> " + map.remove("carol") + ", size " + map.size());
        line("get carol -> " + lookup(map, "carol"));
        for (int i = 0; i < 100; i++) {
            map.put("key" + i, i);
        }
        line("put key0 to key99 -> size " + map.size() + ", capacity " + map.capacity());
        line("get key42 -> " + lookup(map, "key42"));
        line("get key142 -> " + lookup(map, "key142"));
    }
}
