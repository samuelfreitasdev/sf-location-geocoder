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

## Por que não usar só a média, a mediana ou a moda?

São as três formas mais conhecidas de resumir vários valores em um. Elas são úteis (os solvers usam as ideias por trás
delas), mas **sozinhas** falham em situações comuns de entrega. Os exemplos abaixo usam números inventados, em metros, e
pequenos o bastante para conferir à mão.

- **Média:** soma dos valores dividida pela quantidade.
- **Mediana:** o valor do meio da lista ordenada (veja [Mediana](#mediana)). Com pontos no mapa, calcula-se uma para o `x`
  e outra para o `y`, separadamente.
- **Moda:** o valor que mais se repete.

Nos exemplos em linha reta, pense em entregas ao longo de uma rua: só o `x` importa.

### A média é puxada por um único erro

No [exemplo comum](#o-exemplo-comum), cinco medições são boas e F é errada.

```text
média de x = (0 + 6 + 2 + 7 + 4 + 60) / 6 = 79 / 6 ≈ 13,2
média de y = (0 + 2 + 7 + 8 + 4 + 40) / 6 = 61 / 6 ≈ 10,2

x em ordem: 0, 2, 4, 6, 7, 60   → mediana = (4 + 6) / 2 = 5
y em ordem: 0, 2, 4, 7, 8, 40   → mediana = (4 + 7) / 2 = 5,5
```

A média cai em `(13,2; 10,2)`, longe das cinco medições boas. A mediana, `(5; 5,5)`, fica no meio delas. Aqui a mediana
resolve e a média não.

### A média inventa um lugar entre duas entradas

Um shopping tem a entrada A perto de `x = 0` e a entrada B perto de `x = 100`. Foram três entregas em A e duas em B:
`0, 1, 2, 100, 101`.

```text
média   = (0 + 1 + 2 + 100 + 101) / 5 = 204 / 5 = 40,8
mediana = valor do meio de 0, 1, 2, 100, 101 = 2
```

Ninguém entregou perto de `40,8`: a entrega mais próxima está a 38,8 m. Pode ser uma parede ou um lugar sem acesso. A
mediana fica em A, o grupo maior.

### A mediana também cai no vazio

**Com os grupos empatados**, o "meio" fica entre eles. Em `0, 1, 100, 101`:

```text
mediana = (1 + 100) / 2 = 50,5
```

**Em duas dimensões, mesmo com quantidade ímpar.** Três entregas em `(0, 50)`, `(50, 0)` e `(100, 100)`:

```text
x em ordem: 0, 50, 100   → mediana = 50
y em ordem: 0, 50, 100   → mediana = 50
```

A resposta, `(50, 50)`, pega o `x` de uma entrega e o `y` de outra. Nenhuma entrega foi ali: a mais próxima está a 50 m.

### A moda quase nunca existe em coordenadas

O GPS quase nunca repete exatamente o mesmo número. No exemplo comum, os valores de `x` são `0, 6, 2, 7, 4, 60`: cada um
aparece uma vez, e não há moda.

A saída usual é dividir a rua em trechos e contar quantas entregas caem em cada um. Mas a resposta passa a depender de
onde os cortes são feitos. Entregas em `8, 9, 11, 12, 40, 41, 42`, com trechos de 10 m:

| Trecho | Entregas | Quantidade |
|---|---|--:|
| de 0 até antes de 10 | 8, 9 | 2 |
| de 10 até antes de 20 | 11, 12 | 2 |
| de 40 até antes de 50 | 40, 41, 42 | 3 |

A moda escolhe o trecho dos 40 m, com 3 entregas. Mas há **quatro** entregas juntas perto de `10`: o corte partiu o grupo
maior ao meio.

### A moda ignora os outros locais

Com 51 entregas na entrada A e 49 na B, a resposta é A, e nada avisa que B existe. Se chegarem mais três entregas em B
(51 contra 52), a resposta pula 100 m de uma vez.

### Nenhuma das três sabe qual é o lugar certo

Se a porta fica em `x = 0`, mas o motorista costuma marcar a entrega no estacionamento, perto de `x = 80`, teremos, por
exemplo, `0, 1, 80, 81, 82`:

```text
média   = (0 + 1 + 80 + 81 + 82) / 5 = 244 / 5 = 48,8
mediana = 80
moda (contando por trechos de 10 m) = perto de 80, onde há mais entregas
```

A média cai no meio do caminho, e as outras duas apontam o estacionamento. Os dados dizem onde as entregas foram
**marcadas**, não onde deveriam ser. Nenhum solver deste projeto corrige isso sozinho (veja os casos enviesados na
[avaliação](../docs/evaluation.pt-BR.md)).

### O que o projeto faz no lugar

| Problema | Ideia usada | Onde | O que continua sem resolver |
|---|---|---|---|
| média puxada por erros | achar o ponto com a menor soma de distâncias (mediana geométrica) | [GeoMedian](geocoder-geomedian-solver/README.pt-BR.md) | com grupos empatados, pode parar entre eles |
| moda depende dos cortes | somar um "sino" sobre cada ponto e subir até o topo mais alto, sem trechos | [KDE](geocoder-kde-solver/README.pt-BR.md) | a largura do sino precisa ser escolhida; responde só um topo |
| vários locais | separar os pontos em grupos e usar o maior | [DBSCAN](geocoder-dbscan-solver/README.pt-BR.md) | responde só o maior grupo |

Nenhum deles sabe se o ponto é acessível: para isso seria preciso um mapa, com ruas e entradas.
