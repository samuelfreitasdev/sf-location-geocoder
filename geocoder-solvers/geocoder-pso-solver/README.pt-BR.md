[English](README.md) | **Português**

# PsoSolver: o bando de pássaros

Classes no código: `PsoSolver`, `ParticleSwarm`

## 1. O que este solver faz

Solta 30 "exploradores" no mapa. Eles se movem, contam uns aos outros onde estão os melhores lugares e convergem para a
resposta.

## 2. Antes de começar

Estas ideias valem para todos os solvers:

- **Entrada:** as coordenadas anotadas para um mesmo lugar, cada uma com latitude e longitude. **Saída:** uma única
  coordenada, a mais provável, e uma **confiança** de 0 a 1.
- **n:** o número de coordenadas na entrada. Se há 40 coordenadas, `n = 40`.
- **Metros em vez de graus:** antes das contas, cada coordenada vira uma posição `x` (metros para leste) e `y` (metros
  para norte) a partir do meio dos pontos. A resposta é convertida de volta no fim.
- **Distância:** entre duas posições é o teorema de Pitágoras: `√(diferença em x² + diferença em y²)`. O `²` quer dizer
  "o número vezes ele mesmo" e `√` é a raiz quadrada.
- **Média:** soma dividida pela quantidade. **Mediana:** o valor do meio depois de colocar em ordem. Em
  `10, 11, 12, 13, 100`, a média é 29,2 e a mediana é 12.
- **Ponto errado (outlier):** uma coordenada muito longe das outras.

Palavras próprias deste solver:

- **PSO:** abreviação em inglês de "otimização por enxame de partículas".
- **Otimizar:** procurar o melhor valor.
- **Partícula:** um explorador, com uma posição e uma velocidade.
- **Nota de erro (perda):** um número que diz quão ruim é um lugar. Menor é melhor.
- **Logaritmo (`ln`):** função que cresce cada vez mais devagar.
- **σ ("sigma"):** quantos metros o GPS costuma errar.

## 3. A ideia em uma analogia

Um bando procura comida. Cada pássaro lembra o melhor lugar que achou e sabe qual foi o melhor de todo o bando.

## 4. A matemática, passo a passo

### Passo 1: dar nota a um lugar

```text
nota(lugar) = Σ ln(1 + (d / σ)²)
```

`Σ` significa "some para todos os pontos" e `d` é a distância do lugar até um ponto. Dividir `d` por `σ` mede a distância
em "quantos erros normais". O `ln` segura os pontos muito distantes:

| Distância | Soma na nota com `ln` | Somaria sem `ln` |
|---|--:|--:|
| `σ` | 0,7 | 1 |
| `10 × σ` | 4,6 | 100 |
| `100 × σ` | 9,2 | 10 000 |

`σ` é estimado como a mediana das distâncias até o ponto mediano, dividida por 1,177.
O **ponto mediano** tem como `x` a mediana (valor do meio) dos `x` e como `y` a mediana dos `y`; o `1,177` é explicado na
linha 2 da seção 5.

![A nota de um ponto sem o `ln` e com o `ln`: o `ln` impede que um ponto longe domine a nota.](step-loss.pt-BR.svg)

*Figura: A nota de um ponto sem o `ln` e com o `ln`: o `ln` impede que um ponto longe domine a nota.*

Fontes: [1], [2].

### Passo 2: mover um explorador

Cada explorador tem uma posição `x` e uma velocidade `v` (quanto ele anda por rodada). A cada rodada:

```text
v = 0,72 × v                                (continua na direção em que ia)
  + 1,49 × r₁ × (meu melhor − x)            (puxão para o melhor lugar dele)
  + 1,49 × r₂ × (melhor do bando − x)       (puxão para o melhor lugar do grupo)
x = x + v
```

`r₁` e `r₂` são números sorteados entre 0 e 1.

![Como a velocidade nova é montada: embalo, puxão ao melhor da partícula e puxão ao melhor do bando.](step-velocity.pt-BR.svg)

*Figura: Como a velocidade nova é montada: embalo, puxão ao melhor da partícula e puxão ao melhor do bando.*

Fontes: [3], [4], [5].

### Passo 3: um exemplo numa linha

`x = 0`, `v = 1`, meu melhor = 2, melhor do bando = 5, `r₁ = r₂ = 0,5`:

```text
v = 0,72×1 + 1,49×0,5×2 + 1,49×0,5×5 = 0,72 + 1,49 + 3,73 = 5,94
x = 0 + 5,94 = 5,94
```

### O desenho

![Desenho de como o PsoSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `PsoSolver` responde `x = 4,1` m e `y = 4,3` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. **Partícula** é o nome de um explorador.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. calcule σ, o tamanho do erro normal
3. coloque 30 partículas na área, paradas
4. anote o melhor lugar de cada partícula e o melhor do grupo
5. calcule a velocidade máxima
6. repita 120 vezes; em cada vez, para cada uma das 30 partículas:
     a) calcule a velocidade nova
     b) mova a partícula
     c) calcule a nota do lugar novo
     d) atualize o melhor da partícula e o melhor do grupo
7. resposta = melhor do grupo, convertido para latitude e longitude
8. calcule a confiança
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: calcular σ

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

`σ` (letra grega "sigma") é o **tamanho do erro normal** do GPS, em metros: quanto um ponto bom costuma cair longe do lugar
certo. Ele é calculado assim:

1. acha-se o **ponto mediano**: o `x` é a mediana de todos os `x`, e o `y` é a mediana de todos os `y`;
2. mede-se a distância de cada ponto até ele;
3. pega-se a mediana dessas distâncias e divide-se por `1,177`.

O `1,177` vem de uma propriedade do erro em duas direções: metade dos pontos cai a menos de `1,177 × σ` do centro.
**Exemplo:** se a mediana das distâncias é 5,9 m, então `σ = 5,9 / 1,177 ≈ 5 m`. Neste solver, `σ` nunca é menor que 1 m.

### Linha 3: onde as partículas começam

A primeira começa no ponto mediano. Cada uma das outras 29 começa em um ponto sorteado da lista, deslocado um pouco:

```text
x = x do ponto sorteado + g₁ × σ
y = y do ponto sorteado + g₂ × σ
```

Um **número sorteado em sino**, aqui chamado `g`, é um número aleatório quase sempre entre −2 e 2, pequeno na maioria das
vezes, e negativo na metade delas ([mais detalhes](../FUNDAMENTALS.pt-BR.md#sorteios)). `g₁` e `g₂` são dois sorteios diferentes. **Exemplo:** ponto `(10, 20)`, `σ = 5`, `g₁ = 0,6`, `g₂ = −1`: a
partícula começa em `(13, 15)`. A **velocidade** (quanto ela anda em uma rodada, em metros, em `x` e em `y`) começa em
zero.

### Linha 4: os melhores

A **nota** de um lugar diz quão longe ele está dos pontos: **quanto menor, melhor** (conta do Passo 1 da seção 4). O
melhor de cada partícula é, no começo, o lugar onde ela nasceu. O melhor do grupo é o de menor nota entre os 30.

### Linha 5: a velocidade máxima

```text
largura = maior x − menor x
altura  = maior y − menor y
velocidade máxima = o maior entre σ e (largura + altura) / 10
```

**Exemplo:** área de 80 m × 60 m e `σ = 5`: `(80 + 60) / 10 = 14 m` por rodada.

### Linha 6 a: a velocidade nova

A conta é feita separadamente para `x` e para `y`:

```text
velocidade nova = 0,72 × velocidade atual
                + 1,49 × r₁ × (meu melhor − onde estou)
                + 1,49 × r₂ × (melhor do grupo − onde estou)
```

`r₁` e `r₂` são números sorteados por igual entre 0 e 1 (todos os valores com a mesma chance), novos a cada conta. A
primeira parcela mantém 72% do embalo; a segunda puxa de volta para o melhor que a partícula já achou; a terceira, para o
melhor do grupo. Se o resultado passar da velocidade máxima, é cortado: com máximo 14, um resultado 20 vira 14 e um
resultado −30 vira −14.

![Como a velocidade nova é montada: embalo, puxão ao melhor da partícula e puxão ao melhor do bando.](step-velocity.pt-BR.svg)

*Figura: Como a velocidade nova é montada: embalo, puxão ao melhor da partícula e puxão ao melhor do bando.*

### Linha 6 b: mover

```text
x = x + velocidade em x
y = y + velocidade em y
```

### Linha 6 c e d: nota e melhores

Calcula-se a nota do lugar novo. Se é menor que a melhor nota da partícula, o lugar vira o melhor dela. Se também é menor
que a melhor do grupo, vira o melhor do grupo, e a partícula seguinte já usa essa informação.

![O bando de 30 partículas se juntando ao redor do melhor lugar, em quatro momentos.](step-swarm.pt-BR.svg)

*Figura: O bando de 30 partículas se juntando ao redor do melhor lugar, em quatro momentos.*

### Linha 7: a resposta

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 8: a confiança

É a fração dos pontos que ficam a até `3 × σ` da resposta. **Exemplo:** 36 pontos de 40 dão `36 / 40 = 0,9`.

Fontes: [3], [6].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `P` | número de partículas | 30 |
| `I` | número de rodadas (o I é maiúsculo, de iterações) | 120 |

### Montando a conta

1. A nota de **um** lugar olha os `n` pontos: **n cálculos**.
2. Em uma rodada, cada uma das `P` partículas calcula a sua nota: **P × n**.
3. São `I` rodadas: **I × P × n**.
4. Com os valores do projeto: `120 × 30 × n = 3 600 × n`.

### Um exemplo com números

Com 40 pontos: `3 600 × 40 = 144 000` cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(P·I·n)`. Como `P` e `I` são fixos, o custo cresce em linha reta com `n`.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Os `n` pontos e as `P` partículas: `O(n + P)`.

## 7. Pontos fortes

- Funciona com qualquer nota de erro, sem contas de cálculo avançado.
- Ótimo com pontos errados.

## 8. Pontos fracos e limitações

- Não informa incerteza.
- Vai mal em lugares compridos (cerca de 16 m).
- Usa sorteio: varia um pouco a cada execução.
- Em áreas muito grandes pode precisar de mais partículas.

## 9. Usando em outro problema

Serve para qualquer problema em que você consegue dar nota a uma solução feita de números: ajustar um modelo, posicionar
antenas, calibrar um sensor. Troque a função de nota e o tamanho da posição.

## 10. Como foi nos testes do projeto

Erro médio de cerca de 4,3 m; cerca de 1,2 m com pontos errados.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `Σ` | some para todos os pontos |
| `²` | o número vezes ele mesmo |
| `σ (sigma)` | quanto o GPS costuma errar, em metros |
| `ln` | logaritmo natural |
| `v, x` | velocidade e posição de uma partícula |
| `r₁, r₂` | números sorteados entre 0 e 1 |
| `P, I` | número de partículas e de rodadas |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |
| `g, g₁, g₂` | números sorteados em sino (quase sempre entre −2 e 2) |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Zhang, Z. (1997). Parameter estimation techniques: a tutorial with application to conic fitting. *Image and Vision Computing*, 15(1), 59–76. DOI: [10.1016/S0262-8856(96)01112-2](https://doi.org/10.1016/S0262-8856(96)01112-2)
    - Sustenta: notas que freiam pontos errados, entre elas a que usa ln(1 + (d / σ)²), conhecida como Cauchy.
2. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Sustenta: a distribuição de Rayleigh, que descreve o tamanho de um erro em duas direções; a mediana dela é √(2 × ln 2) × σ ≈ 1,177 × σ.
3. Kennedy, J.; Eberhart, R. (1995). Particle swarm optimization. *Proceedings of ICNN'95, International Conference on Neural Networks*, 4, 1942–1948. DOI: [10.1109/ICNN.1995.488968](https://doi.org/10.1109/ICNN.1995.488968)
    - Sustenta: o enxame de partículas: cada explorador é puxado para o próprio melhor e para o melhor do grupo.
4. Shi, Y.; Eberhart, R. (1998). A modified particle swarm optimizer. *IEEE International Conference on Evolutionary Computation*, 69–73. DOI: [10.1109/ICEC.1998.699146](https://doi.org/10.1109/ICEC.1998.699146)
    - Sustenta: o fator que mantém parte da velocidade anterior (inércia).
5. Clerc, M.; Kennedy, J. (2002). The particle swarm: explosion, stability, and convergence in a multidimensional complex space. *IEEE Transactions on Evolutionary Computation*, 6(1), 58–73. DOI: [10.1109/4235.985692](https://doi.org/10.1109/4235.985692)
    - Sustenta: de onde vêm os valores próximos de 0,72 e 1,49.
6. Eberhart, R. C.; Shi, Y. (2000). Comparing inertia weights and constriction factors in particle swarm optimization. *Proceedings of the 2000 Congress on Evolutionary Computation*, 1, 84–88. DOI: [10.1109/CEC.2000.870279](https://doi.org/10.1109/CEC.2000.870279)
    - Sustenta: testes desses valores junto com um limite de velocidade.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- a nota aplicada a este problema de localização, as 30 partículas, as 120 rodadas, as posições iniciais e o raio `3 × σ` da confiança;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
