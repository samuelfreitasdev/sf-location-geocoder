[English](README.md) | **Português**

# RansacSolver: a eleição do centro

Classes no código: `RansacSolver`, `RansacEstimator`

## 1. O que este solver faz

Faz vários pontos "se candidatarem" a centro e fica com aquele que tem mais pontos por perto. A resposta é o meio desses
apoiadores.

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

- **RANSAC:** abreviação em inglês de *RANdom SAmple Consensus*, "consenso de amostras sorteadas".
- **Candidato:** um ponto sorteado para testar se é um bom centro.
- **Voto (inlier):** um ponto que está perto o bastante do candidato.
- **Limiar `t`:** a distância máxima, em metros, para um ponto contar como voto.
- **σ ("sigma"):** quantos metros o GPS costuma errar.
- **Semente:** um número que fixa a sequência de sorteios, para eles se repetirem.

## 3. A ideia em uma analogia

Uma eleição: cada candidato é um ponto, e os eleitores são os pontos que moram perto dele. Vence o mais votado.

## 4. A matemática, passo a passo

### Passo 1: descobrir o que é "perto"

Primeiro achamos o **ponto mediano**: a mediana das posições leste-oeste e a mediana das posições norte-sul. Depois
medimos a distância de cada ponto até ele e pegamos a mediana dessas distâncias.

Para erros de GPS em duas dimensões, essa mediana vale cerca de `1,177 × σ`. Portanto:

```text
σ = mediana das distâncias / 1,177
t = 3 × σ           (nunca menos que 1 metro)
```

Três vezes o erro típico abrange quase todos os pontos bons.

![Como o `σ` e a distância de voto `t` saem das distâncias ao ponto mediano.](step-threshold.pt-BR.svg)

*Figura: Como o `σ` e a distância de voto `t` saem das distâncias ao ponto mediano.*

Fontes: [1].

### Passo 2: contar votos

Para um candidato, contamos quantos pontos estão a uma distância menor ou igual a `t`.

**Exemplo** numa linha, com pontos em `10, 11, 12, 13, 100` e `t = 3`:

| Candidato | Quem vota | Votos |
|---|---|--:|
| 100 | 100 | 1 |
| 12 | 10, 11, 12, 13 | 4 |

![A contagem de votos de cada candidato: círculo de raio `t` em volta dele, pontos azuis votam.](step-votes.pt-BR.svg)

*Figura: A contagem de votos de cada candidato: círculo de raio `t` em volta dele, pontos azuis votam.*

Fontes: [2].

### Passo 3: por que sortear funciona

Se metade dos pontos é boa, a chance de um sorteio dar um ponto ruim é `1/2`. A chance de **dois** sorteios seguidos
darem ruim é `1/2 × 1/2 = 1/4`. Para **dez** sorteios seguidos é `1/2` multiplicado dez vezes, cerca de `0,001`. Com 200
sorteios, é quase impossível nunca pegar um bom.

![A chance de todos os sorteios seguidos caírem em pontos ruins cai pela metade a cada sorteio.](step-draws.pt-BR.svg)

*Figura: A chance de todos os sorteios seguidos caírem em pontos ruins cai pela metade a cada sorteio.*

Fontes: [2].

### Passo 4: melhorar o vencedor

O vencedor é um dos pontos observados, mas o centro real pode estar entre eles. Então calculamos a **média dos votos**:
no exemplo, `(10 + 11 + 12 + 13) / 4 = 11,5`. O 100 nem entra na conta.

![O vencedor e quem votou nele, antes e depois de o centro virar a média dos votantes.](step-refine.pt-BR.svg)

*Figura: O vencedor e quem votou nele, antes e depois de o centro virar a média dos votantes.*

Fontes: [2].

### O desenho

![Desenho de como o RansacSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `RansacSolver` responde `x = 3,8` m e `y = 4,2` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. Um **candidato** é um ponto da lista testado como possível resposta.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. calcule a distância de voto t
3. repita (o menor entre 200 e 2 × n) vezes:
     a) sorteie um candidato
     b) conte os votos dele
     c) se tem mais votos que o recorde, ele é o novo vencedor
4. ajuste o centro, 5 vezes
5. converta o centro para latitude e longitude
6. calcule a confiança
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: a distância de voto

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

`σ` (letra grega "sigma") é o **tamanho do erro normal** do GPS, em metros: quanto um ponto bom costuma cair longe do lugar
certo. Ele é calculado assim:

1. acha-se o **ponto mediano**: o `x` é a mediana de todos os `x`, e o `y` é a mediana de todos os `y`;
2. mede-se a distância de cada ponto até ele;
3. pega-se a mediana dessas distâncias e divide-se por `1,177`.

O `1,177` vem de uma propriedade do erro em duas direções: metade dos pontos cai a menos de `1,177 × σ` do centro.
**Exemplo:** se a mediana das distâncias é 5,9 m, então `σ = 5,9 / 1,177 ≈ 5 m`.

A distância de voto é `t = 3 × σ`, e nunca menor que 1 m. Um ponto "vota" no candidato se está a até `t` metros dele.
**Exemplo:** `σ = 5` dá `t = 15 m`.

![Como o `σ` e a distância de voto `t` saem das distâncias ao ponto mediano.](step-threshold.pt-BR.svg)

*Figura: Como o `σ` e a distância de voto `t` saem das distâncias ao ponto mediano.*

### Linha 3 a: sortear um candidato

Escolhe-se uma posição da lista por sorteio, todas com a mesma chance. O mesmo ponto pode ser sorteado mais de uma vez.
Com 40 pontos são `2 × 40 = 80` sorteios; a partir de 100 pontos, 200. O sorteio usa uma **semente** fixa (o número 42):
um número de partida que faz o computador sortear sempre a mesma sequência, e assim a resposta se repete.

### Linha 3 b e c: contar votos

Medimos a distância do candidato até cada um dos `n` pontos e contamos quantas são menores ou iguais a `t`. O candidato só
troca o vencedor se tiver **mais** votos; no empate, fica o que veio primeiro.

![A contagem de votos de cada candidato: círculo de raio `t` em volta dele, pontos azuis votam.](step-votes.pt-BR.svg)

*Figura: A contagem de votos de cada candidato: círculo de raio `t` em volta dele, pontos azuis votam.*

### Linha 4: ajustar o centro

Começando no vencedor:

1. separe os pontos a até `t` do centro atual;
2. o centro novo é a média deles (`x`: soma dos `x` dividida pela quantidade; o mesmo para `y`).

Isso é feito 5 vezes, porque ao mudar o centro, o grupo de pontos ao alcance pode mudar. **Exemplo** numa linha, com
`t = 3` e vencedor em 12: os pontos ao alcance são `10, 11, 12, 13`, e o centro novo é `46 / 4 = 11,5`.

![O vencedor e quem votou nele, antes e depois de o centro virar a média dos votantes.](step-refine.pt-BR.svg)

*Figura: O vencedor e quem votou nele, antes e depois de o centro virar a média dos votantes.*

### Linha 5: voltar para latitude e longitude

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 6: a confiança

É a quantidade de votos do centro final dividida por `n`. **Exemplo:** 4 votos em 5 pontos: `0,8`.

Fontes: [2].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `m` | número de candidatos sorteados | o menor entre 200 e 2 × n |

### Montando a conta

1. Contar os votos de um candidato exige medir a distância até os `n` pontos: **n cálculos**.
2. São `m` candidatos: **m × n cálculos**.
3. Com poucos pontos (menos de 100), `m = 2 × n`, então o total é `2 × n × n`.
4. Com 100 pontos ou mais, `m = 200`, então o total é `200 × n`.
5. Os 5 ajustes do centro (linha 4 da seção 5) somam só `5 × n`.

### Um exemplo com números

Com 40 pontos: `m = 80`, logo `80 × 40 = 3 200` cálculos. Com 10 000 pontos: `200 × 10 000 = 2 milhões`.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(m·n + n·log n)`. Cresce como `n × n` até 100 pontos e, dali em diante, em linha reta, porque os sorteios param em 200.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Guardamos `x` e `y` de cada ponto: `O(n)`.

## 7. Pontos fortes

- Ignora completamente os pontos muito distantes.
- Simples de explicar e rápido.
- Com duas entradas, escolhe a mais usada em vez de ficar no meio.

## 8. Pontos fracos e limitações

- Depende do limiar `t`: grande demais aceita pontos ruins, pequeno demais rejeita bons.
- Em lugares compridos, o círculo de raio `t` pega só parte dos pontos.
- Outra semente poderia escolher outro candidato (a diferença costuma ser pequena).
- Não informa um raio de incerteza.

## 9. Usando em outro problema

Serve para ajustar qualquer formato a dados sujos. O que muda é quantos pontos se sorteiam para montar um candidato: 1
para um centro, 2 para uma reta, 3 para um círculo. Depois é sempre contar votos e guardar o melhor.

## 10. Como foi nos testes do projeto

Erro médio de cerca de 3,4 m, o segundo melhor.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `²` | o número vezes ele mesmo |
| `σ (sigma)` | quanto o GPS costuma errar, em metros |
| `t` | distância máxima para um ponto votar |
| `m` | número de candidatos sorteados |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Sustenta: a distribuição de Rayleigh, que descreve o tamanho de um erro em duas direções; a mediana dela é √(2 × ln 2) × σ ≈ 1,177 × σ.
2. Fischler, M. A.; Bolles, R. C. (1981). Random sample consensus: a paradigm for model fitting with applications to image analysis and automated cartography. *Communications of the ACM*, 24(6), 381–395. DOI: [10.1145/358669.358692](https://doi.org/10.1145/358669.358692)
    - Sustenta: o método RANSAC: sortear candidatos, contar quem concorda, ficar com o vencedor e reajustá-lo com quem concordou.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- usar um único ponto como candidato, a distância `t = 3 × σ`, o número de sorteios `min(200, 2 × n)`, os 5 reajustes e a semente fixa 42;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
