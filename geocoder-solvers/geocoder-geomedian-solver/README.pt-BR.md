[English](README.md) | **Português**

# GeoMedianSolver: o melhor ponto de encontro

Classes no código: `GeoMedianSolver`, `GeometricMedian`

## 1. O que este solver faz

Acha o ponto em que a soma das distâncias até todas as coordenadas é a menor possível.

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

- **Mediana geométrica:** o nome desse ponto.
- **Weiszfeld:** o sobrenome de quem criou o jeito de calculá-lo.
- **Peso:** quanto cada ponto influencia uma média.
- **Iteração:** uma repetição do mesmo cálculo.

## 3. A ideia em uma analogia

Dez amigos escolhem um ponto de encontro de modo que a turma toda ande o mínimo possível, somando as caminhadas.

## 4. A matemática, passo a passo

### Passo 1: o que queremos diminuir

Chame de `d₁` a distância do lugar escolhido até o amigo 1, de `d₂` até o amigo 2, e assim por diante. Queremos o lugar
em que esta soma é a menor:

```text
soma = d₁ + d₂ + ... + dₙ        (n é o número de pontos)
```

### Passo 2: por que não a média

A média é o lugar que diminui a soma das distâncias **ao quadrado** (distância vezes ela mesma). Um ponto a 100 m conta
`100 × 100 = 10 000`, enquanto um a 10 m conta 100. O ponto distante domina e puxa a resposta. Sem o quadrado, ele
conta apenas 100, dez vezes mais que o outro.

### Passo 3: chegar lá aos poucos

Não existe uma fórmula que entregue o ponto de uma vez. Começamos em algum lugar e melhoramos. A regra é uma média em
que cada ponto tem **peso igual a 1 dividido pela distância**: perto pesa muito, longe pesa pouco.

```text
novo lugar = Σ(ponto × peso) / Σ peso          (Σ significa "some para todos os pontos")
peso = 1 / distância do ponto até o lugar atual
```

### Passo 4: um exemplo completo

Pontos numa linha: `10, 11, 12, 13, 100`. Começamos na média, `146 / 5 = 29,2`.

| Ponto | Distância até 29,2 | Peso (1 / distância) | Ponto × peso |
|--:|--:|--:|--:|
| 10 | 19,2 | 0,052 | 0,52 |
| 11 | 18,2 | 0,055 | 0,60 |
| 12 | 17,2 | 0,058 | 0,70 |
| 13 | 16,2 | 0,062 | 0,80 |
| 100 | 70,8 | 0,014 | 1,41 |
| soma | | 0,241 | 4,04 |

Novo lugar: `4,04 / 0,241 ≈ 16,8`. Repetindo a conta a partir de 16,8, ele vai chegando perto de 12.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em português, que não é uma linguagem de programação. Palavras do pseudocódigo: `p` é o lugar atual; `máx(a, b)` é o maior entre `a` e `b`.
```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta para metros
2. p = média dos pontos
3. repita até 200 vezes:
     para cada ponto: peso = 1 / máx(distância até p, 0,000000001)
     p = média dos pontos usando esses pesos
     se p andou menos de 0,0001 m, pare
4. converta p para latitude e longitude
5. confiança = fração dos pontos a até 2 × (mediana das distâncias), no mínimo 1 m
```
O `máx` existe para nunca dividir por zero quando `p` cai exatamente sobre um ponto.

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `k` | número de repetições do passo 3 | no máximo 200 |
| `log n` | "logaritmo de n": quantas vezes dá para dividir n ao meio até chegar em 1 | com n = 1 024, vale 10 |

### Montando a conta

1. Em uma repetição medimos a distância até cada um dos `n` pontos: **n cálculos**.
2. Com `k` repetições: **k × n cálculos**.
3. No pior caso: **200 × n**.
4. No fim, a confiança ordena as distâncias, o que custa cerca de `n × log n`.

### Um exemplo com números

Com 40 pontos, no pior caso: `200 × 40 = 8 000` cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(k·n + n·log n)`. Como `k` é no máximo 200, o custo cresce praticamente em linha reta com `n`.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Guardamos `x` e `y` de cada ponto: `O(n)`.

## 7. Pontos fortes

- Não tem nenhum ajuste para configurar.
- Sempre dá a mesma resposta.
- Aguenta até metade dos pontos errados.

## 8. Pontos fracos e limitações

- Pontos ruins pesam pouco, mas ainda pesam.
- Com duas entradas, é puxado para a menor (erro de cerca de 7 m no exemplo).
- Perto de um ponto observado, avança devagar.
- Não informa um raio de incerteza.

## 9. Usando em outro problema

Serve para escolher onde montar um depósito de modo a percorrer menos até os clientes (dê mais peso a quem compra mais),
ou como uma "média que não se deixa enganar" para qualquer conjunto de medidas.

## 10. Como foi nos testes do projeto

Erro médio de cerca de 3,9 m; pior caso cerca de 14 m.

## 11. Para saber mais

Weiszfeld (1937); Vardi e Zhang (2000).

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `Σ` | some para todos os pontos |
| `²` | o número vezes ele mesmo |
| `k` | número de repetições |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
