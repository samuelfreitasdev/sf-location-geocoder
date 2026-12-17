**English** | [Português](README.pt-BR.md)

# AnnealingSolver: simulated annealing

System name: `AnnealingSolver` · Classes: `AnnealingSolver`, `SimulatedAnnealing`

## Summary

A random walk over the same robust loss as PSO that accepts worse positions while the "temperature" is high, to escape
local minima. It runs 4 restarts of 1500 steps. It is stochastic.

## Algorithm

Loss: $\sum_i \ln(1 + (d_i/s)^2)$. A worse step is accepted with probability $e^{-\Delta/T}$. Temperature and step size
decay geometrically.

It accepts a `seed` for reproducible results; without one each run differs slightly.

## Confidence

Share of points within $3s$ of the estimate.

## Advantages

- Escapes local minima; good with several groups.
- Accepts any cost function.

## Disadvantages

- The slowest of the three new ones (~4 ms).
- Worse on elongated places (~16 m).

## Limitations

- Assumes a single place.
- Cooling parameters are fixed.
