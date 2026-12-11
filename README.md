# Smart Geocoder Inference Engine

Sample Application using Kotlin + Spring Boot + Apache Camel + Jooq

## What is?

This is a sample application that uses a markov chains to estimate coordinate among a list where the result has a better
accuracy than the original data.

A common use case is when a deliverer has to deliver something in huge place as a Shopping or a University Campus. Using
the common Geocoding APIs to convert the address to coordinates, the result is not accurate enough to delivery the
product in the right place. To overcome that problem, this project proposes a solver to use a history of coordinates
from previous events to determine an accurate coordinate.

### Project Modules

The project uses a [hexagonal architecture](https://jmgarridopaz.github.io/content/articles.html) and was broken into
the following modules:

* geocoder-core: domain modules with main business logic;
* geocoder-repository: adapter module for relational database persistence using Jooq;
* geocoder-solvers: modules containing several solvers;
* geocoder-webcli: webclient app (SPA) using Vue3;
* geocoder-app: webserver application using Spring Boot.

The `geocoder-solvers` module contains several submodules that uses different solvers strategies implementations. They
are:

* geocoder-markov-solver: Bayesian model sampled with Metropolis-Hastings (Markov chains), with a credible radius;
* geocoder-kde-solver: mode of a Gaussian kernel density estimate (mean-shift);
* geocoder-geomedian-solver: geometric median (Weiszfeld), a robust baseline;
* geocoder-dbscan-solver: centroid of the largest density cluster (DBSCAN);
* geocoder-gmm-solver: EM fit of a Gaussian plus a uniform background of wrong geocodings;
* geocoder-ransac-solver: consensus search with inlier refinement (RANSAC);
* geocoder-gravitational-search: A solver using Gravitational Search Algorithm; **(in development)**

### Screenshots

1. Problems List

![Problems List](docs/images/1-problems.png)

2. Problem Creation or Edition

![Problem Creation or Edition](docs/images/2-problem_create_or_edit.png)

3. Problem Solver

![Problem Solver](docs/images/3-problem_solver.png)

4. Problem Solver Solved

![Problem Solver Solved](docs/images/4-problem_solver_resolved.png)

Solver View

### How to run

To run the project, you need to have a PostgreSQL database running. You can use the compose.yaml to start a docker
container:

```shell

docker-compose -f compose.yaml up

```

After that, you can run the application using the following command:

```shell

./gradlew :build :bootRun

```
