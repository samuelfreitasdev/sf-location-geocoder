**English** | [Português](api.pt-BR.md)

# REST API

Base URL: `http://localhost:8080`. Full, interactive contract: `/swagger-ui.html`; specification at `/v3/api-docs`
(JSON). The frontend TypeScript client is generated from it (`npm run generate-ts-api`).

## Words used in this document

Read this before the tables.

| Word | What it means |
|---|---|
| **REST API** | the set of web addresses other programs call to use the service |
| **Route** | the address of an operation, such as `/api/problems` |
| **GET, POST, PUT, DELETE** | the kind of request: read, create or run, change, delete |
| **`{id}`** | a blank to fill in, here with the problem number |
| **JSON** | a text format for exchanging data, with `"name": value` pairs |
| **200, 201, 404** | response codes: it worked, created, not found |
| **Problem** | a place and the list of coordinates recorded for it |
| **Solver** | a method that computes the most likely coordinate |
| **Enqueue** | put in a queue to be done when its turn comes |

## Problems

| Method | Path | Description |
|---|---|---|
| GET | `/api/problems?page=0&size=25&q=` | Paged list of summaries; `q` filters by name prefix. A negative `page` or a `size` below 1 answers 400; `size` above 100 is treated as 100 |
| GET | `/api/problems/{id}` | One problem with its points |
| POST | `/api/problems` | Create (201). Here, on update and on copy, an empty name, a name over 100 characters, no points or a point outside latitude ±90 / longitude ±180 answers 400 |
| PUT | `/api/problems/{id}/update` | Update (404 when the problem does not exist) |
| POST | `/api/problems/{id}/copy` | Create a new problem from the body, as a copy of `{id}`; returns it (201), or 404 when `{id}` does not exist |
| DELETE | `/api/problems/{id}` | Delete (and its runs) |
| GET | `/api/problems/{id}/recommendation` | Solver suggested for the shape of the points |

```json
// POST /api/problems
{ "id": 0, "name": "Shopping Center Norte", "points": [ { "lat": -23.5163, "lng": -46.6171 }, { "lat": -23.5160, "lng": -46.6168 } ] }
```

`GeocoderSummary` (list item): `id`, `name`, `nLocations`, `numEnqueuedRequests`, `numRunningRequests`,
`numTerminatedRequests`, `numNotSolvedRequests`, `numSolverRequests`.

## Solvers

| Method | Path | Description |
|---|---|---|
| GET | `/api/solver/solver-names` | Names of the available solvers |
| POST | `/api/solver/{id}/solve/{solverName}` | Enqueue a run; returns the `SolverStatus` |
| POST | `/api/solver/{id}/terminate` | Stop every queued or running solver of the problem |
| POST | `/api/solver/{id}/clean` | Stop them and clear the result of every solver |
| GET | `/api/solver/{id}/solution` | Current solution (`solution`, `status`, `solverKey`); 404 when there is none |

```json
// GET /api/solver/48/solution
{ "solution": { "problem": { "...": "..." },
                "suggestedCoordinate": { "lat": 40.748412, "lng": -73.985691 },
                "metrics": { "confidence": 0.79, "radius95Meters": 8.29, "inliers": 48, "totalPoints": 60, "durationMs": 87 } },
  "status": "TERMINATED" }
```

States: `ENQUEUED → RUNNING → TERMINATED`, or `NOT_SOLVED`. `metrics` fields may be null: not every solver produces all
of them (`radius95Meters` only comes from `MarkovSolver` and `BootstrapSolver`).

## History and comparison

| Method | Path | Description |
|---|---|---|
| GET | `/api/solver-history/{problemId}/comparison` | Latest solution of **each** solver (coordinate, metrics, state, `updatedAt`) |
| GET | `/api/solver-history/{problemId}/solutions` | Coordinate of the current solution |
| GET | `/api/solver-history/{problemId}/requests/{solverName}` | Runs of the solver for the problem |

## Evaluation

| Method | Path | Description |
|---|---|---|
| GET | `/api/evaluation[?refresh=true]` | Error of each solver on the examples with a known truth, overall and per kind. Cached in memory; `refresh=true` recomputes |

See [evaluation](evaluation.md).

## WebSocket

`ws://host/ws/solution-state/{problemId}`: sends `{ "solution": ..., "status": ... }` on every state change of the
problem's runs (the solver page uses it for live updates).

## Operations

- Actuator: `/actuator/health`, `/actuator/info` and the other `/actuator/*` endpoints.
- Paths outside `/api`, `/ws` and `/actuator` that accept HTML return `index.html` (SPA routes).

## Compatibility

JSON uses the Kotlin field names (`nLocations`, not `nlocations`). A contract change must regenerate the frontend's
`api.d.ts`.
