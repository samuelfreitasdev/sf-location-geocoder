**English** | [Português](README.pt-BR.md)

# AnnealingSolver: cooling the metal

Classes in the code: `AnnealingSolver`, `SimulatedAnnealing`

## 1. What this solver does

An explorer walks at random looking for the place with the lowest error score. At first it accepts getting worse, to
explore; later it accepts almost only improvements.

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

- **Annealing:** heating a metal and cooling it slowly so it ends up well organised.
- **Temperature `T`:** here it is just a number saying how much worsening we accept.
- **Error score:** how bad a place is. Lower is better.
- **Local minimum:** a place better than its neighbours but not the best of all.
- **Restart:** beginning again from another place.
- **σ ("sigma"):** how many metres the GPS usually misses by.

## 3. The idea as an analogy

You want the deepest valley of a mountain range, in fog. At first you accept climbing so as not to get stuck in a shallow
hole. Later you only go down.

## 4. The maths, step by step

### Step 1: the score of a place

```text
score(place) = Σ ln(1 + (d / σ)²)
```

`Σ` means "add over all points", `d` is the distance from the place to a point and `ln` is the logarithm, which makes very
distant points count little. `σ` is the median of the distances to the median point, divided by 1.177.
The **median point** has as `x` the median (middle value) of the `x` and as `y` the median of the `y`; the `1.177` is
explained in line 2 of section 5.

![The score of a point without `ln` and with `ln`: the `ln` stops a far point from dominating the score.](step-loss.svg)

*Figure: The score of a point without `ln` and with `ln`: the `ln` stops a far point from dominating the score.*

Sources: [1], [2].

### Step 2: taking a step

We draw a nearby place and compute the difference `ΔL` (read "delta L", meaning "how much it changed"):

```text
ΔL = score(new) − score(current)
```

If `ΔL` is zero or negative it improved (or tied): accept.

Sources: [3].

### Step 3: and when it gets worse?

We accept with chance `exp(−ΔL / T)`, where `exp(x)` is 2.718 raised to `x`. For a worsening of 1:

| Temperature `T` | Chance of accepting |
|--:|--:|
| 2 | 61% |
| 0.5 | 14% |
| 0.1 | 0.005% |

![The chance of accepting a worsening for three temperatures.](step-accept.svg)

*Figure: The chance of accepting a worsening for three temperatures.*

Sources: [3], [4].

### Step 4: cooling

The temperature starts at 2 and ends at 0.001. It is multiplied by the same factor at every step. At step number `j` (0 to
1,499):

```text
T = 2 × (0.001 / 2)^(j / 1500)
```

At the start `j = 0` and `T = 2`. At the end `T` is close to 0.001. The step size shrinks the same way, from a quarter of the
size of the points' area down to `σ / 50`.

![The temperature and the step size falling together over the 1500 steps.](step-cooling.svg)

*Figure: The temperature and the step size falling together over the 1500 steps.*

Sources: [4].

### The picture

![How AnnealingSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `AnnealingSolver` answers `x = 4.1` m and `y = 4.3` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it, under the same number.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert the points to metres
2. compute σ, the size of the normal error
3. compute the first and the last step size
4. best place seen = median point
5. do 4 times (each time is a "restart"):
     5.1 choose the starting place
     5.2 for j = 0, 1, 2, ..., 1499:
           a) compute the temperature T and the step size
           b) draw a new place near the current one
           c) decide whether to move to the new place
           d) if the current place has the lowest score seen, keep it
6. answer = best place seen, converted to latitude and longitude
7. compute the confidence
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: compute σ

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

`σ` (the Greek letter "sigma") is the **size of the normal GPS error**, in metres: how far from the right place a good point
usually falls. It is computed like this:

1. find the **median point**: its `x` is the median of all `x`, and its `y` the median of all `y`;
2. measure the distance from each point to it;
3. take the median of those distances and divide by `1.177`.

The `1.177` comes from a property of error in two directions: half of the points fall within `1.177 × σ` of the centre.
**Example:** if the median distance is 5.9 m, then `σ = 5.9 / 1.177 ≈ 5 m`. In this solver `σ` is never below 1 m.

### Line 3: first and last step size

The **step size** says how far from the current place we usually draw the new one. It starts large, to explore the area, and
ends small, to fine-tune.

```text
width  = largest x − smallest x
height = largest y − smallest y
first step = the larger of σ and (width + height) / 4
last step  = σ / 50
```

**Example:** points spread over 80 m × 60 m and `σ = 5 m`. First step: `(80 + 60) / 4 = 35 m` (larger than 5). Last step:
`5 / 50 = 0.1 m`.

### Line 4: the first "best seen"

The **score** of a place is a number saying how far it is from the points: **lower is better**. It is the calculation of
Step 1 in section 4: for each point, `ln(1 + (d / σ)²)`, all added up. Before starting, the best place seen is the median
point.

### Line 5.1: the starting place

In the first restart, the median point. In the other three, one of the points of the list, drawn at random. Starting from
different places keeps one bad start from spoiling the answer.

### Line 5.2 a: temperature and step size

`j` is the number of the current step, from 0 to 1499. `j / 1500` is the **fraction of the way already done**: 0 at the
start, 0.5 halfway, almost 1 at the end.

The **temperature** `T` is a number that controls how willing we are to accept a worse place (line c). It starts at 2 and
ends near 0.001. The step size falls from the first step to the last. Both use the same formula:

```text
value now = starting value × (final value / starting value) ^ (j / 1500)

T    = 2 × (0.001 / 2) ^ (j / 1500)
step = first step × (last step / first step) ^ (j / 1500)
```

`a ^ b` reads "a to the power b". `a ^ 0 = 1` (at the start the value is the starting one), `a ^ 1 = a` (at the end it is
the final one) and `a ^ 0.5` is the square root of `a` (halfway). The effect is that the value is multiplied by the same
factor at every step: it drops quickly at first and slowly at the end.

| `j` | fraction | `T` | step (example: from 35 m to 0.1 m) |
|--:|--:|--:|--:|
| 0 | 0 | 2 | 35 m |
| 750 | 0.5 | 0.045 | 1.9 m |
| 1499 | almost 1 | 0.001 | 0.1 m |

![The temperature and the step size falling together over the 1500 steps.](step-cooling.svg)

*Figure: The temperature and the step size falling together over the 1500 steps.*

### Line 5.2 b: draw a new place near the current one

A **bell-shaped random number**, called `g` here, is a random number almost always between −2 and 2, usually small, and
negative half of the time ([more](../FUNDAMENTALS.md#random-numbers)).

We draw one `g` for the east-west direction and **another** for north-south, and multiply each by the step size:

```text
new x = current x + g₁ × step
new y = current y + g₂ × step
```

**Example:** current place `(10, 20)`, step 35, draws `g₁ = 0.4` and `g₂ = −1.2`. The new place is
`x = 10 + 0.4 × 35 = 24` and `y = 20 − 1.2 × 35 = −22`. With a small step (0.1 m) the same draws would move only 4 cm and
12 cm.

### Line 5.2 c: decide whether to move

We compute the score of the new place.

- If it is **lower than or equal to** that of the current place, we move.
- If it is **higher** (worse), we move only sometimes. First we compute the chance:

```text
chance = exp((current score − new score) / T)
```

`exp(a)` is the number 2.718 to the power `a`. As the score got worse, `current score − new score` is negative and the chance
is between 0 and 1. An **evenly drawn random number**, called `u` here, is between 0 and 1, with every value equally likely. We move if `u < chance`.

**Example:** current score 12.0, new 12.5. With `T = 2`: `exp(−0.25) = 0.78`, we move 78% of the time. With `T = 0.045`:
`exp(−11) ≈ 0.00002`, practically never.

![The path of one restart in three phases: hot, middle and cold.](step-walk.svg)

*Figure: The path of one restart in three phases: hot, middle and cold.*

### Line 5.2 d: keep the best

After moving, if the score of the place is lower than the best seen, we write down the place and the score. This is needed
because the explorer may later leave a good place.

### Line 6: the answer

The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 7: the confidence

It is the share of points within `3 × σ` of the answer. **Example:** with `σ = 5 m` we count the points within 15 m; if 36
out of 40, the confidence is `36 / 40 = 0.9`.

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
| `R` | number of restarts | 4 |
| `I` | number of steps in each restart (capital I, for iterations) | 1,500 |
| `log n` | "logarithm of n": how many times n can be halved until reaching 1 | with n = 1,024 it is 10 |

### Building the count

1. The score of **one** place looks at the `n` points: **n computations**.
2. Each step computes the score of a new place: **n computations per step**.
3. A restart has `I` steps: **I × n = 1,500 × n**.
4. There are `R` restarts: **R × I × n = 4 × 1,500 × n = 6,000 × n**.
5. Before that, estimating `σ` requires sorting (about `n × log n`), much smaller than the rest.

### An example with numbers

With 40 points: `6,000 × 40 = 240,000` computations.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(R·I·n)`. `R` and `I` are fixed, so doubling the points doubles the work.

### Memory

That is how much space the computer needs to keep data while it works.

The `n` points, the current position and the best one: `O(n)`.

## 7. Strengths

- Can get out of solutions that only look good.
- Works with any error score.
- Uses little memory.

## 8. Weaknesses and limitations

- It is the slowest among Bootstrap, PSO and itself, three methods that use random draws.
- Does poorly in long places (about 16 m).
- The cooling speed is fixed.
- Uses random draws: varies a little each run.

## 9. Using it for another problem

Widely used for ordering and combination problems: delivery routes, class timetables. Replace the "step" by a small change in
the solution (swap two cities) and the score by your problem's cost.

## 10. How it did in the project tests

Mean error about 4.3 m; about 1.2 m with wrong points.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `Σ` | add over all points |
| `²` | the number times itself |
| `σ (sigma)` | how far the GPS usually misses, in metres |
| `ln` | natural logarithm |
| `exp(x)` | the number 2.718 raised to x |
| `ΔL` | how much the error score changed |
| `T` | temperature: how much worsening is accepted |
| `j` | number of the current step |
| `R, I` | number of restarts and of steps |
| `log n` | how many times n is halved until reaching 1 |
| `O(…)` | how work grows when the input grows |
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |
| `g, g₁, g₂` | bell-shaped random numbers (almost always between −2 and 2) |
| `u` | evenly drawn random number between 0 and 1 |
| `a ^ b` | a to the power b |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Zhang, Z. (1997). Parameter estimation techniques: a tutorial with application to conic fitting. *Image and Vision Computing*, 15(1), 59–76. DOI: [10.1016/S0262-8856(96)01112-2](https://doi.org/10.1016/S0262-8856(96)01112-2)
    - Supports: scores that restrain wrong points, among them the one with ln(1 + (d / σ)²), known as Cauchy.
2. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Supports: the Rayleigh distribution, which describes the size of an error in two directions; its median is √(2 × ln 2) × σ ≈ 1.177 × σ.
3. Metropolis, N.; Rosenbluth, A. W.; Rosenbluth, M. N.; Teller, A. H.; Teller, E. (1953). Equation of state calculations by fast computing machines. *The Journal of Chemical Physics*, 21(6), 1087–1092. DOI: [10.1063/1.1699114](https://doi.org/10.1063/1.1699114)
    - Supports: the rule that always accepts an improvement and sometimes accepts a worsening.
4. Kirkpatrick, S.; Gelatt, C. D.; Vecchi, M. P. (1983). Optimization by simulated annealing. *Science*, 220(4598), 671–680. DOI: [10.1126/science.220.4598.671](https://doi.org/10.1126/science.220.4598.671)
    - Supports: simulated annealing: accept worsening moves according to a temperature that falls slowly.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- the score applied to this location problem, the temperatures 2 and 0.001, the 4 restarts of 1,500 steps, the step sizes and the radius `3 × σ` of the confidence;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
