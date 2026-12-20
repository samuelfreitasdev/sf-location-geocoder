[English](README.md) | **Português**

# AnnealingSolver: esfriar o metal

Classes no código: `AnnealingSolver`, `SimulatedAnnealing`

## 1. O que este solver faz

Um explorador caminha ao acaso em busca do lugar com a menor nota de erro. No começo aceita piorar para explorar; depois,
quase só aceita melhorar.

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

- **Recozimento (*annealing*):** esquentar um metal e esfriá-lo devagar para ele ficar bem organizado.
- **Temperatura `T`:** aqui é só um número que diz o quanto aceitamos piorar.
- **Nota de erro:** quão ruim é um lugar. Menor é melhor.
- **Mínimo local:** um lugar melhor que os vizinhos, mas não o melhor de todos.
- **Reinício:** começar de novo de outro lugar.
- **σ ("sigma"):** quantos metros o GPS costuma errar.

## 3. A ideia em uma analogia

Você quer o vale mais fundo de uma serra, no nevoeiro. No começo aceita subir morros para não ficar preso num buraco
raso. Depois só desce.

## 4. A matemática, passo a passo

### Passo 1: a nota de um lugar

```text
nota(lugar) = Σ ln(1 + (d / σ)²)
```

`Σ` significa "some para todos os pontos", `d` é a distância do lugar até um ponto e `ln` é o logaritmo, que faz pontos
muito distantes contarem pouco. `σ` é a mediana das distâncias até o ponto mediano, dividida por 1,177.
O **ponto mediano** tem como `x` a mediana (valor do meio) dos `x` e como `y` a mediana dos `y`; o `1,177` é explicado na
linha 2 da seção 5.

![A nota de um ponto sem o `ln` e com o `ln`: o `ln` impede que um ponto longe domine a nota.](step-loss.pt-BR.svg)

*Figura: A nota de um ponto sem o `ln` e com o `ln`: o `ln` impede que um ponto longe domine a nota.*

Fontes: [1], [2].

### Passo 2: dar um passo

Sorteamos um lugar próximo e calculamos a diferença `ΔL` (lê-se "delta L", e significa "quanto mudou"):

```text
ΔL = nota(novo) − nota(atual)
```

Se `ΔL` é zero ou negativo, melhorou (ou empatou): aceitamos.

Fontes: [3].

### Passo 3: e quando piora?

Aceitamos com chance `exp(−ΔL / T)`, onde `exp(x)` é 2,718 elevado a `x`. Para uma piora de 1:

| Temperatura `T` | Chance de aceitar |
|--:|--:|
| 2 | 61% |
| 0,5 | 14% |
| 0,1 | 0,005% |

![A chance de aceitar uma piora para três temperaturas.](step-accept.pt-BR.svg)

*Figura: A chance de aceitar uma piora para três temperaturas.*

Fontes: [3], [4].

### Passo 4: esfriar

A temperatura começa em 2 e termina em 0,001. Ela é multiplicada sempre pelo mesmo fator a cada passo. No passo número
`j` (de 0 a 1 499):

```text
T = 2 × (0,001 / 2)^(j / 1500)
```

No começo, `j = 0` e `T = 2`. No fim, `T` fica perto de 0,001. O tamanho do passo diminui do mesmo jeito, começando em
um quarto do tamanho da área dos pontos e terminando em `σ / 50`.

![A temperatura e o tamanho do passo caindo juntos ao longo dos 1500 passos.](step-cooling.pt-BR.svg)

*Figura: A temperatura e o tamanho do passo caindo juntos ao longo dos 1500 passos.*

Fontes: [4].

### O desenho

![Desenho de como o AnnealingSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `AnnealingSolver` responde `x = 4,1` m e `y = 4,3` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois, com o mesmo número.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. calcule σ, o tamanho do erro normal
3. calcule o primeiro e o último tamanho de passo
4. melhor lugar visto = ponto mediano
5. faça 4 vezes (cada vez é um "reinício"):
     5.1 escolha o lugar de partida
     5.2 para j = 0, 1, 2, ..., 1499:
           a) calcule a temperatura T e o tamanho do passo
           b) sorteie um lugar novo perto do atual
           c) decida se vai para o lugar novo
           d) se a nota do lugar atual é a menor já vista, guarde-o
6. resposta = melhor lugar visto, convertido para latitude e longitude
7. calcule a confiança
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

### Linha 3: primeiro e último tamanho de passo

O **passo** diz quão longe do lugar atual costumamos sortear o lugar novo. Começa grande, para explorar a área, e termina
pequeno, para ajustar.

```text
largura = maior x − menor x
altura  = maior y − menor y
primeiro passo = o maior entre σ e (largura + altura) / 4
último passo   = σ / 50
```

**Exemplo:** pontos espalhados em 80 m × 60 m e `σ = 5 m`. Primeiro passo: `(80 + 60) / 4 = 35 m` (maior que 5). Último
passo: `5 / 50 = 0,1 m`.

### Linha 4: o primeiro "melhor visto"

A **nota** de um lugar é um número que diz quão longe ele está dos pontos: **quanto menor, melhor**. É a conta do Passo 1
da seção 4: para cada ponto, `ln(1 + (d / σ)²)`, somando tudo. Antes de começar, o melhor lugar visto é o ponto mediano.

### Linha 5.1: o lugar de partida

No primeiro reinício, o ponto mediano. Nos outros três, um dos pontos da lista, sorteado. Partir de lugares diferentes
evita que um começo ruim estrague a resposta.

### Linha 5.2 a: temperatura e tamanho do passo

`j` é o número do passo atual, de 0 a 1499. `j / 1500` é a **fração do caminho já andado**: 0 no começo, 0,5 na metade,
quase 1 no fim.

A **temperatura** `T` é um número que controla a coragem de aceitar um lugar pior (linha c). Começa em 2 e termina perto
de 0,001. O tamanho do passo cai do primeiro ao último passo. Os dois usam a mesma fórmula:

```text
valor agora = valor inicial × (valor final / valor inicial) ^ (j / 1500)

T     = 2 × (0,001 / 2) ^ (j / 1500)
passo = primeiro passo × (último passo / primeiro passo) ^ (j / 1500)
```

`a ^ b` lê-se "a elevado a b". `a ^ 0 = 1` (no começo, o valor é o inicial), `a ^ 1 = a` (no fim, é o final) e
`a ^ 0,5` é a raiz quadrada de `a` (metade do caminho). O efeito é que o valor é multiplicado por um mesmo fator a cada
passo: cai depressa no começo e devagar no fim.

| `j` | fração | `T` | passo (exemplo: de 35 m a 0,1 m) |
|--:|--:|--:|--:|
| 0 | 0 | 2 | 35 m |
| 750 | 0,5 | 0,045 | 1,9 m |
| 1499 | quase 1 | 0,001 | 0,1 m |

![A temperatura e o tamanho do passo caindo juntos ao longo dos 1500 passos.](step-cooling.pt-BR.svg)

*Figura: A temperatura e o tamanho do passo caindo juntos ao longo dos 1500 passos.*

### Linha 5.2 b: sortear um lugar novo perto do atual

Um **número sorteado em sino**, aqui chamado `g`, é um número aleatório quase sempre entre −2 e 2, pequeno na maioria das
vezes, e negativo na metade delas ([mais detalhes](../FUNDAMENTALS.pt-BR.md#sorteios)).

Sorteamos um `g` para a direção leste-oeste e **outro** para a norte-sul, e multiplicamos cada um pelo passo:

```text
x novo = x atual + g₁ × passo
y novo = y atual + g₂ × passo
```

**Exemplo:** lugar atual `(10, 20)`, passo 35, sorteios `g₁ = 0,4` e `g₂ = −1,2`. O lugar novo é
`x = 10 + 0,4 × 35 = 24` e `y = 20 − 1,2 × 35 = −22`. Com passo pequeno (0,1 m), os mesmos sorteios moveriam só 4 cm e
12 cm.

### Linha 5.2 c: decidir se vai

Calculamos a nota do lugar novo.

- Se ela é **menor ou igual** à do lugar atual, vamos.
- Se é **maior** (piorou), vamos só às vezes. Primeiro calculamos a chance:

```text
chance = exp((nota atual − nota nova) / T)
```

`exp(a)` é o número 2,718 elevado a `a`. Como a nota piorou, `nota atual − nota nova` é negativo e a chance fica entre
0 e 1. Um **número sorteado por igual**, aqui chamado `u`, fica entre 0 e 1, com a mesma chance para todos os valores. Vamos se `u < chance`.

**Exemplo:** nota atual 12,0 e nova 12,5. Com `T = 2`: `exp(−0,25) = 0,78`, vamos em 78% das vezes. Com `T = 0,045`:
`exp(−11) ≈ 0,00002`, praticamente nunca.

![O caminho de um reinício em três fases: quente, no meio e frio.](step-walk.pt-BR.svg)

*Figura: O caminho de um reinício em três fases: quente, no meio e frio.*

### Linha 5.2 d: guardar o melhor

Depois de ir para um lugar, se a nota dele é menor que a melhor já vista, anotamos o lugar e a nota. Isso é necessário
porque o explorador pode sair de um lugar bom depois.

### Linha 6: a resposta

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 7: a confiança

É a fração dos pontos que ficam a até `3 × σ` da resposta. **Exemplo:** com `σ = 5 m`, contamos os pontos a até 15 m; se
são 36 de 40, a confiança é `36 / 40 = 0,9`.

Fontes: [4].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `R` | número de reinícios | 4 |
| `I` | número de passos em cada reinício (I maiúsculo, de iterações) | 1 500 |
| `log n` | "logaritmo de n": quantas vezes dá para dividir n ao meio até chegar em 1 | com n = 1 024, vale 10 |

### Montando a conta

1. A nota de **um** lugar olha os `n` pontos: **n cálculos**.
2. Cada passo calcula a nota de um lugar novo: **n cálculos por passo**.
3. Um reinício tem `I` passos: **I × n = 1 500 × n**.
4. São `R` reinícios: **R × I × n = 4 × 1 500 × n = 6 000 × n**.
5. Antes, estimar `σ` exige ordenar (cerca de `n × log n`), bem menor que o resto.

### Um exemplo com números

Com 40 pontos: `6 000 × 40 = 240 000` cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(R·I·n)`. `R` e `I` são fixos, então dobrar os pontos dobra o trabalho.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Os `n` pontos, a posição atual e a melhor: `O(n)`.

## 7. Pontos fortes

- Consegue sair de soluções que só parecem boas.
- Funciona com qualquer nota de erro.
- Usa pouca memória.

## 8. Pontos fracos e limitações

- É o mais lento entre Bootstrap, PSO e ele, três métodos que usam sorteio.
- Vai mal em lugares compridos (cerca de 16 m).
- A velocidade de esfriamento é fixa.
- Usa sorteio: varia um pouco a cada execução.

## 9. Usando em outro problema

Muito usado em problemas de ordem e combinação: rota de entregas, horário de aulas. Troque o "passo" por uma pequena
mudança na solução (trocar duas cidades de posição) e a nota pelo custo do seu problema.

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
| `exp(x)` | o número 2,718 elevado a x |
| `ΔL` | quanto a nota de erro mudou |
| `T` | temperatura: o quanto se aceita piorar |
| `j` | número do passo atual |
| `R, I` | número de reinícios e de passos |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |
| `g, g₁, g₂` | números sorteados em sino (quase sempre entre −2 e 2) |
| `u` | número sorteado por igual entre 0 e 1 |
| `a ^ b` | a elevado a b |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Zhang, Z. (1997). Parameter estimation techniques: a tutorial with application to conic fitting. *Image and Vision Computing*, 15(1), 59–76. DOI: [10.1016/S0262-8856(96)01112-2](https://doi.org/10.1016/S0262-8856(96)01112-2)
    - Sustenta: notas que freiam pontos errados, entre elas a que usa ln(1 + (d / σ)²), conhecida como Cauchy.
2. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Sustenta: a distribuição de Rayleigh, que descreve o tamanho de um erro em duas direções; a mediana dela é √(2 × ln 2) × σ ≈ 1,177 × σ.
3. Metropolis, N.; Rosenbluth, A. W.; Rosenbluth, M. N.; Teller, A. H.; Teller, E. (1953). Equation of state calculations by fast computing machines. *The Journal of Chemical Physics*, 21(6), 1087–1092. DOI: [10.1063/1.1699114](https://doi.org/10.1063/1.1699114)
    - Sustenta: a regra que sempre aceita uma melhora e às vezes aceita uma piora.
4. Kirkpatrick, S.; Gelatt, C. D.; Vecchi, M. P. (1983). Optimization by simulated annealing. *Science*, 220(4598), 671–680. DOI: [10.1126/science.220.4598.671](https://doi.org/10.1126/science.220.4598.671)
    - Sustenta: o recozimento simulado: aceitar pioras conforme uma temperatura que cai devagar.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- a nota aplicada a este problema de localização, as temperaturas 2 e 0,001, os 4 reinícios de 1 500 passos, os tamanhos de passo e o raio `3 × σ` da confiança;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
