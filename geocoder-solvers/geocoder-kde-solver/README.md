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

![The shape of a small pile: the height falls with the distance measured in multiples of `h`.](step-pile.svg)

*Figure: The shape of a small pile: the height falls with the distance measured in multiples of `h`.*

Sources: [1].

### Step 2: adding the piles

The mountain's height at a place is the sum of the heights from all points (`Σ` means "add over all").

```text
mountain(place) = Σ exp(−dᵢ² / (2 × h²))          (dᵢ is the distance to point number i)
```

![The sum of the piles becomes the mountain, and the effect of a small, right or large width `h`.](step-sum.svg)

*Figure: The sum of the piles becomes the mountain, and the effect of a small, right or large width `h`.*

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

![The climb of the mountain from A and from D: each arrow is a weighted mean.](step-climb.svg)

*Figure: The climb of the mountain from A and from D: each arrow is a weighted mean.*

Sources: [3], [4].

### The picture

![How KdeSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `KdeSolver` answers `x = 4.3` m and `y = 4.4` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it. Each point puts a **small pile** of height on the map; `h` is the width of the pile, in metres.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert the points to metres
2. compute the width h
3. for each of the n points, used as a start:
     a) climb to a top
     b) compute the height of that top
4. answer = the highest top, converted to latitude and longitude
5. compute the confidence
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: the width h

First the **spread** of the `x` is measured in two ways:

1. **standard deviation:** compute the mean of the `x`; for each point, the difference to the mean, squared; add everything,
   divide by `n − 1` and take the square root;
2. **middle half:** sort the `x`; take the value 25% of the way along the list and the value at 75%; subtract and divide by
   `1.34`. The `1.34` puts this measure on the same scale as the first. If 25% falls between two positions, a proportional
   value between them is used.

The spread of `x` is the **smaller** of the two (if the second is 0, the first is used). The same is done for `y`. Then:

```text
σ = (spread of x + spread of y) / 2
h = σ × n^(−1/6)                                      (never below 0.5 m)
```

`n^(−1/6)` is 1 divided by the sixth root of `n` (the number that multiplied by itself 6 times gives `n`). **Example:**
`σ = 6 m` and 64 points: the sixth root of 64 is 2, so `h = 3 m`.

### Line 3 a: climb to a top

Start at one of the points. Repeat, at most 100 times:

```text
for each point:  d = its distance to the current place
                 weight = exp(−d² / (2 × h²))
new x = (weight₁ × x₁ + weight₂ × x₂ + ...) / (weight₁ + weight₂ + ...)
(the same for y)
```

`exp(a)` is the number 2.718 to the power `a`. The weight is 1 for a point right at the current place, 0.61 at a distance `h`
and almost 0 at `3 × h`. Stop when the place moves less than 0.01 m (1 cm).

![The climb of the mountain from A and from D: each arrow is a weighted mean.](step-climb.svg)

*Figure: The climb of the mountain from A and from D: each arrow is a weighted mean.*

### Line 3 b: the height of the top

The weights of all points, computed at the top, are added up. The larger the sum, the more points are around. (The code also
divides the sum by a fixed number, the same for every top, which does not change which is highest.)

![The mountain of the shared example and its highest top, which is the answer.](step-tops.svg)

*Figure: The mountain of the shared example and its highest top, which is the answer.*

### Line 4: the answer

The top with the greatest height wins. The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 5: the confidence

The share of points within `4 × h` of the chosen top. **Example:** `h = 3 m`, points within 12 m count.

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

Use it for heat maps (coloured maps showing where there are more things), to find the rush hour (the data are times) or the most common price of a product. The setting that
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
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |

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
