**English** | [Português](README.pt-BR.md)

# MarkovSolver: Bayesian model with Metropolis-Hastings

System name: `MarkovSolver` · Classes: `MarkovSolver`, `MetropolisHastings`

## Summary

Treats the true coordinate as an unknown random variable and computes its **posterior distribution** from the
observations. The estimate is the mean of that distribution; as a bonus the solver reports a **95% radius** (region
holding the true coordinate with 95% probability) and a convergence diagnostic. The distribution is explored by MCMC
sampling (Markov chains), hence the name.

It is one of the solvers that answer "how uncertain is the estimate?", and does so probabilistically.

## Analogy

Looking for something in the dark, one step at a time. If the new spot explains the clues better, you move there. If it
explains them worse, sometimes you still go. After a long time, the places you visited most are the most likely.

## The maths, step by step

**Bayes' question.** We do not ask "what is the centre?" but "how likely is each centre, given what I saw?".

```text
chance of the centre, given the points  ∝  chance of the points, given the centre  ×  prior belief
```

(`∝` means "proportional to". The prior here is neutral: any place is fine.)

**Chance of one point.** 80% of the time it is a normal measurement (narrow bell, unknown width `σ`) and 20% an error
(very wide bell, `W`, the total spread of the data):

```text
P(point) = 0.8 × bell(d, σ) + 0.2 × bell(d, W)
```

The chance of **all** points is the product of the chances. Multiplying many small numbers gives zero in a computer, so
we add logarithms instead (`ln(a×b) = ln a + ln b`).

**The walk (Metropolis-Hastings).** Propose a new centre a little aside. Compute `ratio = P(new) / P(current)`. If it is 1
or more, accept. If it is 0.5, accept with 50% chance. In code, with logarithms:

```text
accept if ln(random between 0 and 1) < lnP(new) − lnP(current)
```

**Checking it worked (R-hat).** Four independent walkers. If all end in the same region, `R-hat ≈ 1`. It compares the
spread inside each path with the difference between paths.

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        and 95% radius in metres
        (empty list: confidence 0; 1 or 2 points: the mean, confidence 1 or 0.5)
PARAMETERS: 4 chains; 1000 warm-up + 3000 kept steps; optional seed

1. with fewer than 3 points return the mean (no sampling)
2. convert to metres; compute the initial width and W (at least 20 m)
3. for each of the 4 chains:
     start at a random point
     repeat 4000 times:
        propose a new position; accept or not
        propose a new σ (on a logarithmic scale); accept or not
        during the first 1000 (warm-up): tune step sizes to accept ~30%
        afterwards: store the position
4. answer = mean of the stored positions
5. 95% radius = distance holding 95% of them
6. compute R-hat; if 1.1 or more, confidence 0
```

The step size stops changing after warm-up, otherwise the sampling is no longer statistically valid.

## Computational cost

- **Time:** `O(c·i·n), with c = 4 chains and i = 4000 steps`
- **Memory:** O(n + c·i)
- **Linear** in n, but with a **huge constant**: about 32,000 × n point computations.

| Step | Cost |
|---|---|
| evaluate the posterior once | O(n) |
| each step (position and σ): two evaluations | O(n) |
| 4 chains × 4000 steps | O(c·i·n) |
| sort the 12,000 samples for the radius | fixed, independent of n |

That is why it is the slowest with few points, despite being linear. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

It works whenever you can write "how likely is my data if the value were X": conversion rates, parameters of an epidemic,
age of a sample. Replace only `logPosterior`; the walk and R-hat stay the same.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Idea

Each historical coordinate is the truth plus an error (GPS, geocoder, a customer who marked the wrong spot). Instead of
picking a rule (mean, median...), we write down how the data was generated and invert it with Bayes' theorem:

$$
p(\mu, \sigma \mid \text{data}) \;\propto\; p(\text{data} \mid \mu, \sigma)\; p(\mu)\; p(\sigma)
$$

- $\mu = (x, y)$: true position, in metres on a local plane (equirectangular projection around the centroid, error well
  under 1 m for areas of a few km).
- $\sigma$: typical noise of the observations.
- Priors: $\mu$ uniform (no information) and $\log\sigma$ uniform on $[\ln 0.5;\ \ln 50\,000]$ (a scale prior that
  favours no order of magnitude).

### Likelihood: scale mixture

Each point $z_i$ comes from a mixture of two isotropic Gaussians **centred on $\mu$**:

$$
p(z_i \mid \mu,\sigma) = (1-w)\,\mathcal{N}(z_i;\mu,\sigma^2 I) \;+\; w\,\mathcal{N}(z_i;\mu,W^2 I),
\qquad w = 0.2
$$

where $W$ is the total (non-robust) spread of the data, fixed. The wide component gives **heavy tails**: a wrong
geocoding 3 km away is reasonably likely under it, so it neither pulls $\mu$ nor inflates $\sigma$. It is the same
principle as a Student t distribution, implemented as a scale mixture.

In log space (avoids *underflow*; longitudes such as -38° would break plain densities):

$$
\log p(\text{data}\mid\mu,\sigma) = \sum_i \ln\!\Big[(1-w)\tfrac{e^{-d_i^2/2\sigma^2}}{2\pi\sigma^2} + w\,\tfrac{e^{-d_i^2/2W^2}}{2\pi W^2}\Big],
\quad d_i=\lVert z_i-\mu\rVert
$$

### Sampling: Metropolis-within-Gibbs

1. **Chains:** 4 independent chains, each starting at a random data point with a perturbed $\log\sigma$.
2. **Position step:** propose $\mu' = \mu + \epsilon\,\mathcal{N}(0, s_\mu^2 I)$ and accept with probability
   $\min\!\big(1,\ e^{\log p(\mu')-\log p(\mu)}\big)$ (symmetric proposal, so the posterior ratio is enough).
3. **Scale step:** same, over $\log\sigma$ with step $s_\sigma$.
4. **Burn-in (1,000 iterations):** steps $s_\mu, s_\sigma$ adapt every 50 iterations towards 30% acceptance,
   $s \leftarrow s\cdot e^{(\text{acceptance} - 0.3)}$. **After burn-in the steps are frozen**, so the 3,000 samples kept
   per chain form a valid Markov chain.
5. **Estimate:** mean of the samples of all chains, projected back to lat/lng.

### Convergence: Gelman-Rubin R-hat

With $m$ chains of $n$ samples, $W$ the mean within-chain variance and $B$ the variance between chain means:

$$
\hat R = \sqrt{\frac{\tfrac{n-1}{n}W + \tfrac{1}{n}B}{W}}
$$

Close to 1 means the chains explore the same distribution. The solver takes the largest $\hat R$ among $x$, $y$ and
$\log\sigma$; if $\hat R \ge 1.1$ the **confidence is zeroed** (the result is still returned, but flagged).

### Outputs

| Field | Meaning |
|---|---|
| coordinate | posterior mean of $\mu$ |
| `confidence` | mean share of points assigned to the narrow component (responsibility), or 0 if $\hat R \ge 1.1$ |
| `radius95Meters` | 95th percentile of the distance between samples and mean: 95% credible radius |
| `inliers` / `totalPoints` | `round(confidence * n)` / n |

Small cases: 0 valid points → empty; 1 or 2 points → plain mean (confidence 1 or 0.5), no MCMC.

### Advantages

- Quantifies uncertainty (95% radius) and checks its own convergence.
- Robust to moderate outliers with no manual threshold: the model "learns" $\sigma$ and what is noise.
- Smooth estimate (posterior mean), not tied to a single observed point.
- Explicit model: visible assumptions, easy to extend (priors, per-source weights).

### Disadvantages

- **Not deterministic** (unless a `seed` is given): runs differ slightly.
- The slowest of all (~50 ms for tens of points, against a few ms for the others) with cost
  $O(\text{chains}\times\text{iterations}\times n)$.
- The posterior mean is **not robust to multimodality**: with two separate entrances it lands between them.

### Limitations

- Assumes **a single true place** with isotropic noise. Elongated places (campus, long street) get $\sigma$
  overestimated in one direction.
- The outlier share is fixed at 20% and the wide scale is fixed; much heavier contamination degrades the model.
- Flat projection: valid for areas of a few km, not for data spread over hundreds of km.
- Uninformative priors: with few points (< 5) the posterior is wide and the 95% radius large (correct, but not very
  useful).

### In the project's evaluation

Good on elongated cases (the best there) and high noise; weak on **two entrances** (tens of metres, as the mean lands
between the groups). Being stochastic, the numbers vary between runs.

### References

- Gelman et al., *Bayesian Data Analysis*, 3rd ed. (MCMC, R-hat, scale mixtures).
- Metropolis et al. (1953); Hastings (1970), the Metropolis-Hastings algorithm.
- Gelman & Rubin (1992), "Inference from iterative simulation using multiple sequences".

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `μ (mu)` | true centre to be estimated |
| `σ (sigma)` | typical spread (noise) of the points around the centre |
| `σ²` | variance: the standard deviation squared |
| `d, dᵢ` | distance from a point (number i) to the centre |
| `zᵢ` | observed point number i |
| `N(z; μ, σ²)` | bell curve (normal distribution) with centre μ and variance σ², evaluated at z |
| `W` | total spread of the data, width of the error bell |
| `w` | weight of the error component (0.2) |
| `π` | 3.14159… |
| `∝` | proportional to |
| `exp(x), eˣ` | the number e (≈ 2.718) raised to x |
| `ln, log` | natural logarithm |
| `R̂ (R-hat)` | agreement indicator between chains (close to 1 is good) |
| `s_μ, s_σ` | step size of the random walk |
| `B, W (in R-hat)` | variance between and within chains |
| `‖a − b‖` | distance between a and b |
| `∈` | belongs to (lies in the range) |
| `≈, ≤, ≥` | approximately, at most, at least |
| `c, i` | number of chains and of steps per chain |
| `I` (in σ²I) | identity matrix: the same spread in every direction |
