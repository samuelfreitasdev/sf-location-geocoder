[English](CHANGELOG.md) | **Português**

# Changelog

As mudanças relevantes ficam registradas aqui. O formato segue o [Keep a Changelog](https://keepachangelog.com/pt-BR/1.1.0/)
e o projeto usa [Versionamento Semântico](https://semver.org/lang/pt-BR/).

## [Não lançado]

A partir daqui as releases são geradas automaticamente dos Conventional Commits; veja as notas na página de Releases.

## [1.0.0] - 2026-12-11

Primeira versão estável: API, solvers e cliente web passam a ser considerados estáveis.

## [0.1.0-beta] - 2026-12-11

Primeira beta pública.

### Adicionado

- Seis solvers (cadeias de Markov e outros) rodando lado a lado, comparados em mapa, tabela e gráfico.
- Endpoint de avaliação (`/api/evaluation`) que mede cada solver nos problemas de exemplo.
- Cliente web em Vue 3 servido pela API, com estado ao vivo por WebSocket.
- Dados de exemplo (perfil `dev`) e teste de contrato da API compartilhado com o web.
- Pisos de cobertura JaCoCo por módulo e CI com CodeQL.

### Alterado

- Spring Boot 4.2, Kotlin 2.5, Gradle 9.9, Vite 8, Tailwind 4 e daisyUI 5.
