**English** | [Português](README.pt-BR.md)

# DbscanSolver: largest density cluster (DBSCAN)

System name: `DbscanSolver` · Classes: `DbscanSolver`, `DbscanEstimator`

## Summary

Groups points by **density**: where there are enough neighbours a cluster forms; isolated points become *noise*. The
**largest cluster** is taken as the true place and the estimate is its centroid. Noise (isolated wrong geocodings) is
simply ignored. Deterministic.

## Idea (Ester et al., 1996)

Two parameters: the radius $\varepsilon$ and the minimum number of neighbours $m$ (here $m=4$).

- **Core point:** has at least $m$ points (itself included) within $\varepsilon$.
- **Density reachable:** neighbour of a core point, directly or through a chain.
- **Cluster:** maximal set of density-connected points.
- **Noise:** belongs to no cluster.

The cluster grows by frontier expansion: from a core point its neighbours are added; each neighbour that is also a core
point expands the search.

## Automatic $\varepsilon$ (k-distance heuristic)

For each point, take the distance to its $m$-th nearest neighbour; then

$$
\varepsilon = \max\!\big(1\,\text{m},\ 1.5\cdot\operatorname{median}_i\, d_k(i)\big),\quad k = \min(m,\ n-1)
$$

The 1.5 factor leaves slack over the typical neighbour distance of the main cluster.

## Algorithm

1. Project to metres; compute $\varepsilon$.
2. Label the points (cluster or noise) with DBSCAN.
3. Take the cluster with most points; estimate = **mean** of its points.
4. With no cluster at all (no dense region): use the coordinate-wise median, with confidence 0.

## Confidence

Size of the largest cluster divided by $n$.

## Complexity

$O(n^2)$ (linear neighbourhood query per point), fine for histories of tens to a few thousand points.

## Advantages

- **Explicitly discards outliers** (labelled as noise, left out of the mean).
- No need to know the number of clusters; finds arbitrary shapes.
- Deterministic, no seeds.
- The cluster mean is accurate when the cluster is well defined.

## Disadvantages

- Sensitive to $\varepsilon$ and $m$: the heuristic works well on clean clusters but cuts the cluster on **elongated
  data** (worst observed: ~16 m).
- With very different densities between groups a single $\varepsilon$ does not fit them all.
- With few points (< $m$) almost nothing is "core".

## Limitations

- Only the **largest** cluster counts: with two entrances 60/40 it picks the larger (right here), with 50/50 it is
  arbitrary.
- Border points may be assigned depending on input order (a known property of DBSCAN).
- Euclidean distance on a local plane; areas of a few km.
- No uncertainty radius.

## In the project's evaluation

Excellent with outliers and two entrances (≈ 0.6 m); worse on elongated places (~16 m) because of $\varepsilon$.

## References

- Ester, Kriegel, Sander, Xu (1996), "A density-based algorithm for discovering clusters in large spatial databases with noise" (KDD-96).
- Schubert et al. (2017), "DBSCAN revisited, revisited".
