**English** | [Português](README.pt-BR.md)

# DbscanSolver: finding the crowd

Classes in the code: `DbscanSolver`, `DbscanEstimator`

## 1. What this solver does

Gathers points that are bunched together, picks the biggest bunch and returns its middle. Isolated points are ignored.

## 2. Before you start

These ideas apply to every solver:

- **Input:** the coordinates recorded for one place, each with latitude and longitude. **Output:** a single coordinate, the
  most likely one, and a **confidence** from 0 to 1.
- **n:** the number of coordinates in the input. With 40 coordinates, `n = 40`.
- **Metres instead of degrees:** before any calculation each coordinate becomes a position `x` (metres east) and `y`
  (metres north) from the middle of the points. The answer is converted back at the end.
- **Distance:** between two positions it is Pythagoras' theorem: `√(difference in x² + difference in y²)`. `²` means "the
  number times itself" and `√` is the square root.
- **Mean:** sum divided by count. **Median:** the middle value after sorting. For `10, 11, 12, 13, 100` the mean is 29.2
  and the median is 12.
- **Wrong point (outlier):** a coordinate very far from the others.

Words specific to this solver:

- **DBSCAN:** short for "density-based spatial clustering of applications with noise".
- **Density:** many points in little space.
- **Group (cluster):** a set of bunched points.
- **Noise:** a point belonging to no group.
- **Neighbour:** a point within distance `ε` (Greek letter "epsilon") of another.
- **Queue:** a list where whoever arrived first is served first.

## 3. The idea as an analogy

In an aerial photo of a square you see where people are gathered and who is alone.

## 4. The maths, step by step

### Step 1: the core point rule

A point is **core** if at least 4 points, itself included, are within distance `ε`.

Sources: [1].

### Step 2: how the group grows

We start at a core point and put its neighbours in the group. Each neighbour that is also core brings its own neighbours,
and so on, like a chain. Whoever is not reached stays as noise or starts another group.

Sources: [1].

### Step 3: choosing the radius `ε`

For each point we list the distances to all others from smallest to largest and look at the one to the **4th neighbour**.
Then we take the median (middle value) of those distances over all points:

```text
ε = 1.5 × median of the distances to the 4th neighbour        (never less than 1 metre)
```

Tight points give a small `ε`; spread points give a large one. The 1.5 leaves some slack.

Sources: [1], [2].

### Step 4: an example

Points on a line: `10, 11, 12, 13, 100`, with `ε = 2`.

| Point | Who is within 2 | How many | Core? |
|--:|---|--:|:-:|
| 10 | 10, 11, 12 | 3 | no |
| 11 | 10, 11, 12, 13 | 4 | yes |
| 100 | 100 | 1 | no |

Point 11 is core and forms the group `10, 11, 12, 13`. 100 is noise. The answer is the group's mean: `11.5`.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Words in the pseudocode: a "visited" point is one that already has a label.
```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert to metres; compute ε
2. for each point not yet visited:
     count its neighbours
     if there are fewer than 4: label it noise (this may change later)
     else:
         create a new group and put the neighbours in a queue
         while the queue is not empty:
             take a point out and add it to the group
             if it is also core, put its neighbours in the queue
3. pick the group with most points; the answer is its mean
4. if there is no group: answer the median point, with confidence 0
5. confidence = size of the largest group / n
```

Sources: [1], [2].

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `log n` | "logarithm of n": how many times n can be halved until reaching 1 | with n = 1,024 it is 10 |

### Building the count

1. **Choosing `ε`:** for **one** point we measure the distance to the `n` points (`n` computations) and **sort** those
   distances. Sorting `n` numbers costs about `n × log n`.
2. We do that for the `n` points: `n × (n × log n) = n² × log n`. `n²` is `n × n`.
3. **Grouping:** for each point, looking for neighbours measures `n` distances: `n × n = n²`.
4. The total is dominated by the larger part, step 2.

### An example with numbers

With 40 points: about `40 × 40 = 1,600` distances to choose `ε` and another 1,600 to group, plus the sorting. With 10,000
points it is over 200 million distances.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(n²·log n)`. Grows a bit faster than the square: 10 times the points means over 100 times the work.

### Memory

That is how much space the computer needs to keep data while it works.

For `ε`, one list of `n` distances at a time: `O(n)`. The neighbour queue may repeat points and in the worst case reaches
`O(n²)`.

## 7. Strengths

- Discards isolated points.
- You need not know how many groups there are.
- Always gives the same answer.

## 8. Weaknesses and limitations

- In long places it may cut the group into pieces.
- A single `ε` does not suit very tight and very spread groups at once.
- With fewer than 4 points there is no core point.
- Only the largest group counts: with two equal ones the choice is arbitrary.

## 9. Using it for another problem

Use it to find road stretches with many accidents, set apart unusual purchases (fraud) or discover the places a person
frequents. Just define what "distance" means in your problem.

## 10. How it did in the project tests

Great with wrong points and with two entrances (about 0.6 m); worse in long places (about 16 m).

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `²` | the number times itself |
| `ε (epsilon)` | radius for two points to be neighbours |
| `log n` | how many times n is halved until reaching 1 |
| `O(…)` | how work grows when the input grows |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Ester, M.; Kriegel, H.-P.; Sander, J.; Xu, X. (1996). A density-based algorithm for discovering clusters in large spatial databases with noise. *Proceedings of the 2nd International Conference on Knowledge Discovery and Data Mining (KDD-96)*, 226–231. [PDF](https://cdn.aaai.org/KDD/1996/KDD96-037.pdf)
    - Supports: the DBSCAN method: core points, groups that grow by neighbours, noise, and choosing the radius from the distance to the 4th neighbour.
2. Schubert, E.; Sander, J.; Ester, M.; Kriegel, H.-P.; Xu, X. (2017). DBSCAN revisited, revisited: why and how you should (still) use DBSCAN. *ACM Transactions on Database Systems*, 42(3), 1–21. DOI: [10.1145/3068335](https://doi.org/10.1145/3068335)
    - Supports: the cost of DBSCAN, which in the worst case grows with the square of the number of points, and advice on choosing its parameters.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- the factor 1.5 applied to the median distance to the 4th neighbour, the 1 m minimum, and answering with the mean of the largest group;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
