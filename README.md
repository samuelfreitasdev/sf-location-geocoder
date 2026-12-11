# Smart Geocoder Inference Engine

Kotlin + Spring Boot (WebFlux) + Apache Camel + jOOQ, with a Vue 3 web client.

## What is?

Given a set of historical coordinates for the same place, a *solver* estimates the most accurate coordinate, usually
more accurate than any single point of the original data.

A common use case is when a deliverer has to deliver something in a huge place such as a shopping mall or a university
campus. Using the common Geocoding APIs to convert the address to coordinates, the result is not accurate enough to
deliver the product in the right place. To overcome that problem, this project uses the history of coordinates from
previous events to determine an accurate coordinate.

### Features

* Six solvers that can run side by side on the same problem and be compared on a map and in a table;
* **Evaluation** (`/evaluation`): every solver is run on synthetic examples with a known true location, and the mean,
  median and worst error are reported, overall and per kind of problem (few points, two entrances, outliers, elongated,
  noisy, clean);
* **Automatic suggestion**: the kind of problem is detected from the shape of its points and the solver page suggests
  the solver that did best on that kind (`GET /api/problems/{id}/recommendation`);
* Example problems in New York, Fortaleza, São Paulo and England created at startup in the `dev` profile;
* Address search worldwide (OpenStreetMap Nominatim), Portuguese and English interface, light and dark themes.

### Project Modules

The project uses a [hexagonal architecture](https://jmgarridopaz.github.io/content/articles.html) and was broken into
the following modules:

* geocoder-core: domain modules with main business logic (no Spring, Camel, jOOQ, Hazelcast or Jackson);
* geocoder-repository: adapter module for relational database persistence using jOOQ;
* geocoder-solvers: modules containing several solvers;
* geocoder-webcli: webclient app (SPA) using Vue 3, built and served by `geocoder-app`;
* geocoder-app: webserver application using Spring Boot.

The `geocoder-solvers` module contains several submodules that use different solver strategies. They are:

* geocoder-markov-solver: Bayesian model sampled with Metropolis-Hastings (Markov chains), with a credible radius;
* geocoder-kde-solver: mode of a Gaussian kernel density estimate (mean-shift);
* geocoder-geomedian-solver: geometric median (Weiszfeld), a robust baseline;
* geocoder-dbscan-solver: centroid of the largest density cluster (DBSCAN);
* geocoder-gmm-solver: EM fit of a Gaussian plus a uniform background of wrong geocodings;
* geocoder-ransac-solver: consensus search with inlier refinement (RANSAC).

A solver based on the Gravitational Search Algorithm is an idea, not a module yet.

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

The toolchain is JDK 21 (see `mise.toml`: `mise install`) and Docker. You need a PostgreSQL database; the compose file
starts one:

```shell
docker compose up -d db
```

Then run the application (API and web client) on http://localhost:8080:

```shell
./gradlew :geocoder-app:bootRun
```

`bootRun` uses the `dev` profile, which creates the example problems at startup. A deployed instance (jar or
container) does not: set `GEOCODER_SAMPLE_DATA_ENABLED=true` to ask for them. Swagger UI is at `/swagger-ui.html`.

### Development

```shell
./gradlew spotlessApply   # format (ktlint)
./gradlew build           # compile, test (integration tests use Testcontainers, so Docker is needed), coverage floor
```

* Coverage is measured with JaCoCo; `build` fails when a module drops below its floor (`buildSrc`, `geocoder.base`).
  Reports are in `<module>/build/reports/jacoco/test/html`.
* The REST contract is guarded by `ApiContractTest` (backend) and `contract.test.ts` (web client), which keep
  `geocoder-webcli/src/api/contract.json` and the generated `api.d.ts` in sync with the API. After an intended API
  change, see the comment in `ApiContractTest`.
* To add a solver: create a module under `geocoder-solvers/` (copy an existing one), extend
  `br.com.sf.geocoder.core.solver.spi.Solver`, list the class in `META-INF/services/br.com.sf.geocoder.core.solver.spi.Solver`,
  add the module to `settings.gradle.kts` and as an `implementation` of `geocoder-app`. It then shows up in the
  evaluation automatically.
