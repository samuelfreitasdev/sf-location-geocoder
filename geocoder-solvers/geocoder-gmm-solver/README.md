**English** | [Português](README.pt-BR.md)

# GmmSolver: Gaussian + uniform background (EM)

System name: `GmmSolver` · Classes: `GmmSolver`, `GmmEstimator`

## Summary

Fits, with the **EM** (Expectation-Maximization) algorithm, a mixture of **one Gaussian** (the true place plus noise) and
a **uniform background** (wrong geocodings spread anywhere in the bounding box of the data). The estimate is the mean of
the Gaussian. It is the deterministic, fast version of the Bayesian idea behind `MarkovSolver`, and was the most accurate
solver in the project's evaluation.

## Model

Each observation $z_i$ comes from:

$$
p(z_i) = \pi\,\mathcal{N}(z_i;\mu,\sigma^2 I) \;+\; (1-\pi)\,\frac{1}{A}
$$

- $\mu,\sigma$: centre and noise of the "good" component; $\pi$: share of good points;
- $A$: area of the points' bounding box (floored at $10^6\,\text{m}^2$), so the background has density $1/A$.

## EM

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

## Confidence

Mean responsibility $\bar r$: the share of the points explained by the cluster.

## Complexity

$O(n\cdot\text{iter})$: typically milliseconds.

## Advantages

- The uniform background **models gross errors explicitly**: distant points get $r_i\approx0$ and leave the mean.
- Very accurate on clean clusters, high noise and outliers.
- Deterministic (robust start, no sampling) and fast.
- Responsibilities give an interpretable view of "what is noise".

## Disadvantages

- A single isotropic Gaussian: it **does not represent two entrances** or elongated shapes as well (~6 m on elongated
  places, against 3.5 m for Markov).
- EM finds a **local** maximum: the median start helps but does not guarantee the global one.
- No posterior uncertainty (no 95% radius).

## Limitations

- The uniform background assumes errors spread over the data box; errors concentrated elsewhere (a second consistent
  address) are treated as noise and may even dominate if they are the majority.
- Needs a few points to estimate $\sigma$ stably.
- Local plane, areas of a few km.

## In the project's evaluation

Best overall mean error (~2.5 m; worst case ~10 m) and first place on clean clusters, high noise and outliers.

## References

- Dempster, Laird, Rubin (1977), "Maximum likelihood from incomplete data via the EM algorithm".
- Bishop, *Pattern Recognition and Machine Learning*, ch. 9 (mixtures and EM).
- Fraley & Raftery (2002), mixture with a uniform noise component (*model-based clustering*).
