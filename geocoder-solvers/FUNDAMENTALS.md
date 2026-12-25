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

## Why not just use the mean, the median or the mode?

These are the three best known ways to turn many values into one. They are useful (the solvers use the ideas behind
them), but **on their own** they fail in ordinary delivery situations. The examples below use invented numbers, in metres,
small enough to check by hand.

- **Mean:** the sum of the values divided by how many there are.
- **Median:** the middle value of the sorted list (see [Median](#median)). With points on a map, one is computed for `x`
  and another for `y`, separately.
- **Mode:** the value that appears most often.

In the straight-line examples, think of deliveries along one street: only `x` matters.

### One wrong point drags the mean away

In the [shared example](#the-shared-example), five measurements are good and F is wrong.

```text
mean of x = (0 + 6 + 2 + 7 + 4 + 60) / 6 = 79 / 6 ≈ 13.2
mean of y = (0 + 2 + 7 + 8 + 4 + 40) / 6 = 61 / 6 ≈ 10.2

x in order: 0, 2, 4, 6, 7, 60   → median = (4 + 6) / 2 = 5
y in order: 0, 2, 4, 7, 8, 40   → median = (4 + 7) / 2 = 5.5
```

The mean lands on `(13.2, 10.2)`, away from all five good measurements. The median, `(5, 5.5)`, sits among them. Here the
median works and the mean does not.

### The mean invents a place between two entrances

A shopping centre has entrance A near `x = 0` and entrance B near `x = 100`. There were three deliveries at A and two at
B: `0, 1, 2, 100, 101`.

```text
mean   = (0 + 1 + 2 + 100 + 101) / 5 = 204 / 5 = 40.8
median = middle value of 0, 1, 2, 100, 101 = 2
```

Nobody delivered near `40.8`: the closest delivery is 38.8 m away. It may be a wall or a place with no access. The median
stays at A, the larger group.

### The median lands in empty space too

**When the groups are tied**, the "middle" is between them. In `0, 1, 100, 101`:

```text
median = (1 + 100) / 2 = 50.5
```

**In two dimensions, even with an odd count.** Three deliveries at `(0, 50)`, `(50, 0)` and `(100, 100)`:

```text
x in order: 0, 50, 100   → median = 50
y in order: 0, 50, 100   → median = 50
```

The answer, `(50, 50)`, takes the `x` of one delivery and the `y` of another. No delivery happened there: the closest one
is 50 m away.

### Coordinates almost never have a mode

GPS almost never repeats exactly the same number. In the shared example the values of `x` are `0, 6, 2, 7, 4, 60`: each
appears once, so there is no mode.

The usual way out is to cut the street into stretches and count the deliveries in each. But then the answer depends on
where the cuts fall. Deliveries at `8, 9, 11, 12, 40, 41, 42`, with 10 m stretches:

| Stretch | Deliveries | Count |
|---|---|--:|
| from 0 to just before 10 | 8, 9 | 2 |
| from 10 to just before 20 | 11, 12 | 2 |
| from 40 to just before 50 | 40, 41, 42 | 3 |

The mode picks the stretch at 40 m, with 3 deliveries. But there are **four** deliveries together near `10`: the cut split
the larger group in half.

### The mode ignores the other places

With 51 deliveries at entrance A and 49 at B, the answer is A, and nothing says B exists. If three more deliveries arrive
at B (51 against 52), the answer jumps 100 m at once.

### None of the three knows which place is right

If the door is at `x = 0`, but the driver usually records the delivery at the car park, near `x = 80`, we get, for
example, `0, 1, 80, 81, 82`:

```text
mean   = (0 + 1 + 80 + 81 + 82) / 5 = 244 / 5 = 48.8
median = 80
mode (counting by 10 m stretches) = near 80, where most deliveries are
```

The mean falls halfway, and the other two point at the car park. The data says where deliveries were **recorded**, not
where they should be. No solver in this project fixes that on its own (see the biased cases in the
[evaluation](../docs/evaluation.md)).

### What the project does instead

| Problem | Idea used | Where | What it still does not solve |
|---|---|---|---|
| the mean is dragged by errors | find the point with the smallest sum of distances (geometric median) | [GeoMedian](geocoder-geomedian-solver/README.md) | with tied groups it may stop between them |
| the mode depends on the cuts | add a "bell" over each point and climb to the highest top, with no stretches | [KDE](geocoder-kde-solver/README.md) | the bell width has to be chosen; it answers one top only |
| several places | split the points into groups and use the largest | [DBSCAN](geocoder-dbscan-solver/README.md) | it answers the largest group only |

None of them knows whether the point can be reached: that would need a map, with streets and entrances.
