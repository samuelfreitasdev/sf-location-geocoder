**English** | [Português](architecture.pt-BR.md)

# Architecture

The service follows the [hexagonal architecture](https://jmgarridopaz.github.io/content/articles.html): the domain
knows no framework and talks to the world through *ports* implemented by adapters.

```
            ┌────────────────────── geocoder-app (Spring Boot) ──────────────────────┐
 HTTP/WS ──▶│ controllers · AppSocketHandler · Camel routes · scheduler · @Configuration│
            └───────────────┬───────────────────────────────┬────────────────────────┘
                            │ uses                          │ implements ports
                   ┌────────▼────────┐               ┌──────▼───────────────┐
                   │  geocoder-core  │◀──ports───────│  geocoder-repository │ (jOOQ/R2DBC)
                   │  domain + SPI   │               └──────────────────────┘
                   └────────▲────────┘
                            │ `Solver` SPI (ServiceLoader)
                   ┌────────┴──────────────────┐
                   │ geocoder-solvers:*-solver │
                   └───────────────────────────┘
```

## Words used in this document

Read this before the rest.

| Word | What it means |
|---|---|
| **Domain** | the part of the code with the rules of the subject (places, coordinates, solutions), with nothing about database or web |
| **Framework** | a ready-made library giving the program its structure, such as Spring Boot |
| **Port** | an interface: the list of what the domain needs, without saying how |
| **Adapter** | the code that fulfils a port with a concrete technology |
| **Hexagonal architecture** | organising code so the domain talks to the rest only through ports |
| **SPI** | the interface a new module implements to plug into the system |
| **ServiceLoader** | a Java feature that finds those implementations by itself |
| **Coroutine** | a light task that can pause while waiting, without blocking the program |
| **Queue and topic** | queue: each message is handled by one only; topic: everyone receives it |
| **Scheduler** | a clock that triggers tasks at intervals |
| **Migration** | a file that changes the database structure, applied only once |

## Modules

| Module | Role |
|---|---|
| `geocoder-core` | Pure domain (Kotlin + coroutines): models, ports, `SolverService`, `SolverManager`, `Solver` SPI, evaluation and recommendation. **Never** imports Spring, Camel, jOOQ, Hazelcast or Jackson. |
| `geocoder-repository` | Persistence adapters (jOOQ over PostgreSQL) implementing the ports. Flyway migrations, applied when the application starts (`spring.flyway.enabled=false` turns that off). |
| `geocoder-solvers/*` | One module per algorithm; see [the solvers](../geocoder-solvers/README.md). |
| `geocoder-app` | Spring Boot 4 (WebFlux): REST controllers, WebSocket, Camel routes, Hazelcast, scheduler, sample seeder. |
| `geocoder-webcli` | Vue 3 SPA (Vite, Tailwind, daisyUI, Leaflet). Its build is copied into the app's `public/`. |

## geocoder-core

- `domain/model/Domain.kt`: `Coordinate`, `SuggestedCoordinate`, `GeocoderProblem`, `GeocoderSolution`,
  `SolverMetrics`, `SolverSolution`, `SolverStatus` (`ENQUEUED`, `RUNNING`, `TERMINATED`, `NOT_SOLVED`).
- `domain/ports/*`: persistence (`GeocoderProblemPort`, `GeocoderRequestPort`, `GeocoderSolutionPort`) and events
  (`SolverEventsPort`, `BroadcastPort`).
- `solver/SolverService`: use cases (enqueue, terminate, clean, query). `solver/SolverManager`: runs the solver in a
  coroutine, emits `SolutionRequestCommand` and handles cancellation.
- `solver/spi/Solver`: abstract class; filters empty and repeated solutions.
- `evaluation/*`: `ProblemClassifier` (shape of the points), `SolverEvaluator` (error against the truth) and
  `SolverRecommender`. See [evaluation](evaluation.md).

## Flow of a solve

```
POST /api/solver/{id}/solve/{solver}
   └▶ SolverService.enqueueSolverRequest ─ persists (ENQUEUED)
        └▶ SolverEventsPort ─ RequestSolverCommand on the Hazelcast queue (Camel)
             └▶ AsyncPipeSolver ─ SolverManager.solve ─ Solver.solve (coroutine)
                  └▶ SolutionRequestCommand (RUNNING … TERMINATED)
                       └▶ AsyncPipeRest.update ─ persists ─ broadcast
                            └▶ WebSocket /ws/solution-state/{problemId}
```

- **Cancellation:** `/terminate` and `/clean` publish `CancelSolverCommand` on a Hazelcast topic; `SolverManager` keeps
  a list (`blackListedKeys`) to cancel requests that are still `ENQUEUED`.
- **Recovery:** every 5 minutes a scheduler (ShedLock over Hazelcast) closes abandoned requests: old `RUNNING` ones become `TERMINATED`, old `ENQUEUED` ones `NOT_SOLVED`.
- **Cluster:** queues and topics are Hazelcast. By default the member only listens on the loopback interface
  (`127.0.0.1`) and does not look for others, so each instance works alone. To have several instances share the load,
  give `spring.hazelcast.config` a file with a network for them, reachable only by those instances, as
  [docker/hazelcast-cluster.yaml](../docker/hazelcast-cluster.yaml) does for the cluster in `compose.yaml`.

## Persistence

Tables: `geocoder_problem` (points as JSON), `geocoder_solver_request`, `geocoder_solution_request`,
`geocoder_solution`. Migrations in `geocoder-repository/src/main/resources/db/specific/{postgres,h2}/`
(`V<N>__description.sql`, never edit an applied one). jOOQ classes are generated by the build (`generateJooq`, needs a
Postgres with the migrations applied).

## Frontend

Vue 3 + vue-router; Leaflet maps; daisyUI components; ApexCharts; a small i18n of its own (English by default,
Portuguese optional, stored in `localStorage`). Pages: problem list, editor, solver page (map, result, comparison) and
evaluation. Requests use `useFetch` (VueUse) with the types of `src/api/generated/api.d.ts`, generated from OpenAPI.
Address search uses OpenStreetMap's Nominatim, with no fixed country.

## Sample data

With the `dev` profile, `SampleDataSeeder` creates 30 synthetic problems (the truth is in the name) and anonymized real
problems from `sample/locations/locations.csv`. It is idempotent by name. It is off in production.
