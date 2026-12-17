**English** | [Português](README.pt-BR.md)

# PsoSolver: particle swarm optimization (PSO)

System name: `PsoSolver` · Classes: `PsoSolver`, `ParticleSwarm`

## Summary

A swarm of 30 particles moves for 120 iterations to minimize a robust (Cauchy) loss, which almost ignores distant
points and therefore finds the densest region. It is stochastic.

## Algorithm

Loss: $\sum_i \ln(1 + (d_i/s)^2)$, with $s$ estimated from the median of the distances. Each particle combines inertia
(0.72) with attraction to its own best position and to the best of the swarm (1.49).

It accepts a `seed` for reproducible results; without one each run differs slightly.

## Confidence

Share of points within $3s$ of the estimate.

## Advantages

- Accepts any cost function, no derivatives.
- Great with outliers (lowest error in the evaluation).

## Disadvantages

- No uncertainty measure of its own.
- Worse on elongated places (~16 m).

## Limitations

- Assumes a single place.
- Very spread areas may need more particles.
