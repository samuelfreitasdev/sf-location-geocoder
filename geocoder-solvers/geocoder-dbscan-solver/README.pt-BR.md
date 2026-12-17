[English](README.md) | **Português**

# DbscanSolver: achar a multidão

Classes no código: `DbscanSolver`, `DbscanEstimator`

## 1. O que este solver faz

Junta os pontos que estão aglomerados, escolhe o maior aglomerado e devolve o meio dele. Pontos isolados são ignorados.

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

- **DBSCAN:** abreviação em inglês de "agrupamento espacial baseado em densidade, para dados com ruído".
- **Densidade:** muitos pontos em pouco espaço.
- **Grupo (cluster):** um conjunto de pontos aglomerados.
- **Ruído:** ponto que não pertence a nenhum grupo.
- **Vizinho:** ponto a uma distância de até `ε` (letra grega "épsilon") de outro.
- **Fila:** lista em que se atende primeiro quem chegou primeiro.

## 3. A ideia em uma analogia

Em uma foto aérea de uma praça, você enxerga onde há gente reunida e quem está sozinho.

## 4. A matemática, passo a passo

### Passo 1: a regra do ponto central

Um ponto é **central** se há pelo menos 4 pontos, contando ele, a uma distância de até `ε`.

### Passo 2: como o grupo cresce

Começamos em um ponto central e colocamos os vizinhos dele no grupo. Cada vizinho que também é central traz os vizinhos
dele, e assim por diante, como uma corrente. Quem não for alcançado fica como ruído ou começa outro grupo.

### Passo 3: escolher o raio `ε`

Para cada ponto, listamos as distâncias até todos os outros, da menor para a maior, e olhamos a do **4º vizinho**. Depois
pegamos a mediana (o valor do meio) dessas distâncias de todos os pontos:

```text
ε = 1,5 × mediana das distâncias ao 4º vizinho        (nunca menos que 1 metro)
```

Se os pontos estão apertados, `ε` sai pequeno; se estão espalhados, sai grande. O 1,5 dá uma folga.

### Passo 4: um exemplo

Pontos numa linha: `10, 11, 12, 13, 100`, com `ε = 2`.

| Ponto | Quem está a até 2 | Quantos | É central? |
|--:|---|--:|:-:|
| 10 | 10, 11, 12 | 3 | não |
| 11 | 10, 11, 12, 13 | 4 | sim |
| 100 | 100 | 1 | não |

O ponto 11 é central e forma o grupo `10, 11, 12, 13`. O 100 é ruído. A resposta é a média do grupo: `11,5`.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em português, que não é uma linguagem de programação. Palavras do pseudocódigo: "visitado" é um ponto que já recebeu um rótulo.
```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta para metros; calcule ε
2. para cada ponto ainda não visitado:
     conte os vizinhos dele
     se são menos de 4: rotule como ruído (isso pode mudar depois)
     senão:
         crie um grupo novo e coloque os vizinhos numa fila
         enquanto a fila não estiver vazia:
             retire um ponto e coloque-o no grupo
             se ele também é central, ponha os vizinhos dele na fila
3. escolha o grupo com mais pontos; a resposta é a média dele
4. se não houver grupo: responda o ponto mediano, com confiança 0
5. confiança = tamanho do maior grupo / n
```

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `log n` | "logaritmo de n": quantas vezes dá para dividir n ao meio até chegar em 1 | com n = 1 024, vale 10 |

### Montando a conta

1. **Escolher `ε`:** para **um** ponto, medimos a distância até os `n` pontos (`n` cálculos) e **ordenamos** essas
   distâncias. Ordenar `n` números custa cerca de `n × log n`.
2. Fazemos isso para os `n` pontos: `n × (n × log n) = n² × log n`. O `n²` é `n × n`.
3. **Agrupar:** para cada ponto, procurar os vizinhos mede `n` distâncias: `n × n = n²`.
4. O total é dominado pela parte maior, o passo 2.

### Um exemplo com números

Com 40 pontos: cerca de `40 × 40 = 1 600` distâncias para escolher `ε` e outras 1 600 para agrupar, além das ordenações.
Com 10 000 pontos, são mais de 200 milhões de distâncias.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(n²·log n)`. Cresce um pouco mais que o quadrado: 10 vezes mais pontos dão mais de 100 vezes mais trabalho.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Para `ε`, uma lista de `n` distâncias de cada vez: `O(n)`. A fila de vizinhos pode repetir pontos e, no pior caso, chegar
a `O(n²)`.

## 7. Pontos fortes

- Descarta os pontos isolados.
- Não precisa saber quantos grupos existem.
- Sempre dá a mesma resposta.

## 8. Pontos fracos e limitações

- Em lugares compridos, pode cortar o grupo em pedaços.
- Um único `ε` não serve para grupos muito apertados e muito espalhados ao mesmo tempo.
- Com menos de 4 pontos não há ponto central.
- Só o maior grupo conta: com dois iguais, a escolha é arbitrária.

## 9. Usando em outro problema

Serve para achar trechos com muitos acidentes, separar compras estranhas (fraude) ou descobrir lugares que uma pessoa
frequenta. Basta definir o que é "distância" no seu problema.

## 10. Como foi nos testes do projeto

Ótimo com pontos errados e com duas entradas (cerca de 0,6 m); pior em lugares compridos (cerca de 16 m).

## 11. Para saber mais

Ester, Kriegel, Sander e Xu (1996), artigo que apresentou o DBSCAN.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `²` | o número vezes ele mesmo |
| `ε (épsilon)` | raio para dois pontos serem vizinhos |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
