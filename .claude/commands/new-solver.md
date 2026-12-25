---
description: Cria um novo módulo Solver seguindo o padrão SPI do projeto
argument-hint: <nome-do-solver, ex. gravitational-search>
---

Crie o solver `$ARGUMENTS` seguindo a seção "Como adicionar um novo Solver" do `CLAUDE.md`:

1. Use `geocoder-solvers/geocoder-markov-solver` como modelo (build.gradle.kts, estrutura de pacotes
   `br.com.sf.geocoder.solver.<nome>`).
2. Inclua o módulo em `settings.gradle.kts` e como dependência em `geocoder-app/build.gradle.kts`.
3. Implemente `Solver` (`name` único, `solveFlow`), registre em `META-INF/services`.
4. Adicione testes unitários do algoritmo.
5. Rode `/verify` ao final e resuma o que foi criado.

Não altere `geocoder-core` a menos que o SPI realmente precise mudar; se precisar, explique antes.
