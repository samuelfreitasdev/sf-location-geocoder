[English](README.md) | **Português**

# Solvers

Este documento apresenta os nove métodos do projeto. Primeiro vêm as palavras e a matemática necessárias, depois os
métodos e como escolher entre eles.

Para começar: [Fundamentos](FUNDAMENTALS.pt-BR.md) (contas comuns e exemplo com desenhos) e [Resumo para entrevista](INTERVIEW.pt-BR.md).

Para uma visão geral em formato de artigo (em inglês), leia [Estimating Location from Noisy GPS Coordinates](https://medium.com/@fresamuel/estimating-location-from-noisy-gps-coordinates-61ab94f1a281).

## O que um solver recebe e devolve

Um **solver** é um método para responder a uma pergunta: "dadas várias coordenadas anotadas para o mesmo lugar, onde o
lugar fica?".

- **Entrada:** uma lista de coordenadas, cada uma com latitude e longitude.
- **Saída:** uma coordenada sugerida e uma **confiança**, um número de 0 a 1. Cada solver calcula a confiança de um jeito,
  explicado no documento dele.
- Coordenadas inválidas são descartadas. Sem nenhuma, o resultado é vazio. Com uma só, o resultado é ela mesma.

## A matemática que todos usam

Leia esta parte antes de qualquer solver. Cada item usa apenas o que veio antes.

1. **n** é o número de coordenadas na entrada. Com 40 coordenadas, `n = 40`.
2. **Somatório `Σ`** (letra grega "sigma" maiúscula) quer dizer "some para todos". Se as distâncias são 2, 3 e 5, então a
   soma delas é `2 + 3 + 5 = 10`.
3. **Média** é a soma dividida pela quantidade. **Mediana** é o valor do meio depois de colocar em ordem. Em
   `10, 11, 12, 13, 100` a média é 29,2 e a mediana é 12: o 100 estraga a média, mas não a mediana.
4. **Quadrado `²`** é o número vezes ele mesmo: `3² = 9`. **Raiz quadrada `√`** é o caminho de volta: `√9 = 3`.
5. **Metros em vez de graus.** Latitude e longitude são ângulos, e um grau de longitude mede menos metros longe do
   equador. Por isso os solvers desenham um mapa plano, em metros, com o centro na média dos pontos. `x` é quanto o ponto
   está a leste do centro, e `y`, quanto está ao norte:

```text
x = (longitude − longitude do centro) × 111 320 × cos(latitude do centro)
y = (latitude − latitude do centro) × 111 132
```

   `111 132` é quantos metros tem um grau de latitude. `cos` (cosseno) é o fator que encolhe o grau de longitude: vale 1
   no equador e diminui em direção aos polos. A resposta é convertida de volta para graus no fim.

6. **Distância** entre dois pontos do mapa é o teorema de Pitágoras. Se um está 3 m a leste e 4 m ao norte do outro, a
   distância é `√(3² + 4²) = √25 = 5` metros.
7. **`exp(x)`** é o número 2,718 elevado a `x`. Com `x` negativo, dá um número entre 0 e 1 que encolhe depressa: serve
   para dizer "longe vale quase nada".
8. **`ln(x)`**, o logaritmo natural, cresce cada vez mais devagar: `ln 2 ≈ 0,7` e `ln 10 001 ≈ 9,2`. O sinal `≈`
   significa "aproximadamente".
9. **σ** (letra grega "sigma" minúscula) é o quanto os pontos costumam ficar afastados do centro, em metros.
10. **Curva do sino (gaussiana):** muitos valores perto do centro, poucos longe. A uma distância `d`, a altura dela é
    `exp(−d² / (2 × σ²))`: vale 1 em `d = 0`, 0,61 em `d = σ`, 0,14 em `d = 2σ` e 0,01 em `d = 3σ`.
11. **Outlier** é um ponto errado, muito longe dos outros.

## Quanto custa: a notação O

"Custo" é quanto trabalho o computador faz. A **notação O** diz como esse trabalho cresce quando há mais pontos, sem se
importar com números fixos. `log n` é quantas vezes dá para dividir `n` ao meio até chegar em 1 (para 1 024, são 10).

| Notação | Nome | Se os pontos ficam 10 vezes mais |
|---|---|---|
| `O(1)` | constante | o trabalho não muda |
| `O(n)` | linear | 10 vezes mais |
| `O(n log n)` | quase linear (o custo de colocar em ordem) | um pouco mais que 10 vezes |
| `O(n²)` | quadrático (`n × n`) | 100 vezes mais |

Os números fixos, que a notação esconde, importam na prática: um método linear que faz 32 000 contas por ponto é mais
lento que um quadrático enquanto há poucos pontos.

A tabela mostra quantas vezes cada solver olha uma coordenada no **pior caso**, em ordem de grandeza:

| Solver | 100 pontos | 10 000 pontos | Cresce como |
|---|--:|--:|---|
| `GmmSolver` | 20 mil | 2 milhões | linear |
| `RansacSolver` | 20 mil | 2 milhões | quadrático até 100 pontos, depois linear |
| `GeoMedianSolver` | 20 mil | 2 milhões | linear |
| `PsoSolver` | 360 mil | 36 milhões | linear |
| `AnnealingSolver` | 600 mil | 60 milhões | linear |
| `BootstrapSolver` | 2 milhões | 200 milhões | linear |
| `MarkovSolver` | 3 milhões | 320 milhões | linear |
| `DbscanSolver` | mais de 20 mil | mais de 200 milhões | um pouco mais que quadrático |
| `KdeSolver` | 1 milhão | 10 bilhões | quadrático |

## Os solvers

Na tabela, **determinístico** quer dizer que os mesmos pontos dão sempre a mesma resposta. **Raio de incerteza** é uma
distância do tipo "a verdade está a menos de X metros".

| Solver | Ideia em uma linha | Determinístico | Raio de incerteza | Documentação |
|---|---|:-:|:-:|---|
| `GmmSolver` | descobre quais pontos são bons e tira a média deles | sim | não | [geocoder-gmm-solver](geocoder-gmm-solver/README.pt-BR.md) |
| `RansacSolver` | elege o ponto com mais vizinhos e tira a média deles | sim (semente fixa) | não | [geocoder-ransac-solver](geocoder-ransac-solver/README.pt-BR.md) |
| `GeoMedianSolver` | ponto com a menor soma de distâncias | sim | não | [geocoder-geomedian-solver](geocoder-geomedian-solver/README.pt-BR.md) |
| `DbscanSolver` | meio do maior aglomerado de pontos | sim | não | [geocoder-dbscan-solver](geocoder-dbscan-solver/README.pt-BR.md) |
| `MarkovSolver` | passeio ao acaso que visita mais os lugares mais prováveis | não | **sim (95%)** | [geocoder-markov-solver](geocoder-markov-solver/README.pt-BR.md) |
| `KdeSolver` | topo mais alto de uma "montanha" de pontos | sim | não | [geocoder-kde-solver](geocoder-kde-solver/README.pt-BR.md) |
| `BootstrapSolver` | repete o cálculo em 200 sorteios dos próprios pontos | não | **sim (95%)** | [geocoder-bootstrap-solver](geocoder-bootstrap-solver/README.pt-BR.md) |
| `PsoSolver` | 30 exploradores que trocam informação | não | não | [geocoder-pso-solver](geocoder-pso-solver/README.pt-BR.md) |
| `AnnealingSolver` | um explorador que aceita piorar cada vez menos | não | não | [geocoder-annealing-solver](geocoder-annealing-solver/README.pt-BR.md) |

## Qual usar?

A página `/evaluation` do serviço roda todos os solvers nos exemplos sintéticos (com verdade conhecida) e a página de
cada problema sugere o melhor para o formato dos pontos. Os exemplos sintéticos são conjuntos de pontos inventados pelo programa, em que se sabe a resposta certa. Assim dá para
medir o **erro**: a distância, em metros, entre a resposta do solver e a certa. Quanto menor, melhor.

Os tipos de problema: **duas entradas** (os pontos formam dois grupos), **com outliers** (alguns muito errados),
**alongado** (lugar comprido, como uma rua), **ruído alto** (GPS que erra muito) e **limpo** (pontos bem juntos). Erro
médio, em metros:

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

## Como adicionar um solver

1. Copie um módulo existente (`build.gradle.kts`) para `geocoder-solvers/geocoder-<nome>-solver` e inclua-o em
   `settings.gradle.kts`.
2. No código, estenda a classe `Solver` (`name` único e `solveFlow` devolvendo `Flow<GeocoderSolution>`).
3. Registre a classe em `src/main/resources/META-INF/services/br.com.sf.geocoder.core.solver.spi.Solver`.
4. Adicione `implementation(project(...))` em `geocoder-app/build.gradle.kts`.
5. Escreva testes (veja os existentes) e um README em inglês e outro em português, com as mesmas seções numeradas dos existentes. Regra de escrita: nenhuma
   palavra, letra ou símbolo aparece antes de ser explicado, nenhuma conta pula etapa e não se supõe que o leitor conheça
   a área.

Ele aparece automaticamente na lista de solvers, na comparação e na avaliação.

Todo documento de solver termina com referências numeradas a obras publicadas e diz quais escolhas são do próprio projeto. O documento de um solver novo faz o mesmo.
