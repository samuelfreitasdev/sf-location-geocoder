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

Sources: [1], [2].

### Step 2: moving an explorer

Each explorer has a position `x` and a velocity `v` (how much it moves per round). Every round:

```text
v = 0.72 × v                                (keep going the same way)
  + 1.49 × r₁ × (my best − x)               (pull towards its best place)
  + 1.49 × r₂ × (flock best − x)            (pull towards the group's best place)
x = x + v
```

`r₁` and `r₂` are random numbers between 0 and 1.

Sources: [3], [4], [5].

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

Sources: [3], [6].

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

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the publisher's page, although the full text may be paid.

1. Zhang, Z. (1997). Parameter estimation techniques: a tutorial with application to conic fitting. *Image and Vision Computing*, 15(1), 59–76. DOI: [10.1016/S0262-8856(96)01112-2](https://doi.org/10.1016/S0262-8856(96)01112-2)
    - Supports: scores that restrain wrong points, among them the one with ln(1 + (d / σ)²), known as Cauchy.
2. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Supports: the Rayleigh distribution, which describes the size of an error in two directions; its median is √(2 × ln 2) × σ ≈ 1.177 × σ.
3. Kennedy, J.; Eberhart, R. (1995). Particle swarm optimization. *Proceedings of ICNN'95, International Conference on Neural Networks*, 4, 1942–1948. DOI: [10.1109/ICNN.1995.488968](https://doi.org/10.1109/ICNN.1995.488968)
    - Supports: the particle swarm: each explorer is pulled towards its own best and the group's best.
4. Shi, Y.; Eberhart, R. (1998). A modified particle swarm optimizer. *IEEE International Conference on Evolutionary Computation*, 69–73. DOI: [10.1109/ICEC.1998.699146](https://doi.org/10.1109/ICEC.1998.699146)
    - Supports: the factor that keeps part of the previous velocity (inertia).
5. Clerc, M.; Kennedy, J. (2002). The particle swarm: explosion, stability, and convergence in a multidimensional complex space. *IEEE Transactions on Evolutionary Computation*, 6(1), 58–73. DOI: [10.1109/4235.985692](https://doi.org/10.1109/4235.985692)
    - Supports: where the values near 0.72 and 1.49 come from.
6. Eberhart, R. C.; Shi, Y. (2000). Comparing inertia weights and constriction factors in particle swarm optimization. *Proceedings of the 2000 Congress on Evolutionary Computation*, 1, 84–88. DOI: [10.1109/CEC.2000.870279](https://doi.org/10.1109/CEC.2000.870279)
    - Supports: tests of those values together with a velocity limit.

### What is this project's own choice

The method comes from the works above. The points below are decisions of this project and are **not** taken from them:

- the score applied to this location problem, the 30 particles, the 120 rounds, the starting positions and the radius `3 × σ` of the confidence;
- the computational cost in section 6, counted from this project's code;
- the test results in section 10, produced by this project;
- the analogy in section 3, written only to explain.
