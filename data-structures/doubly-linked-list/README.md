# Doubly Linked List in Java

[![doubly-linked-list](https://github.com/mycplus/java-examples/actions/workflows/doubly-linked-list.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/doubly-linked-list.yml)

Companion code for [Doubly Linked List in C, C++, Java, Python and C#: Sentinels, Circular Lists and O(1) Removal](https://www.mycplus.com/computer-science/data-structures/doubly-linked-list/) on MYCPLUS.

| File | What it is |
| --- | --- |
| `src/CircularList.java` | A generic circular doubly linked list with one sentinel node, live `Node` handles, O(1) removal through a handle, rotation, forward and reverse walks and the maintained size |
| `src/ListDemo.java` | The article's ordered demo: pushes at both ends, the two ends, remove, insert before, both pops, rotate left by one and clear |
| `tests/ListTest.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/ordered.txt` | The exact demo output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

`CircularList` keeps one private sentinel node between the last node and the first. An empty list is a sentinel whose `next` and `prev` both point at itself, so no operation needs a null check for a head or a tail: `addFirst`, `addLast`, `removeFirst` and `removeLast` each rewrite two node pointers and the two sentinel links. A forward walk starts at `sentinel.next` and stops at the sentinel; the reverse walk starts at `sentinel.prev` and follows `prev`. The size is a field maintained by the list, never recomputed by walking.

`find(value)` returns a live `Node` handle for the first node that holds the value, and `removeNode(handle)` unlinks that node in constant time without a search. A handle stops being live as soon as its node leaves the list, and `removeNode` returns false for a handle that was already removed, for a null handle and for a handle that belongs to another list, so a stale handle is refused instead of being followed. `insertBefore`, `insertAfter` and `removeValue` also act on the first match. Values may be null, and the methods compare with `Objects.equals`. The standard library's `java.util.LinkedList` is also a doubly linked list; this class adds a public handle for one node, so a node that a caller already holds is removed without searching for it again.

`rotateLeft(k)` walks k nodes to the cut point and rewrites six pointers, so a rotation by one is constant time and k is reduced modulo the size. `front`, `back`, `removeFirst` and `removeLast` throw `NoSuchElementException` when the list is empty, and a negative rotation throws `IllegalArgumentException`. The class is not thread-safe.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
java -ea -cp build ListTest
java -cp build ListDemo
java -cp build ListDemo | diff --strip-trailing-cr - tests/expected/ordered.txt
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- The demo prints exactly the output shown in the article, byte for byte: the two pushes, the two ends, remove, insert before, both pops, rotate left by one and the cleared list.
- 100,000 random operations agree with an `ArrayList` model that keeps the values in order: add and remove at both ends, insert before and after a value, remove by value, find plus node-handle removal, rotation, the ends, the size and the forward walk after every operation.
- The ring invariants hold after every 1,000 operations and at fixed checkpoints: both walks pass through exactly the maintained size and close at the sentinel, every next link points back with prev, and the reverse walk equals the forward walk reversed.
- A node handle removes its node in place; a handle that was already removed, a handle from another list, a handle invalidated by `removeFirst` and every handle invalidated by `clear` are all refused, and removing every node through handles leaves the empty ring.
- Rotate by k equals k single rotations on 200 random lists, 0 and every multiple of the size change nothing, and a negative k is refused.
- The reverse walk equals the forward walk reversed on 500 random lists, including duplicates and a palindrome.
- The empty ring answers every read and removal: size 0, both walks empty, find null, remove and insert false, and `NoSuchElementException` from the ends.
- Null values are stored, found and removed like any other value.
- A 1,000,000-node list is built, both rings are checked and the list is cleared back to the empty ring.
