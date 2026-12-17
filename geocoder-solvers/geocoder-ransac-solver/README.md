**English** | [Português](README.pt-BR.md)

# RansacSolver: random sample consensus (RANSAC)

System name: `RansacSolver` · Classes: `RansacSolver`, `RansacEstimator`

## Summary

Tries several **candidate centres** (picked among the observations) and keeps the one gathering the **largest
consensus**, that is, the most points within a distance threshold. It then refines it by re-centring on the mean of the
consensus points. Outliers never enter the final mean. The random seed is fixed, so results are reproducible.

## Idea (Fischler & Bolles, 1981)

RANSAC (*RAndom SAmple Consensus*) fits a model to data with many outliers: instead of using all the data it proposes
models from minimal samples and picks the one with most **inliers**. Here the "model" is just a centre, so the minimal
sample is 1 point.

## Algorithm

1. **Automatic threshold:** $t = \max\!\big(1\,\text{m},\ 3\hat\sigma\big)$, with
   $\hat\sigma = \operatorname{median}(d_i)/1.177$, where $d_i$ is the distance to the median point and
   $1.177=\sqrt{2\ln 2}$ relates the median of a 2D (Rayleigh) distance to $\sigma$.
2. **Iterations:** $\min(200,\ 2n)$ times, draw an observation $c$ and count inliers
   $\#\{i : \lVert z_i-c\rVert\le t\}$; keep the highest count.
3. **Refinement (5 steps):** move the centre to the **mean of the inliers** and recompute them.
4. Estimate = final centre.

How many iterations are enough? With an inlier share $\omega$ and a 1-point sample, the probability of never drawing an
inlier in $k$ attempts is $(1-\omega)^k$. With $\omega=0.5$ and $k=200$ it is practically zero.

## Confidence

Final inliers divided by $n$.

## Complexity

$O(k\cdot n)$ with $k\le200$.

## Advantages

- Tolerates **heavy contamination** (the estimate depends only on the consensus).
- Simple, fast and reproducible (seed 42).
- The final inlier mean is accurate when the threshold is right.
- With two entrances it picks the larger group instead of landing in between.

## Disadvantages

- Depends on a **threshold** (automatic here, via $\hat\sigma$); a bad one includes or excludes too many points.
- Probabilistic by nature: another seed may pick another candidate (usually a small difference).
- On elongated data the isotropic 3σ threshold captures only part of the cloud (~13 m of error).

## Limitations

- Candidates are observations, not points of the space; with few points there are few options.
- One centre, one threshold: it models no shapes and no multiple places.
- No uncertainty radius.
- Local plane, areas of a few km.

## In the project's evaluation

Second best mean error (~3.4 m); ties with Gmm on high noise and clean clusters.

## References

- Fischler & Bolles (1981), "Random sample consensus: a paradigm for model fitting...", *CACM*.
- Hartley & Zisserman, *Multiple View Geometry*, ch. 4 (number of iterations).
