**English** | [Português](README.pt-BR.md)

# AnnealingSolver: simulated annealing

System name: `AnnealingSolver` · Classes: `AnnealingSolver`, `SimulatedAnnealing`

## Summary

A random walk over the same robust loss as PSO that accepts worse positions while the "temperature" is high, to escape
local minima. It runs 4 restarts of 1500 steps. It is stochastic.

## Analogy

In metallurgy hot metal cools slowly to reach a good structure. Or: you want the deepest valley of a mountain range. At
first you accept climbing to explore; later you only go down.

## The maths, step by step

The error score is the same as PSO's: `L(p) = Σ ln(1 + (dᵢ/σ)²)`. Take a random step and see how the score changed,
`ΔL = L(new) − L(current)`:

- if `ΔL ≤ 0` (better), accept;
- if worse, accept with probability `exp(−ΔL / T)`.

**The temperature `T` sets the boldness.** For a worsening of 1: at `T = 2` it is accepted 61% of the time; at `T = 0.1`,
0.005%.

**Geometric cooling:** `T` falls by the same factor every time, from 2 to 0.001. The step size falls the same way, from "a
quarter of the map" to `σ/50`.

```text
T(k) = 2 × (0.001 / 2) ^ (k / 1500)
```

## Implementation, step by step

```text
INPUT:  list of n coordinates (lat, lng)
OUTPUT: suggested coordinate (lat, lng) and confidence between 0 and 1
        (empty list: confidence 0; a single point: that point, confidence 1)
PARAMETERS: 4 restarts of 1500 steps; optional seed

1. convert to metres; compute σ
2. for each of the 4 restarts:
     start at the median (first) or at a random point
     repeat 1500 times:
        compute T and the step size
        propose position = current + Gaussian random × step
        accept by the rule above
        remember the best position seen
3. answer = best position seen
4. confidence = share of points within 3σ
```

Remembering the best position is essential, since the walker may leave it later.

## Computational cost

- **Time:** `O(R·I·n), with R = 4 restarts and I = 1500 steps`
- **Memory:** O(n)
- **Linear** in n: about 6,000 × n point computations.

| Step | Cost |
|---|---|
| σ (medians) | O(n log n) |
| score of one position | O(n) |
| R restarts × I steps | O(R·I·n) |

Minimal memory: it only keeps the current and the best position. On the notation, see [how to read the cost](../README.md#computational-cost).

## Reusing it for another problem

Widely used for **ordering and combination** problems: travelling salesman routes, timetables, fitting pieces. Replace
"random step" by a small change in the solution (swap two cities) and `L` by your problem's cost.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Algorithm

Loss: $\sum_i \ln(1 + (d_i/s)^2)$. A worse step is accepted with probability $e^{-\Delta/T}$. Temperature and step size
decay geometrically.

It accepts a `seed` for reproducible results; without one each run differs slightly.

### Confidence

Share of points within $3s$ of the estimate.

### Advantages

- Escapes local minima; good with several groups.
- Accepts any cost function.

### Disadvantages

- The slowest of the three new ones (~4 ms).
- Worse on elongated places (~16 m).

### Limitations

- Assumes a single place.
- Cooling parameters are fixed.

## Symbols

| Symbol | Meaning |
|---|---|
| `n` | number of points |
| `Σ` | summation: add over all items |
| `O(…)` | Big O: how cost grows as the input grows |
| `L(p)` | error score of position p |
| `d, dᵢ` | distance from a point (number i) to the centre |
| `σ (sigma)` | typical spread (noise) of the points around the centre |
| `T` | temperature: how much worsening is accepted |
| `ΔL (delta L)` | change in the error score |
| `exp(x), eˣ` | the number e (≈ 2.718) raised to x |
| `ln, log` | natural logarithm |
| `R, I` | number of restarts and of steps |
| `s` | noise scale used in the loss (same as σ) |
| `≈, ≤, ≥` | approximately, at most, at least |
