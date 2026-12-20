**English** | [Português](README.pt-BR.md)

# RansacSolver: electing the centre

Classes in the code: `RansacSolver`, `RansacEstimator`

## 1. What this solver does

Makes several points "run" for centre and keeps the one with the most points nearby. The answer is the middle of those
supporters.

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

- **RANSAC:** short for *RANdom SAmple Consensus*.
- **Candidate:** a randomly drawn point tested as a centre.
- **Vote (inlier):** a point close enough to the candidate.
- **Threshold `t`:** the maximum distance, in metres, for a point to count as a vote.
- **σ ("sigma"):** how many metres the GPS usually misses by.
- **Seed:** a number that fixes the sequence of random draws, so they repeat.

## 3. The idea as an analogy

An election: each candidate is a point and the voters are the points living near it. The most voted wins.

## 4. The maths, step by step

### Step 1: find out what "near" is

First we find the **median point**: the median of the east-west positions and of the north-south positions. Then we measure
each point's distance to it and take the median of those distances.

For GPS error in two dimensions that median is about `1.177 × σ`. So:

```text
σ = median of the distances / 1.177
t = 3 × σ           (never less than 1 metre)
```

Three times the typical error covers almost every good point.

![How `σ` and the voting distance `t` come out of the distances to the median point.](step-threshold.svg)

*Figure: How `σ` and the voting distance `t` come out of the distances to the median point.*

Sources: [1].

### Step 2: count votes

For a candidate we count how many points are within a distance of `t` or less.

**Example** on a line with points at `10, 11, 12, 13, 100` and `t = 3`:

| Candidate | Who votes | Votes |
|---|---|--:|
| 100 | 100 | 1 |
| 12 | 10, 11, 12, 13 | 4 |

![The vote count of each candidate: a circle of radius `t` around it, blue points vote.](step-votes.svg)

*Figure: The vote count of each candidate: a circle of radius `t` around it, blue points vote.*

Sources: [2].

### Step 3: why random drawing works

If half the points are good, the chance that one draw gives a bad point is `1/2`. The chance that **two** draws in a row are
bad is `1/2 × 1/2 = 1/4`. For **ten** in a row it is `1/2` multiplied ten times, about `0.001`. With 200 draws it is almost
impossible never to get a good one.

![The chance that all the draws in a row fall on bad points halves with every draw.](step-draws.svg)

*Figure: The chance that all the draws in a row fall on bad points halves with every draw.*

Sources: [2].

### Step 4: improve the winner

The winner is one of the observed points, but the real centre may lie between them. So we take the **mean of the votes**: in
the example, `(10 + 11 + 12 + 13) / 4 = 11.5`. The 100 never enters.

![The winner and its voters, before and after the centre becomes the mean of the voters.](step-refine.svg)

*Figure: The winner and its voters, before and after the centre becomes the mean of the voters.*

Sources: [2].

### The picture

![How RansacSolver treats the example points](figure.svg)

The picture uses the [shared example](../FUNDAMENTALS.md#the-shared-example): five good measurements (A to E, in blue) and a wrong
one (F, in red, too far to fit). For these points `RansacSolver` answers `x = 3.8` m and `y = 4.2` m.

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Each numbered line is
explained right after it. A **candidate** is a point of the list tested as a possible answer.

```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert the points to metres
2. compute the voting distance t
3. repeat (the smaller of 200 and 2 × n) times:
     a) draw a candidate
     b) count its votes
     c) if it has more votes than the record, it is the new winner
4. adjust the centre, 5 times
5. convert the centre to latitude and longitude
6. compute the confidence
```

### Line 1: convert to metres

Each point becomes a pair of numbers in metres: `x` (how far east of the centre) and `y` (how far north). The centre is the
mean of the latitudes (`lat0`) and of the longitudes (`lng0`). Invalid coordinates (not numbers) are dropped first. The
calculation, with an example: [Fundamentals, metres](../FUNDAMENTALS.md#metres).

The **distance** between two places is the length of the straight line between them: 3 m east and 4 m north give 5 m
([how it is computed](../FUNDAMENTALS.md#distance)).

### Line 2: the voting distance

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

`σ` (the Greek letter "sigma") is the **size of the normal GPS error**, in metres: how far from the right place a good point
usually falls. It is computed like this:

1. find the **median point**: its `x` is the median of all `x`, and its `y` the median of all `y`;
2. measure the distance from each point to it;
3. take the median of those distances and divide by `1.177`.

The `1.177` comes from a property of error in two directions: half of the points fall within `1.177 × σ` of the centre.
**Example:** if the median distance is 5.9 m, then `σ = 5.9 / 1.177 ≈ 5 m`.

The voting distance is `t = 3 × σ`, never below 1 m. A point "votes" for the candidate if it is within `t` metres of it.
**Example:** `σ = 5` gives `t = 15 m`.

![How `σ` and the voting distance `t` come out of the distances to the median point.](step-threshold.svg)

*Figure: How `σ` and the voting distance `t` come out of the distances to the median point.*

### Line 3 a: draw a candidate

A position in the list is drawn, all equally likely. The same point may be drawn more than once. With 40 points there are
`2 × 40 = 80` draws; from 100 points on, 200. The draws use a fixed **seed** (the number 42): a starting number that makes
the computer draw the same sequence every time, so the answer repeats.

### Lines 3 b and c: count the votes

We measure the distance from the candidate to each of the `n` points and count how many are lower than or equal to `t`. The
candidate replaces the winner only with **more** votes; on a tie, the earlier one stays.

![The vote count of each candidate: a circle of radius `t` around it, blue points vote.](step-votes.svg)

*Figure: The vote count of each candidate: a circle of radius `t` around it, blue points vote.*

### Line 4: adjust the centre

Starting at the winner:

1. take the points within `t` of the current centre;
2. the new centre is their mean (`x`: sum of the `x` divided by how many; the same for `y`).

This is done 5 times, because when the centre moves the group of points within reach may change. **Example** on a line, with
`t = 3` and the winner at 12: the points within reach are `10, 11, 12, 13`, and the new centre is `46 / 4 = 11.5`.

![The winner and its voters, before and after the centre becomes the mean of the voters.](step-refine.svg)

*Figure: The winner and its voters, before and after the centre becomes the mean of the voters.*

### Line 5: back to latitude and longitude

The calculation of line 1 is done backwards, from metres to degrees ([formula](../FUNDAMENTALS.md#back-to-latitude-and-longitude)).

### Line 6: the confidence

It is the number of votes of the final centre divided by `n`. **Example:** 4 votes out of 5 points: `0.8`.

Sources: [2].

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `m` | number of candidates drawn | the smaller of 200 and 2 × n |

### Building the count

1. Counting one candidate's votes means measuring the distance to the `n` points: **n computations**.
2. There are `m` candidates: **m × n computations**.
3. With few points (under 100), `m = 2 × n`, so the total is `2 × n × n`.
4. With 100 points or more, `m = 200`, so the total is `200 × n`.
5. The 5 adjustments of the centre (line 4 of section 5) add only `5 × n`.

### An example with numbers

With 40 points: `m = 80`, so `80 × 40 = 3,200` computations. With 10,000 points: `200 × 10,000 = 2 million`.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(m·n + n·log n)`. Grows like `n × n` up to 100 points and in a straight line after that, because draws stop at 200.

### Memory

That is how much space the computer needs to keep data while it works.

We keep `x` and `y` of each point: `O(n)`.

## 7. Strengths

- Completely ignores very distant points.
- Easy to explain and fast.
- With two entrances it picks the busier one instead of landing in between.

## 8. Weaknesses and limitations

- Depends on the threshold `t`: too large accepts bad points, too small rejects good ones.
- In long places the circle of radius `t` catches only part of the points.
- Another seed could pick another candidate (usually a small difference).
- Reports no uncertainty radius.

## 9. Using it for another problem

It fits any shape to dirty data. What changes is how many points you draw to build a candidate: 1 for a centre, 2 for a
line, 3 for a circle. Then it is always counting votes and keeping the best.

## 10. How it did in the project tests

Mean error about 3.4 m, the second best.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of coordinates in the input |
| `x, y` | position in metres east and north |
| `d, dᵢ` | distance to a point (number i) |
| `²` | the number times itself |
| `σ (sigma)` | how far the GPS usually misses, in metres |
| `t` | maximum distance for a point to vote |
| `m` | number of candidates drawn |
| `log n` | how many times n is halved until reaching 1 |
| `O(…)` | how work grows when the input grows |
| `lat0, lng0` | mean of the latitudes and of the longitudes: the centre |
| `cos` | cosine: discounts the shrinking of a degree of longitude |
| `√` | square root |

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Supports: the Rayleigh distribution, which describes the size of an error in two directions; its median is √(2 × ln 2) × σ ≈ 1.177 × σ.
2. Fischler, M. A.; Bolles, R. C. (1981). Random sample consensus: a paradigm for model fitting with applications to image analysis and automated cartography. *Communications of the ACM*, 24(6), 381–395. DOI: [10.1145/358669.358692](https://doi.org/10.1145/358669.358692)
    - Supports: the RANSAC method: draw candidates, count who agrees, keep the winner and refit it using those who agreed.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- using a single point as the candidate, the distance `t = 3 × σ`, the number of draws `min(200, 2 × n)`, the 5 refits and the fixed seed 42;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
