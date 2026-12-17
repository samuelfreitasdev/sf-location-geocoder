**English** | [Português](README.pt-BR.md)

# BootstrapSolver: bootstrap of the geometric median

System name: `BootstrapSolver` · Classes: `BootstrapSolver`, `BootstrapEstimator`

## Summary

Resamples the observations with replacement (200 times), computes the geometric median of each sample and returns the
coordinate-wise median of those estimates. It is stochastic and reports a **95% radius**.

## Algorithm

1. Draw $n$ points with replacement.
2. Compute the geometric median of the sample (Weiszfeld).
3. Repeat 200 times; the answer is the median of the estimates.
4. The 95% radius is the distance from the answer holding 95% of the estimates.

It accepts a `seed` for reproducible results; without one each run differs slightly.

## Confidence

Share of points within $\max(2\cdot\text{median of the distances},\ 1\text{ m})$ of the estimate.

## Advantages

- Measures uncertainty without assuming a distribution.
- As robust as the geometric median.

## Disadvantages

- Accuracy almost equal to `GeoMedianSolver`: the gain is the radius, not the centre.
- With two entrances it is pulled towards the smaller group (~7 m).

## Limitations

- Assumes a single place.
- With few points the radius is unreliable.
