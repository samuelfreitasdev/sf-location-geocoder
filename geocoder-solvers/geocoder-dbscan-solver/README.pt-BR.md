[English](README.md) | **Português**

# DbscanSolver: maior cluster por densidade (DBSCAN)

Nome no sistema: `DbscanSolver` · Classes: `DbscanSolver`, `DbscanEstimator`

## Resumo

Agrupa os pontos por **densidade**: onde há vizinhos suficientes, forma-se um cluster; pontos isolados viram *ruído*.
O **maior cluster** é tomado como o lugar verdadeiro e a estimativa é o seu centróide. Ruído (geocódigos errados
isolados) é simplesmente ignorado. Determinístico.

## Analogia

Numa foto aérea de uma praça, você enxerga onde há um grupo de pessoas juntas e quem está sozinho. O maior grupo marca o
lugar, e quem está sozinho é ignorado.

## A matemática, passo a passo

Só há duas regras, com um raio `ε` (épsilon) e um mínimo de 4 pontos:

- um ponto é **central** se há pelo menos 4 pontos (contando ele) a até `ε`;
- pontos ligados por uma corrente de pontos centrais formam um **grupo**. O que sobra é **ruído**.

**Como escolher `ε`?** Para cada ponto, meça a distância até o 4º vizinho. Pegue a mediana dessas distâncias e
multiplique por 1,5 (no mínimo 1 m). Assim o raio se adapta: denso, raio pequeno; espalhado, raio grande.

**Exemplo.** Pontos `10, 11, 12, 13, 100` e `ε = 2`: o 11 alcança `10, 11, 12, 13` e é central. O grupo é
`10 a 13`, o 100 é ruído e a resposta é `11,5`.

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: mínimo de 4 pontos; raio ε automático

1. converta para metros; calcule ε
2. para cada ponto ainda não visitado:
     se tem menos de 4 vizinhos: marque como ruído (pode mudar depois)
     senão: abra um grupo novo e coloque os vizinhos numa fila
            para cada ponto da fila: coloque-o no grupo;
            se ele também for central, adicione os vizinhos dele à fila
3. escolha o maior grupo; a resposta é a média dele
4. sem nenhum grupo: use a mediana, com confiança 0
```

É uma busca em largura (a mesma de percorrer um labirinto em ondas). Compara todos com todos, então o tempo cresce um pouco mais
que `n²`.

## Custo computacional

- **Tempo:** `O(n² log n)`
- **Memória:** O(n) para calcular ε; a fila de vizinhos pode chegar a O(n²) no pior caso
- **Mais que quadrático**: 10 vezes mais pontos dão mais de 100 vezes mais trabalho.

| Etapa | Custo |
|---|---|
| para escolher ε: distâncias de cada ponto a todos, e ordenação | n × O(n log n) = O(n² log n) |
| agrupar: uma consulta de vizinhos (linear) por ponto | O(n²) |

Dá para melhorar: achar o 4º vizinho sem ordenar tudo reduz a O(n²), e um índice espacial (k-d tree) chega perto de O(n log n) em média. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Serve para achar regiões de acidentes, detectar fraudes (o que não se parece com nada é ruído) ou agrupar visitas em
"lugares frequentados". Basta definir o que é "distância" no seu problema. Não é preciso saber quantos grupos existem.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### A ideia (Ester et al., 1996)

Dois parâmetros: o raio $\varepsilon$ e o mínimo de vizinhos $m$ (aqui $m=4$).

- **Ponto central (core):** tem pelo menos $m$ pontos (ele incluído) a distância $\le\varepsilon$.
- **Alcançável por densidade:** vizinho de um ponto central, direta ou encadeadamente.
- **Cluster:** conjunto máximo de pontos conectados por densidade.
- **Ruído:** não pertence a nenhum cluster.

O cluster cresce por expansão de fronteira: de um ponto central, incluem-se os vizinhos; cada vizinho que também é
central expande a busca.

### Escolha automática de $\varepsilon$ (heurística do k-distance)

Para cada ponto, calcula-se a distância ao $m$-ésimo vizinho mais próximo; então

$$
\varepsilon = \max\!\big(1\,\text{m},\ 1{,}5\cdot\operatorname{mediana}_i\, d_k(i)\big),\quad k = \min(m,\ n-1)
$$

O fator 1,5 dá folga sobre a distância típica entre vizinhos do cluster principal.

### Algoritmo

1. Projetar em metros; calcular $\varepsilon$.
2. Rotular os pontos (cluster ou ruído) por DBSCAN.
3. Escolher o cluster com mais pontos; estimativa = **média** dos pontos dele.
4. Se não houver nenhum cluster (nenhuma região densa): usa a mediana coordenada a coordenada, com confiança 0.

### Confiança

Tamanho do maior cluster dividido por $n$.

### Vantagens

- **Descarta outliers explicitamente** (ficam rotulados como ruído, não contam na média).
- Não exige saber o número de clusters; encontra formas arbitrárias.
- Determinístico e sem sementes.
- Média do cluster é uma estimativa precisa quando o cluster é bem definido.

### Desvantagens

- Sensível a $\varepsilon$ e $m$: a heurística automática funciona bem em clusters limpos, mas em **dados alongados**
  corta o cluster (pior caso observado: ~16 m).
- Com densidades muito diferentes entre grupos, um $\varepsilon$ único não serve para todos.
- Com poucos pontos (< $m$) quase nada é "central".

### Limitações

- Só o **maior** cluster conta: em duas entradas 60/40 escolhe a maior (correto aqui), mas com 50/50 é arbitrário.
- Pontos de fronteira podem ser atribuídos de forma dependente da ordem de entrada (propriedade conhecida do DBSCAN).
- Distância euclidiana em plano local; áreas de poucos km.
- Não fornece raio de incerteza.

### Na avaliação do projeto

Excelente com outliers e duas entradas (≈ 0,6 m); pior em alongados (~16 m) por causa do $\varepsilon$.

### Referências

- Ester, Kriegel, Sander, Xu (1996), "A density-based algorithm for discovering clusters in large spatial databases with noise" (KDD-96).
- Schubert et al. (2017), "DBSCAN revisited, revisited".

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `ε (épsilon)` | raio da vizinhança |
| `m` | número mínimo de vizinhos para um ponto ser central |
| `d_k(i)` | distância do ponto i ao seu k-ésimo vizinho |
| `k` | número de iterações (repetições) |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
