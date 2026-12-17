# Arquitetura

## Visão hexagonal

```
            ┌────────────────────── geocoder-app (Spring Boot) ──────────────────────┐
 HTTP/WS ──▶│ controllers · AppSocketHandler · rotas Camel · scheduler · @Configuration│
            └───────────────┬───────────────────────────────┬────────────────────────┘
                            │ usa                           │ implementa ports
                   ┌────────▼────────┐               ┌──────▼───────────────┐
                   │  geocoder-core  │◀──ports───────│  geocoder-repository │ (jOOQ/R2DBC)
                   │ domínio + SPI   │               └──────────────────────┘
                   └────────▲────────┘
                            │ SPI `Solver` (ServiceLoader)
                   ┌────────┴──────────────────┐
                   │ geocoder-solvers:*-solver │
                   └───────────────────────────┘
```

## geocoder-core

- `domain/model/Domain.kt`: `Coordinate`, `SuggestedCoordinate`, `GeocoderProblem`, `GeocoderRequest`,
  `GeocoderSolution`, `GeocoderSolutionRequest`, `GeocoderSummary`, enum `SolverStatus`
  (`ENQUEUED, NOT_SOLVED, RUNNING, TERMINATED`).
- `domain/messages/Command.kt`: comandos trafegados entre nós/rotas (`RequestSolverCommand`, `CancelSolverCommand`,
  `SolutionRequestCommand`, `SolutionCommand`).
- `domain/ports/repo/*`: `GeocoderProblemPort`, `GeocoderRequestPort`, `GeocoderSolutionPort` (persistência).
- `domain/ports/events/*`: `SolverEventsPort` (enfileirar/cancelar), `BroadcastPort`.
- `domain/repository/SolverRepository.kt`: fachada de leitura/escrita usada pelo `SolverService`.
- `solver/SolverService.kt`: casos de uso (enfileirar, terminar, limpar, consultar status).
- `solver/SolverManager.kt`: executa solvers em coroutines (`SupervisorJob` + `Dispatchers.Default`), controla
  cancelamento (`UserCancellationException`) e chaves em blacklist. Retorna `Flow<SolutionRequestCommand>`.
- `solver/spi/Solver.kt`: classe abstrata; `solve()` filtra soluções vazias e repete-coordenadas
  (`distinctUntilChangedBy`). Subclasses implementam `solveFlow`.
- `serialization/Serde.kt`: abstração de serialização (implementada em `geocoder-app/config/SerdeConfig.kt`).

## geocoder-app

- `controller/`: `ProblemController` (CRUD de problemas), `SolverController` (`/api/solver/...`),
  `SolverHistoryController`.
- `adapter/handler/AppSocketHandler`: WebSocket `/ws/solution-state/{problemId}` (SharedFlow filtrado por problema).
- `config/config/**`: ligações Camel. `AsyncPipe*` expõem `Publisher`s que as rotas (`Camel*Events`) encadeiam;
  `SplitStreamProcessorTo` divide streams.
- `config/hz/*Serializer`: serializers Hazelcast para os comandos.
- `application.yml`: URIs das rotas Camel (`direct://` local e `hazelcast-queue/topic://` distribuído),
  `solver.termination.time-limit: 5m`, actuator, springdoc. `hazelcast.yaml`: cluster.
- `scheduler/SolverRequestScheduler`: reativa requests abandonados (ShedLock sobre Hazelcast).

## geocoder-repository

Adapters jOOQ (`GeocoderProblemJooqAdapter`, `GeocoderRequestJooqAdapter`, `GeocoderSolutionJooqAdapter`).
Tabelas: `geocoder_problem` (points JSON), `geocoder_solver_request`, `geocoder_solution_request`,
`geocoder_solution`. Migrations em `src/main/resources/db/specific/{postgres,h2}`. Código jOOQ é gerado em `build/`
(não versionado).

## Solvers

Seis módulos em `geocoder-solvers/*`, cada um com README (teoria, fórmulas, vantagens, limitações); índice e guia de
escolha em `geocoder-solvers/README.md`. Todos projetam lat/lng para metros num plano local. `MarkovSolver` é
estocástico (aceita `seed` nos testes); os demais são determinísticos.

## Avaliação e sugestão

`core/evaluation`: `ProblemClassifier` (tipo pelo formato dos pontos), `SolverEvaluator` (erro haversine contra a
verdade), `SolverRecommender`. `app`: `EvaluationService` (cache em memória) e `EvaluationController`
(`/api/evaluation`, `/api/problems/{id}/recommendation`). Detalhes em `docs/evaluation.md`.

## Frontend (geocoder-webcli)

Vue 3 + vue-router (sem Pinia); mapas com Leaflet; tabelas/forms com DaisyUI; i18n próprio (pt/en). Views: `GeocoderProblems` (lista, editor,
formulário com mapa de pontos) e `GeocoderSolver` (painel + mapa, recebe updates via WebSocket). Chamadas via `useFetch` (VueUse) com tipos de
`src/api/generated/api.d.ts`.

## Dados de exemplo

`sample/locations/*.csv` — conjuntos de coordenadas para importar/testar problemas.
