[English](CONTRIBUTING.md) | **Português**

# Como contribuir

Obrigado pelo interesse em melhorar o geocoder. Relatos de erro, ideias, documentação e código são bem-vindos, em
inglês ou português.

## Regras básicas

- Seja gentil: o projeto segue o [Código de Conduta](CODE_OF_CONDUCT.pt-BR.md).
- Abra uma issue antes de uma mudança grande, para discutir a abordagem.
- Problemas de segurança vão pelo [SECURITY](SECURITY.pt-BR.md), nunca em issue pública.

## Preparando o ambiente

Requisitos: JDK 21 (o repositório usa [mise](https://mise.jdx.dev), veja `mise.toml`) e Docker.

```shell
docker compose up -d db          # PostgreSQL local
./gradlew build                  # compila, testa, checa cobertura, gera o cliente web
./gradlew :geocoder-app:bootRun  # API + SPA em http://localhost:8080 (perfil dev)
```

Mais detalhes em [docs/](docs/): arquitetura, API, avaliação e desenvolvimento.

## Fazendo uma mudança

1. Faça um fork e crie uma branch a partir da `main` (`feature/...`, `fix/...`, `docs/...`).
2. Mantenha o foco. Siga a regra hexagonal: `geocoder-core` nunca importa Spring, Camel, jOOQ, Hazelcast ou Jackson.
3. Adicione ou atualize testes. Os pisos do JaCoCo só sobem.
4. Rode `./gradlew spotlessApply` e `./gradlew build`. Para o web, rode também `npm run lint` e `npm test`.
5. Mudou a API de propósito? `UPDATE_API_CONTRACT=true ./gradlew :geocoder-app:test --tests '*ApiContractTest'` e
   `npm run generate-ts-api`.
6. Mudou o schema? Nova migration Flyway para `postgres` e `h2`; nunca edite uma já aplicada.
7. Documentação e textos da interface: atualize inglês **e** português.
8. Abra um pull request com o template. O CI precisa estar verde.

## Adicionando um solver

Siga [geocoder-solvers/README.pt-BR.md](geocoder-solvers/README.pt-BR.md#como-adicionar-um-solver). Inclua testes
unitários e o registro em `META-INF/services`.

## Commits e releases

O projeto usa [Conventional Commits](https://www.conventionalcommits.org). Os PRs entram por squash, então o **título do
PR** vira a mensagem do commit e é validado no CI: `tipo(escopo): resumo curto` (em inglês).

| Tipo | Efeito na versão |
|---|---|
| `feat` | minor |
| `fix`, `perf` | patch |
| `feat!`, `fix!` ou rodapé `BREAKING CHANGE:` | major (minor enquanto a versão for 0.x) |
| `docs`, `refactor`, `test`, `build`, `ci`, `chore`, `revert` | sem release |

Depois do CI verde na `main`, o workflow Release calcula a versão, cria a tag `vX.Y.Z` e a GitHub Release. Não edite a
versão à mão.

## Estilo

Kotlin é formatado por ktlint via Spotless (TAB, veja `.editorconfig`). Imports explícitos, log com `kotlin-logging` e
I/O não bloqueante.

Ao contribuir você concorda em publicar o trabalho sob a [Licença MIT](LICENSE).
