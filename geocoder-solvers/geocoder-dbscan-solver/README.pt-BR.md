[English](README.md) | **Português**

# DbscanSolver: maior cluster por densidade (DBSCAN)

Nome no sistema: `DbscanSolver` · Classes: `DbscanSolver`, `DbscanEstimator`

## Resumo

Agrupa os pontos por **densidade**: onde há vizinhos suficientes, forma-se um cluster; pontos isolados viram *ruído*.
O **maior cluster** é tomado como o lugar verdadeiro e a estimativa é o seu centróide. Ruído (geocódigos errados
isolados) é simplesmente ignorado. Determinístico.

## A ideia (Ester et al., 1996)

Dois parâmetros: o raio $\varepsilon$ e o mínimo de vizinhos $m$ (aqui $m=4$).

- **Ponto central (core):** tem pelo menos $m$ pontos (ele incluído) a distância $\le\varepsilon$.
- **Alcançável por densidade:** vizinho de um ponto central, direta ou encadeadamente.
- **Cluster:** conjunto máximo de pontos conectados por densidade.
- **Ruído:** não pertence a nenhum cluster.

O cluster cresce por expansão de fronteira: de um ponto central, incluem-se os vizinhos; cada vizinho que também é
central expande a busca.

## Escolha automática de $\varepsilon$ (heurística do k-distance)

Para cada ponto, calcula-se a distância ao $m$-ésimo vizinho mais próximo; então

$$
\varepsilon = \max\!\big(1\,\text{m},\ 1{,}5\cdot\operatorname{mediana}_i\, d_k(i)\big),\quad k = \min(m,\ n-1)
$$

O fator 1,5 dá folga sobre a distância típica entre vizinhos do cluster principal.

## Algoritmo

1. Projetar em metros; calcular $\varepsilon$.
2. Rotular os pontos (cluster ou ruído) por DBSCAN.
3. Escolher o cluster com mais pontos; estimativa = **média** dos pontos dele.
4. Se não houver nenhum cluster (nenhuma região densa): usa a mediana coordenada a coordenada, com confiança 0.

## Confiança

Tamanho do maior cluster dividido por $n$.

## Complexidade

$O(n^2)$ (consulta de vizinhança linear por ponto), adequado para históricos de dezenas a poucos milhares de pontos.

## Vantagens

- **Descarta outliers explicitamente** (ficam rotulados como ruído, não contam na média).
- Não exige saber o número de clusters; encontra formas arbitrárias.
- Determinístico e sem sementes.
- Média do cluster é uma estimativa precisa quando o cluster é bem definido.

## Desvantagens

- Sensível a $\varepsilon$ e $m$: a heurística automática funciona bem em clusters limpos, mas em **dados alongados**
  corta o cluster (pior caso observado: ~16 m).
- Com densidades muito diferentes entre grupos, um $\varepsilon$ único não serve para todos.
- Com poucos pontos (< $m$) quase nada é "central".

## Limitações

- Só o **maior** cluster conta: em duas entradas 60/40 escolhe a maior (correto aqui), mas com 50/50 é arbitrário.
- Pontos de fronteira podem ser atribuídos de forma dependente da ordem de entrada (propriedade conhecida do DBSCAN).
- Distância euclidiana em plano local; áreas de poucos km.
- Não fornece raio de incerteza.

## Na avaliação do projeto

Excelente com outliers e duas entradas (≈ 0,6 m); pior em alongados (~16 m) por causa do $\varepsilon$.

## Referências

- Ester, Kriegel, Sander, Xu (1996), "A density-based algorithm for discovering clusters in large spatial databases with noise" (KDD-96).
- Schubert et al. (2017), "DBSCAN revisited, revisited".
