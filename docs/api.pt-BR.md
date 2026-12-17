[English](api.md) | **Português**

# API REST

Base: `http://localhost:8080`. Contrato completo e interativo: `/swagger-ui.html`; especificação em `/v3/api-docs`
(JSON). O cliente TypeScript do frontend é gerado dela (`npm run generate-ts-api`).

## Problemas

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/problems?page=0&size=25&q=` | Lista paginada de resumos; `q` filtra pelo prefixo do nome |
| GET | `/api/problems/{id}` | Um problema com seus pontos |
| POST | `/api/problems` | Cria (201) |
| PUT | `/api/problems/{id}/update` | Atualiza |
| POST | `/api/problems/{id}/copy` | Copia |
| DELETE | `/api/problems/{id}` | Remove (e suas execuções) |
| GET | `/api/problems/{id}/recommendation` | Solver sugerido para o formato dos pontos |

```json
// POST /api/problems
{ "id": 0, "name": "Shopping Center Norte", "points": [ { "lat": -23.5163, "lng": -46.6171 }, { "lat": -23.5160, "lng": -46.6168 } ] }
```

`GeocoderSummary` (item da lista): `id`, `name`, `nLocations`, `numEnqueuedRequests`, `numRunningRequests`,
`numTerminatedRequests`, `numNotSolvedRequests`, `numSolverRequests`.

## Solvers

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/solver/solver-names` | Nomes dos solvers disponíveis |
| POST | `/api/solver/{id}/solve/{solverName}` | Enfileira uma execução; devolve o `SolverStatus` |
| POST | `/api/solver/{id}/terminate` | Interrompe a execução corrente |
| POST | `/api/solver/{id}/clean` | Interrompe e limpa a solução corrente |
| GET | `/api/solver/{id}/solution` | Solução corrente (`solution`, `status`, `solverKey`); 404 se não houver |

```json
// GET /api/solver/48/solution
{ "solution": { "problem": { "...": "..." },
                "suggestedCoordinate": { "lat": 40.748412, "lng": -73.985691 },
                "metrics": { "confidence": 0.79, "radius95Meters": 8.29, "inliers": 48, "totalPoints": 60, "durationMs": 87 } },
  "status": "TERMINATED" }
```

Estados: `ENQUEUED → RUNNING → TERMINATED`, ou `NOT_SOLVED`. `metrics` pode ter campos nulos: nem todo solver produz
todos (`radius95Meters` só o `MarkovSolver` e o `BootstrapSolver`).

## Histórico e comparação

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/solver-history/{problemId}/comparison` | Última solução de **cada** solver (coordenada, métricas, estado, `updatedAt`) |
| GET | `/api/solver-history/{problemId}/solutions` | Coordenada da solução corrente |
| GET | `/api/solver-history/{problemId}/requests/{solverName}` | Execuções do solver para o problema |

## Avaliação

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/evaluation[?refresh=true]` | Erro de cada solver nos exemplos com verdade conhecida, no geral e por tipo. O resultado fica em memória; `refresh=true` recalcula |

Ver [a avaliação](evaluation.pt-BR.md).

## WebSocket

`ws://host/ws/solution-state/{problemId}`: envia `{ "solution": ..., "status": ... }` a cada mudança de estado das
execuções do problema (usado pela página do solver para o acompanhamento ao vivo).

## Operação

- Actuator: `/actuator/health`, `/actuator/info` e demais `/actuator/*`.
- Rotas fora de `/api`, `/ws` e `/actuator` que aceitam HTML devolvem o `index.html` (rotas do SPA).

## Compatibilidade

O JSON usa os nomes de campo do Kotlin (`nLocations`, não `nlocations`). Mudanças no contrato devem regenerar o
`api.d.ts` do frontend.
