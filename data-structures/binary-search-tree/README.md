# Binary Search Tree in Java

[![binary-search-tree](https://github.com/mycplus/java-examples/actions/workflows/binary-search-tree.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/binary-search-tree.yml)

Companion code for [Binary Search Tree in C, C++, Java, Python and C#: Ordered Operations and the Three Delete Cases](https://www.mycplus.com/computer-science/data-structures/binary-search-tree/) on MYCPLUS.

| File | What it is |
| --- | --- |
| `src/BinarySearchTree.java` | A generic binary search tree with unique keys, augmented subtree sizes and the ordered operations |
| `src/BstDemo.java` | The article's ordered-operations demo: inserts, min, max, contains, floor, ceiling, rank, select, in-order, successor, predecessor and the three delete cases |
| `tests/BstTest.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/ordered.txt` | The exact demo output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

`BinarySearchTree<E extends Comparable<E>>` orders its keys by their own `compareTo`. Insertion, search and removal use loops, and in-order traversal and height use an explicit stack or queue, so a degenerate tree as deep as it is large does not overflow the call stack.

The keys are unique. `put` returns false and leaves the size unchanged when the key is already present. Absence is reported as `null`, so null keys are rejected with `NullPointerException`; storing one would make a missing key and a stored null impossible to tell apart. Height counts edges: an empty tree is -1 and a single node is 0. A node with two children takes the key of its in-order successor before the successor node is unlinked, so the demo's deletion of 50 leaves 60 at the root.

`select(k)` is rank-indexed, not 1-based: it returns the key with exactly k stored keys smaller than it, so `select(0)` is the minimum, `select(size() - 1)` is the maximum, `rank(select(k))` is k, and k outside `0 .. size() - 1` is absent. `successor`, `predecessor`, `floor` and `ceiling` are defined for absent keys as well: they are the nearest stored key above, below, at or below, and at or above the given value, like `upper_bound` and `lower_bound`.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
java -ea -cp build BstTest
java -cp build BstDemo
java -cp build BstDemo | diff --strip-trailing-cr - tests/expected/ordered.txt
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- The demo tree prints exactly the output shown in the article, byte for byte: size 8 and height 3 after the eight inserts, then the min, max, contains, floor, ceiling, rank, select, in-order, successor and predecessor lines, the one-child, leaf and two-child deletions and the duplicate insert.
- 100,000 random put, remove, contains, min, max, successor, predecessor, floor, ceiling, rank and select operations agree with a sorted `ArrayList` model, including duplicate inserts, absent keys and repeated removal and reinsertion of present keys.
- After every 1,000 operations the test reads the nodes through reflection: every stored subtree size equals 1 plus the two child sizes, the node count equals `size()`, the in-order sequence equals the model, the height matches an independent walk, and `rank(select(k))` is k for every key.
- A second run of 100,000 cycles keeps 500 keys live, removing a random live key and inserting a random absent one every cycle, and repeats the same node walk and model comparison every 1,000 cycles.
- `rank` is 0 below the minimum and the size above the maximum; `select` is absent below 0 and at or above the size; `select(0)` is the minimum and `select(size() - 1)` is the maximum.
- `Integer.MIN_VALUE` and `Integer.MAX_VALUE` pass through insert, min, max, contains, rank, select, floor, ceiling, successor, predecessor and removal.
- An empty tree reports size 0, height -1, null from every value lookup, 0 from `rank` and an empty in-order list, and a duplicate insert leaves the size unchanged.
- 10,000 sorted inserts build a chain of height 9,999, and removing the largest and then the smallest key keeps the height and the sizes right.
- A `String` tree exercises the same generic class with the natural `String` ordering.
- A null key throws `NullPointerException` from every method that takes one, and rejected calls leave the tree unchanged.

The build does not compare against `java.util.TreeSet` or measure timings or memory; the sorted list model, the node walk and the byte comparison above are the whole contract.
