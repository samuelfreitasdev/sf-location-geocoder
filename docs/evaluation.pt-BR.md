[English](evaluation.md) | **Português**

# Avaliação e sugestão de solver

Um **solver** é um método que recebe várias coordenadas anotadas para um lugar e devolve a coordenada mais provável dele.
O projeto tem vários, e cada um erra de um jeito. Em vez de escolher no escuro, o serviço **mede** o erro de cada um em
casos em que a resposta certa é conhecida e **sugere** o melhor para o formato dos pontos.

## Palavras usadas aqui

- **Verdade:** a coordenada certa do lugar.
- **Erro:** a distância, em metros, entre a resposta do solver e a verdade.
- **Exemplo sintético:** um conjunto de pontos inventado pelo programa, em torno de uma verdade escolhida.
- **Outlier:** um ponto muito errado, longe dos outros.
- **Ruído:** o erro comum do GPS, que espalha os pontos.
- **Média:** soma dividida pela quantidade. **Mediana:** o valor do meio depois de colocar em ordem.
- **Determinístico:** dá sempre o mesmo resultado. **Estocástico:** usa sorteios, então o resultado varia.
- **Semente:** um número que fixa a sequência de sorteios, para eles se repetirem.

## Casos de teste

São 15 exemplos sintéticos (classe `SampleProblems`). A verdade de cada um está no próprio nome (`truth lat,lng`). Eles
variam o formato: pontos juntos, ruído alto, pontos idênticos, poucos pontos, outliers a quilômetros, lugar comprido e
duas entradas, em Fortaleza, São Paulo, Nova York e Inglaterra. Todos são determinísticos, porque usam semente fixa. Os
problemas reais ficam de fora, porque não se conhece a verdade deles.

## Como o erro é medido

O programa (classe `SolverEvaluator`) roda cada solver em cada caso, com limite de 30 segundos, e mede a distância entre
a resposta e a verdade. Como a Terra é redonda, a distância é medida sobre uma esfera, pela **fórmula de haversine**. Ela
tem três passos:

1. Converter as latitudes e longitudes de graus para radianos (outra unidade de ângulo): multiplicar por `3,14159 / 180`.
2. Calcular um número `a` que diz o quanto os dois pontos estão afastados na esfera:

```text
a = sin²(Δlat / 2) + cos(lat1) × cos(lat2) × sin²(Δlng / 2)
```

`Δ` (letra grega "delta") significa "diferença": `Δlat` é a latitude de um menos a do outro. `sin` (seno) e `cos`
(cosseno) são funções de ângulos, e `sin²` é o seno vezes ele mesmo. `lat1` e `lat2` são as duas latitudes.

3. Transformar `a` em metros:

```text
distância = 2 × 6 371 008,8 × arcsin(√a)
```

`6 371 008,8` é o raio da Terra em metros, `√` é a raiz quadrada e `arcsin` é o caminho de volta do seno.

Para cada solver, o relatório mostra o erro médio, o erro mediano, o pior caso, as **falhas** (o programa deu erro, passou
dos 30 segundos ou não respondeu) e o tempo médio, no geral e por tipo de problema. Falhas não entram nas contas de erro,
e um solver que falhou em um tipo não pode ser o "melhor" dele.

## Como o tipo do problema é descoberto

A classe `ProblemClassifier` olha **só o formato dos pontos**, medidos em metros em um mapa plano. Ela usa três ideias:

- **Ponto mediano:** a mediana das posições leste-oeste junto com a mediana das posições norte-sul.
- **MAD:** meça a distância de cada ponto ao ponto mediano e tire a mediana (chame-a de `M`). Depois, veja o quanto cada
  distância difere de `M` e tire a mediana dessas diferenças. Esse último número é o MAD: o quanto as distâncias costumam
  variar, sem se deixar enganar por pontos absurdos.
- **Espalhamento principal:** quanto os pontos se espalham na direção em que mais se espalham (o comprimento da nuvem) e
  na direção perpendicular a ela (a largura).

As regras são testadas nesta ordem, e a primeira que valer decide:

| Tipo | Regra |
|---|---|
| `FEW_POINTS` (poucos pontos) | até 5 pontos |
| `MULTIMODAL` (dois grupos) | olhando só os pontos a até 300 m do ponto mediano, ao dividi-los em 2 grupos, os centros ficam a pelo menos 25 m, a distância entre eles é pelo menos 4 vezes o espalhamento de cada grupo, e cada grupo tem 15% dos pontos ou mais |
| `OUTLIERS` (pontos muito errados) | 5% ou mais dos pontos estão além do maior entre `M + 6 × MAD` e 40 m |
| `ELONGATED` (alongado) | o comprimento da nuvem é pelo menos 2,5 vezes a largura |
| `NOISY` (ruído alto) | `√(comprimento × largura)`, um espalhamento "médio", é de 15 m ou mais |
| `CLEAN` (limpo) | nenhuma das anteriores |

Esses limites são simples de propósito e ficam no arquivo `ProblemCategory.kt`.

## Como a sugestão é feita

A classe `SolverRecommender` descobre o tipo do problema e escolhe o solver com **menor erro médio**, sem falhas, nos
casos daquele tipo. Se não houver caso do tipo, usa o melhor no geral. A resposta traz o tipo, o solver, o erro esperado
e em quantos casos a sugestão se baseia. A tela do solver mostra a sugestão e já abre com ela selecionada. Para
programadores: `GET /api/problems/{id}/recommendation`.

## Limites

- São **15 casos sintéticos**: a sugestão é uma orientação, não uma garantia; tipos com 1 ou 2 casos (poucos pontos,
  duas entradas, alongado) têm pouca base, e isso aparece no número de casos informado junto com a sugestão (campo `basedOnCases`).
- O ruído dos exemplos segue a curva do sino (muito perto, pouco longe), mais bem-comportado que o real. Para validar com dados reais é preciso ter a verdade
  de campo (por exemplo, o ponto de entrega confirmado), e então adicionar os casos em `SampleProblems`.
- Os solvers que usam sorteio (Markov, Bootstrap, PSO, Annealing) podem variar: o resultado e a sugestão podem variar entre execuções.
- O relatório fica em memória até `?refresh=true` ou reinício.

## Ver o resultado

Página **Avaliação** (`/evaluation`) ou `GET /api/evaluation`. Testes: `EvaluationTest` (core, solvers falsos) e
`SolverEvaluationTest` (solvers reais, sem banco).
