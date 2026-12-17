[Português](FUNDAMENTALS.pt-BR.md)

# Fundamentals

The calculations several solvers use, explained once, and the example shared by all of them. Solver index: [README](README.md).

## Metres

Latitude and longitude are angles (degrees), not metres. To compute distances, each point becomes a pair of numbers in
metres: `x` (how far east of the centre) and `y` (how far north). The "centre" here is the mean of the latitudes (`lat0`)
and the mean of the longitudes (`lng0`) of all points.

```text
x = (longitude − lng0) × 111,320 × cos(lat0)
y = (latitude − lat0) × 111,132
```

`111,132` is how many metres a degree of latitude has. A degree of longitude is `111,320` m at the equator and shrinks as we
move away from it; the `cos` (cosine, a calculator key) of `lat0` applies that discount.

**Example:** with `lat0 = −8`, `cos(−8°) ≈ 0.990`. A point 0.001 degrees east of the centre is at
`x = 0.001 × 111,320 × 0.990 ≈ 110 m`. Invalid coordinates (not numbers) are dropped first.

## Distance

The **distance** between two places comes from Pythagoras' theorem. If one is 3 m east and 4 m north of the other, the
distance is `√(3² + 4²) = √25 = 5 m` (`√` is the square root; `3²` is 3 × 3).

## Median

The **median** is the middle value of a sorted list. In `2, 3, 9` it is `3`. With an even number of values it is the mean of
the two middle ones: in `2, 3, 9, 50` it is `(3 + 9) / 2 = 6`.

## Sigma

`σ` (the Greek letter "sigma") is the **size of the normal GPS error**, in metres: how far from the right place a good point
usually falls. It is computed like this:

1. find the **median point**: its `x` is the median of all `x`, and its `y` the median of all `y`;
2. measure the distance from each point to it;
3. take the median of those distances and divide by `1.177`.

The `1.177` comes from a property of error in two directions: half of the points fall within `1.177 × σ` of the centre.
**Example:** if the median distance is 5.9 m, then `σ = 5.9 / 1.177 ≈ 5 m`.

## Random numbers

A **bell-shaped random number**, called `g` here, is a random number that is usually small: about 68% of the time it is
between `−1` and `1`, 95% of the time between `−2` and `2`, and it almost never goes beyond `3` either way. Half the time it
is negative. Computers have a ready function to draw it.

An **evenly drawn random number**, called `u` here, is a random number between 0 and 1 where every value has the same
chance. It is used to decide things "with a given probability": `u < 0.8` happens 80% of the time.

## Back to latitude and longitude

We do the calculation backwards: `longitude = lng0 + x / (111,320 × cos(lat0))` and `latitude = lat0 + y / 111,132`.

## The shared example

Six places, in metres east (`x`) and north (`y`) of a reference point at latitude −8 and longitude −34.9. A to E are good
measurements; F is a wrong one.

| Point | `x` | `y` |
|---|--:|--:|
| A | 0 | 0 |
| B | 6 | 2 |
| C | 2 | 7 |
| D | 7 | 8 |
| E | 4 | 4 |
| F | 60 | 40 |

![The six example points, the plain mean and the region where the answers fall](diagrams/example.svg)

The plain mean (sum divided by 6) gives `x = 13.2` and `y = 10.2`: far from every good point, because of F. These are the
solvers' answers. The **confidence** goes from 0 to 1 and says how much the solver trusts its answer; each document explains
how it is computed.

| Solver | `x` (m) | `y` (m) | Confidence |
|---|--:|--:|--:|
| `GmmSolver` | 3.8 | 4.2 | 0.83 |
| `RansacSolver` | 3.8 | 4.2 | 0.83 |
| `GeoMedianSolver` | 4.2 | 4.2 | 0.83 |
| `DbscanSolver` | 3.8 | 4.2 | 0.83 |
| `KdeSolver` | 4.3 | 4.4 | 0.83 |
| `MarkovSolver` | 4.3 | 4.5 | 0.80 |
| `BootstrapSolver` | 4.4 | 4.3 | 0.83 |
| `PsoSolver` | 4.1 | 4.3 | 0.83 |
| `AnnealingSolver` | 4.1 | 4.3 | 0.83 |

All of them ignore F. The differences are from centimetres to half a metre: each defines "the centre" in its own way (mean
of the group, smallest sum of distances, top of the mountain, and so on). The solvers that draw random numbers were run with
seed 1 (a starting number that makes the draws repeat). An automated test checks this table against the code.

To redraw the figures: `python3 geocoder-solvers/diagrams/generate.py`.
