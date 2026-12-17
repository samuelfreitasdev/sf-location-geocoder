**English** | [Português](README.pt-BR.md)

# DbscanSolver: largest density cluster (DBSCAN)

System name: `DbscanSolver` · Classes: `DbscanSolver`, `DbscanEstimator`

## Summary

Groups points by **density**: where there are enough neighbours a cluster forms; isolated points become *noise*. The
**largest cluster** is taken as the true place and the estimate is its centroid. Noise (isolated wrong geocodings) is
simply ignored. Deterministic.

## Analogy

In an aerial photo of a square you see where a group of people stands together and who is alone. The biggest group marks
the place, and loners are ignored.

## The maths, step by step

There are only two rules, with a radius `ε` (epsilon) and a minimum of 4 points:

- a point is **core** if at least 4 points (itself included) are within `ε`;
- points linked by a chain of core points form a **group**. What is left is **noise**.

**How to choose `ε`?** For each point measure the distance to its 4th neighbour. Take the median of those and multiply by
1.5 (at least 1 m). The radius adapts: dense data, small radius; spread data, large radius.

**Example.** Points `10, 11, 12, 13, 100` with `ε = 2`: 11 reaches `10, 11, 12, 13` and is core. The group is
`10 to 13`, 100 is noise and the answer is `11.5`.

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        (empty list: confidence 0; a single point: that point, confidence 1)
PARAMETERS: minimum of 4 points; automatic radius ε

1. convert to metres; compute ε
2. for each unvisited point:
     if it has fewer than 4 neighbours: mark as noise (may change later)
     else: open a new group and put the neighbours in a queue
           for each point in the queue: add it to the group;
           if it is also core, add its neighbours to the queue
3. pick the largest group; the answer is its mean
4. with no group at all: use the median, with confidence 0
```

It is a breadth-first search (like flooding a maze in waves). It compares every pair, so time grows a bit faster than `n²`.

## Computational cost

- **Time:** `O(n² log n)`
- **Memory:** O(n) to compute ε; the neighbour queue can reach O(n²) in the worst case
- **More than quadratic**: 10 times the points means over 100 times the work.

| Step | Cost |
|---|---|
| to choose ε: distances from each point to all, then sorting | n × O(n log n) = O(n² log n) |
| clustering: one (linear) neighbour query per point | O(n²) |

It can be improved: finding the 4th neighbour without sorting everything gives O(n²), and a spatial index (k-d tree) gets close to O(n log n) on average. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

Use it to find accident hotspots, detect fraud (what resembles nothing is noise) or group visits into "frequent places".
Just define what "distance" means in your problem. You do not need to know how many groups there are.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Idea (Ester et al., 1996)

Two parameters: the radius $\varepsilon$ and the minimum number of neighbours $m$ (here $m=4$).

- **Core point:** has at least $m$ points (itself included) within $\varepsilon$.
- **Density reachable:** neighbour of a core point, directly or through a chain.
- **Cluster:** maximal set of density-connected points.
- **Noise:** belongs to no cluster.

The cluster grows by frontier expansion: from a core point its neighbours are added; each neighbour that is also a core
point expands the search.

### Automatic $\varepsilon$ (k-distance heuristic)

For each point, take the distance to its $m$-th nearest neighbour; then

$$
\varepsilon = \max\!\big(1\,\text{m},\ 1.5\cdot\operatorname{median}_i\, d_k(i)\big),\quad k = \min(m,\ n-1)
$$

The 1.5 factor leaves slack over the typical neighbour distance of the main cluster.

### Algorithm

1. Project to metres; compute $\varepsilon$.
2. Label the points (cluster or noise) with DBSCAN.
3. Take the cluster with most points; estimate = **mean** of its points.
4. With no cluster at all (no dense region): use the coordinate-wise median, with confidence 0.

### Confidence

Size of the largest cluster divided by $n$.

### Advantages

- **Explicitly discards outliers** (labelled as noise, left out of the mean).
- No need to know the number of clusters; finds arbitrary shapes.
- Deterministic, no seeds.
- The cluster mean is accurate when the cluster is well defined.

### Disadvantages

- Sensitive to $\varepsilon$ and $m$: the heuristic works well on clean clusters but cuts the cluster on **elongated
  data** (worst observed: ~16 m).
- With very different densities between groups a single $\varepsilon$ does not fit them all.
- With few points (< $m$) almost nothing is "core".

### Limitations

- Only the **largest** cluster counts: with two entrances 60/40 it picks the larger (right here), with 50/50 it is
  arbitrary.
- Border points may be assigned depending on input order (a known property of DBSCAN).
- Euclidean distance on a local plane; areas of a few km.
- No uncertainty radius.

### In the project's evaluation

Excellent with outliers and two entrances (≈ 0.6 m); worse on elongated places (~16 m) because of $\varepsilon$.

### References

- Ester, Kriegel, Sander, Xu (1996), "A density-based algorithm for discovering clusters in large spatial databases with noise" (KDD-96).
- Schubert et al. (2017), "DBSCAN revisited, revisited".

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `ε (epsilon)` | neighbourhood radius |
| `m` | minimum neighbours for a core point |
| `d_k(i)` | distance from point i to its k-th neighbour |
| `k` | number of iterations |
| `≈, ≤, ≥` | approximately, at most, at least |
