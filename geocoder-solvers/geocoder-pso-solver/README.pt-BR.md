[English](README.md) | **Português**

# PsoSolver: o bando de pássaros

Classes no código: `PsoSolver`, `ParticleSwarm`

## 1. O que este solver faz

Solta 30 "exploradores" no mapa. Eles se movem, contam uns aos outros onde estão os melhores lugares e convergem para a
resposta.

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

- **PSO:** abreviação em inglês de "otimização por enxame de partículas".
- **Otimizar:** procurar o melhor valor.
- **Partícula:** um explorador, com uma posição e uma velocidade.
- **Nota de erro (perda):** um número que diz quão ruim é um lugar. Menor é melhor.
- **Logaritmo (`ln`):** função que cresce cada vez mais devagar.
- **σ ("sigma"):** quantos metros o GPS costuma errar.

## 3. A ideia em uma analogia

Um bando procura comida. Cada pássaro lembra o melhor lugar que achou e sabe qual foi o melhor de todo o bando.

## 4. A matemática, passo a passo

### Passo 1: dar nota a um lugar

```text
nota(lugar) = Σ ln(1 + (d / σ)²)
```

`Σ` significa "some para todos os pontos" e `d` é a distância do lugar até um ponto. Dividir `d` por `σ` mede a distância
em "quantos erros normais". O `ln` segura os pontos muito distantes:

| Distância | Soma na nota com `ln` | Somaria sem `ln` |
|---|--:|--:|
| `σ` | 0,7 | 1 |
| `10 × σ` | 4,6 | 100 |
| `100 × σ` | 9,2 | 10 000 |

`σ` é estimado como a mediana das distâncias até o ponto mediano, dividida por 1,177.

Fontes: [1], [2].

### Passo 2: mover um explorador

Cada explorador tem uma posição `x` e uma velocidade `v` (quanto ele anda por rodada). A cada rodada:

```text
v = 0,72 × v                                (continua na direção em que ia)
  + 1,49 × r₁ × (meu melhor − x)            (puxão para o melhor lugar dele)
  + 1,49 × r₂ × (melhor do bando − x)       (puxão para o melhor lugar do grupo)
x = x + v
```

`r₁` e `r₂` são números sorteados entre 0 e 1.

Fontes: [3], [4], [5].

### Passo 3: um exemplo numa linha

`x = 0`, `v = 1`, meu melhor = 2, melhor do bando = 5, `r₁ = r₂ = 0,5`:

```text
v = 0,72×1 + 1,49×0,5×2 + 1,49×0,5×5 = 0,72 + 1,49 + 3,73 = 5,94
x = 0 + 5,94 = 5,94
```

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em português, que não é uma linguagem de programação. Palavras do pseudocódigo: "melhor próprio" é o lugar de menor nota que aquele explorador já visitou.
```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude) e uma confiança de 0 a 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta para metros; estime σ
2. crie 30 partículas: uma no ponto mediano, as outras perto de pontos sorteados
3. repita 120 rodadas; em cada uma, para cada partícula:
     calcule a velocidade nova (com um limite máximo) e a posição nova
     calcule a nota dessa posição
     atualize o melhor próprio e o melhor do bando
4. resposta = melhor do bando
5. confiança = fração dos pontos a até 3 × σ
```
O limite de velocidade impede que uma partícula saia voando para longe do mapa.

Fontes: [3], [6].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `P` | número de partículas | 30 |
| `I` | número de rodadas (o I é maiúsculo, de iterações) | 120 |

### Montando a conta

1. A nota de **um** lugar olha os `n` pontos: **n cálculos**.
2. Em uma rodada, cada uma das `P` partículas calcula a sua nota: **P × n**.
3. São `I` rodadas: **I × P × n**.
4. Com os valores do projeto: `120 × 30 × n = 3 600 × n`.

### Um exemplo com números

Com 40 pontos: `3 600 × 40 = 144 000` cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(P·I·n)`. Como `P` e `I` são fixos, o custo cresce em linha reta com `n`.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Os `n` pontos e as `P` partículas: `O(n + P)`.

## 7. Pontos fortes

- Funciona com qualquer nota de erro, sem contas de cálculo avançado.
- Ótimo com pontos errados.

## 8. Pontos fracos e limitações

- Não informa incerteza.
- Vai mal em lugares compridos (cerca de 16 m).
- Usa sorteio: varia um pouco a cada execução.
- Em áreas muito grandes pode precisar de mais partículas.

## 9. Usando em outro problema

Serve para qualquer problema em que você consegue dar nota a uma solução feita de números: ajustar um modelo, posicionar
antenas, calibrar um sensor. Troque a função de nota e o tamanho da posição.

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
| `v, x` | velocidade e posição de uma partícula |
| `r₁, r₂` | números sorteados entre 0 e 1 |
| `P, I` | número de partículas e de rodadas |
| `log n` | quantas vezes se divide n ao meio até chegar em 1 |
| `O(…)` | como o trabalho cresce quando a entrada cresce |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Zhang, Z. (1997). Parameter estimation techniques: a tutorial with application to conic fitting. *Image and Vision Computing*, 15(1), 59–76. DOI: [10.1016/S0262-8856(96)01112-2](https://doi.org/10.1016/S0262-8856(96)01112-2)
    - Sustenta: notas que freiam pontos errados, entre elas a que usa ln(1 + (d / σ)²), conhecida como Cauchy.
2. Beckmann, P. (1964). Rayleigh distribution and its generalizations. *Journal of Research of the National Bureau of Standards, Section D*, 68D, 927. DOI: [10.6028/jres.068D.092](https://doi.org/10.6028/jres.068D.092)
    - Sustenta: a distribuição de Rayleigh, que descreve o tamanho de um erro em duas direções; a mediana dela é √(2 × ln 2) × σ ≈ 1,177 × σ.
3. Kennedy, J.; Eberhart, R. (1995). Particle swarm optimization. *Proceedings of ICNN'95, International Conference on Neural Networks*, 4, 1942–1948. DOI: [10.1109/ICNN.1995.488968](https://doi.org/10.1109/ICNN.1995.488968)
    - Sustenta: o enxame de partículas: cada explorador é puxado para o próprio melhor e para o melhor do grupo.
4. Shi, Y.; Eberhart, R. (1998). A modified particle swarm optimizer. *IEEE International Conference on Evolutionary Computation*, 69–73. DOI: [10.1109/ICEC.1998.699146](https://doi.org/10.1109/ICEC.1998.699146)
    - Sustenta: o fator que mantém parte da velocidade anterior (inércia).
5. Clerc, M.; Kennedy, J. (2002). The particle swarm: explosion, stability, and convergence in a multidimensional complex space. *IEEE Transactions on Evolutionary Computation*, 6(1), 58–73. DOI: [10.1109/4235.985692](https://doi.org/10.1109/4235.985692)
    - Sustenta: de onde vêm os valores próximos de 0,72 e 1,49.
6. Eberhart, R. C.; Shi, Y. (2000). Comparing inertia weights and constriction factors in particle swarm optimization. *Proceedings of the 2000 Congress on Evolutionary Computation*, 1, 84–88. DOI: [10.1109/CEC.2000.870279](https://doi.org/10.1109/CEC.2000.870279)
    - Sustenta: testes desses valores junto com um limite de velocidade.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- a nota aplicada a este problema de localização, as 30 partículas, as 120 rodadas, as posições iniciais e o raio `3 × σ` da confiança;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
