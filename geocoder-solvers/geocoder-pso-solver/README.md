**English** | [Português](README.pt-BR.md)

# PsoSolver: the flock of birds

Classes in the code: `PsoSolver`, `ParticleSwarm`

## 1. What this solver does

Releases 30 "explorers" on the map. They move, tell each other where the best places are and converge to the answer.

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

- **PSO:** short for "particle swarm optimization".
- **Optimize:** search for the best value.
- **Particle:** one explorer, with a position and a velocity.
- **Error score (loss):** a number saying how bad a place is. Lower is better.
- **Logarithm (`ln`):** a function that grows more and more slowly.
- **σ ("sigma"):** how many metres the GPS usually misses by.

## 3. The idea as an analogy

A flock looks for food. Each bird remembers the best spot it found and knows the best one of the whole flock.

## 4. The maths, step by step

### Step 1: scoring a place

```text
score(place) = Σ ln(1 + (d / σ)²)
```

`Σ` means "add over all points" and `d` is the distance from the place to a point. Dividing `d` by `σ` measures distance in
"how many normal errors". `ln` restrains very distant points:

| Distance | Adds to the score with `ln` | Would add without `ln` |
|---|--:|--:|
| `σ` | 0.7 | 1 |
| `10 × σ` | 4.6 | 100 |
| `100 × σ` | 9.2 | 10,000 |

`σ` is estimated as the median of the distances to the median point, divided by 1.177.

### Step 2: moving an explorer

Each explorer has a position `x` and a velocity `v` (how much it moves per round). Every round:

```text
v = 0.72 × v                                (keep going the same way)
  + 1.49 × r₁ × (my best − x)               (pull towards its best place)
  + 1.49 × r₂ × (flock best − x)            (pull towards the group's best place)
x = x + v
```

`r₁` and `r₂` are random numbers between 0 and 1.

### Step 3: an example on a line

`x = 0`, `v = 1`, my best = 2, flock best = 5, `r₁ = r₂ = 0.5`:

```text
v = 0.72×1 + 1.49×0.5×2 + 1.49×0.5×5 = 0.72 + 1.49 + 3.73 = 5.94
x = 0 + 5.94 = 5.94
```

## 5. The algorithm

Below is the algorithm in **pseudocode**: a recipe in plain words, not a programming language. Words in the pseudocode: "own best" is the lowest-score place that explorer has visited.
```text
INPUT:  list of n coordinates (latitude, longitude)
OUTPUT: one coordinate (latitude, longitude) and a confidence from 0 to 1
        (empty list: confidence 0; a single point: that point, confidence 1)

1. convert to metres; estimate σ
2. create 30 particles: one at the median point, the others near random points
3. repeat 120 rounds; in each, for each particle:
     compute the new velocity (with a maximum) and the new position
     compute the score of that position
     update own best and flock best
4. answer = flock best
5. confidence = share of points within 3 × σ
```
The velocity limit stops a particle from flying far off the map.

## 6. What it costs to run

Here "cost" means **how much work** the computer does, and how that work grows with more coordinates. It is not the
time in seconds, which depends on the computer.

We count **point computations**: each one is looking at one coordinate and doing a few small sums with it (such as
measuring a distance).

### The letters in this section

| Letter | What it means | Value here |
|---|---|---|
| `n` | number of coordinates in the input | depends on the data |
| `P` | number of particles | 30 |
| `I` | number of rounds (capital I, for iterations) | 120 |

### Building the count

1. The score of **one** place looks at the `n` points: **n computations**.
2. In one round each of the `P` particles computes its score: **P × n**.
3. There are `I` rounds: **I × P × n**.
4. With the project's values: `120 × 30 × n = 3,600 × n`.

### An example with numbers

With 40 points: `3,600 × 40 = 144,000` computations.

### Big O notation

Programmers summarise cost with **Big O notation**: `O(…)` says how work grows, leaving fixed numbers aside. Inside it, the dot `·` means "times". `O(n)` means
"twice the points, twice the work"; `O(n²)` means "twice the points, four times the work"; `n·log n` is the cost of putting
`n` numbers in order, a little more than `n`.

In this solver: `O(P·I·n)`. Since `P` and `I` are fixed, the cost grows in a straight line with `n`.

### Memory

That is how much space the computer needs to keep data while it works.

The `n` points and the `P` particles: `O(n + P)`.

## 7. Strengths

- Works with any error score, with no advanced calculus.
- Great with wrong points.

## 8. Weaknesses and limitations

- Reports no uncertainty.
- Does poorly in long places (about 16 m).
- Uses random draws: varies a little each run.
- Very large areas may need more particles.

## 9. Using it for another problem

Use it for any problem where you can score a solution made of numbers: fitting a model, placing antennas, calibrating a
sensor. Replace the scoring function and the size of the position.

## 10. How it did in the project tests

Mean error about 4.3 m; about 1.2 m with wrong points.

## 11. To learn more

Kennedy and Eberhart (1995), the paper that introduced PSO.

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
| `v, x` | velocity and position of a particle |
| `r₁, r₂` | random numbers between 0 and 1 |
| `P, I` | number of particles and of rounds |
| `log n` | how many times n is halved until reaching 1 |
| `O(…)` | how work grows when the input grows |
