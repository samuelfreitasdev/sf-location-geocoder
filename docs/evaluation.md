**English** | [Português](evaluation.pt-BR.md)

# Evaluation and solver recommendation

A **solver** is a method that receives several coordinates recorded for a place and returns its most likely coordinate. The
project has several, and each one misses in its own way. Instead of choosing blindly, the service **measures** each one's
error on cases where the right answer is known and **suggests** the best for the shape of the points.

## Words used here

- **Truth:** the right coordinate of the place.
- **Error:** the distance, in metres, between the solver's answer and the truth.
- **Synthetic example:** a set of points made up by the program around a chosen truth.
- **Outlier:** a very wrong point, far from the others.
- **Noise:** the ordinary GPS error, which spreads the points.
- **Mean:** sum divided by count. **Median:** the middle value after sorting.
- **Deterministic:** always gives the same result. **Stochastic:** uses random draws, so the result varies.
- **Seed:** a number that fixes the sequence of random draws, so they repeat.

## Test cases

There are 15 synthetic examples (class `SampleProblems`). Each one's truth is in its name (`truth lat,lng`). They vary the
shape: tight points, high noise, identical points, few points, outliers kilometres away, a long place and two entrances, in
Fortaleza, São Paulo, New York and England. All are deterministic, because they use a fixed seed. Real problems are left
out, because their truth is unknown.

## How the error is measured

The program (class `SolverEvaluator`) runs each solver on each case, with a 30-second limit, and measures the distance
between the answer and the truth. Since the Earth is round, the distance is measured on a sphere with the **haversine
formula**. It has three steps:

1. Convert latitudes and longitudes from degrees to radians (another unit of angle): multiply by `3.14159 / 180`.
2. Compute a number `a` saying how far apart the two points are on the sphere:

```text
a = sin²(Δlat / 2) + cos(lat1) × cos(lat2) × sin²(Δlng / 2)
```

`Δ` (Greek letter "delta") means "difference": `Δlat` is one latitude minus the other. `sin` (sine) and `cos` (cosine) are
functions of angles, and `sin²` is the sine times itself. `lat1` and `lat2` are the two latitudes.

3. Turn `a` into metres:

```text
distance = 2 × 6,371,008.8 × arcsin(√a)
```

`6,371,008.8` is the Earth's radius in metres, `√` is the square root and `arcsin` is the way back from the sine.

For each solver the report shows the mean error, the median error, the worst case, the **failures** (the program raised an
error, passed 30 seconds or gave no answer) and the mean time, overall and per kind of problem. Failures are left out of the
error sums, and a solver that failed on a kind cannot be its "best".

## How the kind of problem is found

The class `ProblemClassifier` looks **only at the shape of the points**, measured in metres on a flat map. It uses three
ideas:

- **Median point:** the median of the east-west positions together with the median of the north-south positions.
- **MAD:** measure each point's distance to the median point and take the median (call it `M`). Then see how much each
  distance differs from `M` and take the median of those differences. That last number is the MAD: how much the distances
  usually vary, without being fooled by absurd points.
- **Principal spread:** how much the points spread along the direction where they spread most (the cloud's length) and along
  the direction perpendicular to it (its width).

The rules are tried in this order and the first that holds decides:

| Kind | Rule |
|---|---|
| `FEW_POINTS` | up to 5 points |
| `MULTIMODAL` (two groups) | looking only at points within 300 m of the median point, when split into 2 groups the centres are at least 25 m apart, the gap between them is at least 4 times each group's spread, and each group has 15% of the points or more |
| `OUTLIERS` | 5% or more of the points lie beyond the larger of `M + 6 × MAD` and 40 m |
| `ELONGATED` | the cloud's length is at least 2.5 times its width |
| `NOISY` | `√(length × width)`, an "average" spread, is 15 m or more |
| `CLEAN` | none of the above |

These limits are simple on purpose and live in `ProblemCategory.kt`.

## How the suggestion is made

The class `SolverRecommender` finds the kind of problem and picks the solver with the **smallest mean error**, without
failures, on the cases of that kind. With no case of the kind, it uses the best overall. The answer carries the kind, the
solver, the expected error and how many cases the suggestion rests on. The solver screen shows the suggestion and opens with
it selected. For programmers: `GET /api/problems/{id}/recommendation`.

## Limits

- There are **15 synthetic cases**: the suggestion is guidance, not a guarantee; kinds with 1 or 2 cases (few points,
  two entrances, elongated) have little support, which shows in the number of cases returned with the suggestion (`basedOnCases` field).
- The examples' noise follows the bell curve (much near, little far), better behaved than real noise. Validating with real data needs ground truth (for
  example the confirmed delivery point), then adding the cases to `SampleProblems`.
- Stochastic solvers (Markov, Bootstrap, PSO, Annealing) may change the result and the suggestion between runs.
- The report stays in memory until `?refresh=true` or a restart.

## See the result

**Evaluation** page (`/evaluation`) or `GET /api/evaluation`. Tests: `EvaluationTest` (core, fake solvers) and
`SolverEvaluationTest` (real solvers, no database).
