**English** | [Português](CONTRIBUTING.pt-BR.md)

# Contributing

Thanks for your interest in improving the geocoder. Bug reports, ideas, docs and code are all welcome, in English
or Portuguese.

## Ground rules

- Be kind: this project follows the [Code of Conduct](CODE_OF_CONDUCT.md).
- Open an issue before a large change, so the approach can be discussed first.
- Security problems go through [SECURITY.md](SECURITY.md), never a public issue.

## Setting up

Requirements: JDK 21 (the repo uses [mise](https://mise.jdx.dev), see `mise.toml`) and Docker.

```shell
docker compose up -d db          # local PostgreSQL
./gradlew build                  # compile, test, coverage floor, web client
./gradlew :geocoder-app:bootRun  # API + SPA on http://localhost:8080 (profile dev)
```

More detail lives in [docs/](docs/): architecture, API, evaluation and development.

## Making a change

1. Fork the repository and create a branch from `main` (`feature/...`, `fix/...`, `docs/...`).
2. Keep the change focused. Follow the hexagonal rule: `geocoder-core` never imports Spring, Camel, jOOQ,
   Hazelcast or Jackson.
3. Add or update tests. JaCoCo floors are enforced per module and only go up.
4. Run `./gradlew spotlessApply` and then `./gradlew build`. For the web client also run `npm run lint` and
   `npm test` inside `geocoder-webcli`.
5. Changed the REST API on purpose? Update the contract with
   `UPDATE_API_CONTRACT=true ./gradlew :geocoder-app:test --tests '*ApiContractTest'` and `npm run generate-ts-api`.
6. Changed the schema? Add a new Flyway migration for both `postgres` and `h2`; never edit an applied one.
7. Docs and UI texts: update English **and** Portuguese.
8. Open a pull request using the template. CI must be green.

## Adding a solver

Follow [geocoder-solvers/README.md](geocoder-solvers/README.md#adding-a-solver). Include unit tests and the
`META-INF/services` registration.

## Commit messages and releases

This project uses [Conventional Commits](https://www.conventionalcommits.org). PRs are squash merged, so the **PR
title** becomes the commit message and is checked by CI: `type(scope): short imperative summary`.

| Type | Effect on the version |
|---|---|
| `feat` | minor |
| `fix`, `perf` | patch |
| `feat!`, `fix!` or a `BREAKING CHANGE:` footer | major (minor while the version is 0.x) |
| `docs`, `refactor`, `test`, `build`, `ci`, `chore`, `revert` | no release |

After CI passes on `main`, the Release workflow computes the next version from those commits, creates the `vX.Y.Z`
tag and a GitHub Release (with generated notes and the application jar). Nothing to release means nothing happens.
Do not edit the version by hand.

## Style

Kotlin is formatted by ktlint through Spotless (tabs, see `.editorconfig`). Use explicit imports, log through
`kotlin-logging`, and keep I/O non-blocking.

By contributing you agree that your work is released under the [MIT License](LICENSE).
