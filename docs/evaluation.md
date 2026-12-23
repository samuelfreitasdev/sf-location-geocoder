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
- **Bell curve (Gaussian):** the usual shape of random error: many small errors and very few large ones.
- **Heavy tails:** a shape in which large errors are still rarer than small ones, but far more common than the bell curve
  says.
- **Bias:** an error that always pushes the same way, so averaging more points does not remove it.
- **Urban canyon:** a street between tall buildings, where the buildings block the GPS signals and make the position worse.

## Test cases

There are 30 synthetic examples (class `SampleProblems`), in Fortaleza, São Paulo, New York and England. Each one's truth
is in its name (`truth lat,lng`). All are deterministic, because they use a fixed seed. Real problems are left out,
because their truth is unknown. The examples come in two batches:

| Batch | Examples | Noise | What it covers |
|---|---|---|---|
| First | 15 | bell curve | tight points, high noise, identical points, few points, outliers kilometres away, a long place and two entrances |
| Added | 15 | not a bell curve | 3 with few points, 3 elongated (along three different directions), 2 with two entrances, 3 heavy-tailed, 2 in an urban canyon, 2 biased |

A test requires at least 4 examples of each kind of problem (the kinds are explained below). With only one or two, a ranking
says more about the example than about the solver: before the second batch, "few points" had 1 example and "elongated" had 2.

## Why the examples are not only bell curves

The first 15 examples draw every error from the bell curve. With a typical size of 5 m, about 1 point in 100 lands 15 m or
more away. That is an easy problem, and it flatters solvers that assume a bell curve. The literature on real GPS describes
noise that is different, and the second batch reproduces three of the differences:

1. **Heavy tails.** Most errors are small, but now and then one is very large, far more often than the bell curve allows.
   To draw such errors the examples use **Student's t distribution** [2][3] with 3 degrees of freedom. For each point and each
   direction (east and north), the program does these steps:
    1. draw a number `z` from the bell curve (average 0, typical size 1);
    2. draw three more bell-curve numbers, square each one, take the average of the three squares and then its square root;
       call the result `s`;
    3. the error in that direction is `scale × z / s`, where `scale` is a length in metres written in the example's name.

    When `s` happens to be small, `z / s` is large, and that is where the rare big errors come from. The 3 is how many
    numbers go into `s`: with fewer, the tails get heavier. With 3, the chance that the error in one direction is larger than
    3 × `scale` is about 5.8%, against 0.27% for the bell curve. Reference [3] shows how to use this distribution as a robust
    replacement for the bell curve when errors have longer tails.
2. **Bias.** Forman [1], working with GPS readings from past deliveries, reports that centroids and other centre-finding
   methods do not serve well because the noise is consistently biased. The two *biased* examples pull the whole cloud 15 m
   and about 25 m away from the truth. Averaging more points does not help, and no solver can tell from the points alone
   where the truth is. The test `a biased cloud cannot be fixed by any solver` checks that every solver's error stays near
   the bias.
3. **Urban canyons.** Groves [4] explains that in dense areas with tall buildings or narrow streets the buildings block
   signals, and the position across the street ends up much worse than along it. The examples turn that into a main group of
   points with one or two smaller groups pulled to the side (the *urban canyon* examples) and into clouds that spread along
   one direction at 45°, 90° or 110° (the *elongated* examples).

What stays a simplification: the shares of points, the distances, the scales and the 3 degrees of freedom were chosen by
this project to show each effect, **not fitted to measurements**. The examples tell which solvers are fragile to each effect;
they do not predict the error on a real street.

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
  usually vary, without being fooled by absurd points [5][6].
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

- There are **30 synthetic cases**, with at least 4 of each kind: the suggestion is guidance, not a guarantee. The number of
  cases a suggestion rests on comes with it (`basedOnCases` field).
- The noise is more realistic than a bell curve (heavy tails, bias, groups pulled sideways), but it is still made up, with
  numbers chosen by this project. Validating with real data needs ground truth (for example the confirmed delivery point),
  then adding the cases to `SampleProblems`.
- The classifier looks only at the **shape** of the points, so bias is invisible to it: a biased cloud is classified like a
  tight one, and the "expected error" of that kind includes the bias. Some shapes also land in a neighbouring kind: in the
  examples, two groups 30 m apart read as `ELONGATED`, and a thin 120 × 15 m cloud reads as `OUTLIERS`.
- Stochastic solvers (Markov, Bootstrap, PSO, Annealing) may change the result and the suggestion between runs.
- The report stays in memory until `?refresh=true` or a restart.

## See the result

**Evaluation** page (`/evaluation`) or `GET /api/evaluation`. Tests: `EvaluationTest` (core, fake solvers) and
`SolverEvaluationTest` (real solvers, no database).

## References

A **reference** is a published work (article or book) that backs what is written here. The numbers in square brackets, such
as [1], point to the list below. A **DOI** is the permanent identification number of a publication: clicking it opens the
publisher's page, although the full text may be paid.

1. Forman, G. (2021). Getting your package to the right place: supervised machine learning for geolocation. In *Machine Learning and Knowledge Discovery in Databases. Applied Data Science Track* (ECML PKDD 2021), Lecture Notes in Computer Science, pp. 403–419. Springer. DOI: [10.1007/978-3-030-86514-6_25](https://doi.org/10.1007/978-3-030-86514-6_25)
    - Supports: the noise in GPS readings from past deliveries is consistently biased, so centroids and similar methods do not serve well; the reason for the *biased* examples.
2. Student (1908). The probable error of a mean. *Biometrika*, 6(1), 1–25. DOI: [10.2307/2331554](https://doi.org/10.2307/2331554)
    - Supports: the origin of Student's t distribution.
3. Lange, K. L.; Little, R. J. A.; Taylor, J. M. G. (1989). Robust statistical modeling using the t distribution. *Journal of the American Statistical Association*, 84(408), 881–896. DOI: [10.1080/01621459.1989.10478852](https://doi.org/10.1080/01621459.1989.10478852)
    - Supports: using the t distribution in place of the bell curve for data whose errors have longer tails.
4. Groves, P. D. (2011). Shadow matching: a new GNSS positioning technique for urban canyons. *Journal of Navigation*, 64(3), 417–430. DOI: [10.1017/S0373463311000087](https://doi.org/10.1017/S0373463311000087)
    - Supports: in urban canyons the buildings block satellite signals and the accuracy across the street is poor; the reason for the *urban canyon* and *elongated* examples.
5. Leys, C.; Ley, C.; Klein, O.; Bernard, P.; Licata, L. (2013). Detecting outliers: do not use standard deviation around the mean, use absolute deviation around the median. *Journal of Experimental Social Psychology*, 49(4), 764–766. DOI: [10.1016/j.jesp.2013.03.013](https://doi.org/10.1016/j.jesp.2013.03.013)
    - Supports: using the median absolute deviation (MAD) instead of the standard deviation to flag outliers.
6. Rousseeuw, P. J.; Croux, C. (1993). Alternatives to the median absolute deviation. *Journal of the American Statistical Association*, 88(424), 1273–1283. DOI: [10.1080/01621459.1993.10476408](https://doi.org/10.1080/01621459.1993.10476408)
    - Supports: the MAD as a robust measure of spread, and its alternatives.

### What is this project's own choice

The ideas come from the works above. The points below are decisions of this project and are **not** taken from them:

- the numbers of the examples: sizes, shares, distances, angles, scales, the 3 degrees of freedom and the seeds;
- the thresholds of the classifier (for example `6 × MAD`, 40 m, 5% of points, 25 m and 4 times the spread, ratio 2.5, 15 m);
- choosing the solver with the smallest mean error per kind as the suggestion;
- the results of the evaluation, produced by this project's code.
