[English](README.md) | **Português**

# GeoMedianSolver: mediana geométrica (Weiszfeld)

Nome no sistema: `GeoMedianSolver` · Classes: `GeoMedianSolver`, `GeometricMedian`

## Resumo

Devolve o ponto que **minimiza a soma das distâncias** a todas as observações. É a generalização da mediana para duas
dimensões: robusta, sem parâmetros e determinística. Serve de **linha de base** para comparar os demais.

## Analogia

Dez amigos querem escolher um ponto de encontro que faça a turma **andar o mínimo possível no total**.

## A matemática, passo a passo

**Média e soma dos quadrados.** A média é o ponto que minimiza a soma das distâncias **ao quadrado**. Um ponto a 100 m
contribui com 10 000, por isso puxa demais. A mediana geométrica minimiza a soma das distâncias **simples**:

```text
custo(p) = d₁ + d₂ + ... + dₙ
```

**Não existe fórmula pronta**, então chegamos lá aos poucos. A ideia (Weiszfeld) é uma média em que cada ponto pesa
`1 / distância`: quem está perto pesa mais, quem está longe pesa menos.

```text
novo p = Σ(ponto / d) / Σ(1 / d)
```

**Exemplo numa reta**, com `10, 11, 12, 13, 100`. Começando na média, 29,2, as distâncias são
`19,2  18,2  17,2  16,2  70,8` e a nova posição é `≈ 16,8`. Repetindo, ela vai chegando em 12, a mediana.

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: máximo de 200 iterações; tolerância de 0,1 mm

1. converta para metros
2. p = média dos pontos
3. repita até 200 vezes:
     para cada ponto: peso = 1 / máx(distância até p, 0,000000001)
     p = média ponderada dos pontos
     pare se p andou menos de 0,1 mm
4. confiança = fração dos pontos a até 2 × mediana das distâncias
```

O `máx` evita dividir por zero quando `p` cai em cima de um ponto.

## Custo computacional

- **Tempo:** `O(k·n + n log n), com k ≤ 200`
- **Memória:** O(n)
- **Linear** no número de pontos.

| Etapa | Custo |
|---|---|
| cada iteração de Weiszfeld | O(n) |
| k iterações | O(k·n) |
| confiança (ordenar distâncias) | O(n log n) |

Perto de um ponto observado a convergência fica lenta e `k` se aproxima de 200. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Serve para localizar um depósito que minimize o total percorrido até os clientes (dê a cada cliente um peso proporcional
à frequência) ou como "média resistente a erros" de dados com várias medidas: a distância vale em qualquer número de
dimensões.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### A ideia

A média aritmética minimiza a soma dos **quadrados** das distâncias, e por isso um ponto muito distante a puxa
com força. A mediana geométrica minimiza a soma das distâncias simples:

$$
\hat\mu = \arg\min_{p}\ \sum_{i=1}^{n}\lVert p - z_i\rVert
$$

O ponto de ruptura (fração de pontos arbitrariamente ruins que ela tolera) é **50%**, contra 0% da média.

### Algoritmo de Weiszfeld

Não há fórmula fechada; usa-se uma média ponderada iterativa, começando no centróide:

$$
p_{k+1} = \frac{\sum_i z_i / \lVert p_k - z_i\rVert}{\sum_i 1 / \lVert p_k - z_i\rVert}
$$

Pontos mais próximos pesam mais (peso $1/d$). Para quando o deslocamento fica < 0,1 mm (máx. 200 iterações). Se a
estimativa cair exatamente sobre uma observação, a distância é limitada inferiormente por $10^{-9}$ para evitar divisão
por zero.

### Confiança

Fração de pontos a no máximo $\max(2\cdot\text{mediana das distâncias},\ 1\text{ m})$ da estimativa.

### Vantagens

- **Sem parâmetros** a ajustar; resultado reproduzível.
- Robusto: até metade dos pontos pode estar errada sem arrastar a estimativa para longe.
- Simples de explicar e de auditar; ótima baseline.

### Desvantagens

- Não distingue ruído de sinal: outliers pesam menos que na média, mas ainda pesam (por isso ~1,5 m onde outros
  chegam a 1,4 m).
- Em **duas entradas** fica puxada para o grupo menor (erro de ~7 m no exemplo, contra ~0,6 m dos solvers de
  densidade/consenso).
- Sem medida de incerteza própria além da fração de pontos próximos.

### Limitações

- Assume um único local (unimodal).
- Convergência de Weiszfeld é linear e pode ser lenta perto de uma observação; aqui limitada a 200 iterações.
- Plano local, áreas de poucos km.

### Na avaliação do projeto

Terceiro em erro médio (~3,9 m, pior caso 14 m); é o solver que menos surpreende.

### Referências

- Weiszfeld (1937); Vardi & Zhang (2000), "The multivariate L1-median and associated data depth".
- Lopuhaä & Rousseeuw (1991), pontos de ruptura de estimadores de localização.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `zᵢ` | o ponto observado de número i |
| `p` | posição candidata no mapa |
| `μ (mi)` | centro verdadeiro que se quer estimar |
| `argmin` | o valor que torna a expressão a menor possível |
| `‖a − b‖` | distância entre a e b |
| `k` | número de iterações (repetições) |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
| `^ (chapéu, ex.: μ̂, σ̂, f̂)` | valor estimado a partir dos dados |
