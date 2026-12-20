**English** | [Português](README.pt-BR.md)

# GeoMedianSolver: the best meeting point

Classes in the code: `GeoMedianSolver`, `GeometricMedian`

## 1. What this solver does

Finds the point where the sum of the distances to all coordinates is the smallest possible.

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

- **Geometric median:** the name of that point.
- **Weiszfeld:** the surname of the person who devised how to compute it.
- **Weight:** how much each point influences a mean.
- **Iteration:** one repetition of the same calculation.

## 3. The idea as an analogy

Ten friends choose a meeting point so that the whole group walks as little as possible, adding all the walks.

## 4. The maths, step by step

### Step 1: what we want to make small

Call `d₁` the distance from the chosen place to friend 1, `d₂` to friend 2, and so on. We want the place where this sum is
smallest:

```text
sum = d₁ + d₂ + ... + dₙ        (n is the number of points)
```

![Map of the sum of distances and of the sum of squared distances: the darkest place on each map is the method's answer.](step-heat.svg)

*Figure: Map of the sum of distances and of the sum of squared distances: the darkest place on each map is the method's answer.*

Sources: [1].

### Step 2: why not the mean

The mean is the place that makes the sum of **squared** distances small (distance times itself). A point 100 m away counts
`100 × 100 = 10,000`, while one at 10 m counts 100. The far point dominates and drags the answer. Without the square it
counts just 100, ten times more than the other.

![The weight of a far point in the sum, with squared distance and with plain distance.](step-squares.svg)

*Figure: The weight of a far point in the sum, with squared distance and with plain distance.*

Sources: [2].

### Step 3: getting there gradually

No formula gives the point in one go. We start somewhere and improve. The rule is a mean where each point's **weight is 1
divided by its distance**: near weighs a lot, far weighs little.

```text
new place = Σ(point × weight) / Σ weight          (Σ means "add over all points")
weight = 1 / distance from the point to the current place
```

![The Weiszfeld repetitions: the place moves at each repetition and the weights of the points change.](step-iterations.svg)

*Figure: The Weiszfeld repetitions: the place moves at each repetition and the weights of the points change.*

Sources: [1].

### Step 4: a full example

Points on a line: `10, 11, 12, 13, 100`. We start at the mean, `146 / 5 = 29.2`.

| Point | Distance to 29.2 | Weight (1 / distance) | Point × weight |
|--:|--:|--:|--:|
| 10 | 19.2 | 0.052 | 0.52 |
| 11 | 18.2 | 0.055 | 0.60 |
| 12 | 17.2 | 0.058 | 0.70 |
| 13 | 16.2 | 0.062 | 0.80 |
| 100 | 70.8 | 0.014 | 1.41 |
| sum | | 0.241 | 4.04 |

New place: `4.04 / 0.241 ≈ 16.8`. Repeating from 16.8, it gets closer to 12.

### The picture

![How GeoMedianSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `GeoMedianSolver` answers `x = 4.2` m and `y = 4.2` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert the points to metres
2. p = mean of the points
3. repeat up to 200 times:
     a) compute the weight of each point
     b) compute the new p, the weighted mean
     c) if p moved less than 0.0001 m, stop
4. convert p to latitude and longitude
5. compute the confidence
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: the starting point

`p` is the current place, the answer being improved. It starts at the **mean**: `x` is the sum of all `x` divided by `n`,
and the same for `y`.

### Line 3 a: the weight of each point

```text
weight = 1 / distance from the point to p
```

A point 2 m away has weight `0.5`; one 50 m away has weight `0.02`. If `p` falls exactly on a point the distance is 0 and we
cannot divide by zero, so the distance used is never below `0.000000001` m.

### Line 3 b: the weighted mean

"Weighted" means each point counts in proportion to its weight:

```text
new x = (weight₁ × x₁ + weight₂ × x₂ + ...) / (weight₁ + weight₂ + ...)
```

The same for `y`. **Example** on a line: points at 10 and 20 with weights 0.3 and 0.1:
`(0.3 × 10 + 0.1 × 20) / 0.4 = 5 / 0.4 = 12.5`.

![The Weiszfeld repetitions: the place moves at each repetition and the weights of the points change.](step-iterations.svg)

*Figure: The Weiszfeld repetitions: the place moves at each repetition and the weights of the points change.*

### Line 3 c: when to stop

The distance between the old and the new `p` is measured. Below a tenth of a millimetre it is not worth going on.

### Line 4: back to latitude and longitude

The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 5: the confidence

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

The distance from each point to the answer is measured and its median computed. The **limit** is twice that (never below
1 m). The confidence is the share of points within the limit. **Example:** median 6 m, limit 12 m, 34 of 40 points inside:
`0.85`.

Sources: [1], [3].

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `k` | number of repetitions of line 3 in section 5 | at most 200 |
| `log n` | "logarithm of n": how many times n can be halved until reaching 1 | with n = 1,024 it is 10 |

### Building the count

1. One repetition measures the distance to each of the `n` points: **n computations**.
2. With `k` repetitions: **k × n computations**.
3. In the worst case: **200 × n**.
4. At the end the confidence sorts the distances, which costs about `n × log n`.

### An example with numbers

With 40 points, worst case: `200 × 40 = 8,000` computations.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(k·n + n·log n)`. Since `k` is at most 200, the cost grows practically in a straight line with `n`.

### Memory

That is how much space the computer needs to keep data while it works.

We keep `x` and `y` of each point: `O(n)`.

## 7. Strengths

- Nothing to configure.
- Always gives the same answer.
- Withstands up to half of the points being wrong.

## 8. Weaknesses and limitations

- Bad points weigh little, but still weigh.
- With two entrances it is pulled towards the smaller one (about 7 m of error in the two-entrance test case).
- Near an observed point it advances slowly.
- Reports no uncertainty radius.

## 9. Using it for another problem

Use it to choose where to put a warehouse so you travel less to customers (give more weight to those who buy more), or as a
"mean that cannot be fooled" for any set of measurements.

## 10. How it did in the project tests

Mean error about 3.9 m; worst case about 14 m.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `Σ` | add over all points |
| `²` | the number times itself |
| `k` | number of repetitions |
| `log n` | how many times n is halved until reaching 1 |
| `O(…)` | how work grows when the input grows |
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Weiszfeld, E. (1937). Sur le point pour lequel la somme des distances de n points donnés est minimum. *Tohoku Mathematical Journal*, 43, 355–386. English translation by F. Plastria (2009), *Annals of Operations Research*, 167, 7–41. DOI: [10.1007/s10479-008-0352-z](https://doi.org/10.1007/s10479-008-0352-z)
    - Supports: the repeated weighted mean (weight = 1 / distance) that finds the geometric median.
2. Lopuhaä, H. P.; Rousseeuw, P. J. (1991). Breakdown points of affine equivariant estimators of multivariate location and covariance matrices. *The Annals of Statistics*, 19(1), 229–248. DOI: [10.1214/aos/1176347978](https://doi.org/10.1214/aos/1176347978)
    - Supports: how many wrong points an estimator stands before it can be dragged anywhere: the mean stands none, the geometric median almost half.
3. Vardi, Y.; Zhang, C.-H. (2000). The multivariate L1-median and associated data depth. *Proceedings of the National Academy of Sciences*, 97(4), 1423–1426. DOI: [10.1073/pnas.97.4.1423](https://doi.org/10.1073/pnas.97.4.1423)
    - Supports: what goes wrong when the current place falls exactly on a data point, and a complete fix for it (this project uses a simpler guard).

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- starting at the mean, the 200-step limit, the stop at 0.0001 m, the guard against dividing by zero and the way the confidence is computed;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
