# Convenções de código

## Kotlin

- TAB para indentação (`.editorconfig`); formatação por ktlint via `./gradlew spotlessApply`.
- Modelos de domínio são `data class` imutáveis; sem anotações de framework no `geocoder-core`.
- Funções de I/O são `suspend` ou retornam `Flow`; integração com Camel/Reactor via
  `kotlinx.coroutines.reactive` (`publish { }`, `asPublisher()`).
- Logger: `private val logger = KotlinLogging.logger {}` (top-level) ou `KLogging()` em controllers.
- Controllers: `@RestController` + `@RequestMapping("/api/...")`, `produces = [MediaType.APPLICATION_JSON_VALUE]`,
  retornam `ResponseEntity`.
- Injeção por construtor; configuração de beans em `config/**` (`@Configuration`).
- Injeção de propriedades: `@Value("\${...}")`; propriedades de build via `@token@` no `application.yml`.

## Testes

- JUnit 5; domínio testado sem Spring (ver `SolverManagerTest` + `FakeSolver` com `META-INF/services` em
  `src/test/resources`).
- Integração: `@SpringBootTest(RANDOM_PORT)` + `WebTestClient` + o PostgreSQL de `localhost:5432` (`docker compose up -d db`; no CI, um service).
- Coroutines: `kotlinx-coroutines-test` (`runTest`).
- Todo bug corrigido ganha teste que o reproduz.

## Banco

- Migrations Flyway versionadas e imutáveis; manter `postgres` e `h2` equivalentes.
- Timestamps `created_at/updated_at` obrigatórios; `ON DELETE CASCADE` a partir de `geocoder_problem`.

## Frontend

- TypeScript estrito (`vue-tsc`), ESLint + Prettier (`npm run lint`, `npm run format`).
- Tipos da API vêm de `src/api/generated/api.d.ts` (regenerar, não editar).
- Componentes reutilizáveis em `src/components`, layouts em `src/layout`, telas em `src/views`.

## Git

- Branch principal: `main`. Commits curtos e imperativos, mensagens em inglês (histórico atual).
- Rodar `spotlessApply` e `build` antes de abrir PR.
