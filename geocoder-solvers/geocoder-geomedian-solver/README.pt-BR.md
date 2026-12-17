[English](README.md) | **Português**

# GeoMedianSolver: mediana geométrica (Weiszfeld)

Nome no sistema: `GeoMedianSolver` · Classes: `GeoMedianSolver`, `GeometricMedian`

## Resumo

Devolve o ponto que **minimiza a soma das distâncias** a todas as observações. É a generalização da mediana para duas
dimensões: robusta, sem parâmetros e determinística. Serve de **linha de base** para comparar os demais.

## A ideia

A média aritmética minimiza a soma dos **quadrados** das distâncias, e por isso um ponto muito distante a puxa
com força. A mediana geométrica minimiza a soma das distâncias simples:

$$
\hat\mu = \arg\min_{p}\ \sum_{i=1}^{n}\lVert p - z_i\rVert
$$

O ponto de ruptura (fração de pontos arbitrariamente ruins que ela tolera) é **50%**, contra 0% da média.

## Algoritmo de Weiszfeld

Não há fórmula fechada; usa-se uma média ponderada iterativa, começando no centróide:

$$
p_{k+1} = \frac{\sum_i z_i / \lVert p_k - z_i\rVert}{\sum_i 1 / \lVert p_k - z_i\rVert}
$$

Pontos mais próximos pesam mais (peso $1/d$). Para quando o deslocamento fica < 0,1 mm (máx. 200 iterações). Se a
estimativa cair exatamente sobre uma observação, a distância é limitada inferiormente por $10^{-9}$ para evitar divisão
por zero.

## Confiança

Fração de pontos a no máximo $\max(2\cdot\text{mediana das distâncias},\ 1\text{ m})$ da estimativa.

## Complexidade

$O(n\cdot\text{iter})$, rápido.

## Vantagens

- **Sem parâmetros** a ajustar; resultado reproduzível.
- Robusto: até metade dos pontos pode estar errada sem arrastar a estimativa para longe.
- Simples de explicar e de auditar; ótima baseline.

## Desvantagens

- Não distingue ruído de sinal: outliers pesam menos que na média, mas ainda pesam (por isso ~1,5 m onde outros
  chegam a 1,4 m).
- Em **duas entradas** fica puxada para o grupo menor (erro de ~7 m no exemplo, contra ~0,6 m dos solvers de
  densidade/consenso).
- Sem medida de incerteza própria além da fração de pontos próximos.

## Limitações

- Assume um único local (unimodal).
- Convergência de Weiszfeld é linear e pode ser lenta perto de uma observação; aqui limitada a 200 iterações.
- Plano local, áreas de poucos km.

## Na avaliação do projeto

Terceiro em erro médio (~3,9 m, pior caso 14 m); é o solver que menos surpreende.

## Referências

- Weiszfeld (1937); Vardi & Zhang (2000), "The multivariate L1-median and associated data depth".
- Lopuhaä & Rousseeuw (1991), pontos de ruptura de estimadores de localização.
