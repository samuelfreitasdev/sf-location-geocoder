**English** | [Português](README.pt-BR.md)

# GeoMedianSolver: geometric median (Weiszfeld)

System name: `GeoMedianSolver` · Classes: `GeoMedianSolver`, `GeometricMedian`

## Summary

Returns the point that **minimizes the sum of distances** to all observations. It generalizes the median to two
dimensions: robust, parameter-free and deterministic. It is the **baseline** to compare the others against.

## Analogy

Ten friends want a meeting point that makes the group **walk as little as possible in total**.

## The maths, step by step

**Mean and squared sum.** The mean is the point minimizing the sum of **squared** distances. A point 100 m away adds
10 000, so it pulls too hard. The geometric median minimizes the sum of **plain** distances:

```text
cost(p) = d₁ + d₂ + ... + dₙ
```

**There is no ready formula**, so we get there step by step. The idea (Weiszfeld) is a mean where each point weighs
`1 / distance`: near points weigh more, far points less.

```text
new p = Σ(point / d) / Σ(1 / d)
```

**Example on a line**, with `10, 11, 12, 13, 100`. Starting at the mean, 29.2, the distances are
`19.2  18.2  17.2  16.2  70.8` and the new position is `≈ 16.8`. Repeating, it approaches 12, the median.

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        (empty list: confidence 0; a single point: that point, confidence 1)
PARAMETERS: at most 200 iterations; 0.1 mm tolerance

1. convert to metres
2. p = mean of the points
3. repeat up to 200 times:
     for each point: weight = 1 / max(distance to p, 0.000000001)
     p = weighted mean of the points
     stop if p moved less than 0.1 mm
4. confidence = share of points within 2 × median of the distances
```

The `max` avoids dividing by zero when `p` lands on a point.

## Computational cost

- **Time:** `O(k·n + n log n), with k ≤ 200`
- **Memory:** O(n)
- **Linear** in the number of points.

| Step | Cost |
|---|---|
| each Weiszfeld iteration | O(n) |
| k iterations | O(k·n) |
| confidence (sorting distances) | O(n log n) |

Near an observed point convergence slows down and `k` approaches 200. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

Use it to place a warehouse minimizing total travel to customers (weigh each customer by how often they buy), or as an
"error-resistant mean" for data with several measurements: distance works in any number of dimensions.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Idea

The arithmetic mean minimizes the sum of **squared** distances, so a very distant point pulls it hard. The geometric
median minimizes the sum of plain distances:

$$
\hat\mu = \arg\min_{p}\ \sum_{i=1}^{n}\lVert p - z_i\rVert
$$

Its breakdown point (share of arbitrarily bad points it tolerates) is **50%**, against 0% for the mean.

### Weiszfeld's algorithm

There is no closed form; it is an iterative weighted mean starting at the centroid:

$$
p_{k+1} = \frac{\sum_i z_i / \lVert p_k - z_i\rVert}{\sum_i 1 / \lVert p_k - z_i\rVert}
$$

Closer points weigh more (weight $1/d$). It stops when the displacement is < 0.1 mm (at most 200 iterations). If the
estimate falls exactly on an observation, the distance is bounded below by $10^{-9}$ to avoid dividing by zero.

### Confidence

Share of points within $\max(2\cdot\text{median of the distances},\ 1\text{ m})$ of the estimate.

### Advantages

- **No parameters** to tune; reproducible.
- Robust: up to half of the points may be wrong without dragging the estimate far.
- Easy to explain and audit; a great baseline.

### Disadvantages

- Does not tell noise from signal: outliers weigh less than in the mean but still weigh (hence ~1.5 m where others reach
  1.4 m).
- With **two entrances** it is pulled towards the smaller group (~7 m of error, against ~0.6 m for density/consensus
  solvers).
- No uncertainty measure beyond the share of nearby points.

### Limitations

- Assumes a single place (unimodal).
- Weiszfeld converges linearly and may be slow near an observation; capped at 200 iterations here.
- Local plane, areas of a few km.

### In the project's evaluation

Third best mean error (~3.9 m, worst case 14 m); the least surprising solver.

### References

- Weiszfeld (1937); Vardi & Zhang (2000), "The multivariate L1-median and associated data depth".
- Lopuhaä & Rousseeuw (1991), breakdown points of location estimators.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `d, dᵢ` | distance from a point (number i) to the centre |
| `zᵢ` | observed point number i |
| `p` | candidate position on the map |
| `μ (mu)` | true centre to be estimated |
| `argmin` | the value that makes the expression smallest |
| `‖a − b‖` | distance between a and b |
| `k` | number of iterations |
| `≈, ≤, ≥` | approximately, at most, at least |
| `^ (hat, e.g. μ̂, σ̂, f̂)` | value estimated from the data |
