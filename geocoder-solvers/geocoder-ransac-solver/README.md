**English** | [Português](README.pt-BR.md)

# RansacSolver: random sample consensus (RANSAC)

System name: `RansacSolver` · Classes: `RansacSolver`, `RansacEstimator`

## Summary

Tries several **candidate centres** (picked among the observations) and keeps the one gathering the **largest
consensus**, that is, the most points within a distance threshold. It then refines it by re-centring on the mean of the
consensus points. Outliers never enter the final mean. The random seed is fixed, so results are reproducible.

## Analogy

An election: every point runs for "centre" and the points living nearby vote for it. The most voted wins, and the final
answer is the middle of its voters.

## The maths, step by step

**What is "near"?** First measure the typical noise. Take each point's distance to the median point and take the median of
those distances. For 2D GPS error that median equals `1.177 × σ`, so `σ = median / 1.177`. The threshold is `t = 3σ`
(at least 1 m), which covers almost every good point.

**Why does random drawing work?** If half the points are good, the chance of drawing a bad one is 0.5. Drawing a bad one
**10 times in a row** has chance `0.5¹⁰ ≈ 0.001`. With 200 tries, never hitting a good one is practically impossible.

**Example.** Points `10, 11, 12, 13, 100` with `t = 3`: candidate 100 gets 1 vote and candidate 12 gets 4. Mean of the
voters: `11.5`. The 100 never enters.

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        (empty list: confidence 0; a single point: that point, confidence 1)
PARAMETERS: at most 200 draws; automatic threshold t; seed 42

1. convert to metres; compute t
2. repeat min(200, 2n) times:
     draw a point c
     count how many are within t of c
     keep c if it is the record
3. repeat 5 times: centre = mean of the points within t of the centre
4. confidence = final voters / n
```

The draw uses a **fixed seed** (42), so the answer repeats. Step 3 improves the candidate, which until then had to be one
of the observed points.

## Computational cost

- **Time:** `O(n log n + m·n), with m = min(200, 2n)`
- **Memory:** O(n)
- **Quadratic** up to 100 points (m = 2n) and **linear** afterwards, because draws stop at 200.

| Step | Cost |
|---|---|
| compute the threshold (medians) | O(n log n) |
| count one candidate's votes | O(n) |
| m candidates | O(m·n) |
| 5 refinements | O(n) |

The cap of 200 draws is what keeps the cost from exploding. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

RANSAC fits any model to dirty data. What changes is the "minimal sample": 1 point for a centre, 2 for a line, 3 for a
circle. The recipe is always: draw the sample, build the model, count who agrees, keep the best.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Idea (Fischler & Bolles, 1981)

RANSAC (*RAndom SAmple Consensus*) fits a model to data with many outliers: instead of using all the data it proposes
models from minimal samples and picks the one with most **inliers**. Here the "model" is just a centre, so the minimal
sample is 1 point.

### Algorithm

1. **Automatic threshold:** $t = \max\!\big(1\,\text{m},\ 3\hat\sigma\big)$, with
   $\hat\sigma = \operatorname{median}(d_i)/1.177$, where $d_i$ is the distance to the median point and
   $1.177=\sqrt{2\ln 2}$ relates the median of a 2D (Rayleigh) distance to $\sigma$.
2. **Iterations:** $\min(200,\ 2n)$ times, draw an observation $c$ and count inliers
   $\#\{i : \lVert z_i-c\rVert\le t\}$; keep the highest count.
3. **Refinement (5 steps):** move the centre to the **mean of the inliers** and recompute them.
4. Estimate = final centre.

How many iterations are enough? With an inlier share $\omega$ and a 1-point sample, the probability of never drawing an
inlier in $k$ attempts is $(1-\omega)^k$. With $\omega=0.5$ and $k=200$ it is practically zero.

### Confidence

Final inliers divided by $n$.

### Advantages

- Tolerates **heavy contamination** (the estimate depends only on the consensus).
- Simple, fast and reproducible (seed 42).
- The final inlier mean is accurate when the threshold is right.
- With two entrances it picks the larger group instead of landing in between.

### Disadvantages

- Depends on a **threshold** (automatic here, via $\hat\sigma$); a bad one includes or excludes too many points.
- Probabilistic by nature: another seed may pick another candidate (usually a small difference).
- On elongated data the isotropic 3σ threshold captures only part of the cloud (~13 m of error).

### Limitations

- Candidates are observations, not points of the space; with few points there are few options.
- One centre, one threshold: it models no shapes and no multiple places.
- No uncertainty radius.
- Local plane, areas of a few km.

### In the project's evaluation

Second best mean error (~3.4 m); ties with Gmm on high noise and clean clusters.

### References

- Fischler & Bolles (1981), "Random sample consensus: a paradigm for model fitting...", *CACM*.
- Hartley & Zisserman, *Multiple View Geometry*, ch. 4 (number of iterations).

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `σ (sigma)` | typical spread (noise) of the points around the centre |
| `t` | threshold: maximum distance for a point to vote |
| `d, dᵢ` | distance from a point (number i) to the centre |
| `zᵢ` | observed point number i |
| `ω (omega)` | share of good points |
| `k` | number of iterations |
| `‖a − b‖` | distance between a and b |
| `≈, ≤, ≥` | approximately, at most, at least |
| `^ (hat, e.g. μ̂, σ̂, f̂)` | value estimated from the data |
