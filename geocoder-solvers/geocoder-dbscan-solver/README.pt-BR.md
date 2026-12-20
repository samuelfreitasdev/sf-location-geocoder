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

### Passo 1: a regra do ponto núcleo

Um ponto é **núcleo** se há pelo menos 4 pontos, contando ele, a uma distância de até `ε`.

![Ponto núcleo, ponto de borda e ruído, em um exemplo pequeno feito só para ilustrar.](step-roles.pt-BR.svg)

*Figura: Ponto núcleo, ponto de borda e ruído, em um exemplo pequeno feito só para ilustrar.*

Fontes: [1].

### Passo 2: como o grupo cresce

Começamos em um ponto núcleo e colocamos os vizinhos dele no grupo. Cada vizinho que também é núcleo traz os vizinhos
dele, e assim por diante, como uma corrente. Quem não for alcançado fica como ruído ou começa outro grupo.

![O grupo crescendo pela fila, em três momentos.](step-growth.pt-BR.svg)

*Figura: O grupo crescendo pela fila, em três momentos.*

Fontes: [1].

### Passo 3: escolher o raio `ε`

Para cada ponto, listamos as distâncias até todos os outros, da menor para a maior, e olhamos a do **4º vizinho**. Depois
pegamos a mediana (o valor do meio) dessas distâncias de todos os pontos:

```text
ε = 1,5 × mediana das distâncias ao 4º vizinho        (nunca menos que 1 metro)
```

Se os pontos estão apertados, `ε` sai pequeno; se estão espalhados, sai grande. O 1,5 dá uma folga.

![A distância de cada ponto até o 4º vizinho, a mediana delas e o raio `ε` escolhido.](step-kdist.pt-BR.svg)

*Figura: A distância de cada ponto até o 4º vizinho, a mediana delas e o raio `ε` escolhido.*

Fontes: [1], [2].

### Passo 4: um exemplo

Pontos numa linha: `10, 11, 12, 13, 100`, com `ε = 2`.

| Ponto | Quem está a até 2 | Quantos | É núcleo? |
|--:|---|--:|:-:|
| 10 | 10, 11, 12 | 3 | não |
| 11 | 10, 11, 12, 13 | 4 | sim |
| 100 | 100 | 1 | não |

O ponto 11 é núcleo e forma o grupo `10, 11, 12, 13`. O 100 é ruído. A resposta é a média do grupo: `11,5`.

### O desenho

![Desenho de como o DbscanSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `DbscanSolver` responde `x = 3,8` m e `y = 4,2` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. **Vizinhos** de um ponto são os pontos a até `ε` metros dele, **incluindo ele mesmo**
(`ε` é a letra grega "épsilon"). Um ponto é **núcleo** se tem 4 vizinhos ou mais.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. calcule o raio ε
3. para cada ponto ainda sem rótulo:
     a) ache os vizinhos dele
     b) se são menos de 4, rotule-o "ruído"
     c) senão, crie um grupo novo e espalhe-o com uma fila
4. escolha o maior grupo
5. resposta = média dos pontos do maior grupo (se não há grupo: o ponto mediano, confiança 0)
6. converta para latitude e longitude
7. confiança = tamanho do maior grupo / n
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: calcular o raio ε

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

Para cada ponto:

1. meça a distância dele até todos os pontos (a distância até ele mesmo é 0);
2. ordene da menor para a maior;
3. ignore o primeiro (o 0) e pegue o **4º** da sequência: a distância até o 4º vizinho mais próximo.

Depois, `ε = 1,5 × mediana` desses valores, e nunca menor que 1 m.

**Exemplo:** se para um ponto as distâncias ordenadas são `0, 2, 3, 3, 4, 9`, o valor dele é `4`. Se a mediana dos valores
de todos os pontos é 4 m, `ε = 6 m`. Com menos de 5 pontos usa-se o vizinho mais distante.

![A distância de cada ponto até o 4º vizinho, a mediana delas e o raio `ε` escolhido.](step-kdist.pt-BR.svg)

*Figura: A distância de cada ponto até o 4º vizinho, a mediana delas e o raio `ε` escolhido.*

### Linha 3 a e b: vizinhos e ruído

Um **rótulo** é a anotação de cada ponto: "sem rótulo", "ruído" ou o número de um grupo. Todos começam sem rótulo. Para
achar os vizinhos, mede-se a distância do ponto até cada um dos `n` pontos e ficam os que estão a até `ε`. Com menos de 4,
o ponto é marcado como ruído. A marca pode mudar depois.

![Ponto núcleo, ponto de borda e ruído, em um exemplo pequeno feito só para ilustrar.](step-roles.pt-BR.svg)

*Figura: Ponto núcleo, ponto de borda e ruído, em um exemplo pequeno feito só para ilustrar.*

### Linha 3 c: espalhar o grupo com uma fila

A **fila** é uma lista de pontos esperando a vez: quem entra primeiro sai primeiro.

1. dê ao ponto núcleo um número de grupo novo e coloque os vizinhos dele na fila;
2. tire o primeiro ponto da fila;
3. se ele era "ruído", passa a ser do grupo (é uma **borda**: perto de um núcleo, sem ser núcleo) e não traz ninguém;
4. se ele já tem um grupo, ignore;
5. se não tinha rótulo, passa a ser do grupo; se ele é núcleo, coloque os vizinhos dele no fim da fila;
6. volte ao item 2 até a fila esvaziar.

![O grupo crescendo pela fila, em três momentos.](step-growth.pt-BR.svg)

*Figura: O grupo crescendo pela fila, em três momentos.*

### Linhas 4 e 5: escolher e calcular a resposta

O maior grupo é o que tem mais pontos. A resposta é a média deles: soma dos `x` dividida pela quantidade, e o mesmo para
`y`. Se nenhum ponto é núcleo (por exemplo, com menos de 4 pontos), não há grupo: a resposta é o **ponto mediano** (mediana
dos `x` e mediana dos `y`), com confiança 0.

### Linha 6: voltar para latitude e longitude

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 7: a confiança

**Exemplo:** maior grupo com 30 pontos, de um total de 40: `30 / 40 = 0,75`.

Fontes: [1], [2].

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
- Com menos de 4 pontos não há ponto núcleo.
- Só o maior grupo conta: com dois iguais, a escolha é arbitrária.

## 9. Usando em outro problema

Serve para achar trechos com muitos acidentes, separar compras estranhas (fraude) ou descobrir lugares que uma pessoa
frequenta. Basta definir o que é "distância" no seu problema.

## 10. Como foi nos testes do projeto

Ótimo com pontos errados e com duas entradas (cerca de 0,6 m); pior em lugares compridos (cerca de 16 m).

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
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Ester, M.; Kriegel, H.-P.; Sander, J.; Xu, X. (1996). A density-based algorithm for discovering clusters in large spatial databases with noise. *Proceedings of the 2nd International Conference on Knowledge Discovery and Data Mining (KDD-96)*, 226–231. [PDF](https://cdn.aaai.org/KDD/1996/KDD96-037.pdf)
    - Sustenta: o método DBSCAN: pontos núcleo, grupos que crescem pelos vizinhos, ruído, e a escolha do raio pela distância até o 4º vizinho.
2. Schubert, E.; Sander, J.; Ester, M.; Kriegel, H.-P.; Xu, X. (2017). DBSCAN revisited, revisited: why and how you should (still) use DBSCAN. *ACM Transactions on Database Systems*, 42(3), 1–21. DOI: [10.1145/3068335](https://doi.org/10.1145/3068335)
    - Sustenta: o custo do DBSCAN, que no pior caso cresce com o quadrado do número de pontos, e orientações para escolher os parâmetros.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- o fator 1,5 aplicado à mediana da distância ao 4º vizinho, o mínimo de 1 m e responder com a média do maior grupo;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
