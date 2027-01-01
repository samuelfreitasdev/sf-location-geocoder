**English** | [Português](development.pt-BR.md)

# Development

## Words used in this document

Read this before the commands.

| Word | What it means |
|---|---|
| **JDK** | the kit to compile and run Java and Kotlin programs |
| **Docker** | runs programs in isolated boxes (containers), such as the database |
| **Gradle** | the tool that compiles, tests and packages the project (`./gradlew`) |
| **Backend and frontend** | the server, and the part running in the browser |
| **Profile** | a set of settings, such as `dev` for development |
| **Integration test** | a test using real parts, such as a real database |
| **Coverage** | the percentage of code lines the tests run |
| **Lint and formatting** | checking code style and tidying it |
| **CI** | a server that builds and tests every change automatically |
| **Release** | publishing a numbered version |

## Tools

JDK 21 (`mise.toml`; `mise install`) and Docker. The Gradle plugin downloads the frontend's Node.

## Running

```shell
docker compose up -d db                  # local PostgreSQL
./gradlew :geocoder-app:bootRun          # API + SPA on http://localhost:8080 (dev profile: creates the samples)
```

Another port: `SERVER_PORT=8081 ./gradlew :geocoder-app:bootRun`. Frontend with hot reload:
`cd geocoder-webcli && npm run dev` (port 3000; `API_TARGET=http://localhost:8081` points to another backend).

## Profiles and properties

| Item | Effect |
|---|---|
| `dev` profile (default of `bootRun`) | enables `SampleDataSeeder` |
| `GEOCODER_SAMPLE_DATA_ENABLED` | `true`/`false` overrides the profile |
| `SERVER_PORT` | HTTP port |
| `solver.termination.time-limit` | maximum run time of a solver (default 5 min) |

## Tests

```shell
./gradlew :geocoder-core:test       # domain, fast, no infrastructure
./gradlew build                     # everything: compile, test, coverage, frontend build
cd geocoder-webcli && npm test      # utilities, i18n and contract (vitest)
```

The `geocoder-app` integration tests use the PostgreSQL on `localhost:5432`: start it with `docker compose up -d db`.

**Coverage:** JaCoCo runs after the tests and `check` fails when a module drops below its line floor
(`buildSrc/.../geocoder.base.gradle.kts`, `coverageFloor`: core 45%, app 80%, solvers 95%). Floors only go up.
Reports in `<module>/build/reports/jacoco/test/html`.

**API contract:** `ApiContractTest` compares `/v3/api-docs` with `geocoder-webcli/src/api/contract.json`, and
`contract.test.ts` compares that file with the generated `api.d.ts`. To accept an intended change:

```shell
UPDATE_API_CONTRACT=true ./gradlew :geocoder-app:test --tests '*ApiContractTest'
cd geocoder-webcli && npm run generate-ts-api     # with the backend running; API_DOCS_URL changes the source
```

## Formatting and style

`./gradlew spotlessApply` (ktlint; `.editorconfig`): tabs in Kotlin/Gradle, 2 spaces in YAML. In the frontend,
`npm run lint` and `npm run format`. Log with `KotlinLogging`, never `println`. Dependency versions live in
`gradle/libs.versions.toml`.

## Languages

English is the default and Portuguese is supported:

- **Docs:** `X.md` is English and `X.pt-BR.md` is Portuguese. Update both in the same change.
- **UI:** every visible text goes through `t()` in `geocoder-webcli/src/i18n.ts`, with the key in both `en` and `pt`
  (a test compares them).

## Schema

New migration `V<N>__description.sql` in `geocoder-repository/src/main/resources/db/specific/{postgres,h2}/`, then
`./gradlew :geocoder-repository:generateJooq`. Never edit an applied migration.

## CI and releases

GitHub Actions: `./gradlew spotlessCheck build` (Postgres as a service), upload of test and coverage reports.
The build runs modules in parallel and reuses compiled output (never test results); the job is stopped after 10 minutes.
Dependabot groups updates per ecosystem. Releases are cut from Conventional Commits, see
[CONTRIBUTING](../CONTRIBUTING.md#commit-messages-and-releases).

## Pitfalls

- The `geocoder-app` build depends on the `geocoder-webcli` build; it may fail offline.
- `generateJooq` needs a running Postgres; without it `geocoder-repository` does not compile.
- `ServiceLoader`: forgetting `META-INF/services` hides the solver.
- If the served UI is stale: `./gradlew :geocoder-app:processResources --rerun`.
- `./gradlew spotlessApply` at the root triggers `flywayMigrate` (needs Postgres); use `:module:spotlessApply`.
