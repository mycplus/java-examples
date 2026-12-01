# Red-Black Tree in Java

[![red-black-tree](https://github.com/mycplus/java-examples/actions/workflows/red-black-tree.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/red-black-tree.yml)

Companion code for [Red-Black Tree in C++ and Java: Rotations, Height and the Standard Maps](https://www.mycplus.com/computer-science/data-structures/red-black-tree/) on MYCPLUS.

`RedBlackTree` is a red-black tree over unique `int` keys, implemented with the CLRS insert and delete algorithms and one shared `nil` sentinel in place of every null child link. Every node is red or black, the sentinel is always black, the root is black, a red node has two black children and every root-to-nil path holds the same number of black nodes. `insert` rejects a duplicate and `erase` rejects an absent key, each returning false. A node with two children is replaced by its in-order successor. Every single left or right rotation raises the rotation counter, so a double rotation adds two. `height` is the real height in edges, -1 for an empty tree and 0 for one node. `blackHeight` is the black count on the root-to-nil path below the root, excluding the root and the nil sentinel itself: an empty tree and a single black node both report 0, and a black root with a black child reports 1. `keys()` is the ascending in-order walk, `comparisons()` counts one key comparison per visited node, and `checkProperties()` is the test diagnostic that walks the tree and returns every violated property, so an empty list means the tree is valid.

The height experiment builds the red-black tree and a local insert-only AVL helper from the same key sequence for N = 100, 1,000, 10,000 and 100,000, once in ascending order and once in the shared pseudo-random permutation: a 64-bit xorshift64 generator seeded with 88172645463325252, Fisher-Yates from the end, and one generator state carried across the four sizes in ascending N. The AVL helper is insert-only, keeps its height in edges and counts one rotation per single rotation, so the sorted AVL heights and rotation counts must reproduce the AVL article's 6, 9, 13, 16 and 93, 990, 9,986, 99,983. The program exits non-zero when a row breaks the red-black height bound 2 log2(n + 1) or the AVL records:

```text
N        order   rb_height  rb_rotations  avl_height  avl_rotations
100      sorted  10         89            6           93
100      random  7          65            7           74
1000     sorted  16         983           9           990
1000     random  11         572           11          691
10000    sorted  23         9976          13          9986
10000    random  15         5898          15          7130
100000   sorted  30         99969         16          99983
100000   random  19         58838         19          70221
```

The map comparison inserts the sorted keys 1..N into a `TreeMap<Integer, Boolean>` whose comparator counts its calls, then looks every key up once, and runs the same insertion and lookups through the article's red-black tree. `TreeMap` makes exactly one comparator call per visited node on both `put` and `get`, plus one `compare(key, key)` type check when it creates the root, so `map_build_cmp` is exactly one more than `rb_build_cmp` while the two lookup columns are equal: the standard container's tree and the explicit tree agree on every remaining comparison. The C++ repository prints the `std::map` numbers for its own library, and libstdc++ adds two comparator calls per unique insert and a `lower_bound` walk for `find`, so the container name in the first line and the map columns are the only bytes that differ between the two languages; the `rb` columns are the same tree on both sides and match byte for byte:

```text
TreeMap and the red-black tree, sorted insertion, lookup comparisons
N        map_build_cmp  map_lookup_cmp  rb_build_cmp  rb_lookup_cmp
100      810            6.20            809           6.20
1000     14482          9.41            14481         9.41
10000    211384         12.89           211383        12.89
100000   2772390        16.10           2772389       16.10
```

| File | What it is |
| --- | --- |
| `src/RedBlackTree.java` | `RedBlackTree`: the CLRS insert with its fixup, the CLRS delete with its fixup and the successor replacement, the shared nil sentinel, the counted rotations, `contains`, `height`, `blackHeight`, `size`, `keys()`, `rootKey()`, the comparison counter and the `checkProperties()` walk |
| `src/RedBlackTreeDemo.java` | The article's ordered demo: inserts, the red-uncle and rotation cases, in-order walks, two deletes and two searches |
| `src/HeightExperiment.java` | The four-size height and rotation comparison against a local insert-only AVL helper |
| `src/MapCompare.java` | The sorted insertion and lookup comparison between `TreeMap` and the article's tree |
| `pitfalls/RedRootAfterInsert.java` | An insert fixup that never forces the root black leaves the root red after 50, 30, 70, 10. **Do not copy it.** |
| `pitfalls/DeleteSiblingMissing.java` | A delete fixup that handles only the black-sibling case leaves black heights 1 and 2 after deleting 10. **Do not copy it.** |
| `tests/TestRedBlackTree.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/ordered.txt` | The exact ten-line demo output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java pitfalls/*.java
java -ea -cp build TestRedBlackTree
java -cp build RedBlackTreeDemo
java -cp build RedBlackTreeDemo | diff --strip-trailing-cr - tests/expected/ordered.txt
java -cp build HeightExperiment
java -cp build MapCompare
java -cp build RedRootAfterInsert
java -cp build DeleteSiblingMissing
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- The demo prints exactly the ten lines shown in the article, byte for byte, and the same bytes as the C++ demo.
- The empty tree: size 0, height -1, black height 0, no root key, every search and erase false, no rotations and no comparisons.
- A single key: insert true, duplicate false, height 0, black height 0, in-order sequence one key, erase true and the tree empty again.
- The insert cases: LL and RR cost one rotation, LR and RL cost two, a red uncle only recolours, and every resulting root, height and in-order sequence is checked.
- The four red-black properties hold after every checked step through `checkProperties()`: root black, no red node with a red child, equal black heights on every root-to-nil path, strictly ascending keys, consistent parent links and the right size.
- The deletion shapes: a red leaf, a node with one child, a node with two children where the in-order successor takes its place, and a root with two children; deleting every key of a tree leaves it empty.
- Black height known values: 0 for the empty tree and for one black node, then 1 after a red-uncle recolour of 20, 10, 30, 5.
- The comparison counter counts one per visited node: 0 for the first insert, 1 and then 2 more for the next inserts, and the search visits.
- 6,000 random insert, erase and contains operations agree with a `TreeSet` on the return values, the size and the in-order sequence, and the properties are checked at fixed checkpoints.
- Random builds for sizes 1 to 10,000 stay inside the red-black height bound 2 log2(n + 1) and above the minimum binary tree height, with every key present.
- A 10,000-key ascending build satisfies the properties, and erasing all keys in ascending order leaves the empty tree.
- The height experiment prints the eight-row table above, checks the red-black properties and the height bound on every build, and exits non-zero if the AVL sorted records move.
- The map comparison prints `TreeMap`'s counted comparator calls and the article tree's counted comparisons, with `TreeMap`'s one extra root type check visible in the build column and the lookup columns equal.
- `RedRootAfterInsert` prints the red root and the violated property, `DeleteSiblingMissing` prints black heights 1 and 2 unequal, and CI asserts both lines.

There are no third-party dependencies. The classes are not thread-safe and the demo programs print an explicit LF so the output is the same on every platform.
