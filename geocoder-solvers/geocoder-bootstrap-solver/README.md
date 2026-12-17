**English** | [Português](README.pt-BR.md)

# BootstrapSolver: bootstrap of the geometric median

System name: `BootstrapSolver` · Classes: `BootstrapSolver`, `BootstrapEstimator`

## Summary

Resamples the observations with replacement (200 times), computes the geometric median of each sample and returns the
coordinate-wise median of those estimates. It is stochastic and reports a **95% radius**.

## Analogy

To know whether a survey is trustworthy, you draw new samples from the answers themselves and see if the result changes
much.

## The maths, step by step

**Resampling with replacement** means drawing `n` values from your `n` data, putting each back before the next draw. From
`10, 11, 12, 13, 100` you may get `10, 12, 12, 13, 100`: some repeat, others vanish.

Each sample yields an estimate (here, the geometric median). With 200 of them:

- the **answer** is the median of the estimates (in x and in y);
- the **95% radius** is the distance covering 190 of the 200 (95%).

If the 200 fall together, you are sure. If they spread, you are not. No shape of the data has to be assumed.

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        and 95% radius in metres
        (empty list: confidence 0; a single point: that point, confidence 1)
PARAMETERS: 200 resamples; optional seed

1. convert to metres
2. repeat 200 times:
     draw n indexes between 0 and n−1 (repeats allowed)
     compute the geometric median of those points (Weiszfeld, up to 100 steps)
3. answer = median of the 200 estimates
4. radius = the 190th smallest distance between the estimates and the answer
```

Use a seed for reproducible tests.

## Computational cost

- **Time:** `O(B·k·n), with B = 200 and k ≤ 100`
- **Memory:** O(n + B)
- **Linear** in n, times a large constant (up to 20,000).

| Step | Cost |
|---|---|
| one resample | O(n) |
| geometric median of the sample | O(k·n) |
| B resamples | O(B·k·n) |
| median and radius of the estimates | O(B log B) |
| confidence | O(n log n) |

The 200 resamples are independent: they could run in parallel. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

The most general tool in this list: it gives an error margin for **any** calculation (mean, median, rate, a model's
output). Swap the geometric median for your statistic. Beware: with very little data the margin is misleading.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Algorithm

1. Draw $n$ points with replacement.
2. Compute the geometric median of the sample (Weiszfeld).
3. Repeat 200 times; the answer is the median of the estimates.
4. The 95% radius is the distance from the answer holding 95% of the estimates.

It accepts a `seed` for reproducible results; without one each run differs slightly.

### Confidence

Share of points within $\max(2\cdot\text{median of the distances},\ 1\text{ m})$ of the estimate.

### Advantages

- Measures uncertainty without assuming a distribution.
- As robust as the geometric median.

### Disadvantages

- Accuracy almost equal to `GeoMedianSolver`: the gain is the radius, not the centre.
- With two entrances it is pulled towards the smaller group (~7 m).

### Limitations

- Assumes a single place.
- With few points the radius is unreliable.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `O(…)` | Big O: how cost grows as the input grows |
| `B` | number of resamples |
| `k` | number of iterations |
| `Σ` | summation: add over all items |
| `≈, ≤, ≥` | approximately, at most, at least |
