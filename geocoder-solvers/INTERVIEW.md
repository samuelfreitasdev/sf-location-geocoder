[Português](INTERVIEW.pt-BR.md)

# Interview summary

To review the day before. Each solver has the idea, when to use it, its weak point and a likely question. Details are in
each solver's document.

## The problem in one sentence

There are several coordinates (latitude and longitude) recorded for the same address, some with normal GPS error and others
completely wrong; we want the most likely place.

## Words you will use

- **Solver:** a method that takes the points and returns a place.
- **Outlier:** a wrong point, very far from the others.
- **Mean:** sum divided by how many. **Median:** the middle value of the sorted list.
- **Robust:** hardly changes when there are outliers.
- **Deterministic:** the same input always gives the same answer. **Stochastic:** uses random draws.
- **Cluster:** points close to one another.
- **Confidence:** a number from 0 to 1 saying how much the solver trusts its answer.

## Why not use the mean?

A single far point drags the mean. In the [shared example](FUNDAMENTALS.md#the-shared-example) it is off by more than 10
metres, while all nine solvers stay inside the group.

## The nine

### GeoMedianSolver

**Idea:** the place where the sum of distances to the points is smallest. It gets there through means where near points
weigh more. **Use:** as a simple baseline that is easy to explain. **Weak:** with two groups it may land between them.
**Question: why does it resist outliers?** Each point pulls the answer with the same strength, near or far; in the mean,
the far one pulls harder. [Details](geocoder-geomedian-solver/README.md)

### RansacSolver

**Idea:** draw a point as a candidate, count how many are near it, keep the most voted and average its voters. **Use:** when
there are many wrong points. **Weak:** depends on choosing the voting distance well.
**Question: why does drawing work?** If half the points are good, the chance that 10 draws in a row are all bad is about 1 in 1000.
[Details](geocoder-ransac-solver/README.md)

### DbscanSolver

**Idea:** gather points with enough neighbours into groups; the rest is noise; answer the mean of the largest group.
**Use:** when there are separate groups, such as two entrances. **Weak:** the neighbourhood radius is delicate, and with very
few points there is no group. **Question: must you say how many groups there are?** No, it finds them.
[Details](geocoder-dbscan-solver/README.md)

### KdeSolver

**Idea:** each point puts a small pile on the map; the piles add up; answer the highest top. **Use:** when the most frequent
place matters. **Weak:** gets slow with many points, and the pile width changes the result.
**Question: what if the pile is too wide?** Groups merge into one hill, and the top may fall between them.
[Details](geocoder-kde-solver/README.md)

### GmmSolver

**Idea:** assume each point is good (near the centre, following a bell curve) or an error (anywhere); compute each one's
chance of being good, correct the centre and repeat. **Use:** when you want speed and a confidence you can interpret.
**Weak:** with a bad first guess it may stick to the wrong group. **Question: what method is this?** EM, short for
"expectation and maximization": estimate the chances, then adjust the values. [Details](geocoder-gmm-solver/README.md)

### MarkovSolver

**Idea:** a random walk that spends more time in places that explain the points better; the answer is the mean of the walk.
**Use:** when you need to say "it is within X metres with 95% chance". **Weak:** does the most calculations.
**Question: how do you know the walk worked?** It runs 4 walks and compares them: if they reach the same region (R-hat below
1.1), trust it. [Details](geocoder-markov-solver/README.md)

### BootstrapSolver

**Idea:** repeat the calculation 200 times, each time on points drawn with repeats allowed; how much the answers vary
measures the doubt. **Use:** to get an error margin in a simple way. **Weak:** with few points the margin is not reliable.
**Question: what does the 95% radius mean?** 95% of the repetitions fell within that distance of the answer.
[Details](geocoder-bootstrap-solver/README.md)

### PsoSolver

**Idea:** 30 explorers fly over the map, pulled by the best place each has found and by the group's best. **Use:** when the
score of a place is complicated and there is no direct formula. **Weak:** no guarantee of finding the best, and several
numbers to tune. **Question: what keeps them from all going to the same place too early?** Momentum and random draws keep
them exploring, but without guarantee. [Details](geocoder-pso-solver/README.md)

### AnnealingSolver

**Idea:** an explorer that at first accepts getting worse, less and less as the "temperature" falls. **Use:** when several
"almost good" places would trap a search that only improves. **Weak:** depends on how fast it cools.
**Question: why accept getting worse?** To be able to leave a good place and reach a better one.
[Details](geocoder-annealing-solver/README.md)

## General questions

**Which would you choose?** It depends on the question: simplicity, `GeoMedianSolver`; error margin, `MarkovSolver` or
`BootstrapSolver`; separate groups, `DbscanSolver`.

**How did you compare the methods?** With test cases where the right place is known, measuring the error in metres. See
[the evaluation](../docs/evaluation.md). The cases are generated by the project; they are not real deliveries.

**Why do the examples not use only bell-curve noise?** Because real GPS errors are not that well behaved: a few readings are
very far off (heavy tails), and the whole cloud can be pulled to one side (bias), for instance between tall buildings. The
30 examples include both. Bias is the sobering one: no solver can fix it from the points alone, so the expected error
includes it. See [the evaluation](../docs/evaluation.md#why-the-examples-are-not-only-bell-curves).

**What does O(n²) mean?** That doubling the number of points makes the work about 4 times larger.
