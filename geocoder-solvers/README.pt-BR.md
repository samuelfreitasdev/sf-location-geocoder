[English](README.md) | **Português**

# Solvers

Cada módulo desta pasta implementa o SPI `br.com.sf.geocoder.core.solver.spi.Solver` e é descoberto em tempo de
execução por `ServiceLoader`. Todos recebem uma lista de coordenadas históricas e devolvem **uma coordenada sugerida**
com uma **confiança** em $[0,1]$ (o significado exato da confiança é descrito no README de cada um).

Em comum:

- Os cálculos são feitos num **plano local em metros** (projeção equirretangular em torno do centróide; erro muito abaixo
  de 1 m em áreas de poucos km). Nunca em graus: o erro de uma distância em graus varia com a latitude.
- Pontos não finitos são descartados; com 0 pontos o resultado é vazio e com 1 ponto o resultado é o próprio ponto.

## Matemática básica usada em todos os solvers

Se você lembra pouco de matemática, leia isto antes de qualquer solver.

- **Somatório `Σ`**: "some para todos os pontos". `Σ dᵢ` é `d₁ + d₂ + ... + dₙ`.
- **Distância**: é o teorema de Pitágoras. Entre `(x₁, y₁)` e `(x₂, y₂)` vale `√((x₂−x₁)² + (y₂−y₁)²)`.
- **Média**: soma dividida pela quantidade. **Mediana**: o valor do meio depois de ordenar. Em `10, 11, 12, 13, 100`
  a média é 29,2 e a mediana é 12: o 100 estraga a média, mas não a mediana.
- **`exp(−x)`**: um número entre 0 e 1 que encolhe rápido quando `x` cresce. Serve para dizer "longe vale quase nada".
- **`ln(x)`**: o logaritmo natural, que cresce cada vez mais devagar. `ln(2) ≈ 0,7` e `ln(10 001) ≈ 9,2`.
- **Desvio padrão `σ` (sigma)**: o quanto os pontos costumam ficar afastados do centro.
- **Curva do sino (gaussiana)**: muitos valores perto do centro, poucos longe. Seu "peso" a uma distância `d` é
  proporcional a `exp(−d² / 2σ²)`: com `d = 0` vale 1; `d = σ`, 0,61; `d = 2σ`, 0,14; `d = 3σ`, 0,01.

**De latitude e longitude para metros.** Graus não são metros, então antes de calcular tudo os solvers convertem os
pontos para um mapa plano em metros, com o centro na média dos pontos:

```text
x = (lng − lng₀) × 111 320 × cos(lat₀)     // um grau de longitude encolhe longe do equador
y = (lat − lat₀) × 111 132
```

No final a resposta é convertida de volta. Isso é o `Projection.kt` de cada módulo.

## Custo computacional

A **notação O** diz como o trabalho cresce quando a entrada cresce, ignorando constantes:

| Notação | Nome | Se os pontos ficam 10 vezes mais |
|---|---|---|
| `O(1)` | constante | o trabalho não muda |
| `O(n)` | linear | 10 vezes mais |
| `O(n log n)` | quase linear (ordenar) | um pouco mais que 10 vezes |
| `O(n²)` | quadrático | 100 vezes mais |

A constante importa na prática: um algoritmo linear que faz 32 000 operações por ponto é mais lento que um quadrático enquanto há poucos pontos.

Cálculos de distância no **pior caso**, em ordem de grandeza:

| Solver | Tempo | 100 pontos | 10 000 pontos |
|---|---|--:|--:|
| `GmmSolver` | `O(k·n)` | 20 mil | 2 milhões |
| `RansacSolver` | `O(m·n), m ≤ 200` | 20 mil | 2 milhões |
| `GeoMedianSolver` | `O(k·n)` | 20 mil | 2 milhões |
| `PsoSolver` | `O(P·I·n)` | 360 mil | 36 milhões |
| `AnnealingSolver` | `O(R·I·n)` | 600 mil | 60 milhões |
| `BootstrapSolver` | `O(B·k·n)` | 2 milhões | 200 milhões |
| `MarkovSolver` | `O(c·i·n)` | 3 milhões | 320 milhões |
| `DbscanSolver` | `O(n² log n)` | mais de 20 mil | mais de 200 milhões |
| `KdeSolver` | `O(k·n²)` | 1 milhão | 10 bilhões |

## Os solvers

| Solver | Ideia em uma linha | Determinístico | Raio de incerteza | Documentação |
|---|---|:-:|:-:|---|
| `GmmSolver` | gaussiana (local) + fundo uniforme (erros), ajustados por EM | sim | não | [geocoder-gmm-solver](geocoder-gmm-solver/README.pt-BR.md) |
| `RansacSolver` | centro com maior consenso de pontos, refinado pela média | sim (semente fixa) | não | [geocoder-ransac-solver](geocoder-ransac-solver/README.pt-BR.md) |
| `GeoMedianSolver` | ponto que minimiza a soma das distâncias (Weiszfeld) | sim | não | [geocoder-geomedian-solver](geocoder-geomedian-solver/README.pt-BR.md) |
| `DbscanSolver` | centróide do maior cluster por densidade | sim | não | [geocoder-dbscan-solver](geocoder-dbscan-solver/README.pt-BR.md) |
| `MarkovSolver` | posterior bayesiana amostrada por MCMC | não | **sim (95%)** | [geocoder-markov-solver](geocoder-markov-solver/README.pt-BR.md) |
| `KdeSolver` | pico da densidade de kernel (mean-shift) | sim | não | [geocoder-kde-solver](geocoder-kde-solver/README.pt-BR.md) |
| `BootstrapSolver` | mediana geométrica de reamostragens | não | **sim (95%)** | [geocoder-bootstrap-solver](geocoder-bootstrap-solver/README.pt-BR.md) |
| `PsoSolver` | enxame de partículas minimizando uma perda robusta | não | não | [geocoder-pso-solver](geocoder-pso-solver/README.pt-BR.md) |
| `AnnealingSolver` | passeio aleatório com resfriamento sobre a mesma perda | não | não | [geocoder-annealing-solver](geocoder-annealing-solver/README.pt-BR.md) |

## Qual usar?

A página `/evaluation` do serviço roda todos os solvers nos exemplos sintéticos (com verdade conhecida) e a página de
cada problema sugere o melhor para o formato dos pontos. Erro médio, em metros, por tipo de problema:

| Tipo | Gmm | Ransac | GeoMedian | Bootstrap | Pso | Annealing | Dbscan | Markov | Kde |
|---|--:|--:|--:|--:|--:|--:|--:|--:|--:|
| Poucos pontos (≤ 5) | 10,4 | 10,4 | 14,0 | 14,0 | 12,6 | 12,6 | 10,4 | ~12 | 16,8 |
| Duas entradas | 0,6 | 0,6 | 7,2 | 7,2 | 1,3 | 1,3 | 0,6 | dezenas | 0,6 |
| Com outliers | 1,4 | 1,4 | 1,5 | 1,4 | 1,2 | 1,2 | 1,5 | ~1,4 | 2,4 |
| Alongado | 6,3 | 12,8 | 5,7 | 6,1 | 15,6 | 15,6 | 15,9 | 3,1 | 48,9 |
| Ruído alto | 2,2 | 2,2 | 3,5 | 3,5 | 3,7 | 3,7 | 5,0 | 2,4 | 16,3 |
| Limpo | 0,5 | 0,6 | 0,7 | 0,7 | 0,8 | 0,8 | 0,8 | 0,7 | 2,7 |

`MarkovSolver`, `BootstrapSolver`, `PsoSolver` e `AnnealingSolver` são estocásticos, então os números deles variam
entre execuções. Os exemplos são poucos (15), então
use a tabela como orientação, não como garantia. Os dados reais não têm verdade conhecida e não entram na avaliação.

Regras práticas:

- **Quer só o melhor palpite, sem ajustes:** `GmmSolver`.
- **Precisa saber a incerteza** ("a verdade está a até X m com 95%"): `MarkovSolver` (ou `BootstrapSolver`, mais rápido).
- **O local tem mais de uma entrada** ou grupos separados: `DbscanSolver`, `KdeSolver`, `RansacSolver` ou `GmmSolver`.
  Evite `GeoMedianSolver` e `MarkovSolver` (ficam entre os grupos).
- **Local alongado** (campus, rua): `MarkovSolver` ou `GeoMedianSolver`.
- **Linha de base** simples e explicável: `GeoMedianSolver`.

## Como o resultado é calculado (visão comum)

1. Projeta lat/lng em metros em torno do centróide.
2. Estima o centro $\hat\mu$ por um critério robusto (cada solver tem o seu).
3. Reprojeta para lat/lng e calcula a confiança.

A mediana de uma distância 2D com ruído gaussiano isotrópico $\sigma$ vale $\sigma\sqrt{2\ln 2}\approx1{,}177\,\sigma$
(distribuição de Rayleigh). Vários solvers usam essa relação para estimar $\sigma$ sem ser afetados por outliers.

## Como adicionar um solver

1. Copie um módulo existente (`build.gradle.kts`) para `geocoder-solvers/geocoder-<nome>-solver` e inclua-o em
   `settings.gradle.kts`.
2. Estenda `Solver` (`name` único e `solveFlow` devolvendo `Flow<GeocoderSolution>`).
3. Registre a classe em `src/main/resources/META-INF/services/br.com.sf.geocoder.core.solver.spi.Solver`.
4. Adicione `implementation(project(...))` em `geocoder-app/build.gradle.kts`.
5. Escreva testes (veja os existentes) e um README neste formato: ideia, fórmulas, vantagens, desvantagens, limitações.

Ele aparece automaticamente na lista de solvers, na comparação e na avaliação.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `exp(x), eˣ` | o número e (≈ 2,718) elevado a x |
| `ln, log` | logaritmo natural |
| `lat₀, lng₀` | centro (média) dos pontos, usado como origem do mapa |
| `μ (mi)` | centro verdadeiro que se quer estimar |
| `^ (chapéu, ex.: μ̂, σ̂, f̂)` | valor estimado a partir dos dados |
| `∈` | pertence a (está dentro do intervalo) |
| `π` | 3,14159… |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
| `k` | número de iterações (repetições) |
