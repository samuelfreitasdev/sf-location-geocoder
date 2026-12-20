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

![Core point, border point and noise, in a small example made only to illustrate.](step-roles.svg)

*Figure: Core point, border point and noise, in a small example made only to illustrate.*

Sources: [1].

### Step 2: how the group grows

We start at a core point and put its neighbours in the group. Each neighbour that is also core brings its own neighbours,
and so on, like a chain. Whoever is not reached stays as noise or starts another group.

![The group growing through the queue, at three moments.](step-growth.svg)

*Figure: The group growing through the queue, at three moments.*

Sources: [1].

### Step 3: choosing the radius `ε`

For each point we list the distances to all others from smallest to largest and look at the one to the **4th neighbour**.
Then we take the median (middle value) of those distances over all points:

```text
ε = 1.5 × median of the distances to the 4th neighbour        (never less than 1 metre)
```

Tight points give a small `ε`; spread points give a large one. The 1.5 leaves some slack.

![The distance of each point to its 4th neighbour, their median and the chosen radius `ε`.](step-kdist.svg)

*Figure: The distance of each point to its 4th neighbour, their median and the chosen radius `ε`.*

Sources: [1], [2].

### Step 4: an example

Points on a line: `10, 11, 12, 13, 100`, with `ε = 2`.

| Point | Who is within 2 | How many | Core? |
|--:|---|--:|:-:|
| 10 | 10, 11, 12 | 3 | no |
| 11 | 10, 11, 12, 13 | 4 | yes |
| 100 | 100 | 1 | no |

Point 11 is core and forms the group `10, 11, 12, 13`. 100 is noise. The answer is the group's mean: `11.5`.

### The picture

![How DbscanSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `DbscanSolver` answers `x = 3.8` m and `y = 4.2` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it. The **neighbours** of a point are the points within `ε` metres of it, **including itself** (`ε` is
the Greek letter "epsilon"). A point is a **core** point if it has 4 neighbours or more.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert the points to metres
2. compute the radius ε
3. for each point that has no label yet:
     a) find its neighbours
     b) if fewer than 4, label it "noise"
     c) otherwise, create a new group and spread it with a queue
4. choose the largest group
5. answer = mean of the points of the largest group (no group: the median point, confidence 0)
6. convert to latitude and longitude
7. confidence = size of the largest group / n
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: compute the radius ε

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

For each point:

1. measure its distance to every point (the distance to itself is 0);
2. sort from smallest to largest;
3. skip the first (the 0) and take the **4th** of the sequence: the distance to the 4th nearest neighbour.

Then `ε = 1.5 × median` of those values, never below 1 m.

**Example:** if a point's sorted distances are `0, 2, 3, 3, 4, 9`, its value is `4`. If the median of all points' values is
4 m, `ε = 6 m`. With fewer than 5 points the farthest neighbour is used.

![The distance of each point to its 4th neighbour, their median and the chosen radius `ε`.](step-kdist.svg)

*Figure: The distance of each point to its 4th neighbour, their median and the chosen radius `ε`.*

### Lines 3 a and b: neighbours and noise

A **label** is the note on each point: "no label", "noise" or a group number. All start with no label. To find the
neighbours, the distance from the point to each of the `n` points is measured, keeping those within `ε`. With fewer than 4,
the point is marked as noise. The mark may change later.

![Core point, border point and noise, in a small example made only to illustrate.](step-roles.svg)

*Figure: Core point, border point and noise, in a small example made only to illustrate.*

### Line 3 c: spread the group with a queue

A **queue** is a list of points waiting their turn: first in, first out.

1. give the core point a new group number and put its neighbours in the queue;
2. take the first point out of the queue;
3. if it was "noise", it joins the group (it is a **border** point: near a core point without being one) and brings nobody;
4. if it already has a group, skip it;
5. if it had no label, it joins the group; if it is a core point, put its neighbours at the end of the queue;
6. go back to item 2 until the queue is empty.

![The group growing through the queue, at three moments.](step-growth.svg)

*Figure: The group growing through the queue, at three moments.*

### Lines 4 and 5: choose and compute the answer

The largest group is the one with most points. The answer is their mean: sum of the `x` divided by how many, the same for
`y`. If no point is a core point (for instance with fewer than 4 points), there is no group: the answer is the **median
point** (median of the `x` and median of the `y`), with confidence 0.

### Line 6: back to latitude and longitude

The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 7: the confidence

**Example:** a largest group of 30 points out of 40: `30 / 40 = 0.75`.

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
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |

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
