[English](api.md) | **Português**

# API REST

Base: `http://localhost:8080`. Contrato completo e interativo: `/swagger-ui.html`; especificação em `/v3/api-docs`
(JSON). O cliente TypeScript do frontend é gerado dela (`npm run generate-ts-api`).

## Palavras usadas neste documento

Leia antes das tabelas.

| Palavra | O que significa |
|---|---|
| **API REST** | o conjunto de endereços da web que outros programas chamam para usar o serviço |
| **Rota** | o endereço de uma operação, como `/api/problems` |
| **GET, POST, PUT, DELETE** | o tipo do pedido: ler, criar ou executar, alterar, apagar |
| **`{id}`** | um espaço a preencher, aqui com o número do problema |
| **JSON** | formato de texto para trocar dados, com pares `"nome": valor` |
| **200, 201, 404** | códigos de resposta: deu certo, criado, não encontrado |
| **Problema** | um lugar e a lista de coordenadas anotadas para ele |
| **Solver** | um método que calcula a coordenada mais provável |
| **Enfileirar** | colocar na fila para ser feito quando chegar a vez |

## Problemas

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/problems?page=0&size=25&q=` | Lista paginada de resumos; `q` filtra pelo prefixo do nome. `page` negativa ou `size` menor que 1 respondem 400; `size` acima de 100 vale 100 |
| GET | `/api/problems/{id}` | Um problema com seus pontos |
| POST | `/api/problems` | Cria (201). Aqui, na atualização e na cópia, nome vazio ou com mais de 100 caracteres, lista de pontos vazia ou ponto fora de latitude ±90 / longitude ±180 responde 400 |
| PUT | `/api/problems/{id}/update` | Atualiza (404 quando o problema não existe) |
| POST | `/api/problems/{id}/copy` | Cria um problema com o corpo enviado, como cópia de `{id}`, e o devolve (201); 404 quando `{id}` não existe |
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
| POST | `/api/solver/{id}/terminate` | Interrompe todos os solvers do problema na fila ou em execução |
| POST | `/api/solver/{id}/clean` | Interrompe e apaga o resultado de todos os solvers |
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
