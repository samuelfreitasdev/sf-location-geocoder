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

### Passo 2: somar os montinhos

A altura da montanha em um lugar é a soma das alturas de todos os pontos (o sinal `Σ` significa "some para todos").

```text
montanha(lugar) = Σ exp(−dᵢ² / (2 × h²))          (dᵢ é a distância até o ponto número i)
```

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

### Passo 4: subir a montanha

Parados em um lugar, olhamos os pontos ao redor. Fazemos uma média em que cada ponto pesa a altura que ele põe ali, e
andamos até essa média. Repetindo, chegamos a um topo.

```text
peso = exp(−d² / (2 × h²))
novo lugar = Σ(peso × ponto) / Σ peso
```

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em português, que não é uma linguagem de programação. Palavras do pseudocódigo: "subir" é repetir o passo 4.
```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta para metros; calcule h (nunca menos que 0,5 m)
2. para cada um dos n pontos, usado como ponto de partida:
     suba até andar menos de 0,01 m (no máximo 100 passos)
     calcule a altura da montanha no topo encontrado
3. a resposta é o topo mais alto
4. confiança = fração dos pontos a até 4 × h desse topo
```
Partir de todos os pontos garante que nenhum morro seja esquecido.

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

Serve para mapas de calor, para achar o horário de pico (os dados são horas) ou o preço mais comum de um produto. O
ajuste que mais importa é `h`.

## 10. Como foi nos testes do projeto

Cerca de 0,6 m em duas entradas; cerca de 49 m em lugares compridos.

## 11. Para saber mais

Silverman (1986), *Density Estimation*; Comaniciu e Meer (2002), sobre mean-shift.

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
