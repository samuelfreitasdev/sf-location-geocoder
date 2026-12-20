**English** | [Português](README.pt-BR.md)

# MarkovSolver: the detective who measures their own doubt

Classes in the code: `MarkovSolver`, `MetropolisHastings`

## 1. What this solver does

Instead of giving just one point, it finds how likely each place is. So it answers "the centre is here, and with 95% chance
within so many metres".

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

- **Probability:** a number from 0 to 1 measuring the chance of something.
- **Bayes:** a rule for updating what we believe after seeing data.
- **Posterior:** what we believe **after** seeing the data. It is what we want to compute.
- **Sample:** a position visited and written down during the walk.
- **Markov chain:** a walk where the next step depends only on where you are now.
- **Metropolis-Hastings:** the rule for accepting or refusing each step.
- **σ ("sigma"):** how many metres the GPS usually misses by. Here we do not know it either.
- **Logarithm (`ln`):** a function that turns multiplications into sums: `ln(a × b) = ln a + ln b`.

## 3. The idea as an analogy

Looking for something in the dark, one step at a time. If the new spot explains the clues better, you go. If it explains
them worse, sometimes you still go. The most visited places are the most likely.

## 4. The maths, step by step

### Step 1: turn the question around

It is hard to answer "where is the centre?" directly. It is easy to answer "if the centre were **here**, how likely would the
points I saw be?". Bayes' rule says that, with no initial preference for any place, the places that explain the points best
are the most likely.

Sources: [1].

### Step 2: how likely is one point

We use the bell drawing: near the centre is common, far is rare. We mix two bells with the same centre:

```text
chance of the point = 0.8 × narrow bell (width σ)  +  0.2 × wide bell (width W)
```

The narrow one stands for normal measurements (80%). The wide one for gross errors (20%). `W` is the spread of all points,
at least 20 m. Each bell is computed like this, with `d` = distance from the point to the tested centre:

```text
bell(d, width) = exp(−d² / (2 × width²)) / (2 × 3.14159 × width²)
```

![The two bells and their mixture: the wide bell holds the chance of a wrong point such as F.](step-bells.svg)

*Figure: The two bells and their mixture: the wide bell holds the chance of a wrong point such as F.*

Sources: [2].

### Step 3: join all the points

The chance of seeing all points is the **product** of each one's chance. Multiplying many small numbers produces a number the
computer rounds to zero. So we add logarithms, which keep the same comparison.

```text
score(place) = ln(chance of point 1) + ln(chance of point 2) + ...
```

Sources: [1].

### Step 4: the walk

We propose a new place a little aside and compare. Let `ratio = chance at the new / chance at the current`.

- `ratio` 1 or more: accept.
- `ratio = 0.5`: accept half of the time.

With logarithms, the code computes:

```text
accept if ln(random number between 0 and 1) < score(new) − score(current)
```

Why `ln`? The score is already a sum of logarithms, and `score(new) − score(current)` equals `ln(ratio)`. Comparing the
logarithms gives the same result as comparing the numbers.

The same is done for the width `σ`: propose a new value and accept or not.

![The chance of accepting a new place by the difference between the scores.](step-accept.svg)

*Figure: The chance of accepting a new place by the difference between the scores.*

Sources: [3], [4].

### Step 5: the result

The answer is the **mean** of the positions written down. The 95% radius is the distance from the answer holding 95 out of
every 100 of them.

The **confidence** is the share of points that seem to come from the narrow bell, that is, that look like normal measurements.

Sources: [1].

### Step 6: check

Four independent walks must reach the same region. The number **R-hat** compares how much the four walks differ from each
other with how much each one spreads. Near 1 they agree. From 1.1 on we do not trust it, and the confidence becomes 0.

![Four walks starting from different places, the warm-up and the R-hat.](step-trace.svg)

*Figure: Four walks starting from different places, the warm-up and the R-hat.*

Sources: [1], [5].

### The picture

![How MarkovSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `MarkovSolver` answers `x = 4.3` m and `y = 4.5` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it. A **chain** is a walk: a sequence of places, each drawn near the previous one. `σ` (Greek letter
"sigma") is the size of the normal GPS error, in metres, which the walk also discovers along the way.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude), a confidence from 0 to 1
        and a 95% radius in metres
        (empty list: confidence 0; 1 or 2 points: their mean, confidence 1 or 0.5)

1. convert the points to metres
2. compute the starting width and the width W of gross errors
3. make 4 chains; in each one:
     3.1 choose the start (place and σ) and the step sizes
     3.2 repeat 4000 times:
           a) propose a new place; accept or refuse
           b) propose a new σ; accept or refuse
           c) in the first 1000 times (warm-up), every 50, tune the steps
           d) after warm-up, write down the place and σ
4. answer = mean of the written places, converted to latitude and longitude
5. compute the 95% radius
6. compute R-hat and the confidence
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: the two widths

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

- **starting width:** the median distance from the points to the median point (median of the `x` and median of the `y`),
  never below 1 m;
- **W:** the spread of all points, wrong ones included. Compute the mean of the `x` and of the `y`; add the squared
  differences from each point to them, in both directions; divide by `2 × n` and take the square root. Never below 20 m.

### Line 3.1: the start

- **place:** one of the points of the list, drawn at random;
- **σ:** the starting width, multiplied or divided a little at random, so that each chain starts differently. The
  calculation is done on the **logarithm**: `ln σ = ln(starting width) + g × 0.5`. `ln` is the natural logarithm, which
  turns multiplications into sums; adding to `ln σ` is the same as multiplying `σ`, so it never becomes negative. `σ` is
  kept between 0.5 m and 50,000 m;
- **step sizes:** the one for the place starts equal to the starting width; the one for `ln σ`, at 0.5.

A **bell-shaped random number**, called `g` here, is a random number almost always between −2 and 2, usually small, and
negative half of the time ([more](../FUNDAMENTALS.md#random-numbers)).

### The score of a place and a σ

With `d` = distance from each point to the tested place:

```text
narrow = exp(−d² / (2 × σ²)) / (2 × 3.14159 × σ²)
wide   = exp(−d² / (2 × W²)) / (2 × 3.14159 × W²)
score = sum, over all points, of ln(0.8 × narrow + 0.2 × wide)
```

`exp(a)` is the number 2.718 to the power `a`. Here **a higher score means** the place explains the points better.

### Line 3.2 a: propose a new place and decide

```text
new x = current x + g₁ × place step
new y = current y + g₂ × place step
```

`g₁` and `g₂` are two bell-shaped draws. **Example:** place `(10, 20)`, step 4, `g₁ = 0.5`, `g₂ = −1`: new place `(12, 16)`.

To decide: An **evenly drawn random number**, called `u` here, is between 0 and 1, with every value equally likely. The new place is accepted if `ln(u) < new score − current score`. If the score improved, the right
side is positive and `ln(u)` is always negative: accept. If it got worse by 0.7, accept when `ln(u) < −0.7`, which happens
about 50% of the time. If refused, the walk stays where it is.

![The first steps of the walk (accepted and refused) and the places visited after 300 steps.](step-walk.svg)

*Figure: The first steps of the walk (accepted and refused) and the places visited after 300 steps.*

### Line 3.2 b: propose a new σ and decide

`new ln σ = current ln σ + g × σ step`. If the value leaves the limits it is refused. Otherwise the score is computed at the
current place with the new `σ`, and the same rule as in the previous line applies.

### Line 3.2 c: tune the steps during warm-up

The first 1000 repetitions are the **warm-up**: the walk is still arriving at the right region, and nothing is written down.
Every 50 repetitions, the share of accepted proposals is counted and each step (place and σ, separately) is corrected:

```text
new step = step × exp(accepted share − 0.3)
```

More than 30% accepted: the step grows (too timid). Fewer: it shrinks (too bold). **Example:** step 4 m and 40 accepted out
of 50 (0.8): `4 × exp(0.5) = 6.6 m`. After warm-up the steps no longer change.

### Line 3.2 d: write down

In the remaining 3000 repetitions, the current place (even if the proposal was refused) and `ln σ` are written down. Every
20 notes, the share of good points at that moment is also computed: for each point,

```text
a = (0.8 / σ²) × exp(−d² / (2 × σ²))
b = (0.2 / W²) × exp(−d² / (2 × W²))
chance of being good = a / (a + b)
```

and the chances are averaged.

### Line 4: the answer

The `4 × 3000 = 12,000` written places are put together and the mean of the `x` and of the `y` is taken. The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 5: the 95% radius

The distance from each of the 12,000 places to the answer is measured and sorted, and the value at the position that leaves
95% behind is taken (the 11,400th).

### Line 6: R-hat and confidence

**R-hat** checks whether the 4 chains reached the same place. The calculation is done for the `x`:

1. compute the mean of each chain;
2. **within:** in each chain, add the squared differences to its mean and divide by `2999` (there are 3000 values); average
   the 4 results. This is the within **variance**: how much each walk spreads;
3. **between:** add the squared differences from each chain mean to the mean of the 4, divide by `3` and multiply by `3000`.
   It is how much the walks disagree;
4. `R = √( (2999/3000 × within + between / 3000) / within )`.

If the chains agree, "between" is small and `R` is near 1. This is repeated for the `y` and for `ln σ`, and **R-hat** is the
largest of the three. If it is below 1.1, the confidence is the mean share of good points (line 3.2 d); otherwise it is 0.

Sources: [3], [4], [6].

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `c` | number of chains (walks) | 4 |
| `i` | number of steps of each chain | 1,000 + 3,000 = 4,000 |

### Building the count

1. Computing the score of one place means looking at the `n` points: **n computations**.
2. Each step computes two scores (one for the position, one for `σ`): **2 × n**.
3. A chain has `i` steps: **2 × i × n = 8,000 × n**.
4. There are `c` chains: **4 × 8,000 × n = 32,000 × n**.
5. Sorting the 12,000 written positions (4 × 3,000) to find the radius is a fixed cost that does not depend on `n`.

### An example with numbers

With 40 points: `32,000 × 40 = 1.28 million` computations.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(c·i·n)`. Grows in a straight line with `n`, but the number multiplying `n` is huge. So it is the slowest with few points.

### Memory

That is how much space the computer needs to keep data while it works.

The `n` points and the `c × i` positions: `O(n + c·i)`.

## 7. Strengths

- Reports the uncertainty (95% radius) and checks whether the computation worked.
- Withstands wrong points without you setting a cut-off.
- The answer does not depend on a single point.

## 8. Weaknesses and limitations

- Uses random draws: each run varies a little.
- It is the slowest.
- With two entrances the mean falls between them (tens of metres of error).
- Assumes the same error in every direction.
- Works for areas of a few kilometres.

## 9. Using it for another problem

Use it whenever you can write "how likely are my data if the value were X": the share of a website's visitors who end up buying, how fast a disease
spreads. Replace only the scoring function; the walk and R-hat stay the same.

## 10. How it did in the project tests

The best in long places (about 3 m) and weak with two entrances. Numbers vary between runs.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `²` | the number times itself |
| `σ (sigma)` | how far the GPS usually misses, in metres |
| `exp(x)` | the number 2.718 raised to x |
| `ln` | natural logarithm |
| `W` | spread of all the points |
| `c, i` | number of chains and of steps per chain |
| `O(…)` | how work grows when the input grows |
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |
| `g, g₁, g₂` | bell-shaped random numbers (almost always between −2 and 2) |
| `u` | evenly drawn random number between 0 and 1 |
| `a, b` | weight of a point as good and as wrong |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Gelman, A.; Carlin, J. B.; Stern, H. S.; Dunson, D. B.; Vehtari, A.; Rubin, D. B. (2013). *Bayesian Data Analysis*, 3rd ed. Chapman and Hall/CRC. DOI: [10.1201/b16018](https://doi.org/10.1201/b16018)
    - Supports: textbook for Bayes' rule, sums of logarithms, warm-up, step tuning and reading R-hat.
2. Box, G. E. P.; Tiao, G. C. (1968). A Bayesian approach to some outlier problems. *Biometrika*, 55(1), 119–129. DOI: [10.1093/biomet/55.1.119](https://doi.org/10.1093/biomet/55.1.119)
    - Supports: modelling gross errors by mixing a narrow bell with a wide one, and using Bayes' rule.
3. Metropolis, N.; Rosenbluth, A. W.; Rosenbluth, M. N.; Teller, A. H.; Teller, E. (1953). Equation of state calculations by fast computing machines. *The Journal of Chemical Physics*, 21(6), 1087–1092. DOI: [10.1063/1.1699114](https://doi.org/10.1063/1.1699114)
    - Supports: the rule that always accepts an improvement and sometimes accepts a worsening.
4. Hastings, W. K. (1970). Monte Carlo sampling methods using Markov chains and their applications. *Biometrika*, 57(1), 97–109. DOI: [10.1093/biomet/57.1.97](https://doi.org/10.1093/biomet/57.1.97)
    - Supports: the general form of that rule, used to walk through the likely places.
5. Gelman, A.; Rubin, D. B. (1992). Inference from iterative simulation using multiple sequences. *Statistical Science*, 7(4), 457–472. DOI: [10.1214/ss/1177011136](https://doi.org/10.1214/ss/1177011136)
    - Supports: running several walks and comparing them with R-hat.
6. Roberts, G. O.; Gelman, A.; Gilks, W. R. (1997). Weak convergence and optimal scaling of random walk Metropolis algorithms. *The Annals of Applied Probability*, 7(1), 110–120. DOI: [10.1214/aoap/1034625254](https://doi.org/10.1214/aoap/1034625254)
    - Supports: why the share of accepted steps matters and should be neither very high nor very low.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- the 80% / 20% mixture, the 20 m minimum for `W`, the 4 chains of 4,000 steps, the 1,000 warm-up steps and the target of 30% accepted steps;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
