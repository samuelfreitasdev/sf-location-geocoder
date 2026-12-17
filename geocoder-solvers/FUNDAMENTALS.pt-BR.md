[English](FUNDAMENTALS.md)

# Fundamentos

As contas que vários solvers usam, explicadas uma vez, e o exemplo comum a todos. Índice dos solvers: [README](README.pt-BR.md).

## Metros

Latitude e longitude são ângulos (graus), não metros. Para fazer contas de distância, cada ponto vira um par de números em
metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O "centro" aqui é a média das latitudes
(`lat0`) e a média das longitudes (`lng0`) de todos os pontos.

```text
x = (longitude − lng0) × 111 320 × cos(lat0)
y = (latitude − lat0) × 111 132
```

`111 132` é quantos metros tem um grau de latitude. Um grau de longitude mede `111 320` m no equador e encolhe conforme
nos afastamos dele; o `cos` (cosseno, uma tecla da calculadora) de `lat0` faz esse desconto.

**Exemplo:** com `lat0 = −8`, `cos(−8°) ≈ 0,990`. Um ponto 0,001 grau a leste do centro fica em
`x = 0,001 × 111 320 × 0,990 ≈ 110 m`. Coordenadas inválidas (que não são números) são descartadas antes.

## Distância

A **distância** entre dois lugares é a do teorema de Pitágoras. Se um está 3 m a leste e 4 m ao norte do outro, a
distância é `√(3² + 4²) = √25 = 5 m` (`√` é a raiz quadrada; `3²` é 3 × 3).

## Mediana

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

## Sigma

`σ` (letra grega "sigma") é o **tamanho do erro normal** do GPS, em metros: quanto um ponto bom costuma cair longe do lugar
certo. Ele é calculado assim:

1. acha-se o **ponto mediano**: o `x` é a mediana de todos os `x`, e o `y` é a mediana de todos os `y`;
2. mede-se a distância de cada ponto até ele;
3. pega-se a mediana dessas distâncias e divide-se por `1,177`.

O `1,177` vem de uma propriedade do erro em duas direções: metade dos pontos cai a menos de `1,177 × σ` do centro.
**Exemplo:** se a mediana das distâncias é 5,9 m, então `σ = 5,9 / 1,177 ≈ 5 m`.

## Sorteios

Um **número sorteado em sino**, que aqui chamamos de `g`, é um número aleatório que costuma ser pequeno: em cerca de 68%
das vezes fica entre `−1` e `1`, em 95% entre `−2` e `2`, e quase nunca passa de `3` para um lado ou outro. Metade das
vezes é negativo. O computador tem uma função pronta para sorteá-lo.

Um **número sorteado por igual**, que aqui chamamos de `u`, é um número aleatório entre 0 e 1 em que todos os valores têm
a mesma chance. Serve para decidir coisas "com certa probabilidade": `u < 0,8` acontece em 80% das vezes.

## Voltar para latitude e longitude

Fazemos a conta ao contrário: `longitude = lng0 + x / (111 320 × cos(lat0))` e `latitude = lat0 + y / 111 132`.

## O exemplo comum

Seis lugares, em metros a leste (`x`) e ao norte (`y`) de um ponto de referência na latitude −8 e longitude −34,9. De A a E
são medições boas; F é uma medição errada.

| Ponto | `x` | `y` |
|---|--:|--:|
| A | 0 | 0 |
| B | 6 | 2 |
| C | 2 | 7 |
| D | 7 | 8 |
| E | 4 | 4 |
| F | 60 | 40 |

![Os seis pontos de exemplo, a média simples e a região onde caem as respostas](diagrams/example.pt-BR.svg)

A média simples (soma dividida por 6) dá `x = 13,2` e `y = 10,2`: longe de todos os pontos bons, por causa de F. Estas são
as respostas dos solvers. A **confiança** vai de 0 a 1 e diz quanto o solver confia na resposta; cada documento explica como
a calcula.

| Solver | `x` (m) | `y` (m) | Confiança |
|---|--:|--:|--:|
| `GmmSolver` | 3,8 | 4,2 | 0,83 |
| `RansacSolver` | 3,8 | 4,2 | 0,83 |
| `GeoMedianSolver` | 4,2 | 4,2 | 0,83 |
| `DbscanSolver` | 3,8 | 4,2 | 0,83 |
| `KdeSolver` | 4,3 | 4,4 | 0,83 |
| `MarkovSolver` | 4,3 | 4,5 | 0,80 |
| `BootstrapSolver` | 4,4 | 4,3 | 0,83 |
| `PsoSolver` | 4,1 | 4,3 | 0,83 |
| `AnnealingSolver` | 4,1 | 4,3 | 0,83 |

Todos ignoram F. As diferenças são de centímetros a meio metro: cada um define "o centro" de um jeito (média do grupo,
menor soma de distâncias, topo da montanha, e assim por diante). Os solvers com sorteio foram rodados com a semente 1 (um
número de partida que faz o sorteio se repetir). Um teste automático confere esta tabela com o código.

Para redesenhar as figuras: `python3 geocoder-solvers/diagrams/generate.py`.
