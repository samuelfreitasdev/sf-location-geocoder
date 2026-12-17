[English](evaluation.md) | **Português**

# Avaliação e sugestão de solver

Cada algoritmo erra de um jeito: um é ótimo com outliers e péssimo com duas entradas, outro o contrário. Em vez de
escolher no escuro, o serviço **mede** o erro de cada solver contra casos de verdade conhecida e **sugere** o melhor para
o formato dos pontos de cada problema.

## Casos de teste

Os 15 exemplos sintéticos de `SampleProblems` guardam a verdade no nome (`truth lat,lng`). Eles variam o formato:
cluster único, ruído alto, pontos idênticos, poucos pontos, outliers a quilômetros, local alongado e duas entradas, em
Fortaleza, São Paulo, Nova York e Inglaterra. Todos são determinísticos (sementes fixas). Os problemas reais não têm
verdade conhecida e ficam de fora.

## Avaliador

`SolverEvaluator` (no `geocoder-core`) roda cada solver em cada caso (limite de 30 s) e mede a **distância haversine** entre a
coordenada sugerida e a verdade:

$$
d = 2R\arcsin\sqrt{\sin^2\tfrac{\Delta\varphi}{2} + \cos\varphi_1\cos\varphi_2\sin^2\tfrac{\Delta\lambda}{2}},\quad R = 6\,371\,008{,}8\ \text{m}
$$

Para cada solver informa **erro médio, mediana, pior caso, falhas** (exceção, timeout ou resultado vazio) e tempo
médio, no geral e por tipo de problema. Falhas não entram nas estatísticas de erro e desqualificam o solver como
"melhor" daquele tipo.

## Classificador de problemas

`ProblemClassifier` decide o tipo **só pelo formato dos pontos**, num plano local em metros:

| Tipo | Regra (nesta ordem) |
|---|---|
| `FEW_POINTS` | até 5 pontos |
| `MULTIMODAL` | dentro de 300 m da mediana, a divisão em 2 grupos (2-means) deixa os centros a ≥ 4× a dispersão interna, ≥ 25 m de distância e cada grupo com ≥ 15% dos pontos |
| `OUTLIERS` | ≥ 5% dos pontos além de $\max(\text{mediana}+6\,\text{MAD},\ 40\ \text{m})$ da mediana das distâncias |
| `ELONGATED` | razão entre os desvios principais (autovalores da covariância) ≥ 2,5 |
| `NOISY` | média geométrica dos desvios principais ≥ 15 m |
| `CLEAN` | o resto |

MAD é o desvio absoluto mediano das distâncias ao ponto mediano. Os limiares são simples de propósito; estão como
constantes em `ProblemCategory.kt`.

## Recomendador

`SolverRecommender` classifica o problema e escolhe o solver com **menor erro médio**, sem falhas, entre os casos
avaliados daquele tipo. Se não houver caso daquele tipo, usa o melhor geral. A resposta traz o tipo, o solver, o erro
esperado e em quantos casos se baseia (`GET /api/problems/{id}/recommendation`). A página do solver mostra a sugestão
e já abre selecionada nela.

## Limites

- São **15 casos sintéticos**: a sugestão é uma orientação, não uma garantia; tipos com 1 ou 2 casos (poucos pontos,
  duas entradas, alongado) têm pouca base, e isso aparece no campo `basedOnCases`.
- O ruído sintético é gaussiano, mais bem-comportado que o real. Para validar com dados reais é preciso ter a verdade
  de campo (por exemplo, o ponto de entrega confirmado), e então adicionar os casos em `SampleProblems`.
- Os solvers estocásticos (Markov, Bootstrap, PSO, Annealing) podem variar: o resultado e a sugestão podem variar entre execuções.
- O relatório fica em memória até `?refresh=true` ou reinício.

## Ver o resultado

Página **Avaliação** (`/evaluation`) ou `GET /api/evaluation`. Testes: `EvaluationTest` (core, solvers falsos) e
`SolverEvaluationTest` (solvers reais, sem banco).

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `d` | distância entre a resposta e a verdade |
| `R` | raio da Terra |
| `φ₁, φ₂` (fi) | latitudes dos dois pontos, em radianos |
| `Δφ, Δλ` (delta fi, delta lambda) | diferença de latitude e de longitude |
| `sin, cos, arcsin` | seno, cosseno e arco seno |
| `√` | raiz quadrada |
| `max(a, b)` | o maior dos dois |
| `≥` | maior ou igual |
