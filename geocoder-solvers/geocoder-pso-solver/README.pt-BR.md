[English](README.md) | **Português**

# PsoSolver: enxame de partículas (PSO)

Nome no sistema: `PsoSolver` · Classes: `PsoSolver`, `ParticleSwarm`

## Resumo

Um enxame de 30 partículas se move por 120 iterações para minimizar uma perda robusta (Cauchy), que quase ignora
pontos distantes e por isso encontra a região mais densa. É estocástico.

## Algoritmo

Perda: $\sum_i \ln(1 + (d_i/s)^2)$, com $s$ estimado pela mediana das distâncias. Cada partícula combina inércia (0,72),
atração pela própria melhor posição e pela melhor do enxame (1,49).

Aceita uma semente (`seed`) para resultados reproduzíveis; sem ela, cada execução varia um pouco.

## Confiança

Fração de pontos a no máximo $3s$ da estimativa.

## Vantagens

- Aceita qualquer função de custo, sem derivadas.
- Ótimo com outliers (menor erro na avaliação).

## Desvantagens

- Sem medida de incerteza própria.
- Pior em locais alongados (~16 m).

## Limitações

- Assume um único local.
- Em áreas muito espalhadas pode precisar de mais partículas.
