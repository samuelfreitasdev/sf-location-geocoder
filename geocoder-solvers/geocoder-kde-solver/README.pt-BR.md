[English](README.md) | **Português**

# KdeSolver: o pico da montanha

Classes no código: `KdeSolver`, `KernelDensityEstimator`

## 1. O que este solver faz

Imagina um montinho sobre cada coordenada, soma todos e devolve o topo mais alto.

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

- **KDE:** abreviação em inglês de "estimativa de densidade por núcleo". O **núcleo** (*kernel*) é o formato do montinho.
- **Densidade:** quão aglomerados estão os pontos em um lugar.
- **h (largura de banda):** o tamanho de cada montinho, em metros.
- **Mean-shift:** o jeito de subir a montanha, "deslocar para a média".
- **σ ("sigma"):** o quanto os pontos costumam ficar afastados do centro.

## 3. A ideia em uma analogia

Cada ponto despeja um pouco de areia no mapa. Onde há muitos pontos, a areia se acumula. O topo mais alto é a resposta.

## 4. A matemática, passo a passo

### Passo 1: o formato de um montinho

A altura que um ponto coloca em um lugar depende da distância `d` entre os dois:

```text
altura = exp(−d² / (2 × h²))
```

`exp(x)` é o número 2,718 elevado a `x`. No próprio ponto (`d = 0`) a altura é 1. A uma distância `h`, é 0,61. A `2 × h`,
é 0,14. A `3 × h`, é quase 0.

![O formato de um montinho: a altura cai com a distância medida em múltiplos de `h`.](step-pile.pt-BR.svg)

*Figura: O formato de um montinho: a altura cai com a distância medida em múltiplos de `h`.*

Fontes: [1].

### Passo 2: somar os montinhos

A altura da montanha em um lugar é a soma das alturas de todos os pontos (o sinal `Σ` significa "some para todos").

```text
montanha(lugar) = Σ exp(−dᵢ² / (2 × h²))          (dᵢ é a distância até o ponto número i)
```

![A soma dos montinhos vira a montanha, e o efeito de uma largura `h` pequena, certa ou grande.](step-sum.pt-BR.svg)

*Figura: A soma dos montinhos vira a montanha, e o efeito de uma largura `h` pequena, certa ou grande.*

Fontes: [1], [2].

### Passo 3: escolher a largura `h`

`h` pequeno demais faz cada ponto virar um pico. Grande demais funde tudo em um morro só. Usamos uma regra conhecida
(de Silverman):

```text
h = σ × n^(−1/6)
```

`n^(−1/6)` significa "1 dividido pela raiz sexta de `n`". Com 64 pontos, a raiz sexta é 2 (porque `2×2×2×2×2×2 = 64`),
então `h = σ / 2`. Quanto mais pontos, mais finos os montinhos.

Para que pontos absurdos não aumentem `h`, `σ` é o menor entre dois valores: o **desvio padrão** (o afastamento típico
em relação à média) e a **largura da metade central** dos dados (do ponto que está em 25% até o que está em 75% da lista
ordenada) dividida por 1,34.

Fontes: [2].

### Passo 4: subir a montanha

Parados em um lugar, olhamos os pontos ao redor. Fazemos uma média em que cada ponto pesa a altura que ele põe ali, e
andamos até essa média. Repetindo, chegamos a um topo.

```text
peso = exp(−d² / (2 × h²))
novo lugar = Σ(peso × ponto) / Σ peso
```

![A subida da montanha a partir de A e de D: cada seta é uma média com pesos.](step-climb.pt-BR.svg)

*Figura: A subida da montanha a partir de A e de D: cada seta é uma média com pesos.*

Fontes: [3], [4].

### O desenho

![Desenho de como o KdeSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `KdeSolver` responde `x = 4,3` m e `y = 4,4` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. Cada ponto coloca um **montinho** de altura sobre o mapa; `h` é a largura do montinho, em
metros.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. calcule a largura h
3. para cada um dos n pontos, usado como partida:
     a) suba até um topo
     b) calcule a altura desse topo
4. resposta = topo mais alto, convertido para latitude e longitude
5. calcule a confiança
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: a largura h

Primeiro mede-se o **espalhamento** dos `x`, de duas maneiras:

1. **desvio padrão:** calcule a média dos `x`; para cada ponto, a diferença até a média, ao quadrado; some tudo, divida por
   `n − 1` e tire a raiz quadrada;
2. **metade do meio:** ordene os `x`; pegue o valor a 25% do caminho da lista e o valor a 75%; subtraia e divida por
   `1,34`. O `1,34` deixa essa medida na mesma escala da primeira. Se os 25% caem entre duas posições, usa-se um valor
   proporcional entre elas.

O espalhamento de `x` é o **menor** dos dois (se o segundo for 0, vale o primeiro). Faz-se o mesmo com `y`. Então:

```text
σ = (espalhamento de x + espalhamento de y) / 2
h = σ × n^(−1/6)                                      (nunca menor que 0,5 m)
```

`n^(−1/6)` é 1 dividido pela raiz sexta de `n` (o número que, multiplicado por si mesmo 6 vezes, dá `n`).
**Exemplo:** `σ = 6 m` e 64 pontos: a raiz sexta de 64 é 2, então `h = 3 m`.

### Linha 3 a: subir até um topo

Começa em um dos pontos. Repete, no máximo 100 vezes:

```text
para cada ponto:  d = distância dele até o lugar atual
                  peso = exp(−d² / (2 × h²))
x novo = (peso₁ × x₁ + peso₂ × x₂ + ...) / (peso₁ + peso₂ + ...)
(o mesmo para y)
```

`exp(a)` é o número 2,718 elevado a `a`. O peso é 1 para um ponto em cima do lugar atual, 0,61 a uma distância `h` e quase
0 a `3 × h`. Para quando o lugar anda menos de 0,01 m (1 cm).

![A subida da montanha a partir de A e de D: cada seta é uma média com pesos.](step-climb.pt-BR.svg)

*Figura: A subida da montanha a partir de A e de D: cada seta é uma média com pesos.*

### Linha 3 b: a altura do topo

Somam-se os pesos de todos os pontos, calculados no lugar do topo. Quanto maior a soma, mais pontos há em volta. (O código
ainda divide a soma por um número fixo, igual para todos os topos, o que não muda qual é o mais alto.)

![A montanha do exemplo comum e o topo mais alto, que é a resposta.](step-tops.pt-BR.svg)

*Figura: A montanha do exemplo comum e o topo mais alto, que é a resposta.*

### Linha 4: a resposta

Fica o topo de maior altura. Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 5: a confiança

Fração dos pontos a até `4 × h` do topo escolhido. **Exemplo:** `h = 3 m`, contam os pontos a até 12 m.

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
| `k` | número de passos de uma subida | no máximo 100 |

### Montando a conta

1. Um passo da subida pesa todos os `n` pontos: **n cálculos**.
2. Uma subida tem até `k` passos: **k × n**.
3. Há uma subida para cada um dos `n` pontos: **n × k × n = k × n²**, onde `n²` é `n × n`.
4. No pior caso: **100 × n²**.

### Um exemplo com números

Com 40 pontos: `100 × 40 × 40 = 160 000` cálculos. Com 400 pontos (10 vezes mais): `16 milhões` (100 vezes mais).

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(k·n²)`. É o que pior cresce no projeto: 10 vezes mais pontos, 100 vezes mais trabalho.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Guardamos `x` e `y` de cada ponto: `O(n)`.

## 7. Pontos fortes

- Não supõe nenhum formato para os dados.
- Com duas entradas, escolhe a mais movimentada.
- Sempre dá a mesma resposta.

## 8. Pontos fracos e limitações

- O resultado muda bastante conforme `h`.
- Vai mal em lugares compridos e com pouquíssimos pontos.
- Fica lento com muitos pontos.
- A confiança é só a fração de pontos próximos, não uma chance.

## 9. Usando em outro problema

Serve para mapas de calor (mapas coloridos que mostram onde há mais coisas), para achar o horário de pico (os dados são horas) ou o preço mais comum de um produto. O
ajuste que mais importa é `h`.

## 10. Como foi nos testes do projeto

Cerca de 0,6 m em duas entradas; cerca de 49 m em lugares compridos.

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
| `h` | tamanho de cada montinho, em metros |
| `k` | número de repetições |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Parzen, E. (1962). On estimation of a probability density function and mode. *The Annals of Mathematical Statistics*, 33(3), 1065–1076. DOI: [10.1214/aoms/1177704472](https://doi.org/10.1214/aoms/1177704472)
    - Sustenta: somar um montinho por ponto para estimar onde os dados se concentram, e ficar com o topo mais alto.
2. Silverman, B. W. (1986). *Density Estimation for Statistics and Data Analysis*. Chapman and Hall. DOI: [10.1201/9781315140919](https://doi.org/10.1201/9781315140919)
    - Sustenta: a regra prática para escolher a largura dos montinhos.
3. Fukunaga, K.; Hostetler, L. (1975). The estimation of the gradient of a density function, with applications in pattern recognition. *IEEE Transactions on Information Theory*, 21(1), 32–40. DOI: [10.1109/TIT.1975.1055330](https://doi.org/10.1109/TIT.1975.1055330)
    - Sustenta: a origem da subida por médias ponderadas repetidas (mean shift).
4. Comaniciu, D.; Meer, P. (2002). Mean shift: a robust approach toward feature space analysis. *IEEE Transactions on Pattern Analysis and Machine Intelligence*, 24(5), 603–619. DOI: [10.1109/34.1000236](https://doi.org/10.1109/34.1000236)
    - Sustenta: a subida até o topo de cada monte e por que ela chega a um.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- a regra de Silverman foi escrita para uma direção e com uma constante um pouco diferente; a combinação usada aqui (`σ × n^(−1/6)` com um `σ` resistente a pontos absurdos) é uma adaptação, assim como o mínimo de 0,5 m e o raio `4 × h` da confiança;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
