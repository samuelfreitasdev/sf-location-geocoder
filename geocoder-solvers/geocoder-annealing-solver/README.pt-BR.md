[English](README.md) | **Português**

# AnnealingSolver: recozimento simulado (simulated annealing)

Nome no sistema: `AnnealingSolver` · Classes: `AnnealingSolver`, `SimulatedAnnealing`

## Resumo

Passeio aleatório sobre a mesma perda robusta do PSO, que aceita pioras enquanto a "temperatura" é alta para escapar
de mínimos locais. Faz 4 reinícios de 1500 passos. É estocástico.

## Algoritmo

Perda: $\sum_i \ln(1 + (d_i/s)^2)$. Um passo pior é aceito com probabilidade $e^{-\Delta/T}$. Temperatura e tamanho do
passo decaem geometricamente.

Aceita uma semente (`seed`) para resultados reproduzíveis; sem ela, cada execução varia um pouco.

## Confiança

Fração de pontos a no máximo $3s$ da estimativa.

## Vantagens

- Escapa de mínimos locais; bom com vários grupos.
- Aceita qualquer função de custo.

## Desvantagens

- O mais lento entre os novos (~4 ms).
- Pior em locais alongados (~16 m).

## Limitações

- Assume um único local.
- Os parâmetros de resfriamento são fixos.
