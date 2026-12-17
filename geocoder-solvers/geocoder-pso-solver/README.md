**English** | [Português](README.pt-BR.md)

# PsoSolver: particle swarm optimization (PSO)

System name: `PsoSolver` · Classes: `PsoSolver`, `ParticleSwarm`

## Summary

A swarm of 30 particles moves for 120 iterations to minimize a robust (Cauchy) loss, which almost ignores distant
points and therefore finds the densest region. It is stochastic.

## Analogy

A flock of birds looking for food. Each remembers the best spot it found and knows the best spot of the flock.

## The maths, step by step

**What is a "good spot"?** Give each place an **error score** (lower is better):

```text
L(p) = Σ ln(1 + (dᵢ / σ)²)
```

The `ln` stops far points from ruling the score. At `d = σ` a point adds 0.7; at `d = 100σ` only 9.2 (plain squares would
add 10 000).

**The movement.** Each bird has a position `x` and a velocity `v`:

```text
v = 0.72 × v                              // keep going (inertia)
  + 1.49 × r₁ × (my_best − x)             // return to my best spot
  + 1.49 × r₂ × (flock_best − x)          // follow the flock
x = x + v
```

`r₁` and `r₂` are random numbers between 0 and 1.

**Example on a line:** `x = 0`, `v = 1`, my best 2, flock best 5, `r₁ = r₂ = 0.5`: `v = 0.72 + 1.49 + 3.73 ≈ 5.9`.

## Implementation, step by step

```text
1. convert to metres; σ = median(distances to the median point) / 1.177
2. create 30 particles: the first at the median, the others near random points
3. repeat 120 times, for each particle:
     update velocity (capped at a maximum) and position
     compute L; update own best and flock best
4. answer = flock best
5. confidence = share of points within 3σ
```

Capping the velocity keeps particles from "flying off the map".

## Reusing it for another problem

Any problem where you can **score** a solution made of numbers: fitting model parameters, placing antennas, calibrating a
sensor. Replace `L` and the number of dimensions. No derivatives needed.

New to the maths? Start with the [basics](../README.md#basic-maths-used-by-all-solvers).

## Technical reference

### Algorithm

Loss: $\sum_i \ln(1 + (d_i/s)^2)$, with $s$ estimated from the median of the distances. Each particle combines inertia
(0.72) with attraction to its own best position and to the best of the swarm (1.49).

It accepts a `seed` for reproducible results; without one each run differs slightly.

### Confidence

Share of points within $3s$ of the estimate.

### Advantages

- Accepts any cost function, no derivatives.
- Great with outliers (lowest error in the evaluation).

### Disadvantages

- No uncertainty measure of its own.
- Worse on elongated places (~16 m).

### Limitations

- Assumes a single place.
- Very spread areas may need more particles.
