# Hash Table in Java

[![hash-table](https://github.com/mycplus/java-examples/actions/workflows/hash-table.yml/badge.svg)](https://github.com/mycplus/java-examples/actions/workflows/hash-table.yml)

Companion code for [Hash Table in C, C++, Java, Python and C#: Chaining, Open Addressing and Load Factor](https://www.mycplus.com/computer-science/data-structures/hash-table/) on MYCPLUS.

| File | What it is |
| --- | --- |
| `src/ChainMap.java` | A generic hash map with separate chaining, one singly linked list per bucket |
| `src/OpenMap.java` | A generic hash map with open addressing, linear probing and tombstones |
| `src/ChainDemo.java` | The article's chaining demo: put, get, update, remove and growth to 256 buckets |
| `src/OpenDemo.java` | The article's open-addressing demo: a collision cluster, a tombstone, reuse and growth to 256 slots |
| `tests/MapTest.java` | Dependency-free tests run by a `main` method, with an exit code |
| `tests/expected/chaining.txt` | The exact chaining output, diffed in CI |
| `tests/expected/open_addressing.txt` | The exact open-addressing output, diffed in CI |

Requires Java 17 or later. The classes are in the default package so the article's listings compile as shown.

Both maps hash a key with its own `hashCode` and compare keys with `equals`. `get` returns null for a key that is not there, so the maps reject null keys and null values, and `contains` answers presence separately from the value.

## Build and test

```sh
javac --release 17 -Xlint:all -Werror -d build src/*.java tests/*.java
java -ea -cp build MapTest
java -cp build ChainDemo
java -cp build OpenDemo
```

## What the build checks

- Compiles on Temurin 17, 21 and 25, on Linux and Windows, with `-Xlint:all -Werror`.
- Both maps agree with `java.util.HashMap` over 100,000 random put, get and remove operations each, including duplicate updates, missing keys, removals of absent keys and key collisions.
- Both maps start at 8 buckets or slots and double when the next insert would push live entries above three quarters of the capacity. Updating an existing key never grows the map, and filling it to 97 entries doubles it five times, from 8 to 256, which is the capacity both demos print.
- `OpenMap` marks every removal as a tombstone, stops a lookup only at an empty slot, finds keys stored behind tombstones, reuses the first tombstone on a probe path, and drops every tombstone when it rehashes.
- `OpenMap` runs 100,000 churn cycles of remove and reinsert at capacity 256. The table fills every free slot with a tombstone, keeps reusing them without growing, and the next rehash clears all of them.
- A lookup of a missing key on a table with no empty slot stops after the capacity probes instead of looping.
- Keys with the same `hashCode` but different `equals` stay distinct, an equal key finds its value and replaces it, and removing half of one long chain leaves the rest reachable.
- A new map returns null from `get`, false from `remove` and `contains`, and a failed removal leaves the size unchanged.
- A null key or a null value throws `NullPointerException` and leaves the map unchanged.
- Both demos print exactly the outputs shown in the article, byte for byte.

The build does not measure timings, heap use or JVM behaviour across vendors; the comparisons above are the whole contract.
