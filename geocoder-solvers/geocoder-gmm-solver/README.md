**English** | [Português](README.pt-BR.md)

# GmmSolver: separating good points from wrong ones

Classes in the code: `GmmSolver`, `GmmEstimator`

## 1. What this solver does

This method looks at the coordinates and answers two things at once: **which points are trustworthy** and **where the
centre of the trustworthy ones is**. The answer is that centre.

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

- **Bell curve (Gaussian):** a bell-shaped drawing saying "near the centre is common, far is rare". GPS error usually
  behaves like this.
- **σ (Greek letter "sigma"):** the width of the bell, that is, how many metres the GPS usually misses by.
- **Probability:** a number from 0 to 1 measuring the chance of something. 0 is impossible, 1 is certain.
- **EM:** the name of the "guess and correct" method used here (*Expectation-Maximization*).

## 3. The idea as an analogy

A teacher has a class's answers. Some are serious and some are wild guesses, but the teacher does not know which. So they
do two things, several times: work out how likely each answer is serious, and rebuild the answer key trusting the serious
ones more.

## 4. The maths, step by step

### Step 1: two kinds of point

We assume each coordinate is one of two kinds:

- **good:** near the place, with normal GPS error (follows the bell curve);
- **wrong:** anywhere inside a rectangle around all the points. The area of that rectangle is called `A`, in square metres.
  Since a wrong point may fall anywhere, every square metre has the same chance: `1 / A`.

Sources: [1], [2].

### Step 2: a number for "how many are good"

We call the share of good points `π` (Greek letter "pi"). Careful: here it is **not** 3.14. `π = 0.8` means we assume 80%
of the points are good. The method starts with that value and then corrects it.

### Step 3: the score of each kind for a point

Let `d` be the distance, in metres, from the point to the current centre.

```text
"good" score  = π × exp(−d² / (2 × σ²)) / (2 × 3.14159 × σ²)
"wrong" score = (1 − π) × 1 / A
```

`exp(x)` is the number 2.718 raised to `x`. With a negative exponent the result shrinks as `d` grows. Dividing by
`2 × 3.14159 × σ²` makes the bell "add up to 1" in total: a wide bell must be lower.

Sources: [1].

### Step 4: the chance that the point is good

It is the part of the "good" score in the total of both. We call this chance `r`:

```text
r = "good" score / ("good" score + "wrong" score)
```

**Example:** if "good" gave 0.009 and "wrong" gave 0.001, then `r = 0.009 / 0.010 = 0.9`, a 90% chance of being good.

![The "good" and "wrong" score of a point, by distance to the centre, and the chance `r` that comes out of them.](step-scores.svg)

*Figure: The "good" and "wrong" score of a point, by distance to the centre, and the chance `r` that comes out of them.*

Sources: [3].

### Step 5: correct the centre

Now we take a mean where each point counts as much as its `r`. The sign `Σ` means "add over all points".

```text
new centre x = Σ(r × x) / Σ r
new centre y = Σ(r × y) / Σ r
```

**Example** with three points on a line at 10, 12 and 100, with `r` equal to 1, 1 and 0.01:
`(1×10 + 1×12 + 0.01×100) / (1 + 1 + 0.01) = 23 / 2.01 ≈ 11.4`. The plain mean would give 40.7.

![The chance `r` of each point and the new centre: the plain mean is dragged by F, the mean weighted by `r` is not.](step-centre.svg)

*Figure: The chance `r` of each point and the new centre: the plain mean is dragged by F, the mean weighted by `r` is not.*

Sources: [2], [3].

### Step 6: correct the width and the share

```text
new σ² = Σ(r × d²) / (2 × Σ r)      (divided by 2 because there are two directions: east-west and north-south)
new π  = Σ r / n                     (n is the number of points)
```

Sources: [2].

### Step 7: repeat

With a new centre, `σ` and `π`, the chances `r` change. We repeat steps 3 to 6 until the centre stops moving.

![The guess-and-correct rounds: the centre and `σ` settle in a few rounds.](step-rounds.svg)

*Figure: The guess-and-correct rounds: the centre and `σ` settle in a few rounds.*

Sources: [3].

### The picture

![How GmmSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `GmmSolver` answers `x = 3.8` m and `y = 4.2` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it. A **good** point was measured near the right place; a **wrong** point may be anywhere in the area.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert the points to metres
2. compute the area A and the score of a wrong point
3. make the first guess: centre, σ and π
4. repeat up to 200 times:
     a) for each point, compute r, the chance that it is good
     b) compute the new centre
     c) compute the new σ
     d) compute the new π
     e) if the centre moved less than 0.0001 m, stop
5. convert the centre to latitude and longitude
6. confidence = mean of the r
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: the area and the score of a wrong point

`A` is the area of the smallest rectangle (sides east-west and north-south) containing all points:

```text
A = (largest x − smallest x) × (largest y − smallest y)     (never below 1,000,000 m², which is 1 km²)
```

A wrong point may fall anywhere, so each square metre has the same chance: `1 / A`.

### Line 3: the first guess

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

- **centre:** the median point (median of the `x` and median of the `y`);
- **σ** (Greek letter "sigma", the size of the normal GPS error, in metres): the median distance to that centre divided by
  `1.177`, never below 0.5 m. The `1.177` comes from a property of error in two directions: half of the points fall within
  `1.177 × σ` of the centre;
- **π** (Greek letter "pi"; here it is **not** 3.14): the share of good points, guessed at `0.8`.

### Line 4 a: the chance that each point is good

With `d` = distance from the point to the centre:

```text
"good" score  = π × exp(−d² / (2 × σ²)) / (2 × 3.14159 × σ²)
"wrong" score = (1 − π) / A
r = "good" score / ("good" score + "wrong" score)
```

`exp(a)` is the number 2.718 to the power `a`; `d²` is `d × d`. These two scores are explained in Step 3 of section 4.

![The "good" and "wrong" score of a point, by distance to the centre, and the chance `r` that comes out of them.](step-scores.svg)

*Figure: The "good" and "wrong" score of a point, by distance to the centre, and the chance `r` that comes out of them.*

### Line 4 b: the new centre

A mean where each point counts in proportion to its `r`:

```text
new x = (r₁ × x₁ + r₂ × x₂ + ...) / (r₁ + r₂ + ...)
```

The same for `y`. If the sum of the `r` is practically zero (no point looks good), the algorithm stops.

![The chance `r` of each point and the new centre: the plain mean is dragged by F, the mean weighted by `r` is not.](step-centre.svg)

*Figure: The chance `r` of each point and the new centre: the plain mean is dragged by F, the mean weighted by `r` is not.*

### Line 4 c: the new σ

Measure `d` from each point to the **new** centre and compute:

```text
new σ² = (r₁ × d₁² + r₂ × d₂² + ...) / (2 × (r₁ + r₂ + ...))
new σ = √(new σ²)                                  (never below 0.5 m)
```

`√` is the square root. The `2` is there because the error happens in two directions. **Example:** two points with `r = 1`,
at 3 m and 5 m: `σ² = (9 + 25) / (2 × 2) = 8.5`, so `σ ≈ 2.9 m`.

### Line 4 d: the new π

`π = (sum of the r) / n`, kept between 0.01 and 0.99. **Example:** a sum of 36 with 40 points: `π = 0.9`.

### Line 4 e: when to stop

The distance between the old and the new centre is measured; below a tenth of a millimetre it is no longer changing.

![The guess-and-correct rounds: the centre and `σ` settle in a few rounds.](step-rounds.svg)

*Figure: The guess-and-correct rounds: the centre and `σ` settle in a few rounds.*

### Line 5: back to latitude and longitude

The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 6: the confidence

It is the mean of the `r` of the last round: `(r₁ + r₂ + ... + rₙ) / n`.

Sources: [3], [4].

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `k` | number of repetitions of line 4 in section 5 | at most 200 |
| `log n` | "logarithm of n": how many times n can be halved until reaching 1 | with n = 1,024 it is 10 |

### Building the count

1. For each point, computing `d` and `r` is one point computation. One repetition looks at the `n` points: **n computations**.
2. There are `k` repetitions: **k × n computations**.
3. In the worst case `k = 200`: **200 × n**.
4. Before that, finding the medians means sorting the points, which costs about `n × log n`.

### An example with numbers

With 40 points, worst case: `200 × 40 = 8,000` computations.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(k·n + n·log n)`. Since `k` never passes 200, the cost grows practically in a straight line with `n`.

### Memory

That is how much space the computer needs to keep data while it works.

We keep `x`, `y` and `r` of each point: three lists of size `n`, that is, `O(n)`.

## 7. Strengths

- Finds out by itself which points are bad, without you setting a cut-off.
- Always gives the same answer for the same data.
- It was the most accurate in the tests.

## 8. Weaknesses and limitations

- Imagines a round cloud: in long places, such as a street, it misses more.
- A second place with many points is treated as error.
- "Guess and correct" may stop at an answer that is only the best nearby.
- Reports no uncertainty radius.

## 9. Using it for another problem

Use it when data is "a pattern plus junk": a sensor that sometimes fails, or prices with absurd listings. Replace distance
on the map by the difference between values, and the area `A` by the width of the range of possible values.

## 10. How it did in the project tests

Mean error about 2.5 m, the best in the project; worst case about 10 m.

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
| `π` | in this method, the share of good points (not 3.14) |
| `r` | chance that a point is good |
| `A` | area of the rectangle around the points |
| `k` | number of repetitions |
| `log n` | how many times n is halved until reaching 1 |
| `O(…)` | how work grows when the input grows |
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Banfield, J. D.; Raftery, A. E. (1993). Model-based Gaussian and non-Gaussian clustering. *Biometrics*, 49(3), 803–821. DOI: [10.2307/2532201](https://doi.org/10.2307/2532201)
    - Supports: mixing bell curves with an extra "noise" group spread over the whole area.
2. Bishop, C. M. (2006). *Pattern Recognition and Machine Learning*, chapter 9. Springer. ISBN 978-0387310732.
    - Supports: textbook explanation of mixtures of bell curves and of the formulas that correct centre, width and shares.
3. Dempster, A. P.; Laird, N. M.; Rubin, D. B. (1977). Maximum likelihood from incomplete data via the EM algorithm. *Journal of the Royal Statistical Society, Series B*, 39(1), 1–22. DOI: [10.1111/j.2517-6161.1977.tb01600.x](https://doi.org/10.1111/j.2517-6161.1977.tb01600.x)
    - Supports: the EM method: estimate each point's chance, then correct the values, and repeat.
4. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Supports: the Rayleigh distribution, which describes the size of an error in two directions; its median is √(2 × ln 2) × σ ≈ 1.177 × σ.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- the starting share of good points (0.8), its limits (0.01 to 0.99), the smallest `σ` (0.5 m), the smallest area (1 km²) and the limit of 200 rounds;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
