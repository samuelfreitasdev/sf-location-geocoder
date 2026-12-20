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

![Mapa da soma das distâncias e da soma das distâncias ao quadrado: o lugar mais escuro de cada mapa é a resposta do método.](step-heat.pt-BR.svg)

*Figura: Mapa da soma das distâncias e da soma das distâncias ao quadrado: o lugar mais escuro de cada mapa é a resposta do método.*

Fontes: [1].

### Passo 2: por que não a média

A média é o lugar que diminui a soma das distâncias **ao quadrado** (distância vezes ela mesma). Um ponto a 100 m conta
`100 × 100 = 10 000`, enquanto um a 10 m conta 100. O ponto distante domina e puxa a resposta. Sem o quadrado, ele
conta apenas 100, dez vezes mais que o outro.

![O peso de um ponto longe na soma, com a distância ao quadrado e com a distância simples.](step-squares.pt-BR.svg)

*Figura: O peso de um ponto longe na soma, com a distância ao quadrado e com a distância simples.*

Fontes: [2].

### Passo 3: chegar lá aos poucos

Não existe uma fórmula que entregue o ponto de uma vez. Começamos em algum lugar e melhoramos. A regra é uma média em
que cada ponto tem **peso igual a 1 dividido pela distância**: perto pesa muito, longe pesa pouco.

```text
novo lugar = Σ(ponto × peso) / Σ peso          (Σ significa "some para todos os pontos")
peso = 1 / distância do ponto até o lugar atual
```

![As repetições de Weiszfeld: o lugar anda a cada repetição e os pesos de cada ponto mudam.](step-iterations.pt-BR.svg)

*Figura: As repetições de Weiszfeld: o lugar anda a cada repetição e os pesos de cada ponto mudam.*

Fontes: [1].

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

### O desenho

![Desenho de como o GeoMedianSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `GeoMedianSolver` responde `x = 4,2` m e `y = 4,2` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. p = média dos pontos
3. repita até 200 vezes:
     a) calcule o peso de cada ponto
     b) calcule o p novo, a média ponderada
     c) se p andou menos de 0,0001 m, pare
4. converta p para latitude e longitude
5. calcule a confiança
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2: o ponto de partida

`p` é o lugar atual, a resposta que vai sendo melhorada. Começa na **média**: o `x` é a soma de todos os `x` dividida por
`n`, e o mesmo para `y`.

### Linha 3 a: o peso de cada ponto

```text
peso = 1 / distância do ponto até p
```

Um ponto a 2 m tem peso `0,5`; um a 50 m tem peso `0,02`. Se `p` cair exatamente em cima de um ponto, a distância é 0 e não
se pode dividir por zero; por isso a distância usada nunca é menor que `0,000000001` m.

### Linha 3 b: a média ponderada

"Ponderada" quer dizer que cada ponto conta na proporção do seu peso:

```text
x novo = (peso₁ × x₁ + peso₂ × x₂ + ...) / (peso₁ + peso₂ + ...)
```

O mesmo vale para `y`. **Exemplo** numa linha: pontos em 10 e 20 com pesos 0,3 e 0,1:
`(0,3 × 10 + 0,1 × 20) / 0,4 = 5 / 0,4 = 12,5`.

![As repetições de Weiszfeld: o lugar anda a cada repetição e os pesos de cada ponto mudam.](step-iterations.pt-BR.svg)

*Figura: As repetições de Weiszfeld: o lugar anda a cada repetição e os pesos de cada ponto mudam.*

### Linha 3 c: quando parar

Mede-se a distância entre o `p` antigo e o novo. Se é menor que um décimo de milímetro, não vale a pena continuar.

### Linha 4: voltar para latitude e longitude

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

### Linha 5: a confiança

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

Mede-se a distância de cada ponto até a resposta e calcula-se a mediana. O **limite** é o dobro dela (nunca menor que 1 m).
A confiança é a fração dos pontos dentro do limite. **Exemplo:** mediana 6 m, limite 12 m, 34 de 40 pontos dentro: `0,85`.

Fontes: [1], [3].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `k` | número de repetições da linha 3 da seção 5 | no máximo 200 |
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
- Com duas entradas, é puxado para a menor (erro de cerca de 7 m no caso de teste com duas entradas).
- Perto de um ponto observado, avança devagar.
- Não informa um raio de incerteza.

## 9. Usando em outro problema

Serve para escolher onde montar um depósito de modo a percorrer menos até os clientes (dê mais peso a quem compra mais),
ou como uma "média que não se deixa enganar" para qualquer conjunto de medidas.

## 10. Como foi nos testes do projeto

Erro médio de cerca de 3,9 m; pior caso cerca de 14 m.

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
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Weiszfeld, E. (1937). Sur le point pour lequel la somme des distances de n points donnés est minimum. *Tohoku Mathematical Journal*, 43, 355–386. English translation by F. Plastria (2009), *Annals of Operations Research*, 167, 7–41. DOI: [10.1007/s10479-008-0352-z](https://doi.org/10.1007/s10479-008-0352-z)
    - Sustenta: a média ponderada repetida (peso = 1 / distância) que encontra a mediana geométrica.
2. Lopuhaä, H. P.; Rousseeuw, P. J. (1991). Breakdown points of affine equivariant estimators of multivariate location and covariance matrices. *The Annals of Statistics*, 19(1), 229–248. DOI: [10.1214/aos/1176347978](https://doi.org/10.1214/aos/1176347978)
    - Sustenta: quantos pontos errados um estimador aguenta antes de poder ser arrastado para qualquer lugar: a média não aguenta nenhum, a mediana geométrica quase a metade.
3. Vardi, Y.; Zhang, C.-H. (2000). The multivariate L1-median and associated data depth. *Proceedings of the National Academy of Sciences*, 97(4), 1423–1426. DOI: [10.1073/pnas.97.4.1423](https://doi.org/10.1073/pnas.97.4.1423)
    - Sustenta: o que dá errado quando o lugar atual cai exatamente em cima de um ponto, e uma correção completa (este projeto usa uma proteção mais simples).

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- começar na média, o limite de 200 passos, a parada em 0,0001 m, a proteção contra divisão por zero e o cálculo da confiança;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
