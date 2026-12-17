**English** | [Português](README.pt-BR.md)

# KdeSolver: the top of the mountain

Classes in the code: `KdeSolver`, `KernelDensityEstimator`

## 1. What this solver does

Imagines a small pile over each coordinate, adds them all and returns the highest top.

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

- **KDE:** short for "kernel density estimation". The **kernel** is the shape of the pile.
- **Density:** how bunched the points are at a place.
- **h (bandwidth):** the size of each pile, in metres.
- **Mean-shift:** the way to climb the mountain, "shift to the mean".
- **σ ("sigma"):** how far points usually sit from the centre.

## 3. The idea as an analogy

Each point pours some sand on the map. Where points are many, sand piles up. The highest top is the answer.

## 4. The maths, step by step

### Step 1: the shape of a pile

The height a point puts at a place depends on the distance `d` between them:

```text
height = exp(−d² / (2 × h²))
```

`exp(x)` is the number 2.718 raised to `x`. At the point itself (`d = 0`) the height is 1. At distance `h` it is 0.61. At
`2 × h`, 0.14. At `3 × h`, almost 0.

Sources: [1].

### Step 2: adding the piles

The mountain's height at a place is the sum of the heights from all points (`Σ` means "add over all").

```text
mountain(place) = Σ exp(−dᵢ² / (2 × h²))          (dᵢ is the distance to point number i)
```

Sources: [1], [2].

### Step 3: choosing the width `h`

Too small an `h` makes every point a peak. Too large merges everything into one hill. We use a known rule (Silverman's):

```text
h = σ × n^(−1/6)
```

`n^(−1/6)` means "1 divided by the sixth root of `n`". With 64 points the sixth root is 2 (because `2×2×2×2×2×2 = 64`), so
`h = σ / 2`. More points, thinner piles.

So that absurd points do not enlarge `h`, `σ` is the smaller of two values: the **standard deviation** (the typical gap from
the mean) and the **width of the middle half** of the data (from the point at 25% to the one at 75% of the sorted list)
divided by 1.34.

Sources: [2].

### Step 4: climbing the mountain

Standing somewhere, we look at the points around. We take a mean where each point weighs the height it puts there, and walk
to that mean. Repeating, we reach a top.

```text
weight = exp(−d² / (2 × h²))
new place = Σ(weight × point) / Σ weight
```

Sources: [3], [4].

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Words in the pseudocode: "climb" means repeating step 4.
```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert to metres; compute h (never less than 0.5 m)
2. for each of the n points, used as a starting point:
     climb until moving less than 0.01 m (at most 100 steps)
     compute the mountain's height at the top found
3. the answer is the highest top
4. confidence = share of points within 4 × h of that top
```
Starting from every point guarantees no hill is missed.

Sources: [4].

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `k` | number of steps of one climb | at most 100 |

### Building the count

1. One climbing step weighs all `n` points: **n computations**.
2. A climb has up to `k` steps: **k × n**.
3. There is one climb for each of the `n` points: **n × k × n = k × n²**, where `n²` is `n × n`.
4. In the worst case: **100 × n²**.

### An example with numbers

With 40 points: `100 × 40 × 40 = 160,000` computations. With 400 points (10 times more): `16 million` (100 times more).

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(k·n²)`. It grows the worst in the project: 10 times the points, 100 times the work.

### Memory

That is how much space the computer needs to keep data while it works.

We keep `x` and `y` of each point: `O(n)`.

## 7. Strengths

- Assumes no shape for the data.
- With two entrances it picks the busier one.
- Always gives the same answer.

## 8. Weaknesses and limitations

- The result changes a lot with `h`.
- Does poorly in long places and with very few points.
- Gets slow with many points.
- The confidence is only the share of nearby points, not a chance.

## 9. Using it for another problem

Use it for heat maps, to find the rush hour (the data are times) or the most common price of a product. The setting that
matters most is `h`.

## 10. How it did in the project tests

About 0.6 m with two entrances; about 49 m in long places.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `Σ` | add over all points |
| `²` | the number times itself |
| `σ (sigma)` | how far the GPS usually misses, in metres |
| `exp(x)` | the number 2.718 raised to x |
| `h` | size of each pile, in metres |
| `k` | number of repetitions |
| `O(…)` | how work grows when the input grows |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Parzen, E. (1962). On estimation of a probability density function and mode. *The Annals of Mathematical Statistics*, 33(3), 1065–1076. DOI: [10.1214/aoms/1177704472](https://doi.org/10.1214/aoms/1177704472)
    - Supports: adding one small pile per point to estimate where the data is concentrated, and taking the highest top.
2. Silverman, B. W. (1986). *Density Estimation for Statistics and Data Analysis*. Chapman and Hall. DOI: [10.1201/9781315140919](https://doi.org/10.1201/9781315140919)
    - Supports: the rule of thumb for choosing the width of the piles.
3. Fukunaga, K.; Hostetler, L. (1975). The estimation of the gradient of a density function, with applications in pattern recognition. *IEEE Transactions on Information Theory*, 21(1), 32–40. DOI: [10.1109/TIT.1975.1055330](https://doi.org/10.1109/TIT.1975.1055330)
    - Supports: the origin of the climb by repeated weighted means (mean shift).
4. Comaniciu, D.; Meer, P. (2002). Mean shift: a robust approach toward feature space analysis. *IEEE Transactions on Pattern Analysis and Machine Intelligence*, 24(5), 603–619. DOI: [10.1109/34.1000236](https://doi.org/10.1109/34.1000236)
    - Supports: the climb to the top of each pile and why it reaches one.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- Silverman's rule was written for one direction with a slightly different constant; the combination used here (`σ × n^(−1/6)` with a doubt-resistant `σ`) is an adaptation, as are the 0.5 m minimum and the radius `4 × h` of the confidence;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
