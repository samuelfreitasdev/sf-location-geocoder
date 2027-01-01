[English](architecture.md) | **Português**

# Arquitetura

O serviço segue a [arquitetura hexagonal](https://jmgarridopaz.github.io/content/articles.html): o domínio não conhece
frameworks e conversa com o mundo por *ports* implementados em adaptadores.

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

## Palavras usadas neste documento

Leia antes do restante.

| Palavra | O que significa |
|---|---|
| **Domínio** | a parte do código com as regras do assunto (lugares, coordenadas, soluções), sem nada de banco ou web |
| **Framework** | biblioteca pronta que dá a estrutura do programa, como o Spring Boot |
| **Port** | uma interface: a lista do que o domínio precisa, sem dizer como é feito |
| **Adaptador** | o código que cumpre um port usando uma tecnologia concreta |
| **Arquitetura hexagonal** | organizar o código para o domínio só falar com o resto por ports |
| **SPI** | a interface que um módulo novo implementa para se ligar ao sistema |
| **ServiceLoader** | recurso do Java que encontra essas implementações sozinho |
| **Coroutine** | tarefa leve que pode pausar enquanto espera, sem travar o programa |
| **Fila e tópico** | fila: cada mensagem é tratada por um só; tópico: todos recebem |
| **Scheduler** | um relógio que dispara tarefas em intervalos |
| **Migration** | um arquivo que muda a estrutura do banco, aplicado uma única vez |

## Módulos

| Módulo | Papel |
|---|---|
| `geocoder-core` | Domínio puro (Kotlin + coroutines): modelos, ports, `SolverService`, `SolverManager`, SPI `Solver`, avaliação e recomendação. **Nunca** importa Spring, Camel, jOOQ, Hazelcast ou Jackson. |
| `geocoder-repository` | Adaptadores de persistência (jOOQ sobre PostgreSQL) que implementam os ports. Migrations Flyway, aplicadas quando a aplicação sobe (`spring.flyway.enabled=false` desliga). |
| `geocoder-solvers/*` | Um módulo por algoritmo; ver [os solvers](../geocoder-solvers/README.pt-BR.md). |
| `geocoder-app` | Spring Boot 4 (WebFlux): controllers REST, WebSocket, rotas Camel, Hazelcast, scheduler, seeder de exemplos. |
| `geocoder-webcli` | SPA Vue 3 (Vite, Tailwind, daisyUI, Leaflet). O build é copiado para o `public/` do app. |

## geocoder-core

- `domain/model/Domain.kt`: `Coordinate`, `SuggestedCoordinate`, `GeocoderProblem`, `GeocoderSolution`,
  `SolverMetrics`, `SolverSolution`, `SolverStatus` (`ENQUEUED`, `RUNNING`, `TERMINATED`, `NOT_SOLVED`).
- `domain/ports/*`: persistência (`GeocoderProblemPort`, `GeocoderRequestPort`, `GeocoderSolutionPort`) e eventos
  (`SolverEventsPort`, `BroadcastPort`).
- `solver/SolverService`: casos de uso (enfileirar, terminar, limpar, consultar). `solver/SolverManager`: executa o
  solver em coroutine, emite `SolutionRequestCommand` e trata cancelamento.
- `solver/spi/Solver`: classe abstrata; filtra soluções vazias e repetidas.
- `evaluation/*`: `ProblemClassifier` (formato dos pontos), `SolverEvaluator` (erro contra a verdade) e
  `SolverRecommender`. Ver [avaliação](evaluation.pt-BR.md).

## Fluxo de um *solve*

```
POST /api/solver/{id}/solve/{solver}
   └▶ SolverService.enqueueSolverRequest ─ persiste (ENQUEUED)
        └▶ SolverEventsPort ─ RequestSolverCommand na fila Hazelcast (Camel)
             └▶ AsyncPipeSolver ─ SolverManager.solve ─ Solver.solve (coroutine)
                  └▶ SolutionRequestCommand (RUNNING … TERMINATED)
                       └▶ AsyncPipeRest.update ─ persiste ─ broadcast
                            └▶ WebSocket /ws/solution-state/{problemId}
```

- **Cancelamento:** `/terminate` e `/clean` publicam `CancelSolverCommand` num tópico Hazelcast; o `SolverManager`
  mantém uma lista (`blackListedKeys`) para cancelar requests ainda `ENQUEUED`.
- **Recuperação:** a cada 5 minutos um scheduler (ShedLock sobre Hazelcast) encerra requests abandonados: os `RUNNING` antigos viram `TERMINATED`, os `ENQUEUED` antigos `NOT_SOLVED`.
- **Cluster:** as filas e tópicos são Hazelcast. Por padrão, o membro só escuta na interface local (`127.0.0.1`) e
  não procura outros, então cada instância trabalha sozinha. Para várias instâncias dividirem a carga, passe em
  `spring.hazelcast.config` um arquivo com uma rede para elas, acessível só a essas instâncias, como faz o
  [docker/hazelcast-cluster.yaml](../docker/hazelcast-cluster.yaml) no cluster do `compose.yaml`.

## Persistência

Tabelas: `geocoder_problem` (pontos em JSON), `geocoder_solver_request`, `geocoder_solution_request`,
`geocoder_solution`. Migrations em `geocoder-repository/src/main/resources/db/specific/{postgres,h2}/`
(`V<N>__descricao.sql`, nunca editar uma já aplicada). As classes jOOQ são geradas no build (`generateJooq`, exige
Postgres com a migration aplicada).

## Frontend

Vue 3 + vue-router; mapas com Leaflet; componentes daisyUI; gráficos ApexCharts; i18n próprio (inglês por padrão,
português opcional, guardado no `localStorage`). Páginas: lista de problemas, editor, página do solver (mapa, resultado, comparação) e avaliação.
Chamadas com `useFetch` (VueUse) e tipos de `src/api/generated/api.d.ts`, gerado do OpenAPI. A busca de endereços usa o
Nominatim do OpenStreetMap, sem país fixo.

## Dados de exemplo

`SampleDataSeeder` cria, no perfil `dev`, 30 problemas sintéticos (verdade conhecida no nome) e problemas reais
anonimizados a partir de `sample/locations/locations.csv`. É idempotente por nome. Em produção fica desligado.
