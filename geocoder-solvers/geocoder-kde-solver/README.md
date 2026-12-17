**English** | [Português](README.pt-BR.md)

# KdeSolver: mode of the kernel density (mean-shift)

System name: `KdeSolver` · Classes: `KdeSolver`, `KernelDensityEstimator`

## Summary

Builds a **density surface** from the points (a smooth "mountain" where points are many) and returns its **highest
peak**. It assumes no shape for the distribution, only that the true place is where points concentrate most.
Deterministic.

## Analogy

Each point drops a small pile of sand on the map. Where points are many, the piles add up into a mountain. The answer is
the highest top.

## The maths, step by step

**The pile** is a bell curve: 1 at the point itself, falling with distance. The mountain's height at a place `p` is the sum
of all piles:

```text
height(p) = Σ exp( −dᵢ² / 2h² )
```

**`h` is the width of a pile.** Too small and every point is a peak; too large and everything is one hill. Silverman's
rule picks `h = σ × n^(−1/6)`: more points, thinner piles. To stop gross errors widening `h`, `σ` is the smaller of the
standard deviation and the middle range of the data (25% to 75%) divided by 1.34.

**How to climb?** With **mean-shift**: stand somewhere, look around giving more weight to near points, and move to their
weighted mean. Repeat.

```text
weight = exp(−d² / 2h²)
new p  = Σ(weight × point) / Σ weight
```

## Implementation, step by step

```text
1. convert to metres; compute h (at least 0.5 m)
2. from every starting point:
     climb with mean-shift (up to 100 steps, or until moving under 1 cm)
     measure the height at the top reached
3. the answer is the highest top
4. confidence = share of points within 4h of the top
```

Starting from every point guarantees no hill is missed.

## Reusing it for another problem

Use it for heat maps, rush hours (the data are times instead of coordinates) or the most common price of a product. Tune
`h`, the parameter that changes the result most.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Idea

Kernel density estimation (KDE) puts a small Gaussian on each observation and adds them up:

$$
\hat f(p) = \frac{1}{n\,h^2\,2\pi}\sum_{i=1}^{n}\exp\!\Big(-\tfrac{1}{2}\big\lVert (p-z_i)/h\big\rVert^2\Big)
$$

where $h$ is the **bandwidth**. The global mode of $\hat f$ is the estimate.

### Algorithm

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

### Confidence

Share of points within $4h$ of the mode (about 2 sigmas, since $h \approx \sigma/2$).

### Complexity

$O(n^2 \cdot \text{iter})$: each climb evaluates every point, and there is one climb per point.

### Advantages

- **Non-parametric:** assumes neither a single cluster nor Gaussianity.
- Naturally **multimodal**: with two entrances it returns the denser one, not the middle.
- Deterministic, no sampling or seed.
- Robust to isolated outliers (they create no relevant peak).

### Disadvantages

- Sensitive to the bandwidth: too small creates spurious peaks, too large merges groups.
- On elongated data Silverman's (isotropic) rule picks an $h$ that fits neither direction; it is the worst solver there
  (~49 m of error).
- With few points (< 5) the density is irregular and the peak unstable (~17 m on the 4-point case).

### Limitations

- A single $h$ for the whole set (no adaptive width).
- Climbing from every point is quadratic: unsuited to tens of thousands of points without sampling.
- The confidence is only a share of nearby points, not a probability.
- Local plane: meant for areas of a few km.

### In the project's evaluation

Good on two entrances (0.6 m) and clean clusters; poor on elongated places and few points.

### References

- Silverman (1986), *Density Estimation for Statistics and Data Analysis*.
- Fukunaga & Hostetler (1975); Comaniciu & Meer (2002), "Mean shift: a robust approach toward feature space analysis".
