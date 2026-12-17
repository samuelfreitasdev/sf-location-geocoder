[English](README.md) | **Português**

# AnnealingSolver: recozimento simulado (simulated annealing)

Nome no sistema: `AnnealingSolver` · Classes: `AnnealingSolver`, `SimulatedAnnealing`

## Resumo

Passeio aleatório sobre a mesma perda robusta do PSO, que aceita pioras enquanto a "temperatura" é alta para escapar
de mínimos locais. Faz 4 reinícios de 1500 passos. É estocástico.

## Analogia

Na metalurgia, o metal quente esfria devagar para chegar a uma estrutura boa. Ou: você quer o vale mais fundo de uma
serra. No começo aceita subir morros para explorar; depois só desce.

## A matemática, passo a passo

A nota de erro é a mesma do PSO: `L(p) = Σ ln(1 + (dᵢ/σ)²)`. Dê um passo aleatório e veja quanto a nota mudou,
`ΔL = L(novo) − L(atual)`:

- se `ΔL ≤ 0` (melhorou), aceite;
- se piorou, aceite com probabilidade `exp(−ΔL / T)`.

**A temperatura `T` decide a ousadia.** Para uma piora de 1: com `T = 2`, aceita 61% das vezes; com `T = 0,1`,
0,005%.

**Resfriamento geométrico:** `T` cai multiplicando sempre pelo mesmo fator, de 2 até 0,001. O tamanho do passo cai do
mesmo jeito, de "um quarto do mapa" até `σ/50`.

```text
T(k) = 2 × (0,001 / 2) ^ (k / 1500)
```

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: 4 reinícios de 1500 passos; semente opcional

1. converta para metros; calcule σ
2. para cada um dos 4 reinícios:
     comece na mediana (primeiro) ou num ponto sorteado
     repita 1500 vezes:
        calcule T e o tamanho do passo
        proponha posição = atual + sorteio gaussiano × passo
        aceite pela regra acima
        guarde a melhor posição já vista
3. resposta = melhor posição vista
4. confiança = fração dos pontos a até 3σ
```

Guardar a melhor posição é essencial, porque o caminhante pode sair dela depois.

## Custo computacional

- **Tempo:** `O(R·I·n), com R = 4 reinícios e I = 1500 passos`
- **Memória:** O(n)
- **Linear** em n: cerca de 6 000 × n cálculos de ponto.

| Etapa | Custo |
|---|---|
| σ (medianas) | O(n log n) |
| nota de uma posição | O(n) |
| R reinícios × I passos | O(R·I·n) |

Memória mínima: só guarda a posição atual e a melhor. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Muito usado em problemas de **ordem e combinação**: rota do caixeiro viajante, grade de horários, encaixe de peças. Troque
"passo aleatório" por uma pequena mudança na solução (trocar duas cidades de lugar) e `L` pelo custo do seu problema.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### Algoritmo

Perda: $\sum_i \ln(1 + (d_i/s)^2)$. Um passo pior é aceito com probabilidade $e^{-\Delta/T}$. Temperatura e tamanho do
passo decaem geometricamente.

Aceita uma semente (`seed`) para resultados reproduzíveis; sem ela, cada execução varia um pouco.

### Confiança

Fração de pontos a no máximo $3s$ da estimativa.

### Vantagens

- Escapa de mínimos locais; bom com vários grupos.
- Aceita qualquer função de custo.

### Desvantagens

- O mais lento entre os novos (~4 ms).
- Pior em locais alongados (~16 m).

### Limitações

- Assume um único local.
- Os parâmetros de resfriamento são fixos.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `L(p)` | nota de erro da posição p |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `T` | temperatura: o quanto se aceita piorar |
| `ΔL (delta L)` | variação da nota de erro |
| `exp(x), eˣ` | o número e (≈ 2,718) elevado a x |
| `ln, log` | logaritmo natural |
| `R, I` | número de reinícios e de passos |
| `s` | escala de ruído usada na perda (o mesmo σ) |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
