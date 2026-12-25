---
name: "source-command-verify"
description: "Formata e valida o projeto (spotless, testes do domínio, build dos módulos tocados)"
---

# source-command-verify

Use this skill when the user asks to run the migrated source command `verify`.

## Command Template

Execute, nesta ordem, e reporte falhas com o trecho relevante do log:

1. `./gradlew spotlessApply`
2. `./gradlew :geocoder-core:test`
3. Se `geocoder-app`, `geocoder-repository` ou o contrato REST foram alterados: confirme que o Docker/Postgres está
   disponível e rode `./gradlew build`.
4. Se `geocoder-webcli` foi alterado: `cd geocoder-webcli && npm run type-check && npm run lint`.

Não corrija falhas fora do escopo da mudança atual sem avisar.
