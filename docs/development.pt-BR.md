[English](development.md) | **Português**

# Desenvolvimento

## Palavras usadas neste documento

Leia antes dos comandos.

| Palavra | O que significa |
|---|---|
| **JDK** | o kit para compilar e rodar programas Java e Kotlin |
| **Docker** | roda programas em caixas isoladas (contêineres), como o banco de dados |
| **Gradle** | a ferramenta que compila, testa e empacota o projeto (`./gradlew`) |
| **Backend e frontend** | o servidor, e a parte que roda no navegador |
| **Perfil** | um conjunto de configurações, como `dev` para desenvolvimento |
| **Teste de integração** | teste que usa peças reais, como um banco de verdade |
| **Cobertura** | a porcentagem das linhas de código executadas pelos testes |
| **Lint e formatação** | verificar o estilo do código e arrumá-lo |
| **CI** | um servidor que compila e testa cada mudança automaticamente |
| **Release** | a publicação de uma versão numerada |

## Ferramentas

JDK 21 (`mise.toml`; `mise install`) e Docker. O Node do frontend é baixado pelo plugin Gradle.

## Rodando

```shell
docker compose up -d db                  # PostgreSQL local
./gradlew :geocoder-app:bootRun          # API + SPA em http://localhost:8080 (perfil dev: cria os exemplos)
```

Outra porta: `SERVER_PORT=8081 ./gradlew :geocoder-app:bootRun`. Frontend com recarga: `cd geocoder-webcli && npm run dev`
(porta 3000; `API_TARGET=http://localhost:8081` aponta para outro backend).

## Perfis e propriedades

| Item | Efeito |
|---|---|
| perfil `dev` (padrão do `bootRun`) | liga o `SampleDataSeeder` |
| `GEOCODER_SAMPLE_DATA_ENABLED` | `true`/`false` sobrescreve o perfil |
| `SERVER_PORT` | porta HTTP |
| `solver.termination.time-limit` | tempo máximo de um solver (padrão 5 min) |

## Testes

```shell
./gradlew :geocoder-core:test       # domínio, rápido, sem infraestrutura
./gradlew build                     # tudo: compila, testa, cobertura, build do frontend
cd geocoder-webcli && npm test      # utilitários e contrato (vitest)
```

Os testes de integração do `geocoder-app` usam o PostgreSQL de `localhost:5432`: suba-o com `docker compose up -d db`.

**Cobertura:** JaCoCo roda após os testes e `check` falha se um módulo cair abaixo do piso de linhas
(`buildSrc/.../geocoder.base.gradle.kts`, `coverageFloor`: core 45%, app 80%, solvers 95%). Os pisos só devem subir.
Relatórios em `<módulo>/build/reports/jacoco/test/html`.

**Contrato da API:** `ApiContractTest` compara `/v3/api-docs` com `geocoder-webcli/src/api/contract.json`, e
`contract.test.ts` compara esse arquivo com o `api.d.ts` gerado. Para aceitar uma mudança intencional:

```shell
UPDATE_API_CONTRACT=true ./gradlew :geocoder-app:test --tests '*ApiContractTest'
cd geocoder-webcli && npm run generate-ts-api     # com o backend no ar; API_DOCS_URL troca a origem
```

## Formatação e estilo

`./gradlew spotlessApply` (ktlint; `.editorconfig`): TAB em Kotlin/Gradle, 2 espaços em YAML. No frontend,
`npm run lint` e `npm run format`. Logs com `KotlinLogging`, nunca `println`. Dependências em
`gradle/libs.versions.toml`.

## Idiomas

Inglês é o padrão e português é suportado:

- **Docs:** `X.md` é inglês e `X.pt-BR.md` é português. Atualize os dois na mesma mudança.
- **Interface:** todo texto visível passa por `t()` em `geocoder-webcli/src/i18n.ts`, com a chave em `en` e `pt`
  (um teste compara as duas).

## Schema

Nova migration `V<N>__descricao.sql` em `geocoder-repository/src/main/resources/db/specific/{postgres,h2}/`, depois
`./gradlew :geocoder-repository:generateJooq`. Nunca editar migration já aplicada.

## CI

GitHub Actions: `./gradlew spotlessCheck build` (Postgres como serviço), upload dos relatórios de teste e de cobertura.
O build roda os módulos em paralelo e reaproveita o que já foi compilado (nunca resultados de teste); o job é interrompido após 10 minutos.
Dependabot agrupa as atualizações por ecossistema. O release exige a branch `main`.

## Armadilhas

- O build do `geocoder-app` depende do build do `geocoder-webcli`; offline pode falhar.
- `generateJooq` exige Postgres rodando; sem ele o `geocoder-repository` não compila.
- `ServiceLoader`: esquecer o `META-INF/services` faz o solver não aparecer.
- Se a UI servida estiver velha: `./gradlew :geocoder-app:processResources --rerun`.
- `./gradlew spotlessApply` na raiz dispara o `flywayMigrate` (precisa do Postgres); use `:modulo:spotlessApply`.
