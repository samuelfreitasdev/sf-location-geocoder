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

### Step 2: why not the mean

The mean is the place that makes the sum of **squared** distances small (distance times itself). A point 100 m away counts
`100 × 100 = 10,000`, while one at 10 m counts 100. The far point dominates and drags the answer. Without the square it
counts just 100, ten times more than the other.

### Step 3: getting there gradually

No formula gives the point in one go. We start somewhere and improve. The rule is a mean where each point's **weight is 1
divided by its distance**: near weighs a lot, far weighs little.

```text
new place = Σ(point × weight) / Σ weight          (Σ means "add over all points")
weight = 1 / distance from the point to the current place
```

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

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Words in the pseudocode: `p` is the current place; `max(a, b)` is the larger of `a` and `b`.
```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert to metres
2. p = mean of the points
3. repeat up to 200 times:
     for each point: weight = 1 / max(distance to p, 0.000000001)
     p = mean of the points using those weights
     if p moved less than 0.0001 m, stop
4. convert p to latitude and longitude
5. confidence = share of points within 2 × (median of the distances), at least 1 m
```
The `max` is there so we never divide by zero when `p` falls exactly on a point.

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `k` | number of repetitions of step 3 | at most 200 |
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
- With two entrances it is pulled towards the smaller one (about 7 m of error in the example).
- Near an observed point it advances slowly.
- Reports no uncertainty radius.

## 9. Using it for another problem

Use it to choose where to put a warehouse so you travel less to customers (give more weight to those who buy more), or as a
"mean that cannot be fooled" for any set of measurements.

## 10. How it did in the project tests

Mean error about 3.9 m; worst case about 14 m.

## 11. To learn more

Weiszfeld (1937); Vardi and Zhang (2000).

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
