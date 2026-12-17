**English** | [Português](README.pt-BR.md)

# GeoMedianSolver: geometric median (Weiszfeld)

System name: `GeoMedianSolver` · Classes: `GeoMedianSolver`, `GeometricMedian`

## Summary

Returns the point that **minimizes the sum of distances** to all observations. It generalizes the median to two
dimensions: robust, parameter-free and deterministic. It is the **baseline** to compare the others against.

## Idea

The arithmetic mean minimizes the sum of **squared** distances, so a very distant point pulls it hard. The geometric
median minimizes the sum of plain distances:

$$
\hat\mu = \arg\min_{p}\ \sum_{i=1}^{n}\lVert p - z_i\rVert
$$

Its breakdown point (share of arbitrarily bad points it tolerates) is **50%**, against 0% for the mean.

## Weiszfeld's algorithm

There is no closed form; it is an iterative weighted mean starting at the centroid:

$$
p_{k+1} = \frac{\sum_i z_i / \lVert p_k - z_i\rVert}{\sum_i 1 / \lVert p_k - z_i\rVert}
$$

Closer points weigh more (weight $1/d$). It stops when the displacement is < 0.1 mm (at most 200 iterations). If the
estimate falls exactly on an observation, the distance is bounded below by $10^{-9}$ to avoid dividing by zero.

## Confidence

Share of points within $\max(2\cdot\text{median of the distances},\ 1\text{ m})$ of the estimate.

## Complexity

$O(n\cdot\text{iter})$, fast.

## Advantages

- **No parameters** to tune; reproducible.
- Robust: up to half of the points may be wrong without dragging the estimate far.
- Easy to explain and audit; a great baseline.

## Disadvantages

- Does not tell noise from signal: outliers weigh less than in the mean but still weigh (hence ~1.5 m where others reach
  1.4 m).
- With **two entrances** it is pulled towards the smaller group (~7 m of error, against ~0.6 m for density/consensus
  solvers).
- No uncertainty measure beyond the share of nearby points.

## Limitations

- Assumes a single place (unimodal).
- Weiszfeld converges linearly and may be slow near an observation; capped at 200 iterations here.
- Local plane, areas of a few km.

## In the project's evaluation

Third best mean error (~3.9 m, worst case 14 m); the least surprising solver.

## References

- Weiszfeld (1937); Vardi & Zhang (2000), "The multivariate L1-median and associated data depth".
- Lopuhaä & Rousseeuw (1991), breakdown points of location estimators.
