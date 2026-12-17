[English](README.md) | **Português**

# Motor de Inferência de Geocodificação

Estima onde um lugar realmente fica a partir de um histórico de coordenadas ruidosas. Kotlin + Spring Boot (WebFlux) +
Apache Camel + jOOQ, com um cliente web em Vue 3.

![Resolvendo um problema e comparando os solvers](docs/images/solve-all.gif)

## O que é?

Dado um conjunto de coordenadas históricas do mesmo lugar, um *solver* estima a coordenada mais precisa, normalmente
mais precisa que qualquer ponto isolado dos dados.

Um caso de uso comum é a entrega em um local enorme, como um shopping ou um campus. As APIs de geocodificação convertem
o endereço em uma coordenada que não é precisa o bastante para entregar no lugar certo. Para resolver isso, o projeto
usa o histórico de coordenadas de eventos anteriores (GPS de entregas passadas, respostas de geocodificadores, marcações
de clientes) e determina uma coordenada precisa.

## Recursos

- **Nove solvers** que rodam lado a lado no mesmo problema e são comparados no mapa, em tabela ou gráfico.
- **Avaliação**: cada solver roda em exemplos sintéticos com posição verdadeira conhecida, com erro médio, mediano e pior
  caso, no geral e por tipo de problema.
- **Sugestão automática**: o tipo do problema é detectado pelo formato dos pontos e a página sugere o melhor solver.
- **Atualização ao vivo** por WebSocket enquanto um solver roda, com cancelar e limpar.
- **Busca de endereços** no mundo todo (Nominatim do OpenStreetMap).
- **Problemas de exemplo** em Nova York, Fortaleza, São Paulo e Inglaterra, criados no perfil `dev`.
- Interface em inglês (padrão) e português, temas claro e escuro, responsiva até o celular.

## Solvers

Cada solver tem sua documentação com a ideia, as fórmulas, vantagens, desvantagens e limitações.

| Solver | Como funciona | Docs |
|---|---|---|
| `GmmSolver` | Gaussiana (o lugar) + fundo uniforme (erros), ajustados por EM | [ler](geocoder-solvers/geocoder-gmm-solver/README.pt-BR.md) |
| `RansacSolver` | Centro com maior consenso de pontos, refinado pela média | [ler](geocoder-solvers/geocoder-ransac-solver/README.pt-BR.md) |
| `GeoMedianSolver` | Ponto que minimiza a soma das distâncias (Weiszfeld) | [ler](geocoder-solvers/geocoder-geomedian-solver/README.pt-BR.md) |
| `BootstrapSolver` | Mediana geométrica de reamostragens, com raio de 95% (estocástico) | [ler](geocoder-solvers/geocoder-bootstrap-solver/README.pt-BR.md) |
| `PsoSolver` | Enxame de partículas minimizando uma perda robusta (estocástico) | [ler](geocoder-solvers/geocoder-pso-solver/README.pt-BR.md) |
| `AnnealingSolver` | Recozimento simulado sobre a mesma perda (estocástico) | [ler](geocoder-solvers/geocoder-annealing-solver/README.pt-BR.md) |
| `DbscanSolver` | Centróide do maior cluster por densidade | [ler](geocoder-solvers/geocoder-dbscan-solver/README.pt-BR.md) |
| `MarkovSolver` | Posterior bayesiana amostrada com Metropolis-Hastings, com raio de 95% | [ler](geocoder-solvers/geocoder-markov-solver/README.pt-BR.md) |
| `KdeSolver` | Pico da densidade de kernel (mean-shift) | [ler](geocoder-solvers/geocoder-kde-solver/README.pt-BR.md) |

Como escolher e como adicionar um novo: [geocoder-solvers/README.pt-BR.md](geocoder-solvers/README.pt-BR.md).

## Telas

A lista de problemas: buscar, rodar, copiar, editar e excluir.

![Lista de problemas](docs/images/1-problems.png)

O editor: clique no mapa ou busque um endereço para adicionar pontos.

![Editor de problema](docs/images/2-problem-editor.png)

Um problema pronto para resolver: escolha um solver (o sugerido já vem selecionado) ou rode todos.

![Página do solver](docs/images/3-solver.png)

Depois de "Rodar todos": as estimativas no mapa, o consenso e a tabela comparativa.

![Comparação de solvers](docs/images/4-solver-comparison.png)

A avaliação dos solvers contra a verdade conhecida.

![Avaliação](docs/images/5-evaluation.png)

Responsiva, com tema escuro:

| Celular: solver | Celular: lista | Tema escuro |
|---|---|---|
| <img src="docs/images/6-mobile-solver.png" width="220"> | <img src="docs/images/7-mobile-problems.png" width="220"> | <img src="docs/images/8-solver-dark.png" width="420"> |

## Como rodar

São necessários JDK 21 (veja `mise.toml`: `mise install`) e Docker. Suba o PostgreSQL:

```shell
docker compose up -d db
```

Depois rode a aplicação (API e cliente web) em http://localhost:8080:

```shell
./gradlew :geocoder-app:bootRun
```

O `bootRun` usa o perfil `dev`, que cria os problemas de exemplo. Uma instância implantada não cria: use
`GEOCODER_SAMPLE_DATA_ENABLED=true`. O Swagger UI fica em `/swagger-ui.html`.

### Usar a API

```shell
# listar os solvers
curl localhost:8080/api/solver/solver-names

# criar um problema
curl -X POST localhost:8080/api/problems -H 'Content-Type: application/json' \
-d '{"id":0,"name":"Entrada do shopping","points":[{"lat":-3.7373,"lng":-38.6169},{"lat":-3.7374,"lng":-38.6170},{"lat":-3.7372,"lng":-38.6168},{"lat":-3.7380,"lng":-38.6200}]}'

# resolver (troque 1 pelo id retornado) e ler o resultado
curl -X POST localhost:8080/api/solver/1/solve/GmmSolver
curl localhost:8080/api/solver/1/solution

# qual o melhor solver para este problema?
curl localhost:8080/api/problems/1/recommendation
```

Referência completa em [docs/api.pt-BR.md](docs/api.pt-BR.md).

## Módulos

O projeto usa [arquitetura hexagonal](https://jmgarridopaz.github.io/content/articles.html):

- `geocoder-core`: domínio com a lógica de negócio (sem Spring, Camel, jOOQ, Hazelcast ou Jackson);
- `geocoder-repository`: persistência em banco relacional com jOOQ;
- `geocoder-solvers`: um módulo por solver;
- `geocoder-webcli`: cliente web (SPA) em Vue 3, servido pelo `geocoder-app`;
- `geocoder-app`: servidor web com Spring Boot.

## Documentação

- [Arquitetura](docs/architecture.pt-BR.md)
- [API](docs/api.pt-BR.md)
- [Avaliação e sugestão](docs/evaluation.pt-BR.md)
- [Desenvolvimento](docs/development.pt-BR.md)
- [Solvers](geocoder-solvers/README.pt-BR.md)

## Como contribuir

Contribuições são bem-vindas: veja [CONTRIBUTING](CONTRIBUTING.pt-BR.md), o [Código de Conduta](CODE_OF_CONDUCT.pt-BR.md)
e a [Política de Segurança](SECURITY.pt-BR.md). As mudanças ficam no [CHANGELOG](CHANGELOG.pt-BR.md).

## Licença

Distribuído sob a [Licença MIT](LICENSE).

## Desenvolvimento

```shell
./gradlew spotlessApply   # formatar (ktlint)
./gradlew build           # compilar, testar (precisa de Docker) e checar o piso de cobertura
```

- A cobertura é medida com JaCoCo; o `build` falha se um módulo ficar abaixo do piso.
- O contrato REST é protegido por `ApiContractTest` (backend) e `contract.test.ts` (web).
- Para adicionar um solver, veja [geocoder-solvers/README.pt-BR.md](geocoder-solvers/README.pt-BR.md#como-adicionar-um-solver).
