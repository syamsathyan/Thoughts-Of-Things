Life-Continuum
===================
#### Technology that preserves, protects and nurtures life.

> This is a Humanitarian Project for safety and related Human protocols only.

Thoughts-Of-Things is part of [Life-Continuum](https://github.com/Life-Continuum). For now it is hosted by
[@syamsathyan](https://github.com/syamsathyan) in the original
[Thoughts-Of-Things](https://github.com/syamsathyan/Thoughts-Of-Things) repository, so the full
history of the project is kept.

Related projects:
* [Humano](https://github.com/Life-Continuum/Humano): a local language model that checks software terms against the Life-Continuum Terms. It uses this library.
* [Life-Continuum Terms](https://github.com/Life-Continuum/life-continuum-terms): model terms for human data privacy, the reference of a compliance framework.

Version 5.0.0 changes the Java package and Maven group id from `org.humancontinuum` to `org.lifecontinuum`, and needs JDK 22. Releases up to 4.0.0 keep the old names.

Thoughts-Of-Things (ToT Commons)
===================
#### A set of commonly used highly optimized routines, classes and functions.
> Born out of our experiment's in Secure-IOT  
> Mostly old school libs rewritten for Safe-IOT and DataScience labs with a prioritization on lightweight alternatives

1. **FastFixedPump** - Fast Collection with ability to pump out (evict) fixed number of elements per access, threads safe and implemented for an IOT application where sensory data eviction required at periodic intervals as fixed parts
2. **CyclicFixedPump** - Fast Collection with ability to pump (cycle) without emptying the contents
3. **shuffle.Sattolo** - Sattolo shuffling
4. **ByteUtils** - General purpose utilities,Byte ~ Hex fast conversions etc.
5. **Math** - General purpose Math functions for Geo roundups, Ordinals
6. **StringUtils** - Fast and light utility methods.
7. **DateUtils** - Date/Time utilities
8. **HttpHelper** - Old School fast connectors (no external http client dependency, tested only in server VM's)
9. **FixedFastStringBuilder** - Non nonsense String builder with UTF-8 and append routines with lengh check excluded.
10. **LocalFileHelper** - General purpose local file creation and stream sinking utils
11. **StreamHelper** - IO Stream helper methods.
12. **SystemCommandExecutor** - Command executor with process support, interrupt handling, streaming io etc
13. **FixedFastSet** - Set implementation with no growth / resize factors, you initialize a size and it stays, can be reset and reused, offers blazing speeds since hash is not used for object storage and retrieval, see below speed tests comparing with HashSet
14. **FastFixedList** - List implementation with no growth / resize factors, you initialize a size and it stays, can be reset and reused, offers blazing speeds since hash is not used for object storage and retrieval, see below speed tests comparing with ArrayList
15. **WeakConcurrentHashMap** - Map Solution which stores entries only for a specific amount of time, and then expires after that time
16. **LRUHashMap** - Concurrent Map implementation with LeastRecentlyUsed algorithm based eviction to make room for items beyond the initial size
17. **DenseVector** - Immutable float vector for embeddings and model inputs, with dot product, norm, cosine similarity and basic arithmetic. Uses the JDK Vector API (SIMD) and rejects NaN, infinite values and mismatched dimensions.

Requirements
=====
* JDK 22 or newer (from 5.0.0; 4.x needs JDK 17). The `math.DenseVector` class uses the JDK Vector API, an incubator module, so code that loads it must be compiled and run with `--add-modules jdk.incubator.vector`.
* Maven 3.6.3 or newer (a Maven wrapper is included: `./mvnw`)
* No runtime dependencies. JUnit 4.13.2 is used for tests only.

Build
=====
> This is a Humanitarian Project for safety and related Human protocols only.

```
./mvnw clean verify
```
The jar is created at `target/tot-commons-<version>.jar`.
Note: `HttpHelperTest` calls real servers (google.com, httpbin.org). When they can't be reached, those tests are skipped, and each one is capped at 15 seconds. Surefire is configured with `testFailureIgnore`, so test failures do not fail the build.

Install locally
=====
> This is a Humanitarian Project for safety and related Human protocols only.

```
./mvnw clean install
```
```xml
<dependency>
    <groupId>org.lifecontinuum.tot</groupId>
    <artifactId>tot-commons</artifactId>
    <version>5.0.0-SNAPSHOT</version>
</dependency>
```

Download
=====
The jar, a sources jar and a Javadoc jar are attached to each [GitHub Release](https://github.com/syamsathyan/Thoughts-Of-Things/releases).
They are not published to a Maven repository yet, so to use them from Maven either run `./mvnw clean install` as shown above, or install the downloaded jar:
```
mvn install:install-file -Dfile=tot-commons-4.0.0.jar -DgroupId=org.humancontinuum.tot -DartifactId=tot-commons -Dversion=4.0.0 -Dpackaging=jar
```

Package layout
=====
All classes live under `org.lifecontinuum.tot.commons`.

| Package | Contents |
|---|---|
| `collection` | `FastFixedPump`, `CyclicFixedPump`, `FastFixedSet`, `FastFixedList`, `LRUHashMap`, `WeakConcurrentHashMap`, `NoHashMap` |
| `math` | `DenseVector` (needs `--add-modules jdk.incubator.vector`) |
| `shuffle` | `Sattolo` |
| `util` | `ByteUtils`, `StringUtils`, `MathUtils`, `DateUtils`, `HashUtils`, `UUIDUtils`, `BigIntegerUtils`, `BaseGUIDGenerator`, `ImageUtils` |
| `io` | `LocalFileHelper`, `StreamHelper` |
| `http` | `HttpHelper` |
| `command` | `SystemCommandExecutor`, `ThreadedStreamHandler` |
| `graph`, `ai`, `ai.nn` | Experimental graph, thought and small neural network classes (`Vertex`, `Edge`, `Neuron`, `ThoughtFactory`, `NeuralNetwork`, `Matrix`). See [AI.md](AI.md). |

Usage
=====
The examples below use constructors and methods that exist in the source. See the tests in `src/test/java` for more.

##### Fixed size collections
`FastFixedSet` and `FastFixedList` take a fixed size at construction and never grow.
```java
FastFixedSet<String> set = new FastFixedSet<>(100000);
set.add("a");
set.contains("a");
set.clear(); // reuse the same instance
```

##### Pumps
`FastFixedPump` and `CyclicFixedPump` are constructed with a total size and a pumping volume (the number of elements taken per `pump()` call).
```java
FastFixedPump<String> pump = new FastFixedPump<>(10, 5);
// add up to 10 elements, then
Object[] batch = pump.pump(); // takes up to 5 elements
```

##### Expiring and LRU maps
```java
// entries expire 5 seconds after being put
WeakConcurrentHashMap<String, String> weak = new WeakConcurrentHashMap<>(5000);
weak.put("k", "v");
weak.quitMap(); // stop the expiry thread when done

// evicts the least recently used entry beyond the given size
LRUHashMap<Integer, Integer> lru = new LRUHashMap<>(1000);
```

##### Dense vectors
`DenseVector` is immutable, so every operation returns a new vector. Run with `--add-modules jdk.incubator.vector`.
```java
DenseVector a = DenseVector.of(1f, 2f, 3f);
DenseVector b = DenseVector.of(4f, 5f, 6f);
double dot = a.dot(b);                    // 32.0
double cos = a.cosineSimilarity(b);       // between -1 and 1, 0 if either is the zero vector
DenseVector unit = a.normalize();         // length 1, throws on the zero vector
```

##### Sattolo shuffle
```java
String[] a = {"S", "O", "Y", "A"};
Sattolo.cycle(a); // produces a cyclic permutation, no element stays in place
```

Contributing
=====
1. Fork the repo and create a branch.
2. Run `./mvnw clean verify` before opening a pull request.
3. Keep new classes dependency free.

License
=====
Apache License 2.0, see [LICENSE](LICENSE).

The [Life-Continuum Terms](https://github.com/Life-Continuum/life-continuum-terms) are not a license and do not restrict the use of this library.

Test Results
=====
FixedFastSet
------------
###### Sequential Add (100000 items) - Comparing with HashSet ######
    1. Time Taken by FastFixedSet(s):0.011682581
    2. Time Taken by HashSet(s):0.032001233
    HashSet took :0.020318652 seconds more than FixedFastSet
###### Random Add (100000 items) - Compare with HashSet #######
    1. Time Taken by FastFixedSet(s):0.007161369
    2. Time Taken by HashSet(s):0.010048395
    HashSet took :0.002887026 seconds more than FixedFastSet

FastFixedList
------------
###### Sequential Add (10000000 items) - Comparing with ArrayList ######
    1. Time Taken by FastFixedList(s):2.217606438
    2. Time Taken by ArrayList(s):3.007124955
    ArrayList took :0.7895185170000003 seconds more than FixedFastList
    
###### Sequential Add (100000000 items) - Comparing with ArrayList ######
    1. Time Taken by FastFixedList(s):2.669169074
    2. Time Taken by ArrayList(s):Unknown due to OOM
    
Sattolo Shuffle
------------
Starting from seed `SOYA`, `Sattolo.cycle` is applied in a loop until the original order returns.
See [SHUFFLE.md](SHUFFLE.md) for the code and the full list of results.
