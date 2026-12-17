**English** | [Português](README.pt-BR.md)

# BootstrapSolver: repeating the survey 200 times

Classes in the code: `BootstrapSolver`, `BootstrapEstimator`

## 1. What this solver does

Computes the centre many times, each with a different draw of the same points. How much the answers vary shows the size of
the doubt.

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

- **Sample:** a set drawn from your data.
- **With replacement:** after being drawn, a point goes back into the bag and may come out again.
- **Resampling:** drawing, with replacement, a sample the same size as the data.
- **Geometric median:** the point whose sum of distances to the sample is smallest.
- **95% radius:** the distance holding 95 out of every 100 answers.

## 3. The idea as an analogy

To know whether a survey is trustworthy, you redo the sum with groups drawn from the answers themselves and see if the result
changes much.

## 4. The maths, step by step

### Step 1: draw with replacement

With the data `10, 11, 12, 13, 100`, a draw of 5 may give `10, 12, 12, 13, 100`: 12 came out twice and 11 did not.

Sources: [1].

### Step 2: the centre of each sample

For each sample we find the geometric median: start at the mean and repeat a mean where each point weighs `1 / distance`,
until it stops moving (Weiszfeld's method, explained in [GeoMedianSolver](../geocoder-geomedian-solver/README.md)).

Sources: [2].

### Step 3: combine the 200 answers

The **final answer** is the median (middle value) of the 200 positions, taken separately east-west and north-south.

Sources: [1].

### Step 4: measure the doubt

We measure the distance from each of the 200 answers to the final one and sort them. The 190th is the 95% radius, because 190
is 95% of 200. Answers close together give a small radius; spread out, a large one.

Sources: [3].

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Words in the pseudocode: an **index** is the position number of a point in the list (0 to n−1).
```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        and a 95% radius in metres
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert to metres
2. repeat 200 times:
     draw n indexes, repeats allowed
     compute the geometric median of those points (up to 100 steps)
     write down the result
3. answer = median of the 200 notes
4. radius95 = 190th smallest distance between the notes and the answer
5. confidence = share of points within 2 × (median of the distances), at least 1 m
```
A seed makes the draws repeat, which is useful in tests.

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
| `B` | number of resamples | 200 |
| `k` | steps to find one sample's geometric median | at most 100 |

### Building the count

1. One step of the geometric median looks at the `n` points of the sample: **n computations**.
2. A sample uses up to `k` steps: **k × n**.
3. There are `B` samples: **B × k × n**.
4. In the worst case: `200 × 100 × n = 20,000 × n`.

### An example with numbers

With 40 points, worst case: `20,000 × 40 = 800,000` computations.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(B·k·n)`. Grows in a straight line with `n`, times a large number.

### Memory

That is how much space the computer needs to keep data while it works.

The `n` points and the `B` answers: `O(n + B)`.

## 7. Strengths

- Measures uncertainty without assuming any shape for the data.
- Withstands wrong points as well as the geometric median.
- The 200 samples are independent and could run at the same time.

## 8. Weaknesses and limitations

- The centre is almost the same as GeoMedianSolver's: the gain is the radius.
- With two entrances it is pulled towards the smaller one (about 7 m).
- With few points the radius misleads.
- Uses random draws: varies a little each run.

## 9. Using it for another problem

The most general tool here: it gives an error margin for any calculation (mean, rate, a program's output). Swap the geometric
median for your calculation.

## 10. How it did in the project tests

Mean error about 3.9 m.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `²` | the number times itself |
| `B` | number of resamples |
| `k` | number of repetitions |
| `O(…)` | how work grows when the input grows |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Efron, B. (1979). Bootstrap methods: another look at the jackknife. *The Annals of Statistics*, 7(1), 1–26. DOI: [10.1214/aos/1176344552](https://doi.org/10.1214/aos/1176344552)
    - Supports: the bootstrap: draw with replacement many times to measure the doubt of an estimate.
2. Weiszfeld, E. (1937). Sur le point pour lequel la somme des distances de n points donnés est minimum. *Tohoku Mathematical Journal*, 43, 355–386. English translation by F. Plastria (2009), *Annals of Operations Research*, 167, 7–41. DOI: [10.1007/s10479-008-0352-z](https://doi.org/10.1007/s10479-008-0352-z)
    - Supports: the repeated weighted mean (weight = 1 / distance) that finds the geometric median.
3. Efron, B.; Tibshirani, R. J. (1993). *An Introduction to the Bootstrap*. Chapman and Hall/CRC. DOI: [10.1201/9780429246593](https://doi.org/10.1201/9780429246593)
    - Supports: how many draws to make and how to build a 95% margin from the sorted results.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- using the geometric median on each sample, 200 samples, taking the median of the 200 answers and the way the confidence is computed;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
