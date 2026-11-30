# Queue in Java

[![queue](https://github.com/mycplus/java-examples/actions/workflows/queue.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/queue.yml)

Companion code for [Queue Implementation in C, C++, Java, Python and C#: Arrays, Linked Lists and Deques](https://www.mycplus.com/computer-science/data-structures/queue-implementation/) on MYCPLUS.

| File | What it is |
| --- | --- |
| `src/ArrayQueue.java` | A generic growable queue in a circular array, with a head index and a count |
| `src/RingQueue.java` | A generic fixed-capacity ring queue whose `push` returns false when full |
| `src/LinkedQueue.java` | A generic singly linked queue with head and tail pointers |
| `src/ArrayQueueDemo.java` | The article's growable array queue and ring queue demo |
| `src/LinkedQueueDemo.java` | The article's linked queue demo |
| `src/DequeDemo.java` | `java.util.ArrayDeque` operations and monotonic deque sliding-window maxima |
| `tests/QueueTest.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/array_queue.txt` | The exact array queue output, diffed in CI |
| `tests/expected/linked_queue.txt` | The exact linked queue output, diffed in CI |
| `tests/expected/deque_demo.txt` | The exact deque output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
java -ea -cp build QueueTest
java -cp build ArrayQueueDemo
java -cp build LinkedQueueDemo
java -cp build DequeDemo
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- `ArrayQueue` and `LinkedQueue` agree with `java.util.ArrayDeque` over 100,000 random operations and a final drain.
- `RingQueue` fills all 8 slots, returns false from `push` when full, refills the freed slots across a wrap, and keeps FIFO order, size and its full flag over 100,000 operations.
- `ArrayQueue` keeps FIFO order when it doubles after the head has wrapped, the case a physical-order copy gets wrong.
- `pop()` and `front()` on an empty queue throw `NoSuchElementException`.
- Both dynamic queues store `null` and every extreme `int` value, and a 1,000,000-element queue drains in order.
- The monotonic deque in `DequeDemo` matches a nested-loop maximum for the article's sample and for every window size on 100 random values.
- The three demos print exactly the outputs shown in the article.

The build does not measure timings, heap use or JVM behaviour across vendors; the comparisons above are the whole contract, so the 1,000,000-element drain checks order, not speed.
