**English** | [Português](README.pt-BR.md)

# KdeSolver: mode of the kernel density (mean-shift)

System name: `KdeSolver` · Classes: `KdeSolver`, `KernelDensityEstimator`

## Summary

Builds a **density surface** from the points (a smooth "mountain" where points are many) and returns its **highest
peak**. It assumes no shape for the distribution, only that the true place is where points concentrate most.
Deterministic.

## Idea

Kernel density estimation (KDE) puts a small Gaussian on each observation and adds them up:

$$
\hat f(p) = \frac{1}{n\,h^2\,2\pi}\sum_{i=1}^{n}\exp\!\Big(-\tfrac{1}{2}\big\lVert (p-z_i)/h\big\rVert^2\Big)
$$

where $h$ is the **bandwidth**. The global mode of $\hat f$ is the estimate.

## Algorithm

1. **Projection** to a plane in metres around the centroid.
2. **Bandwidth** by Silverman's rule in 2D, with a robust spread:

$$
h = \max\!\big(0.5,\ \bar\sigma\, n^{-1/6}\big),\qquad
\bar\sigma = \tfrac12\big(\sigma_x + \sigma_y\big),\quad
\sigma_k = \min\!\Big(\mathrm{std}_k,\ \tfrac{\mathrm{IQR}_k}{1.34}\Big)
$$

   Taking the minimum of the standard deviation and IQR/1.34 keeps outliers from inflating $h$.
3. **Mean-shift** from every point: repeat $p \leftarrow \dfrac{\sum_i w_i z_i}{\sum_i w_i}$ with
   $w_i=\exp\!\big(-\tfrac12\lVert (p-z_i)/h\rVert^2\big)$ until the displacement is < 1 cm (at most 100 iterations).
   Each climb converges to a local mode.
4. Among the modes found, take the one with the **highest density** $\hat f$.

## Confidence

Share of points within $4h$ of the mode (about 2 sigmas, since $h \approx \sigma/2$).

## Complexity

$O(n^2 \cdot \text{iter})$: each climb evaluates every point, and there is one climb per point.

## Advantages

- **Non-parametric:** assumes neither a single cluster nor Gaussianity.
- Naturally **multimodal**: with two entrances it returns the denser one, not the middle.
- Deterministic, no sampling or seed.
- Robust to isolated outliers (they create no relevant peak).

## Disadvantages

- Sensitive to the bandwidth: too small creates spurious peaks, too large merges groups.
- On elongated data Silverman's (isotropic) rule picks an $h$ that fits neither direction; it is the worst solver there
  (~49 m of error).
- With few points (< 5) the density is irregular and the peak unstable (~17 m on the 4-point case).

## Limitations

- A single $h$ for the whole set (no adaptive width).
- Climbing from every point is quadratic: unsuited to tens of thousands of points without sampling.
- The confidence is only a share of nearby points, not a probability.
- Local plane: meant for areas of a few km.

## In the project's evaluation

Good on two entrances (0.6 m) and clean clusters; poor on elongated places and few points.

## References

- Silverman (1986), *Density Estimation for Statistics and Data Analysis*.
- Fukunaga & Hostetler (1975); Comaniciu & Meer (2002), "Mean shift: a robust approach toward feature space analysis".
