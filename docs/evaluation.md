**English** | [Português](evaluation.pt-BR.md)

# Evaluation and solver suggestion

Each algorithm fails in its own way: one is great with outliers and poor with two entrances, another the opposite.
Instead of choosing blind, the service **measures** each solver's error on cases with a known truth and **suggests** the
best one for the shape of each problem's points.

## Test cases

The 15 synthetic examples of `SampleProblems` keep the truth in their name (`truth lat,lng`). They vary the shape:
single cluster, high noise, identical points, few points, outliers kilometres away, elongated place and two entrances,
in Fortaleza, São Paulo, New York and England. All are deterministic (fixed seeds). The real problems have no known
truth and are left out.

## Evaluator

`SolverEvaluator` (in `geocoder-core`) runs every solver on every case (30 s limit) and measures the **haversine
distance** between the suggested coordinate and the truth:

$$
d = 2R\arcsin\sqrt{\sin^2\tfrac{\Delta\varphi}{2} + \cos\varphi_1\cos\varphi_2\sin^2\tfrac{\Delta\lambda}{2}},\quad R = 6\,371\,008.8\ \text{m}
$$

For each solver it reports **mean, median and worst error, failures** (exception, timeout or empty result) and mean
time, overall and per kind of problem. Failures are left out of the error statistics and disqualify the solver as the
"best" of that kind.

## Problem classifier

`ProblemClassifier` decides the kind **from the shape of the points alone**, on a local plane in metres:

| Kind | Rule (in this order) |
|---|---|
| `FEW_POINTS` | up to 5 points |
| `MULTIMODAL` | within 300 m of the median, splitting in 2 groups (2-means) leaves centres ≥ 4× the internal spread, ≥ 25 m apart, each group with ≥ 15% of the points |
| `OUTLIERS` | ≥ 5% of the points beyond $\max(\text{median}+6\,\text{MAD},\ 40\ \text{m})$ of the distances to the median |
| `ELONGATED` | ratio of the principal deviations (covariance eigenvalues) ≥ 2.5 |
| `NOISY` | geometric mean of the principal deviations ≥ 15 m |
| `CLEAN` | the rest |

MAD is the median absolute deviation of the distances to the median point. The thresholds are simple on purpose and are
constants in `ProblemCategory.kt`.

## Recommender

`SolverRecommender` classifies the problem and picks the solver with the **lowest mean error**, without failures, among
the evaluated cases of that kind. With no case of that kind it uses the overall best. The answer carries the kind, the
solver, the expected error and how many cases it is based on (`GET /api/problems/{id}/recommendation`). The solver page
shows the suggestion and opens with it selected.

## Limits

- There are **15 synthetic cases**: the suggestion is guidance, not a guarantee; kinds with 1 or 2 cases (few points,
  two entrances, elongated) have little support, which shows in `basedOnCases`.
- Synthetic noise is Gaussian, better behaved than real noise. Validating with real data needs ground truth (for
  example the confirmed delivery point), then adding the cases to `SampleProblems`.
- Stochastic solvers (Markov, Bootstrap, PSO, Annealing) may change the result and the suggestion between runs.
- The report stays in memory until `?refresh=true` or a restart.

## See the result

**Evaluation** page (`/evaluation`) or `GET /api/evaluation`. Tests: `EvaluationTest` (core, fake solvers) and
`SolverEvaluationTest` (real solvers, no database).

## Symbols

| Symbol | Meaning |
|---|---|
| `d` | distance between the answer and the truth |
| `R` | radius of the Earth |
| `φ₁, φ₂` (fi) | latitudes of the two points, in radians |
| `Δφ, Δλ` (delta fi, delta lambda) | difference in latitude and in longitude |
| `sin, cos, arcsin` | sine, cosine and arcsine |
| `√` | square root |
| `max(a, b)` | the larger of the two |
| `≥` | at least |
