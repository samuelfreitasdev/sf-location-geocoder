**English** | [Português](README.pt-BR.md)

# GmmSolver: Gaussian + uniform background (EM)

System name: `GmmSolver` · Classes: `GmmSolver`, `GmmEstimator`

## Summary

Fits, with the **EM** (Expectation-Maximization) algorithm, a mixture of **one Gaussian** (the true place plus noise) and
a **uniform background** (wrong geocodings spread anywhere in the bounding box of the data). The estimate is the mean of
the Gaussian. It is the deterministic, fast version of the Bayesian idea behind `MarkovSolver`, and was the most accurate
solver in the project's evaluation.

## Analogy

A teacher receives answers from a class. Most are serious, some are wild guesses, and the teacher does not know which is
which. So they alternate: guess how likely each answer is serious, then rebuild the answer key giving more weight to the
serious ones.

## The maths, step by step

**The problem.** Each point is one of two kinds: **good** (near the place, with normal GPS error) or an **error**
(anywhere in the region). We want the centre `μ` of the good ones.

**The assumption.** Good points follow a bell curve around `μ`. Errors spread evenly over a rectangle of area `A`, so an
error falls on any square metre with "chance" `1/A`.

If the share of good points is `π` (starts at 0.8), the chance of seeing a point at distance `d` from the centre is:

```text
good  = π × exp(−d² / 2σ²) / (2πσ²)
error = (1 − π) × 1/A
```

**The clever question.** Given a point, how likely is it to be good? Its share of the total:

```text
r = good / (good + error)          // between 0 and 1
```

A point near the centre has `r` close to 1. A point kilometres away has `r` close to 0.

**Chicken and egg.** To know `r` I need the centre, and to find the centre I need `r`. So guess a centre and alternate
until it stops changing (the **EM** algorithm):

```text
new centre = Σ(r × point) / Σ r              // a mean where suspects weigh little
new σ²     = Σ(r × d²) / (2 × Σ r)           // the "2" is for the two directions, x and y
new π      = Σ r / n
```

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        (empty list: confidence 0; a single point: that point, confidence 1)
PARAMETERS: at most 200 iterations; 0.1 mm tolerance

1. drop invalid points; with 0 or 1 point answer right away
2. convert to metres
3. centre = median of x and of y; σ = median(distances) / 1.177; π = 0.8
4. repeat up to 200 times:
     E step: compute r for each point
     M step: recompute centre, σ² and π
     stop if the centre moved less than 0.1 mm
5. convert the centre to lat/lng; confidence = mean of r
```

Safeguards in the code: `σ` never goes below 0.5 m (otherwise it divides by almost zero), `π` stays between 0.01 and
0.99, and the area has a floor of 1 km².

## Computational cost

- **Time:** `O(n log n + k·n), with k ≤ 200`
- **Memory:** O(n)
- **Linear** in practice: twice the points, twice the work.

| Step | Cost |
|---|---|
| convert to metres | O(n) |
| medians (sorting) | O(n log n) |
| each EM iteration (E and M steps) | O(n) |
| k iterations | O(k·n) |

The number of iterations `k` depends on the data: groups clearly apart from noise stop early. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

It fits whenever data is "a pattern plus junk": measuring a value with a sensor that sometimes fails, or finding a
product's typical price among absurd listings. Replace distance by the difference between values and `A` by the possible
range. For **several** groups use one bell curve per group.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Model

Each observation $z_i$ comes from:

$$
p(z_i) = \pi\,\mathcal{N}(z_i;\mu,\sigma^2 I) \;+\; (1-\pi)\,\frac{1}{A}
$$

- $\mu,\sigma$: centre and noise of the "good" component; $\pi$: share of good points;
- $A$: area of the points' bounding box (floored at $10^6\,\text{m}^2$), so the background has density $1/A$.

### EM

Robust start: $\mu$ = coordinate-wise median; $\sigma$ from the median distance, using that the median of a 2D (Rayleigh)
distance is $\sigma\sqrt{2\ln 2}$; $\pi = 0.8$.

**E step**: responsibility, the probability that the point belongs to the Gaussian:

$$
r_i = \frac{\pi\,\mathcal{N}(z_i;\mu,\sigma^2 I)}{\pi\,\mathcal{N}(z_i;\mu,\sigma^2 I) + (1-\pi)/A}
$$

**M step**: update with responsibility-weighted averages:

$$
\mu = \frac{\sum_i r_i z_i}{\sum_i r_i},\qquad
\sigma^2 = \frac{\sum_i r_i\,\lVert z_i-\mu\rVert^2}{2\sum_i r_i},\qquad
\pi = \frac{\sum_i r_i}{n}
$$

Repeats until $\mu$ moves less than 0.1 mm (at most 200 iterations). $\sigma$ is floored at 0.5 m and $\pi\in[0.01;\,0.99]$.

### Confidence

Mean responsibility $\bar r$: the share of the points explained by the cluster.

### Advantages

- The uniform background **models gross errors explicitly**: distant points get $r_i\approx0$ and leave the mean.
- Very accurate on clean clusters, high noise and outliers.
- Deterministic (robust start, no sampling) and fast.
- Responsibilities give an interpretable view of "what is noise".

### Disadvantages

- A single isotropic Gaussian: it **does not represent two entrances** or elongated shapes as well (~6 m on elongated
  places, against 3.5 m for Markov).
- EM finds a **local** maximum: the median start helps but does not guarantee the global one.
- No posterior uncertainty (no 95% radius).

### Limitations

- The uniform background assumes errors spread over the data box; errors concentrated elsewhere (a second consistent
  address) are treated as noise and may even dominate if they are the majority.
- Needs a few points to estimate $\sigma$ stably.
- Local plane, areas of a few km.

### In the project's evaluation

Best overall mean error (~2.5 m; worst case ~10 m) and first place on clean clusters, high noise and outliers.

### References

- Dempster, Laird, Rubin (1977), "Maximum likelihood from incomplete data via the EM algorithm".
- Bishop, *Pattern Recognition and Machine Learning*, ch. 9 (mixtures and EM).
- Fraley & Raftery (2002), mixture with a uniform noise component (*model-based clustering*).

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `σ (sigma)` | typical spread (noise) of the points around the centre |
| `σ²` | variance: the standard deviation squared |
| `μ (mu)` | true centre to be estimated |
| `π` | here: share of good points (in the 2πσ² denominator it is 3.14159…) |
| `N(z; μ, σ²)` | bell curve (normal distribution) with centre μ and variance σ², evaluated at z |
| `r, rᵢ` | responsibility: chance that point i is good |
| `A` | area of the rectangle around the points |
| `zᵢ` | observed point number i |
| `d, dᵢ` | distance from a point (number i) to the centre |
| `p` | candidate position on the map |
| `exp(x), eˣ` | the number e (≈ 2.718) raised to x |
| `‖a − b‖` | distance between a and b |
| `∝` | proportional to |
| `≈, ≤, ≥` | approximately, at most, at least |
| `∈` | belongs to (lies in the range) |
| `k` | number of iterations |
| `^ (hat, e.g. μ̂, σ̂, f̂)` | value estimated from the data |
| `I` (in σ²I) | identity matrix: the same spread in every direction |
