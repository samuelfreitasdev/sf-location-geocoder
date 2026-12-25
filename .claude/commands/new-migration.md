---
description: Cria uma migration Flyway (postgres + h2) e regenera o jOOQ
argument-hint: <descricao_em_snake_case>
---

1. Liste `geocoder-repository/src/main/resources/db/specific/postgres` e `.../h2` para descobrir o próximo `V<N>`.
2. Crie `V<N>__$ARGUMENTS.sql` nos dois diretórios com SQL equivalente. Nunca edite migrations existentes.
3. Com o Postgres no ar (`docker compose up -d db`), rode `./gradlew :geocoder-repository:generateJooq`.
4. Ajuste adapters jOOQ/ports afetados e adicione/atualize testes.
5. Rode `/verify`.
