**English** | [Português](README.pt-BR.md)

# Solvers

Each module in this folder implements the `br.com.sf.geocoder.core.solver.spi.Solver` SPI and is discovered at runtime
by `ServiceLoader`. All of them take a list of historical coordinates and return **one suggested coordinate** with a
**confidence** in $[0,1]$ (its exact meaning is described in each README).

In common:

- Computations happen on a **local plane in metres** (equirectangular projection around the centroid; error well under
  1 m for areas of a few km). Never in degrees: the error of a distance in degrees varies with latitude.
- Non-finite points are discarded; with 0 points the result is empty and with 1 point the result is the point itself.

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
