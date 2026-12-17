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

Fontes: [3], [4].

### Passo 4: esfriar

A temperatura começa em 2 e termina em 0,001. Ela é multiplicada sempre pelo mesmo fator a cada passo. No passo número
`j` (de 0 a 1 499):

```text
T = 2 × (0,001 / 2)^(j / 1500)
```

No começo, `j = 0` e `T = 2`. No fim, `T` fica perto de 0,001. O tamanho do passo diminui do mesmo jeito, começando em
um quarto do tamanho da área dos pontos e terminando em `σ / 50`.

Fontes: [4].

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em português, que não é uma linguagem de programação. Palavras do pseudocódigo: "melhor visto" é o lugar de menor nota encontrado até agora.
```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta para metros; estime σ
2. para cada um dos 4 reinícios:
     comece no ponto mediano (no primeiro) ou em um ponto sorteado
     repita 1500 vezes:
         calcule a temperatura e o tamanho do passo
         proponha um lugar novo, sorteado perto do atual
         aceite pela regra dos passos 2 e 3
         se a nota é a menor já vista, guarde o lugar
3. resposta = melhor visto
4. confiança = fração dos pontos a até 3 × σ
```
Guardar o melhor visto é importante, porque o explorador pode sair dele depois.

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

- O mais lento dos três métodos de sorteio novos (Bootstrap, PSO e este).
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
