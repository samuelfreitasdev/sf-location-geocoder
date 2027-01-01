**English** | [Português](README.pt-BR.md)

# Smart Geocoder Inference Engine

[![CI](https://github.com/samuelfreitasdev/sf-location-geocoder/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/samuelfreitasdev/sf-location-geocoder/actions/workflows/ci.yml)

Estimate where a place really is from a history of noisy coordinates. Kotlin + Spring Boot (WebFlux) + Apache Camel +
jOOQ, with a Vue 3 web client.

![Solving a problem and comparing the solvers](docs/images/solve-all.gif)

## Words used in this document

You do not need to know the field to read what follows.

| Word | What it means |
|---|---|
| **Coordinate** | a point on the map, given by latitude (north-south) and longitude (east-west) |
| **Geocoding** | turning a written address into a coordinate |
| **Solver** | a method that receives several coordinates of a place and returns the most likely one |
| **Noise** | the ordinary GPS error, which spreads points around the place |
| **Outlier** | a very wrong point, far from the others |
| **API** | the door through which other programs talk to the service |
| **WebSocket** | a connection kept open so the server can report news at once |

## What is it?

Given a set of historical coordinates for the same place, a *solver* estimates the most accurate coordinate, usually
more accurate than any single point of the original data.

A common use case is when a deliverer has to deliver something in a huge place such as a shopping mall or a university
campus. Using the common Geocoding APIs to convert the address to coordinates, the result is not accurate enough to
deliver the product in the right place. To overcome that problem, this project uses the history of coordinates from
previous events (GPS of past deliveries, geocoder answers, customer pins) to determine an accurate coordinate.

## Articles

- [Estimating Location from Noisy GPS Coordinates](https://medium.com/@fresamuel/estimating-location-from-noisy-gps-coordinates-61ab94f1a281): the problem and the nine methods that solve it.
- [Hexagonal Architecture in Kotlin: Pluggable Algorithms Behind a Pure Domain](https://medium.com/@fresamuel/hexagonal-architecture-in-kotlin-pluggable-algorithms-behind-a-pure-domain-bc4a704a5e4d): how the service is built so that a method can be added without changing the domain.

## Features

- **Nine solvers** that run side by side on the same problem and are compared on a map and in a table or chart.
- **Evaluation**: every solver is run on synthetic examples with a known true location, and the mean, median and
worst error are reported, overall and per kind of problem.
- **Automatic suggestion**: the kind of problem is detected from the shape of its points and the solver page suggests
the solver that did best on that kind.
- **Live updates** over WebSocket while a solver runs, with cancel and clean.
- **Address search** worldwide (OpenStreetMap Nominatim) to place or check points on the map.
- **Example problems** in New York, Fortaleza, São Paulo and England, created at startup in the `dev` profile.
- English (default) and Portuguese interface, light and dark themes, responsive down to a phone.

## Solvers

Each solver has its own documentation with the idea, the formulas, advantages, disadvantages and limitations.

| Solver | How it works | Docs |
|---|---|---|
| `GmmSolver` | Finds which points are good and averages them | [read more](geocoder-solvers/geocoder-gmm-solver/README.md) |
| `RansacSolver` | Elects the point with most neighbours and averages them | [read more](geocoder-solvers/geocoder-ransac-solver/README.md) |
| `GeoMedianSolver` | Point with the smallest sum of distances to all | [read more](geocoder-solvers/geocoder-geomedian-solver/README.md) |
| `BootstrapSolver` | Redoes the calculation on 200 draws of the points; reports an uncertainty radius (uses random draws) | [read more](geocoder-solvers/geocoder-bootstrap-solver/README.md) |
| `PsoSolver` | 30 "explorers" sharing information (uses random draws) | [read more](geocoder-solvers/geocoder-pso-solver/README.md) |
| `AnnealingSolver` | One explorer that accepts getting worse less and less (uses random draws) | [read more](geocoder-solvers/geocoder-annealing-solver/README.md) |
| `DbscanSolver` | Middle of the largest bunch of points | [read more](geocoder-solvers/geocoder-dbscan-solver/README.md) |
| `MarkovSolver` | Random walk that visits likely places more often; reports a 95% radius | [read more](geocoder-solvers/geocoder-markov-solver/README.md) |
| `KdeSolver` | Highest top of a "mountain" made by the points | [read more](geocoder-solvers/geocoder-kde-solver/README.md) |

How to choose between them, and how to add a new one: [geocoder-solvers/README.md](geocoder-solvers/README.md).

## Screenshots

The problem list: search, run, copy, edit and delete.

![Problems list](docs/images/1-problems.png)

The editor: click the map or search an address to add points.

![Problem editor](docs/images/2-problem-editor.png)

A problem ready to be solved: pick a solver (the suggested one comes selected) or run them all.

![Problem solver](docs/images/3-solver.png)

After "Run all": every estimate on the map, the consensus, and the comparison table with confidence, radius and
distance to the consensus.

![Solver comparison](docs/images/4-solver-comparison.png)

The evaluation of the solvers against known truth, overall and per kind of problem.

![Evaluation](docs/images/5-evaluation.png)

Responsive, with a dark theme:

| Phone: solver | Phone: list | Dark theme |
|---|---|---|
| <img src="docs/images/6-mobile-solver.png" width="220"> | <img src="docs/images/7-mobile-problems.png" width="220"> | <img src="docs/images/8-solver-dark.png" width="420"> |

## Usage

### Run every solver and compare

![Run all solvers](docs/images/solve-all.gif)

### Evaluate the solvers

![Evaluation](docs/images/evaluation.gif)

### Search an address while editing

![Address search](docs/images/address-search.gif)

## How to run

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

### Run as a cluster

Two instances that share the queue of runs through Hazelcast, on http://localhost:8081 and http://localhost:8082:

```shell
docker compose up -d db
./gradlew :geocoder-app:bootJar                      # builds the jar (the application creates its tables at startup)
docker compose --profile cluster up -d --build
```

The members find each other by name ([docker/hazelcast-cluster.yaml](docker/hazelcast-cluster.yaml)) and use port 5701
only inside the compose network. Do not publish it: they do not authenticate each other. Run
`docker compose --profile cluster down` to stop everything. To add an instance, add a service to `compose.yaml` and its
name to the member list.

### Use the API

```shell
# list the solvers
curl localhost:8080/api/solver/solver-names

# create a problem
curl -X POST localhost:8080/api/problems -H 'Content-Type: application/json' \
-d '{"id":0,"name":"Mall entrance","points":[{"lat":-3.7373,"lng":-38.6169},{"lat":-3.7374,"lng":-38.6170},{"lat":-3.7372,"lng":-38.6168},{"lat":-3.7380,"lng":-38.6200}]}'

# solve it (replace 1 by the id returned) and read the result
curl -X POST localhost:8080/api/solver/1/solve/GmmSolver
curl localhost:8080/api/solver/1/solution

# which solver is best for this problem?
curl localhost:8080/api/problems/1/recommendation
```

The full reference is in [docs/api.md](docs/api.md).

## Project modules

The project uses a [hexagonal architecture](https://jmgarridopaz.github.io/content/articles.html):

- `geocoder-core`: domain with the main business logic (no Spring, Camel, jOOQ, Hazelcast or Jackson);
- `geocoder-repository`: adapter for relational database persistence using jOOQ;
- `geocoder-solvers`: one module per solver;
- `geocoder-webcli`: web client (SPA) using Vue 3, built and served by `geocoder-app`;
- `geocoder-app`: web server application using Spring Boot.

## Documentation

Every document is available in English and Portuguese (`*.pt-BR.md`):

- [Architecture](docs/architecture.md): modules, ports, the flow of a solve, persistence;
- [API](docs/api.md): endpoints, payloads, WebSocket;
- [Evaluation and suggestion](docs/evaluation.md): how solvers are scored and how the suggestion is made;
- [Development](docs/development.md): running, tests, coverage floor, API contract, CI;
- [Solvers](geocoder-solvers/README.md): comparison and one document per algorithm.

## Contributing

Contributions are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md), the [Code of Conduct](CODE_OF_CONDUCT.md) and the
[Security Policy](SECURITY.md). Changes are listed in [CHANGELOG.md](CHANGELOG.md).

## License

Released under the [MIT License](LICENSE).

## Development

```shell
./gradlew spotlessApply   # format (ktlint)
./gradlew build           # compile, test (integration tests need the database above), coverage floor
```

- Coverage is measured with JaCoCo; `build` fails when a module drops below its floor.
- The REST contract is guarded by `ApiContractTest` (backend) and `contract.test.ts` (web client).
- To add a solver, see [geocoder-solvers/README.md](geocoder-solvers/README.md#adding-a-solver).
