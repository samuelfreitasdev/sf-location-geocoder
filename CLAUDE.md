# CLAUDE.md

Guia para agentes de IA (Claude Code e similares) trabalharem neste repositório. Detalhes de arquitetura em
[docs/ai/architecture.md](docs/ai/architecture.md) e, para humanos, em [docs/](docs/) (arquitetura, API, avaliação, desenvolvimento) e `geocoder-solvers/*/README.md` (teoria de cada solver); convenções em [docs/ai/conventions.md](docs/ai/conventions.md).

## O que é

**sf-location-geocoder**: motor de inferência de geocodificação. Dado um conjunto de coordenadas históricas
(`GeocoderProblem.points`), um *solver* (hoje Cadeias de Markov / Metropolis-Hastings) estima a coordenada mais
precisa (`GeocoderSolution.suggestedCoordinate`). Caso de uso: entregas em locais grandes (shopping, campus).

Stack: Kotlin 2.4 · JDK 21 (via `mise`) · Spring Boot 4.2 (WebFlux + coroutines, Jackson 3) · Apache Camel 4.24 · Hazelcast · jOOQ + Flyway ·
PostgreSQL (R2DBC) · Vue 3 + Vite + Tailwind/DaisyUI + Leaflet (SPA). Build: Gradle (Kotlin DSL, version catalog).

## Módulos (arquitetura hexagonal)

| Módulo | Papel | Pode depender de |
|---|---|---|
| `geocoder-core` | Domínio puro: modelos, ports, `SolverService`, `SolverManager`, SPI `Solver` | só kotlin/coroutines |
| `geocoder-repository` | Adapters de persistência (jOOQ) que implementam os ports | core |
| `geocoder-solvers:geocoder-markov-solver` | Implementação de `Solver` (Metropolis-Hastings), registrada via `ServiceLoader` | core |
| `geocoder-app` | Spring Boot: controllers REST, WebSocket, rotas Camel, config, scheduler | todos os acima |
| `geocoder-webcli` | SPA Vue 3; o build é copiado para `public/` do app | (API REST gerada via OpenAPI) |

**Regra de ouro:** `geocoder-core` NUNCA importa Spring, Camel, jOOQ, Hazelcast ou Jackson. Dependências de
infraestrutura entram por *ports* (`core/domain/ports/**`) implementados em `geocoder-repository` / `geocoder-app`.

## Comandos

```shell
docker compose up -d db            # PostgreSQL local (db sf-location-geocoder, postgres/postgres, porta 5432)
./gradlew build                    # compila tudo + testes + piso de cobertura (JaCoCo) + build do webcli (baixa Node via plugin)
./gradlew :geocoder-app:bootRun    # sobe a API + SPA em http://localhost:8080 com o profile dev (cria os exemplos)
./gradlew spotlessApply            # formata (ktlint, .editorconfig na raiz) — rodar antes de commitar
./gradlew spotlessCheck            # verifica formatação
./gradlew :geocoder-core:test      # testes do domínio (rápidos, sem infra)
./gradlew :geocoder-app:test       # testes de integração (precisa do PostgreSQL local, na porta 5432)
./gradlew :geocoder-repository:generateJooq   # regenera classes jOOQ (flywayMigrate antes; precisa do Postgres)
```

Frontend (`geocoder-webcli`): `npm run dev | build | type-check | lint | format`. Para regenerar o client tipado da
API com o backend no ar: `npm run generate-ts-api` (gera `src/api/generated/api.d.ts`; não editar à mão).

Swagger/OpenAPI: `/swagger-ui.html`, `/v3/api-docs.yaml`. Actuator exposto em `/actuator/*`.

## Fluxo de execução de um solve (resumo)

`POST /api/solver/{id}/solve/{solverName}` → `SolverService.enqueueSolverRequest` → persiste request (ENQUEUED) →
`SolverEventsPort` publica `RequestSolverCommand` na fila Hazelcast (Camel) → `AsyncPipeSolver` →
`SolverManager.solve` roda o `Solver` em coroutine → emite `SolutionRequestCommand` (RUNNING…TERMINATED) →
`AsyncPipeRest.update` persiste → `broadcast` via `AppSocketHandler` em `/ws/solution-state/{problemId}`.
Cancelamento: `/terminate` e `/clean` publicam `CancelSolverCommand` num topic Hazelcast. Um scheduler (ShedLock)
recicla requests abandonados a cada 5 min. Estados: `ENQUEUED → RUNNING → TERMINATED` / `NOT_SOLVED`.

## Convenções essenciais

- **Indentação com TAB** em Kotlin/Gradle (`.editorconfig`); YAML com 2 espaços; `.md` com 4 espaços.
- Estilo ktlint via Spotless. Imports explícitos (sem wildcard). Pacote base `br.com.sf.geocoder`.
- Logging: `io.github.oshai.kotlinlogging` (`KotlinLogging.logger {}`), nunca `println`.
- I/O sempre não bloqueante (WebFlux + `suspend`/`Flow`); evite `runBlocking` fora de scheduler/testes.
- Nomes de teste em Kotlin podem usar backticks descritivos (ver `ProblemControllerTest`).
- Mudanças de schema: nova migration Flyway `V<N>__descricao.sql` em
  `geocoder-repository/src/main/resources/db/specific/{postgres,h2}/` (nunca editar migrations já aplicadas),
  depois regenerar jOOQ.
- Versões de dependência ficam em `gradle/libs.versions.toml`; não hardcode versão em `build.gradle.kts`.
- Placeholders `@db.url@` etc. em `application.yml` são substituídos no `processResources` a partir de
  `gradle.properties`.

## Como adicionar um novo Solver

1. Criar submódulo em `geocoder-solvers/geocoder-<nome>-solver` (copiar `build.gradle.kts` do markov) e incluir em
   `settings.gradle.kts`.
2. Estender `br.com.sf.geocoder.core.solver.spi.Solver` (`name` único + `solveFlow` retornando `Flow<GeocoderSolution>`).
3. Registrar em `src/main/resources/META-INF/services/br.com.sf.geocoder.core.solver.spi.Solver`.
4. Adicionar `implementation(project(...))` em `geocoder-app/build.gradle.kts`.
5. Testar com a abordagem do `FakeSolver`/`SolverManagerTest` (core) e rodar `./gradlew build`.

## Armadilhas conhecidas

- O build do `geocoder-app` depende do build do `geocoder-webcli` (Node é baixado); builds offline podem falhar.
- `generateJooq` precisa de Postgres rodando com a migration aplicada; sem DB o build de `geocoder-repository` quebra.
- `geocoder-webcli` tem testes unitários só dos utilitários (`npm test`, vitest); os componentes não têm testes.
- Release plugin exige a branch `main` (`requireBranch`).
- `ServiceLoader` descobre solvers no classpath: esquecer o arquivo `META-INF/services` faz o solver não aparecer em
  `/api/solver/solver-names`.
- `SolverManager` usa `blackListedKeys` para cancelamentos de requests ainda ENQUEUED; mexer nisso afeta a corrida
  entre cancelar e iniciar.
- `Coordinate` tem igualdade por valor (lat/lng); `SuggestedCoordinate` é igual a uma `Coordinate` na mesma posição,
  ignorando `confidence`. `GeocoderSolution.isEmpty()` e o `distinctUntilChangedBy` do `Solver` dependem disso.
- `MarkovSolver` (`MetropolisHastings`): modelo bayesiano (posição + ruído σ, mistura com componente de outliers),
  várias cadeias, R-hat de Gelman-Rubin. `SuggestedCoordinate.confidence` ∈ [0,1] = fração de pontos do cluster
  principal, ou 0 se não convergiu. Todo cálculo em log-espaço, em metros num plano local; não voltar a usar alvo
  fixo `N(0,1)` nem densidades diretas (underflow com longitudes ≈ -38). `solveDetailed()` expõe `rHat` e
  `radius95Meters`; testes aceitam `seed` para serem determinísticos.
- Gradle: `./gradlew spotlessApply` na raiz dispara `flywayMigrate` do repository (precisa do Postgres); para módulos
  isolados use `:modulo:spotlessApply`.
- `geocoder-app:processResources` só copia o SPA quando roda de verdade; se a UI servida estiver velha após mexer no
  `geocoder-webcli`, rode `./gradlew :geocoder-app:processResources --rerun`.
- `generate-ts-api` lê `/v3/api-docs` (JSON; o `.yaml` falha com `NoSuchMethodError`) e já formata o resultado. Use
  `API_DOCS_URL=http://localhost:8081/v3/api-docs` se o app estiver em outra porta.
- Contrato REST: `ApiContractTest` (backend) compara `/v3/api-docs` com `geocoder-webcli/src/api/contract.json` e
  `contract.test.ts` compara este com `api.d.ts`. Mudou a API de propósito? `UPDATE_API_CONTRACT=true ./gradlew
  :geocoder-app:test --tests '*ApiContractTest'` e depois `npm run generate-ts-api`.
- Cobertura: JaCoCo roda após os testes e `check` falha abaixo do piso por módulo (`buildSrc/.../geocoder.base.gradle.kts`,
  `coverageFloor`). Pisos só sobem.
- Exemplos (`SampleDataSeeder`) só com o profile `dev` ou `GEOCODER_SAMPLE_DATA_ENABLED=true`. A avaliação dos solvers
  (`/api/evaluation`) usa `SampleProblems` direto, sem banco.
- A fonte da verdade dos módulos é `settings.gradle.kts`.

## Idiomas / Languages

**PT:** inglês é o padrão e português é suportado. Toda documentação é escrita nos dois idiomas: `X.md` (inglês) e
`X.pt-BR.md` (português), cada um com o link para o outro na primeira linha. Alterou um, altere o outro na mesma mudança.
Textos da interface passam por `t()` em `geocoder-webcli/src/i18n.ts`, com a chave em `en` e `pt`. Nomes de dados de
exemplo, mensagens de commit e títulos de PR são em inglês.

**EN:** English is the default and Portuguese is supported. Every document is written in both languages: `X.md`
(English) and `X.pt-BR.md` (Portuguese), each linking to the other on its first line. Change one, change the other in
the same change. UI texts go through `t()` in `geocoder-webcli/src/i18n.ts`, with the key in both `en` and `pt`. Sample
data names, commit messages and PR titles are in English.

**Escrita para leigos (PT/EN):** documentação não presume conhecimento da área. Nenhum termo, letra ou símbolo aparece
antes de ser explicado, e nenhuma conta pula etapa.

## Antes de dar a tarefa por concluída

1. `./gradlew spotlessApply` e depois `./gradlew build` (ou ao menos os testes dos módulos tocados).
2. Mudou contrato REST? Regenerar `api.d.ts` e ajustar o webcli (`npm run type-check`).
3. Mudou schema? Migration nova + `generateJooq`.
4. Não commitar `build/`, `dist/`, `.idea/`, credenciais ou `node_modules`.
