# Priority Queue in Java

[![priority-queue](https://github.com/mycplus/java-examples/actions/workflows/priority-queue.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/priority-queue.yml)

Companion code for [Priority Queue and Binary Heap in C, C++, Java, Python and C#](https://www.mycplus.com/computer-science/data-structures/priority-queue/) on MYCPLUS.

| File | What it is |
| --- | --- |
| `src/MinHeap.java` | A minimum-priority queue stored as a binary heap in a 0-based array, with stable int handles and an index map |
| `src/HeapDemo.java` | The article's ordered demo: add, peek, poll, change the priority of a known handle and heapify |
| `tests/HeapTest.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/ordered.txt` | The exact demo output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

`MinHeap` stores its priorities in a binary heap: a complete binary tree in a 0-based `int` array where the children of slot `i` are `2 * i + 1` and `2 * i + 2`, and the parent of slot `i` is `(i - 1) / 2`. A smaller number is a higher priority, so the minimum sits at slot 0. `add` and `poll` cost O(log n), while `peek`, `size` and `isEmpty` are O(1). `peek` and `poll` throw `IllegalStateException` when the heap is empty, which is the only way absence is reported.

`add` returns an `int` handle that stays valid until its element is polled. The index map `slotOfHandle` stores the heap slot of every live handle, so `changePriority(handle, priority)` moves an element to a new priority in either direction in O(log n) and never searches the heap. It returns false for a handle that is not live, including a handle whose element was already polled, and a no-op change to the current priority is accepted. Handles are never reused, so an old handle can never address a newer element, and the index map grows with the number of elements ever added rather than with the number still stored.

`heapify(int[])` is a static factory that copies the array and repairs the tree bottom up from slot `n / 2 - 1` down to slot 0, so building from n priorities costs O(n) instead of n `add` calls. The handles it issues are valid, but their order is not part of the contract.

Equal priorities are allowed. The order among equal priorities is unspecified: `poll` may return any of them, and the demo and the tests never depend on it. The class is not thread-safe.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
java -ea -cp build HeapTest
java -cp build HeapDemo
java -cp build HeapDemo | diff --strip-trailing-cr - tests/expected/ordered.txt
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- The demo prints exactly the output shown in the article, byte for byte: the first seven pushes and their drain, the second push block, the change of the handle that `add` returned for 61, that drain, and heapify followed by its drain.
- 100,000 random add, poll and changePriority operations agree with a sorted `ArrayList` model, with the size and the minimum checked after every operation and a full drain at the end.
- A churn run keeps 400 priorities live through 30,000 poll, add and change cycles, still agreeing with the model.
- The heap property (a parent is never larger than either child), the index map (every live handle points at the slot that holds it) and handle uniqueness are read through reflection at every checkpoint of the random runs.
- After 5,000 changes in both directions, every live handle still addresses its own element, and a second sweep sets every live handle to its current priority without disturbing the heap.
- heapify from random arrays of 0 to 1,000 priorities, and from 100,000 reversed priorities, drains in the same order as repeated `add`, leaves the input array unmodified, and issues only live handles.
- Duplicate priorities are pushed, moved, drained and heapified; the tests compare sorted multisets and never an order among equal priorities.
- `peek` and `poll` on an empty heap throw `IllegalStateException`, including after heapifying an empty array.
- A polled element's handle, a negative handle and a handle past the issued ids all return false from `changePriority` and leave the size, the priority array, the handle array and the index map unchanged.
- `Integer.MIN_VALUE` and `Integer.MAX_VALUE` pass through add, peek, poll, changePriority and heapify.
- 100,000 added priorities drain in non-decreasing order with the size decremented on every poll.

The build does not measure timings or memory and does not compare against `java.util.PriorityQueue`; the sorted list model, the reflection checks and the byte comparison above are the whole contract.
