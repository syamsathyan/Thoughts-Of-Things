AI Package
=====
> This is a Humanitarian Project for safety and related Human protocols only.

The AI code lives in two packages:

| Package | Classes | Purpose |
|---|---|---|
| `org.humancontinuum.tot.commons.ai.nn` | `NeuralNetwork`, `Matrix` | A small feed-forward neural network with one hidden layer, trained by backpropagation |
| `org.humancontinuum.tot.commons.ai` | `Thought`, `Relation`, `ThoughtFactory` | An experimental word graph that links words from sentences into parent and child "thoughts" |

Both are experimental. They have no external dependencies.

Neural network (`ai.nn`)
=====

NeuralNetwork
------------
A network with an input layer, one hidden layer and an output layer. Every node uses the sigmoid activation, so every output is between 0 and 1.

#### Constructor
```java
NeuralNetwork nn = new NeuralNetwork(inputs, hidden, outputs);
```
| Argument | Meaning |
|---|---|
| `inputs` | Number of values in each input sample |
| `hidden` | Number of nodes in the hidden layer |
| `outputs` | Number of values the network predicts |

The weights and biases start with random values in `[-1, 1)`. Two networks built with the same arguments give different results.

#### Methods
| Method | What it does |
|---|---|
| `List<Double> predict(double[] x)` | Runs one forward pass and returns one value per output node. Does not change the network. |
| `void train(double[] x, double[] y)` | Runs one forward pass on `x`, compares the result to the target `y`, and adjusts the weights and biases once (one backpropagation step). |
| `void fit(double[][] X, double[][] Y, int epochs)` | Calls `train` `epochs` times. Each call uses one sample picked at random from `X` and `Y`, so an "epoch" here means one sample, not one pass over the whole dataset. |

#### Learning rate
The learning rate is the package-private field `l_rate`, with a default of `0.01`. There is no setter. Code in the same package (such as tests) can change it directly.

In the XOR example below, with 10 hidden nodes and 50,000 training steps:

| `l_rate` | Worst error over 200 runs |
|---|---|
| `0.01` (default) | 0.49 |
| `0.1` | 0.03 |

With the default rate, XOR results are often close to 0.5, so use a higher rate or more steps when the answer must be clear.

#### Example: XOR
```java
double[][] X = {{0, 0}, {1, 0}, {0, 1}, {1, 1}};
double[][] Y = {{0}, {1}, {1}, {0}};

NeuralNetwork nn = new NeuralNetwork(2, 10, 1);
nn.fit(X, Y, 50000);

nn.predict(new double[]{1, 0}); // close to [1.0]
nn.predict(new double[]{1, 1}); // close to [0.0]
```
See `src/test/java/org/humancontinuum/tot/commons/ai/nn/NNTest.java`.

#### Limitations
* One hidden layer only, sigmoid activation only.
* No input validation. Passing an input or target with the wrong length gives wrong results or an `ArrayIndexOutOfBoundsException`.
* No way to save, load or seed the weights, so results cannot be reproduced exactly.
* Not thread safe. Do not call `train` or `fit` on the same instance from more than one thread.

Matrix
------------
`Matrix` is package-private and is used internally by `NeuralNetwork`. It holds a `double[rows][cols]` array.

| Method | Kind | What it does |
|---|---|---|
| `new Matrix(rows, cols)` | constructor | Fills every cell with a random value in `[-1, 1)` |
| `fromArray(double[] x)` | static | Returns a column vector (`x.length` rows, 1 column) |
| `toArray()` | instance | Returns all values as a `List<Double>`, row by row |
| `add(int)`, `add(double)` | in place | Adds the number to every cell |
| `add(Matrix m)` | in place | Adds `m` cell by cell. If the shapes differ it prints "Shape Mismatch" and changes nothing (no exception). |
| `subtract(a, b)` | static | Returns a new matrix `a - b`, cell by cell |
| `transpose(a)` | static | Returns a new matrix with rows and columns swapped |
| `multiply(a, b)` | static | Returns the matrix product `a × b` |
| `multiply(Matrix a)` | in place | Multiplies cell by cell (Hadamard product), not a matrix product |
| `multiply(double a)` | in place | Multiplies every cell by `a` |
| `sigmoid()` | in place | Replaces each value `x` with `1 / (1 + e^-x)` |
| `dsigmoid()` | returns new | Returns `x * (1 - x)` for each cell. This is the sigmoid derivative only when the cells already hold sigmoid outputs. |
| `print()` | instance | Prints the matrix to standard output |

Note that `multiply` means two different operations: the static form is a matrix product, and the one-argument instance form is cell by cell.

Thought graph (`ai`)
=====
An experimental structure that reads sentences word by word and links them into a graph. Each word is a `Thought`. Words such as "is" and "to" are treated as relations between thoughts.

Thought
------------
A node in the graph.

| Member | Meaning |
|---|---|
| `new Thought(String word)` | Creates a root thought with rank 1 and no parent |
| `getThought()` | Returns the word |
| `linkThought(String word, String[] stream, int index)` | Adds a child. See below. |
| `toString()` | Returns `[thought:<word>]` |
| `compareTo(Object o)` | Returns 0 when this rank is higher than the other, otherwise 1 |

`linkThought` behaves differently depending on the word:
* If `word` is a known relation (for example "is"), the **next** word in `stream` (`stream[index + 1]`) becomes the child, stored under that relation. It returns `true` ("back pressure"), which tells the caller to skip the next word because it was already used.
* Otherwise `word` itself becomes the child, stored under the relation `"unknown"`. It returns `false`.

The child's rank is the parent's rank plus the number of children the parent already has. Children are stored in a map keyed by relation name, so a second child with the same relation replaces the first.

Relation
------------
A link from a parent thought to a child thought.

| Member | Meaning |
|---|---|
| `new Relation(String relation, Thought child)` | Creates the link |
| `toString()` | Returns `[relation:<relation>,[thought:<word>]]` |

ThoughtFactory
------------
Holds the graph in static fields and processes sentences.

| Member | What it does |
|---|---|
| `process(String sentence)` | Lowercases the sentence, splits it on spaces and calls `think` |
| `think(String[] words)` | Walks the words. A non-relation word seen for the first time becomes a root thought. A non-relation word seen before gets a new child thought with the same word, under the relation `"unknown"`. A relation word links the word after it to the first non-relation thought in the sentence, and that following word is then skipped. |
| `findContextRoot(String[] words, int index)` | Returns the first non-relation thought before `index`, or `null` |
| `getThoughts()` | Returns every stored word |
| `getThoughtParents()` | Returns words whose rank is 1 |
| `getThoughtWithChildren()` | Returns rank 1 words that have at least one child |
| `main(String[])` | Demo: registers "is" and "to" as relations, then processes "apple" and "Apple is red" |

#### Limitations
* All state is static (`thoughts` and `relations`), so it is shared across the whole JVM and is not thread safe.
* The relation words "is" and "to" are only registered by the private `seedPrepositions()`, which only `main` calls. Without it, no word is treated as a relation.
* `getThoughts()`, `getThoughtParents()` and `getThoughtWithChildren()` are instance methods that read static data, so you need `new ThoughtFactory()` to call them.
* `findContextRoot` can throw a `NullPointerException` if an earlier word in the sentence was never stored as a thought.
* If a relation word is the last word in a sentence, `linkThought` reads past the end of the array and throws `ArrayIndexOutOfBoundsException`.
* `Thought.compareTo` never returns a negative number, so it does not follow the `Comparable` contract and should not be used for sorting.

Tests
=====
| Test class | Covers |
|---|---|
| `ai.nn.NNTest` | XOR training reaches each target within 0.2 |
| `ai.nn.NeuralNetworkTest` | Shapes, output range, training reduces error |
| `ai.nn.MatrixTest` | Every `Matrix` operation with fixed values |
| `ai.ThoughtTest` | `Thought` and `Relation` |

`ThoughtFactory` has no tests yet because of its static state.
