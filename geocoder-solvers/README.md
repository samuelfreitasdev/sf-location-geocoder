**English** | [Português](README.pt-BR.md)

# Solvers

This document introduces the project's nine methods. First come the words and the maths you need, then the methods and how
to choose among them.

To start: [Fundamentals](FUNDAMENTALS.md) (shared calculations and an example with pictures) and [Interview summary](INTERVIEW.md).

For an overview in article form, read [Estimating Location from Noisy GPS Coordinates](https://medium.com/@fresamuel/estimating-location-from-noisy-gps-coordinates-61ab94f1a281).

## What a solver receives and returns

A **solver** is a method that answers one question: "given several coordinates recorded for the same place, where is the
place?".

- **Input:** a list of coordinates, each with latitude and longitude.
- **Output:** a suggested coordinate and a **confidence**, a number from 0 to 1. Each solver computes it in its own way,
  explained in its document.
- Invalid coordinates are dropped. With none left, the result is empty. With a single one, the result is that one.

## The maths they all use

Read this before any solver. Each item uses only what came before it.

1. **n** is the number of coordinates in the input. With 40 coordinates, `n = 40`.
2. **Summation `Σ`** (Greek capital "sigma") means "add them all". If the distances are 2, 3 and 5, their sum is
   `2 + 3 + 5 = 10`.
3. The **mean** is the sum divided by the count. The **median** is the middle value after sorting. For
   `10, 11, 12, 13, 100` the mean is 29.2 and the median is 12: the 100 ruins the mean but not the median.
4. **Square `²`** is a number times itself: `3² = 9`. **Square root `√`** is the way back: `√9 = 3`.
5. **Metres instead of degrees.** Latitude and longitude are angles, and a degree of longitude is fewer metres away from
   the equator. So the solvers draw a flat map in metres, centred on the mean of the points. `x` is how far east of the
   centre a point is, and `y` how far north:

```text
x = (longitude − centre longitude) × 111 320 × cos(centre latitude)
y = (latitude − centre latitude) × 111 132
```

   `111,132` is how many metres a degree of latitude has. `cos` (cosine) is the factor that shrinks a degree of longitude:
   it is 1 at the equator and drops towards the poles. The answer is converted back to degrees at the end.

6. The **distance** between two points on the map is Pythagoras' theorem. If one is 3 m east and 4 m north of the other,
   the distance is `√(3² + 4²) = √25 = 5` metres.
7. **`exp(x)`** is the number 2.718 raised to `x`. With a negative `x` it gives a number between 0 and 1 that shrinks
   fast: it says "far away counts for almost nothing".
8. **`ln(x)`**, the natural logarithm, grows more and more slowly: `ln 2 ≈ 0.7` and `ln 10,001 ≈ 9.2`. The sign `≈` means
   "approximately".
9. **σ** (Greek small "sigma") is how far points usually sit from the centre, in metres.
10. **Bell curve (Gaussian):** many values near the centre, few far away. At distance `d` its height is
    `exp(−d² / (2 × σ²))`: 1 at `d = 0`, 0.61 at `d = σ`, 0.14 at `d = 2σ` and 0.01 at `d = 3σ`.
11. An **outlier** is a wrong point, very far from the others.

## What it costs: Big O notation

"Cost" is how much work the computer does. **Big O notation** says how that work grows with more points, ignoring fixed
numbers. `log n` is how many times `n` can be halved until reaching 1 (for 1,024 it is 10).

| Notation | Name | With 10 times the points |
|---|---|---|
| `O(1)` | constant | same work |
| `O(n)` | linear | 10 times more |
| `O(n log n)` | near linear (the cost of sorting) | a bit over 10 times |
| `O(n²)` | quadratic (`n × n`) | 100 times more |

The fixed numbers that the notation hides matter in practice: a linear method doing 32,000 sums per point is slower than a
quadratic one while there are few points.

The table shows how many times each solver looks at a coordinate in the **worst case**, order of magnitude:

| Solver | 100 points | 10,000 points | Grows like |
|---|--:|--:|---|
| `GmmSolver` | 20 thousand | 2 million | linear |
| `RansacSolver` | 20 thousand | 2 million | quadratic up to 100 points, then linear |
| `GeoMedianSolver` | 20 thousand | 2 million | linear |
| `PsoSolver` | 360 thousand | 36 million | linear |
| `AnnealingSolver` | 600 thousand | 60 million | linear |
| `BootstrapSolver` | 2 million | 200 million | linear |
| `MarkovSolver` | 3 million | 320 million | linear |
| `DbscanSolver` | over 20 thousand | over 200 million | a bit more than quadratic |
| `KdeSolver` | 1 million | 10 billion | quadratic |

## The solvers

In the table, **deterministic** means that the same points always give the same answer. An **uncertainty radius** is a
distance such as "the truth is within X metres".

| Solver | Idea in one line | Deterministic | Uncertainty radius | Docs |
|---|---|:-:|:-:|---|
| `GmmSolver` | finds which points are good and averages them | yes | no | [geocoder-gmm-solver](geocoder-gmm-solver/README.md) |
| `RansacSolver` | elects the point with most neighbours and averages them | yes (fixed seed) | no | [geocoder-ransac-solver](geocoder-ransac-solver/README.md) |
| `GeoMedianSolver` | point with the smallest sum of distances | yes | no | [geocoder-geomedian-solver](geocoder-geomedian-solver/README.md) |
| `DbscanSolver` | middle of the largest bunch of points | yes | no | [geocoder-dbscan-solver](geocoder-dbscan-solver/README.md) |
| `MarkovSolver` | random walk that visits likelier places more often | no | **yes (95%)** | [geocoder-markov-solver](geocoder-markov-solver/README.md) |
| `KdeSolver` | highest top of a "mountain" of points | yes | no | [geocoder-kde-solver](geocoder-kde-solver/README.md) |
| `BootstrapSolver` | repeats the calculation on 200 draws of the points | no | **yes (95%)** | [geocoder-bootstrap-solver](geocoder-bootstrap-solver/README.md) |
| `PsoSolver` | 30 explorers sharing information | no | no | [geocoder-pso-solver](geocoder-pso-solver/README.md) |
| `AnnealingSolver` | one explorer that accepts getting worse less and less | no | no | [geocoder-annealing-solver](geocoder-annealing-solver/README.md) |

## Which one?

The `/evaluation` page runs every solver on the synthetic examples (known truth) and each problem page suggests the best
one for the shape of its points. Synthetic examples are sets of points made up by the program, where the right answer is known. That lets us measure the
**error**: the distance, in metres, between the solver's answer and the right one. Lower is better.

The kinds of problem: **two entrances** (the points form two groups), **with outliers** (some very wrong), **elongated** (a
long place, such as a street), **high noise** (a GPS that misses by a lot) and **clean** (tightly packed points). Mean
error, in metres:

| Kind | Gmm | Ransac | GeoMedian | Bootstrap | Pso | Annealing | Dbscan | Markov | Kde |
|---|--:|--:|--:|--:|--:|--:|--:|--:|--:|
| Few points (≤ 5) | 10.4 | 10.4 | 14.0 | 14.0 | 12.6 | 12.6 | 10.4 | ~12 | 16.8 |
| Two entrances | 0.6 | 0.6 | 7.2 | 7.2 | 1.3 | 1.3 | 0.6 | tens | 0.6 |
| With outliers | 1.4 | 1.4 | 1.5 | 1.4 | 1.2 | 1.2 | 1.5 | ~1.4 | 2.4 |
| Elongated | 6.3 | 12.8 | 5.7 | 6.1 | 15.6 | 15.6 | 15.9 | 3.1 | 48.9 |
| High noise | 2.2 | 2.2 | 3.5 | 3.5 | 3.7 | 3.7 | 5.0 | 2.4 | 16.3 |
| Clean | 0.5 | 0.6 | 0.7 | 0.7 | 0.8 | 0.8 | 0.8 | 0.7 | 2.7 |

`MarkovSolver`, `BootstrapSolver`, `PsoSolver` and `AnnealingSolver` are stochastic, so their numbers vary between runs.
There are few examples (15): use the table as guidance, not as a guarantee. Real data has no known truth and is not part
of the evaluation.

Rules of thumb:

- **Just the best guess, no tuning:** `GmmSolver`.
- **Need the uncertainty** ("the truth is within X m with 95%"): `MarkovSolver` (or `BootstrapSolver`, faster).
- **More than one entrance** or separate groups: `DbscanSolver`, `KdeSolver`, `RansacSolver` or `GmmSolver`. Avoid
  `GeoMedianSolver` and `MarkovSolver` (they land between the groups).
- **Elongated place** (campus, street): `MarkovSolver` or `GeoMedianSolver`.
- **Simple, explainable baseline:** `GeoMedianSolver`.

## Adding a solver

1. Copy an existing module (`build.gradle.kts`) to `geocoder-solvers/geocoder-<name>-solver` and include it in
   `settings.gradle.kts`.
2. Extend `Solver` (unique `name` and `solveFlow` returning `Flow<GeocoderSolution>`).
3. Register the class in `src/main/resources/META-INF/services/br.com.sf.geocoder.core.solver.spi.Solver`.
4. Add `implementation(project(...))` in `geocoder-app/build.gradle.kts`.
5. Write tests (see the existing ones) and a README in English and one in Portuguese, with the same numbered sections as the existing
   ones. Writing rule: no word, letter or symbol appears before it is explained, no calculation skips a step, and the reader
   is not assumed to know the field.

It shows up automatically in the solver list, the comparison and the evaluation.

Every solver document ends with numbered references to published works, and says which choices are this project's own. A new solver document does the same.
