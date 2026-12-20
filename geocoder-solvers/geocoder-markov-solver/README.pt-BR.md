[English](README.md) | **Português**

# MarkovSolver: o detetive que mede a própria dúvida

Classes no código: `MarkovSolver`, `MetropolisHastings`

## 1. O que este solver faz

Em vez de dar só um ponto, descobre quão provável é cada lugar. Assim responde "o centro está aqui, e com 95% de chance a
menos de tantos metros".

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

- **Probabilidade:** um número de 0 a 1 que mede a chance de algo.
- **Bayes:** regra para atualizar o que acreditamos depois de ver dados.
- **Posterior:** o que acreditamos **depois** de ver os dados. É o que queremos calcular.
- **Amostra:** uma posição visitada e anotada durante o passeio.
- **Cadeia de Markov:** um passeio em que o próximo passo só depende de onde você está agora.
- **Metropolis-Hastings:** a regra para aceitar ou recusar cada passo.
- **σ ("sigma"):** quantos metros o GPS costuma errar. Aqui também não o conhecemos.
- **Logaritmo (`ln`):** função que transforma multiplicações em somas: `ln(a × b) = ln a + ln b`.

## 3. A ideia em uma analogia

Procurar um objeto no escuro, um passo de cada vez. Se o novo lugar explica melhor as pistas, você vai. Se explica pior,
às vezes vai mesmo assim. Os lugares mais visitados são os mais prováveis.

## 4. A matemática, passo a passo

### Passo 1: virar a pergunta

É difícil responder direto "onde é o centro?". É fácil responder "se o centro fosse **aqui**, quão prováveis seriam os
pontos que vi?". A regra de Bayes diz que, sem preferência inicial por nenhum lugar, os lugares que explicam melhor os
pontos são os mais prováveis.

Fontes: [1].

### Passo 2: quão provável é um ponto

Usamos o desenho do sino: perto do centro é comum, longe é raro. Misturamos dois sinos com o mesmo centro:

```text
chance do ponto = 0,8 × sino estreito (largura σ)  +  0,2 × sino largo (largura W)
```

O estreito representa medidas normais (80%). O largo representa erros grosseiros (20%). `W` é o espalhamento de todos os
pontos, com no mínimo 20 m. Cada sino é calculado assim, com `d` = distância do ponto ao centro testado:

```text
sino(d, largura) = exp(−d² / (2 × largura²)) / (2 × 3,14159 × largura²)
```

![Os dois sinos e a mistura deles: o sino largo segura a chance de um ponto errado como F.](step-bells.pt-BR.svg)

*Figura: Os dois sinos e a mistura deles: o sino largo segura a chance de um ponto errado como F.*

Fontes: [2].

### Passo 3: juntar todos os pontos

A chance de ver todos os pontos é a **multiplicação** das chances de cada um. Multiplicar muitos números pequenos produz
um número que o computador arredonda para zero. Por isso somamos os logaritmos, que guardam a mesma comparação.

```text
nota(lugar) = ln(chance do ponto 1) + ln(chance do ponto 2) + ... 
```

Fontes: [1].

### Passo 4: o passeio

Propomos um lugar novo, um pouco ao lado, e comparamos. Seja `razão = chance no novo / chance no atual`.

- `razão` maior ou igual a 1: aceitamos.
- `razão = 0,5`: aceitamos em metade das vezes.

Como temos logaritmos, a conta no código é:

```text
aceita se ln(número sorteado entre 0 e 1) < nota(novo) − nota(atual)
```

Por que `ln`? A nota já é uma soma de logaritmos, e `nota(novo) − nota(atual)` é igual a `ln(razão)`. Comparar os logaritmos
dá o mesmo resultado que comparar os números.

O mesmo é feito para a largura `σ`: propomos um valor novo e aceitamos ou não.

![A chance de aceitar um lugar novo conforme a diferença entre as notas.](step-accept.pt-BR.svg)

*Figura: A chance de aceitar um lugar novo conforme a diferença entre as notas.*

Fontes: [3], [4].

### Passo 5: o resultado

A resposta é a **média** das posições anotadas. O raio de 95% é a distância, a partir da resposta, que contém 95 de cada
100 posições anotadas.

A **confiança** é a fração dos pontos que parecem ter vindo do sino estreito, ou seja, que parecem medidas normais.

Fontes: [1].

### Passo 6: conferir

Quatro passeios independentes devem chegar à mesma região. O número **R-hat** compara o quanto os quatro passeios
diferem entre si com o quanto cada um se espalha. Perto de 1, concordam. A partir de 1,1, não confiamos, e a confiança
vira 0.

![Quatro passeios partindo de lugares diferentes, o aquecimento e o R-hat.](step-trace.pt-BR.svg)

*Figura: Quatro passeios partindo de lugares diferentes, o aquecimento e o R-hat.*

Fontes: [1], [5].

### O desenho

![Desenho de como o MarkovSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `MarkovSolver` responde `x = 4,3` m e `y = 4,5` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. Uma **cadeia** é um passeio: uma sequência de lugares, cada um sorteado perto do
anterior. `σ` (letra grega "sigma") é o tamanho do erro normal do GPS, em metros, que o passeio também vai descobrindo.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude), uma confiança de 0 a 1
         e um raio de 95% em metros
         (lista vazia: confiança 0; 1 ou 2 pontos: a média deles, confiança 1 ou 0,5)

1. converta os pontos para metros
2. calcule a largura inicial e a largura W dos erros grosseiros
3. faça 4 cadeias; em cada uma:
     3.1 escolha a partida (lugar e σ) e os tamanhos de passo
     3.2 repita 4000 vezes:
           a) proponha um lugar novo; aceite ou recuse
           b) proponha um σ novo; aceite ou recuse
           c) nas primeiras 1000 vezes (aquecimento), a cada 50, ajuste os passos
           d) depois do aquecimento, anote o lugar e o σ
4. resposta = média dos lugares anotados, convertida para latitude e longitude
5. calcule o raio de 95%
6. calcule o R-hat e a confiança
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: as duas larguras

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

- **largura inicial:** a distância mediana dos pontos até o ponto mediano (mediana dos `x` e mediana dos `y`), nunca menor
  que 1 m;
- **W:** o espalhamento de todos os pontos, incluindo os errados. Calcula-se a média dos `x` e a dos `y`; somam-se os
  quadrados das diferenças de cada ponto até elas, nas duas direções; divide-se por `2 × n` e tira-se a raiz quadrada.
  Nunca menor que 20 m.

### Linha 3.1: a partida

- **lugar:** um dos pontos da lista, sorteado;
- **σ:** a largura inicial, multiplicada ou dividida um pouco ao acaso, para cada cadeia começar diferente. A conta é feita
  no **logaritmo**: `ln σ = ln(largura inicial) + g × 0,5`. `ln` é o logaritmo natural, que transforma multiplicações em
  somas; somar no `ln σ` é o mesmo que multiplicar `σ`, e assim ele nunca fica negativo. `σ` é mantido entre 0,5 m e
  50 000 m;
- **passos:** o do lugar começa igual à largura inicial; o do `ln σ`, em 0,5.

Um **número sorteado em sino**, aqui chamado `g`, é um número aleatório quase sempre entre −2 e 2, pequeno na maioria das
vezes, e negativo na metade delas ([mais detalhes](../FUNDAMENTALS.pt-BR.md#sorteios)).

### A nota de um lugar e de um σ

Com `d` = distância de cada ponto ao lugar testado:

```text
estreito = exp(−d² / (2 × σ²)) / (2 × 3,14159 × σ²)
largo    = exp(−d² / (2 × W²)) / (2 × 3,14159 × W²)
nota = soma, em todos os pontos, de ln(0,8 × estreito + 0,2 × largo)
```

`exp(a)` é o número 2,718 elevado a `a`. Aqui, **quanto maior a nota, melhor** o lugar explica os pontos.

### Linha 3.2 a: propor um lugar novo e decidir

```text
x novo = x atual + g₁ × passo do lugar
y novo = y atual + g₂ × passo do lugar
```

`g₁` e `g₂` são dois sorteios em sino. **Exemplo:** lugar `(10, 20)`, passo 4, `g₁ = 0,5`, `g₂ = −1`: lugar novo `(12, 16)`.

Para decidir: Um **número sorteado por igual**, aqui chamado `u`, fica entre 0 e 1, com a mesma chance para todos os valores. Aceita-se o lugar novo se `ln(u) < nota nova − nota atual`. Se a nota melhorou, o lado direito é
positivo e `ln(u)` é sempre negativo: aceita. Se piorou 0,7, aceita quando `ln(u) < −0,7`, o que acontece em cerca de 50%
das vezes. Se recusar, continua onde está.

![Os primeiros passos do passeio (aceitos e recusados) e os lugares visitados depois de 300 passos.](step-walk.pt-BR.svg)

*Figura: Os primeiros passos do passeio (aceitos e recusados) e os lugares visitados depois de 300 passos.*

### Linha 3.2 b: propor um σ novo e decidir

`ln σ novo = ln σ atual + g × passo do σ`. Se o valor sair dos limites, é recusado. Senão, calcula-se a nota no lugar atual
com o `σ` novo e usa-se a mesma regra da linha anterior.

### Linha 3.2 c: ajustar os passos no aquecimento

As primeiras 1000 repetições são o **aquecimento**: o passeio ainda está chegando à região certa, e nada é anotado. A cada
50 repetições, conta-se a fração de propostas aceitas e corrige-se cada passo (o do lugar e o do σ, separadamente):

```text
passo novo = passo × exp(fração aceita − 0,3)
```

Aceitou mais que 30%: o passo cresce (está tímido). Aceitou menos: diminui (está ousado demais). **Exemplo:** passo 4 m e
40 aceitas em 50 (0,8): `4 × exp(0,5) = 6,6 m`. Depois do aquecimento os passos não mudam mais.

### Linha 3.2 d: anotar

Nas 3000 repetições restantes, anota-se o lugar atual (mesmo que a proposta tenha sido recusada) e o `ln σ`. A cada 20
anotações, calcula-se também a fração de pontos bons naquele momento: para cada ponto,

```text
a = (0,8 / σ²) × exp(−d² / (2 × σ²))
b = (0,2 / W²) × exp(−d² / (2 × W²))
chance de ser bom = a / (a + b)
```

e tira-se a média das chances.

### Linha 4: a resposta

Juntam-se os `4 × 3000 = 12 000` lugares anotados e tira-se a média dos `x` e a dos `y`. Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 5: o raio de 95%

Mede-se a distância de cada um dos 12 000 lugares até a resposta, ordena-se, e pega-se o valor na posição que deixa 95% para
trás (a 11 400ª).

### Linha 6: R-hat e confiança

O **R-hat** verifica se as 4 cadeias chegaram ao mesmo lugar. Faz-se a conta para os `x`:

1. calcule a média de cada cadeia;
2. **dentro:** em cada cadeia, some os quadrados das diferenças até a média dela e divida por `2999` (são 3000 valores);
   tire a média dos 4 resultados. Isso é a **variância** de dentro: quanto cada passeio se espalha;
3. **entre:** some os quadrados das diferenças de cada média de cadeia até a média das 4, divida por `3` e multiplique por
   `3000`. É quanto os passeios discordam;
4. `R = √( (2999/3000 × dentro + entre / 3000) / dentro )`.

Se as cadeias concordam, "entre" é pequeno e `R` fica perto de 1. Repete-se para os `y` e para o `ln σ`, e o **R-hat** é o
maior dos três. Se ele é menor que 1,1, a confiança é a fração média de pontos bons (linha 3.2 d); senão, é 0.

Fontes: [3], [4], [6].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `c` | número de cadeias (passeios) | 4 |
| `i` | número de passos de cada cadeia | 1 000 + 3 000 = 4 000 |

### Montando a conta

1. Calcular a nota de um lugar exige olhar os `n` pontos: **n cálculos**.
2. Cada passo calcula duas notas (uma para a posição, outra para `σ`): **2 × n**.
3. Uma cadeia tem `i` passos: **2 × i × n = 8 000 × n**.
4. São `c` cadeias: **4 × 8 000 × n = 32 000 × n**.
5. Ordenar as 12 000 posições anotadas (4 × 3 000) para achar o raio é um custo fixo, que não depende de `n`.

### Um exemplo com números

Com 40 pontos: `32 000 × 40 = 1,28 milhão` de cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(c·i·n)`. Cresce em linha reta com `n`, mas o número que multiplica `n` é enorme. Por isso é o mais lento com poucos pontos.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Os `n` pontos e as `c × i` posições: `O(n + c·i)`.

## 7. Pontos fortes

- Informa a incerteza (raio de 95%) e confere se o cálculo deu certo.
- Aguenta pontos errados sem você definir um corte.
- A resposta não depende de um único ponto.

## 8. Pontos fracos e limitações

- Usa sorteio: cada execução varia um pouco.
- É o mais lento.
- Com duas entradas, a média cai entre elas (erro de dezenas de metros).
- Supõe o mesmo erro em todas as direções.
- Funciona para áreas de poucos quilômetros.

## 9. Usando em outro problema

Serve sempre que você consegue escrever "quão prováveis são meus dados se o valor for X": fração dos visitantes de um site que acabam comprando,
velocidade de propagação de uma doença. Troque só a função que calcula a nota; o passeio e o R-hat continuam iguais.

## 10. Como foi nos testes do projeto

O melhor em lugares compridos (cerca de 3 m) e fraco em duas entradas. Os números variam entre execuções.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `²` | o número vezes ele mesmo |
| `σ (sigma)` | quanto o GPS costuma errar, em metros |
| `exp(x)` | o número 2,718 elevado a x |
| `ln` | logaritmo natural |
| `W` | espalhamento de todos os pontos |
| `c, i` | número de cadeias e de passos por cadeia |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |
| `g, g₁, g₂` | números sorteados em sino (quase sempre entre −2 e 2) |
| `u` | número sorteado por igual entre 0 e 1 |
| `a, b` | peso de um ponto como bom e como errado |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Gelman, A.; Carlin, J. B.; Stern, H. S.; Dunson, D. B.; Vehtari, A.; Rubin, D. B. (2013). *Bayesian Data Analysis*, 3rd ed. Chapman and Hall/CRC. DOI: [10.1201/b16018](https://doi.org/10.1201/b16018)
    - Sustenta: livro-texto sobre a regra de Bayes, somas de logaritmos, aquecimento, ajuste do passo e leitura do R-hat.
2. Box, G. E. P.; Tiao, G. C. (1968). A Bayesian approach to some outlier problems. *Biometrika*, 55(1), 119–129. DOI: [10.1093/biomet/55.1.119](https://doi.org/10.1093/biomet/55.1.119)
    - Sustenta: tratar erros grosseiros misturando um sino estreito com um largo, usando a regra de Bayes.
3. Metropolis, N.; Rosenbluth, A. W.; Rosenbluth, M. N.; Teller, A. H.; Teller, E. (1953). Equation of state calculations by fast computing machines. *The Journal of Chemical Physics*, 21(6), 1087–1092. DOI: [10.1063/1.1699114](https://doi.org/10.1063/1.1699114)
    - Sustenta: a regra que sempre aceita uma melhora e às vezes aceita uma piora.
4. Hastings, W. K. (1970). Monte Carlo sampling methods using Markov chains and their applications. *Biometrika*, 57(1), 97–109. DOI: [10.1093/biomet/57.1.97](https://doi.org/10.1093/biomet/57.1.97)
    - Sustenta: a forma geral dessa regra, usada para passear pelos lugares prováveis.
5. Gelman, A.; Rubin, D. B. (1992). Inference from iterative simulation using multiple sequences. *Statistical Science*, 7(4), 457–472. DOI: [10.1214/ss/1177011136](https://doi.org/10.1214/ss/1177011136)
    - Sustenta: rodar vários passeios e compará-los com o R-hat.
6. Roberts, G. O.; Gelman, A.; Gilks, W. R. (1997). Weak convergence and optimal scaling of random walk Metropolis algorithms. *The Annals of Applied Probability*, 7(1), 110–120. DOI: [10.1214/aoap/1034625254](https://doi.org/10.1214/aoap/1034625254)
    - Sustenta: por que a proporção de passos aceitos importa e não deve ser nem muito alta nem muito baixa.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- a mistura de 80% / 20%, o mínimo de 20 m para `W`, as 4 cadeias de 4 000 passos, os 1 000 passos de aquecimento e a meta de 30% de passos aceitos;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
