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

O mesmo é feito para a largura `σ`: propomos um valor novo e aceitamos ou não.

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

Fontes: [1], [5].

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em português, que não é uma linguagem de programação. Palavras do pseudocódigo: **cadeia** é um passeio; **aquecimento** são os primeiros passos, jogados fora porque o passeio
ainda está indo até a região certa.
```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         e um raio de 95% em metros
         (lista vazia: confiança 0; 1 ou 2 pontos: a média deles, confiança 1 ou 0,5)

1. com menos de 3 pontos, responda a média deles
2. converta para metros; estime a largura inicial e W
3. para cada uma das 4 cadeias:
     comece em um ponto sorteado
     repita 4000 vezes:
         proponha uma posição nova; aceite ou recuse
         proponha um σ novo; aceite ou recuse
         nos primeiros 1000 passos (aquecimento):
             a cada 50, ajuste o tamanho do passo para aceitar cerca de 30%
         depois do aquecimento: anote a posição
4. resposta = média das posições anotadas
5. raio95 = distância que contém 95% das posições anotadas
6. calcule o R-hat; confiança = fração de pontos bons, ou 0 se R-hat ≥ 1,1
```
Depois do aquecimento o tamanho do passo não muda mais, para o método continuar matematicamente correto.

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

Serve sempre que você consegue escrever "quão prováveis são meus dados se o valor for X": taxa de conversão de um site,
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
