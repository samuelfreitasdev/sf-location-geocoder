**English** | [Português](CHANGELOG.pt-BR.md)

# Changelog

All notable changes to this project are documented here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org).

## [Unreleased]

## [1.0.0] - 2026-12-11

First stable release: the API, the solvers and the web client are considered stable from here on.

From here on releases are cut automatically from Conventional Commits; see the GitHub Releases page for notes.

## [0.1.0-beta] - 2026-12-11

First public beta.

### Added

- Six solvers (Markov chains and others) that run side by side and are compared on a map, table and chart.
- Evaluation endpoint (`/api/evaluation`) that scores every solver on the sample problems.
- Vue 3 web client served by the API, with live solution state over WebSocket.
- Sample data seeder (profile `dev`) and an API contract test shared with the web client.
- JaCoCo coverage floors per module and CI with CodeQL.

### Changed

- Spring Boot 4.2, Kotlin 2.5, Gradle 9.9, Vite 8, Tailwind 4 and daisyUI 5.
