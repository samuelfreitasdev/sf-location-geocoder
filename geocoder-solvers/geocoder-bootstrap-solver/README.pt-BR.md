[English](README.md) | **Português**

# BootstrapSolver: bootstrap da mediana geométrica

Nome no sistema: `BootstrapSolver` · Classes: `BootstrapSolver`, `BootstrapEstimator`

## Resumo

Reamostra as observações com reposição (200 vezes), calcula a mediana geométrica de cada amostra e devolve a mediana
(por coordenada) dessas estimativas. É estocástico e informa um **raio de 95%**.

## Algoritmo

1. Sorteia $n$ pontos com reposição.
2. Calcula a mediana geométrica da amostra (Weiszfeld).
3. Repete 200 vezes; a resposta é a mediana das estimativas.
4. O raio de 95% é a distância que contém 95% das estimativas em torno da resposta.

Aceita uma semente (`seed`) para resultados reproduzíveis; sem ela, cada execução varia um pouco.

## Confiança

Fração de pontos a no máximo $\max(2\cdot\text{mediana das distâncias},\ 1\text{ m})$ da estimativa.

## Vantagens

- Mede a incerteza sem assumir distribuição.
- Robusto como a mediana geométrica.

## Desvantagens

- Precisão quase igual à do `GeoMedianSolver`: o ganho é o raio, não o centro.
- Em duas entradas fica puxado para o grupo menor (~7 m).

## Limitações

- Assume um único local.
- Com poucos pontos o raio é pouco confiável.
