**English** | [Português](README.pt-BR.md)

# Solvers

Each module in this folder implements the `br.com.sf.geocoder.core.solver.spi.Solver` SPI and is discovered at runtime
by `ServiceLoader`. All of them take a list of historical coordinates and return **one suggested coordinate** with a
**confidence** in $[0,1]$ (its exact meaning is described in each README).

In common:

- Computations happen on a **local plane in metres** (equirectangular projection around the centroid; error well under
  1 m for areas of a few km). Never in degrees: the error of a distance in degrees varies with latitude.
- Non-finite points are discarded; with 0 points the result is empty and with 1 point the result is the point itself.

## Basic maths used by all solvers

If your maths is rusty, read this before any solver.

- **Summation `Σ`**: "add up over all points". `Σ dᵢ` is `d₁ + d₂ + ... + dₙ`.
- **Distance**: Pythagoras' theorem. Between `(x₁, y₁)` and `(x₂, y₂)` it is `√((x₂−x₁)² + (y₂−y₁)²)`.
- **Mean**: sum divided by count. **Median**: the middle value after sorting. For `10, 11, 12, 13, 100` the mean is 29.2
  and the median is 12: the 100 ruins the mean but not the median.
- **`exp(−x)`**: a number between 0 and 1 that shrinks fast as `x` grows. It says "far away counts for almost nothing".
- **`ln(x)`**: the natural logarithm, which grows more and more slowly. `ln(2) ≈ 0.7` and `ln(10 001) ≈ 9.2`.
- **Standard deviation `σ` (sigma)**: how far points usually sit from the centre.
- **Bell curve (Gaussian)**: many values near the centre, few far away. Its "weight" at distance `d` is proportional to
  `exp(−d² / 2σ²)`: at `d = 0` it is 1; at `d = σ`, 0.61; at `d = 2σ`, 0.14; at `d = 3σ`, 0.01.

**From latitude and longitude to metres.** Degrees are not metres, so before anything else the solvers turn the points
into a flat map in metres centred on their mean:

```text
x = (lng − lng₀) × 111 320 × cos(lat₀)     // a degree of longitude shrinks away from the equator
y = (lat − lat₀) × 111 132
```

The answer is converted back at the end. This is `Projection.kt` in each module.

## Computational cost

**Big O notation** says how the work grows as the input grows, ignoring constants:

| Notation | Name | With 10 times the points |
|---|---|---|
| `O(1)` | constant | same work |
| `O(n)` | linear | 10 times more |
| `O(n log n)` | near linear (sorting) | a bit over 10 times |
| `O(n²)` | quadratic | 100 times more |

The constant matters in practice: a linear algorithm doing 32,000 operations per point is slower than a quadratic one while points are few.

Distance computations in the **worst case**, order of magnitude:

| Solver | Time | 100 points | 10,000 points |
|---|---|--:|--:|
| `GmmSolver` | `O(k·n)` | 20 thousand | 2 million |
| `RansacSolver` | `O(m·n), m ≤ 200` | 20 thousand | 2 million |
| `GeoMedianSolver` | `O(k·n)` | 20 thousand | 2 million |
| `PsoSolver` | `O(P·I·n)` | 360 thousand | 36 million |
| `AnnealingSolver` | `O(R·I·n)` | 600 thousand | 60 million |
| `BootstrapSolver` | `O(B·k·n)` | 2 million | 200 million |
| `MarkovSolver` | `O(c·i·n)` | 3 million | 320 million |
| `DbscanSolver` | `O(n² log n)` | over 20 thousand | over 200 million |
| `KdeSolver` | `O(k·n²)` | 1 million | 10 billion |

## The solvers

| Solver | Idea in one line | Deterministic | Uncertainty radius | Docs |
|---|---|:-:|:-:|---|
| `GmmSolver` | Gaussian (the place) + uniform background (errors), fitted by EM | yes | no | [geocoder-gmm-solver](geocoder-gmm-solver/README.md) |
| `RansacSolver` | centre with the largest consensus of points, refined by the mean | yes (fixed seed) | no | [geocoder-ransac-solver](geocoder-ransac-solver/README.md) |
| `GeoMedianSolver` | point that minimizes the sum of distances (Weiszfeld) | yes | no | [geocoder-geomedian-solver](geocoder-geomedian-solver/README.md) |
| `DbscanSolver` | centroid of the largest density cluster | yes | no | [geocoder-dbscan-solver](geocoder-dbscan-solver/README.md) |
| `MarkovSolver` | Bayesian posterior sampled by MCMC | no | **yes (95%)** | [geocoder-markov-solver](geocoder-markov-solver/README.md) |
| `KdeSolver` | peak of the kernel density (mean-shift) | yes | no | [geocoder-kde-solver](geocoder-kde-solver/README.md) |
| `BootstrapSolver` | geometric median of resamples | no | **yes (95%)** | [geocoder-bootstrap-solver](geocoder-bootstrap-solver/README.md) |
| `PsoSolver` | particle swarm minimizing a robust loss | no | no | [geocoder-pso-solver](geocoder-pso-solver/README.md) |
| `AnnealingSolver` | cooled random walk over the same loss | no | no | [geocoder-annealing-solver](geocoder-annealing-solver/README.md) |

## Which one?

The `/evaluation` page runs every solver on the synthetic examples (known truth) and each problem page suggests the best
one for the shape of its points. Mean error, in metres, per kind of problem:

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

## How the result is computed (common view)

1. Project lat/lng to metres around the centroid.
2. Estimate the centre $\hat\mu$ with a robust criterion (each solver has its own).
3. Project back to lat/lng and compute the confidence.

The median of a 2D distance with isotropic Gaussian noise $\sigma$ is $\sigma\sqrt{2\ln 2}\approx1.177\,\sigma$
(Rayleigh distribution). Several solvers use it to estimate $\sigma$ without being affected by outliers.

## Adding a solver

1. Copy an existing module (`build.gradle.kts`) to `geocoder-solvers/geocoder-<name>-solver` and include it in
   `settings.gradle.kts`.
2. Extend `Solver` (unique `name` and `solveFlow` returning `Flow<GeocoderSolution>`).
3. Register the class in `src/main/resources/META-INF/services/br.com.sf.geocoder.core.solver.spi.Solver`.
4. Add `implementation(project(...))` in `geocoder-app/build.gradle.kts`.
5. Write tests (see the existing ones) and a README in English and Portuguese: idea, formulas, advantages,
   disadvantages, limitations.

It shows up automatically in the solver list, the comparison and the evaluation.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `σ (sigma)` | typical spread (noise) of the points around the centre |
| `d, dᵢ` | distance from a point (number i) to the centre |
| `exp(x), eˣ` | the number e (≈ 2.718) raised to x |
| `ln, log` | natural logarithm |
| `lat₀, lng₀` | centre (mean) of the points, used as the map origin |
| `μ (mu)` | true centre to be estimated |
| `^ (hat, e.g. μ̂, σ̂, f̂)` | value estimated from the data |
| `∈` | belongs to (lies in the range) |
| `π` | 3.14159… |
| `≈, ≤, ≥` | approximately, at most, at least |
| `k` | number of iterations |
