[English](README.md) | **Português**

# GmmSolver: separar os pontos bons dos errados

Classes no código: `GmmSolver`, `GmmEstimator`

## 1. O que este solver faz

Este método olha para as coordenadas e tenta responder duas coisas ao mesmo tempo: **quais pontos são confiáveis** e
**onde é o centro dos confiáveis**. A resposta é esse centro.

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

- **Curva do sino (gaussiana):** um desenho em forma de sino que diz "perto do centro é comum, longe é raro". O erro de
  um GPS costuma se comportar assim.
- **σ (letra grega "sigma"):** a largura do sino, ou seja, quantos metros o GPS costuma errar.
- **Probabilidade:** um número de 0 a 1 que mede a chance de algo. 0 é impossível, 1 é certeza.
- **EM:** nome do método de "chutar e corrigir" usado aqui (do inglês *Expectation-Maximization*).

## 3. A ideia em uma analogia

Um professor tem as respostas de uma turma. Algumas são sérias e outras são chutes, mas ele não sabe quais. Ele então faz
duas coisas, várias vezes: calcula a chance de cada resposta ser séria e refaz o gabarito confiando mais nas sérias.

## 4. A matemática, passo a passo

### Passo 1: dois tipos de ponto

Supomos que cada coordenada é de um tipo:

- **boa:** está perto do lugar, com o erro normal do GPS (segue a curva do sino);
- **errada:** pode estar em qualquer lugar de um retângulo que envolve todos os pontos. A área desse retângulo se chama
  `A`, medida em metros quadrados. Como o ponto errado pode cair em qualquer parte, cada metro quadrado tem a mesma
  chance: `1 / A`.

Fontes: [1], [2].

### Passo 2: um número para "quantos são bons"

Chamamos de `π` (letra grega "pi") a fração de pontos bons. Atenção: aqui **não** é o 3,14. Se `π = 0,8`, estamos
supondo que 80% dos pontos são bons. O método começa com esse valor e depois corrige.

### Passo 3: a nota de cada tipo para um ponto

Seja `d` a distância, em metros, do ponto até o centro atual.

```text
nota de "bom"    = π × exp(−d² / (2 × σ²)) / (2 × 3,14159 × σ²)
nota de "errado" = (1 − π) × 1 / A
```

`exp(x)` é o número 2,718 elevado a `x`. Com expoente negativo, o resultado encolhe quando `d` cresce. A divisão por
`2 × 3,14159 × σ²` serve para o sino "somar 1" no total: um sino largo precisa ser mais baixo.

Fontes: [1].

### Passo 4: a chance de o ponto ser bom

É a parte da nota "bom" no total das duas notas. Chamamos essa chance de `r`:

```text
r = nota de "bom" / (nota de "bom" + nota de "errado")
```

**Exemplo:** se "bom" deu 0,009 e "errado" deu 0,001, então `r = 0,009 / 0,010 = 0,9`, ou 90% de chance de ser bom.

![A nota "bom" e a nota "errado" de um ponto, conforme a distância ao centro, e a chance `r` que sai delas.](step-scores.pt-BR.svg)

*Figura: A nota "bom" e a nota "errado" de um ponto, conforme a distância ao centro, e a chance `r` que sai delas.*

Fontes: [3].

### Passo 5: corrigir o centro

Agora calculamos uma média em que cada ponto vale o seu `r`. O sinal `Σ` significa "some para todos os pontos".

```text
novo centro x = Σ(r × x) / Σ r
novo centro y = Σ(r × y) / Σ r
```

**Exemplo** com três pontos numa linha, nas posições 10, 12 e 100, com `r` iguais a 1, 1 e 0,01:
`(1×10 + 1×12 + 0,01×100) / (1 + 1 + 0,01) = 23 / 2,01 ≈ 11,4`. A média comum daria 40,7.

![A chance `r` de cada ponto e o centro novo: a média comum é puxada por F, a média com peso `r` não.](step-centre.pt-BR.svg)

*Figura: A chance `r` de cada ponto e o centro novo: a média comum é puxada por F, a média com peso `r` não.*

Fontes: [2], [3].

### Passo 6: corrigir a largura e a fração

```text
novo σ² = Σ(r × d²) / (2 × Σ r)      (dividimos por 2 porque há duas direções: leste-oeste e norte-sul)
novo π  = Σ r / n                     (n é o número de pontos)
```

Fontes: [2].

### Passo 7: repetir

Com centro, `σ` e `π` novos, as chances `r` mudam. Repetimos os passos 3 a 6 até o centro parar de se mexer.

![As rodadas do chutar e corrigir: o centro e o `σ` se acomodam em poucas rodadas.](step-rounds.pt-BR.svg)

*Figura: As rodadas do chutar e corrigir: o centro e o `σ` se acomodam em poucas rodadas.*

Fontes: [3].

### O desenho

![Desenho de como o GmmSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `GmmSolver` responde `x = 3,8` m e `y = 4,2` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. Ponto **bom** é o medido perto do lugar certo; ponto **errado** pode estar em qualquer
lugar da área.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. calcule a área A e a nota de um ponto errado
3. faça o primeiro chute: centro, σ e π
4. repita até 200 vezes:
     a) para cada ponto, calcule r, a chance de ser bom
     b) calcule o centro novo
     c) calcule o σ novo
     d) calcule o π novo
     e) se o centro andou menos de 0,0001 m, pare
5. converta o centro para latitude e longitude
6. confiança = média dos r
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: a área e a nota do ponto errado

`A` é a área do menor retângulo (lados leste-oeste e norte-sul) que contém todos os pontos:

```text
A = (maior x − menor x) × (maior y − menor y)        (nunca menor que 1 000 000 m², que é 1 km²)
```

Um ponto errado pode cair em qualquer lugar, então cada metro quadrado tem a mesma chance: `1 / A`.

### Linha 3: o primeiro chute

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

- **centro:** o ponto mediano (mediana dos `x` e mediana dos `y`);
- **σ** (letra grega "sigma", o tamanho do erro normal do GPS, em metros): a mediana das distâncias até esse centro,
  dividida por `1,177`, nunca menor que 0,5 m. O `1,177` vem de uma propriedade do erro em duas direções: metade dos pontos
  cai a menos de `1,177 × σ` do centro;
- **π** (letra grega "pi"; aqui **não** é 3,14): a fração de pontos bons, chutada em `0,8`.

### Linha 4 a: a chance de cada ponto ser bom

Com `d` = distância do ponto ao centro:

```text
nota "bom"    = π × exp(−d² / (2 × σ²)) / (2 × 3,14159 × σ²)
nota "errado" = (1 − π) / A
r = nota "bom" / (nota "bom" + nota "errado")
```

`exp(a)` é o número 2,718 elevado a `a`; `d²` é `d × d`. Essas duas notas são explicadas no Passo 3 da seção 4.

![A nota "bom" e a nota "errado" de um ponto, conforme a distância ao centro, e a chance `r` que sai delas.](step-scores.pt-BR.svg)

*Figura: A nota "bom" e a nota "errado" de um ponto, conforme a distância ao centro, e a chance `r` que sai delas.*

### Linha 4 b: o centro novo

Média em que cada ponto conta na proporção do seu `r`:

```text
x novo = (r₁ × x₁ + r₂ × x₂ + ...) / (r₁ + r₂ + ...)
```

O mesmo para `y`. Se a soma dos `r` for praticamente zero (nenhum ponto parece bom), o algoritmo para.

![A chance `r` de cada ponto e o centro novo: a média comum é puxada por F, a média com peso `r` não.](step-centre.pt-BR.svg)

*Figura: A chance `r` de cada ponto e o centro novo: a média comum é puxada por F, a média com peso `r` não.*

### Linha 4 c: o σ novo

Mede-se `d` de cada ponto até o centro **novo** e faz-se:

```text
σ² novo = (r₁ × d₁² + r₂ × d₂² + ...) / (2 × (r₁ + r₂ + ...))
σ novo = √(σ² novo)                                  (nunca menor que 0,5 m)
```

`√` é a raiz quadrada. O `2` aparece porque o erro acontece em duas direções. **Exemplo:** dois pontos com `r = 1`, a 3 m
e 5 m: `σ² = (9 + 25) / (2 × 2) = 8,5`, e `σ ≈ 2,9 m`.

### Linha 4 d: o π novo

`π = (soma dos r) / n`, limitado entre 0,01 e 0,99. **Exemplo:** soma 36 com 40 pontos: `π = 0,9`.

### Linha 4 e: quando parar

Mede-se a distância entre o centro antigo e o novo; abaixo de um décimo de milímetro, ele já não muda.

![As rodadas do chutar e corrigir: o centro e o `σ` se acomodam em poucas rodadas.](step-rounds.pt-BR.svg)

*Figura: As rodadas do chutar e corrigir: o centro e o `σ` se acomodam em poucas rodadas.*

### Linha 5: voltar para latitude e longitude

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 6: a confiança

É a média dos `r` da última rodada: `(r₁ + r₂ + ... + rₙ) / n`.

Fontes: [3], [4].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `k` | número de repetições da linha 4 da seção 5 | no máximo 200 |
| `log n` | "logaritmo de n": quantas vezes dá para dividir n ao meio até chegar em 1 | com n = 1 024, vale 10 |

### Montando a conta

1. Para cada ponto, calcular `d` e `r` é um cálculo de ponto. Uma repetição olha os `n` pontos: **n cálculos**.
2. Há `k` repetições: **k × n cálculos**.
3. No pior caso `k = 200`: **200 × n**.
4. Antes de tudo, achar as medianas exige ordenar os pontos, o que custa cerca de `n × log n`.

### Um exemplo com números

Com 40 pontos, no pior caso: `200 × 40 = 8 000` cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(k·n + n·log n)`. Como `k` nunca passa de 200, o custo cresce praticamente em linha reta com `n`.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Guardamos `x`, `y` e `r` de cada ponto: três listas de tamanho `n`, ou seja, `O(n)`.

## 7. Pontos fortes

- Descobre sozinho quais pontos são ruins, sem você definir um corte.
- Sempre dá a mesma resposta para os mesmos dados.
- Foi o mais preciso nos testes.

## 8. Pontos fracos e limitações

- Imagina uma nuvem redonda: em lugares compridos, como uma rua, erra mais.
- Se houver um segundo lugar com muitos pontos, trata-o como erro.
- O "chutar e corrigir" pode parar em uma resposta que só é a melhor nas redondezas.
- Não informa um raio de incerteza.

## 9. Usando em outro problema

Use quando os dados são "um padrão mais lixo": um sensor que às vezes falha, ou preços com anúncios absurdos. Troque a
distância no mapa pela diferença entre valores, e a área `A` pela largura da faixa de valores possíveis.

## 10. Como foi nos testes do projeto

Erro médio de cerca de 2,5 m, o melhor do projeto; pior caso cerca de 10 m.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `Σ` | some para todos os pontos |
| `²` | o número vezes ele mesmo |
| `σ (sigma)` | quanto o GPS costuma errar, em metros |
| `exp(x)` | o número 2,718 elevado a x |
| `π` | neste método, a fração de pontos bons (não é 3,14) |
| `r` | chance de um ponto ser bom |
| `A` | área do retângulo que envolve os pontos |
| `k` | número de repetições |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Banfield, J. D.; Raftery, A. E. (1993). Model-based Gaussian and non-Gaussian clustering. *Biometrics*, 49(3), 803–821. DOI: [10.2307/2532201](https://doi.org/10.2307/2532201)
    - Sustenta: misturar curvas em sino com um grupo extra de "ruído" espalhado pela área toda.
2. Bishop, C. M. (2006). *Pattern Recognition and Machine Learning*, chapter 9. Springer. ISBN 978-0387310732.
    - Sustenta: explicação em livro-texto das misturas de curvas em sino e das fórmulas que corrigem centro, largura e proporções.
3. Dempster, A. P.; Laird, N. M.; Rubin, D. B. (1977). Maximum likelihood from incomplete data via the EM algorithm. *Journal of the Royal Statistical Society, Series B*, 39(1), 1–22. DOI: [10.1111/j.2517-6161.1977.tb01600.x](https://doi.org/10.1111/j.2517-6161.1977.tb01600.x)
    - Sustenta: o método EM: estimar a chance de cada ponto, corrigir os valores e repetir.
4. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Sustenta: a distribuição de Rayleigh, que descreve o tamanho de um erro em duas direções; a mediana dela é √(2 × ln 2) × σ ≈ 1,177 × σ.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- a proporção inicial de pontos bons (0,8), seus limites (0,01 a 0,99), o menor `σ` (0,5 m), a menor área (1 km²) e o limite de 200 rodadas;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
