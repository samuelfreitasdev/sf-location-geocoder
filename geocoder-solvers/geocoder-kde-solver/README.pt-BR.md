[English](README.md) | **Português**

# KdeSolver: moda da densidade por kernel (mean-shift)

Nome no sistema: `KdeSolver` · Classes: `KdeSolver`, `KernelDensityEstimator`

## Resumo

Constrói uma **superfície de densidade** a partir dos pontos (uma "montanha" suave onde há muitos pontos) e devolve o
**pico mais alto**. Não assume forma para a distribuição: só que o lugar verdadeiro é onde os pontos mais se
concentram. Determinístico.

## A ideia

Estimativa de densidade por kernel (KDE) coloca uma gaussiana pequena sobre cada observação e soma:

$$
\hat f(p) = \frac{1}{n\,h^2\,2\pi}\sum_{i=1}^{n}\exp\!\Big(-\tfrac{1}{2}\big\lVert (p-z_i)/h\big\rVert^2\Big)
$$

onde $h$ é a **largura de banda** (bandwidth). A moda global de $\hat f$ é a estimativa.

## Algoritmo

1. **Projeção** para um plano em metros em torno do centróide.
2. **Largura de banda** pela regra de Silverman em 2D, com dispersão robusta:

$$
h = \max\!\big(0{,}5,\ \bar\sigma\, n^{-1/6}\big),\qquad
\bar\sigma = \tfrac12\big(\sigma_x + \sigma_y\big),\quad
\sigma_k = \min\!\Big(\mathrm{std}_k,\ \tfrac{\mathrm{IQR}_k}{1{,}34}\Big)
$$

   O mínimo entre desvio-padrão e IQR/1,34 impede que outliers inflem $h$ (o IQR ignora os extremos).
3. **Mean-shift** a partir de cada ponto: repete $p \leftarrow \dfrac{\sum_i w_i z_i}{\sum_i w_i}$ com
   $w_i=\exp\!\big(-\tfrac12\lVert (p-z_i)/h\rVert^2\big)$ até o deslocamento ser < 1 cm (máx. 100 iterações).
   Cada subida converge para uma moda local.
4. Entre as modas encontradas, escolhe a de **maior densidade** $\hat f$.

## Confiança

Fração dos pontos a no máximo $4h$ da moda (cerca de 2 sigmas, já que $h \approx \sigma/2$).

## Complexidade

$O(n^2 \cdot \text{iter})$: cada subida avalia todos os pontos, e há uma subida por ponto.

## Vantagens

- **Não paramétrico:** não supõe um único cluster nem gaussianidade.
- Naturalmente **multimodal**: com duas entradas devolve a mais densa, sem ficar no meio.
- Determinístico, sem sorteio nem semente.
- Robusto a outliers isolados (não criam pico relevante).

## Desvantagens

- Sensível à largura de banda: pequena demais cria picos espúrios, grande demais funde grupos.
- Em dados alongados a regra de Silverman (isotrópica) escolhe um $h$ que não serve às duas direções; é o pior solver
  nesse caso na avaliação (~49 m de erro).
- Com poucos pontos (< 5) a densidade é irregular e o pico, instável (~17 m no caso de 4 pontos).

## Limitações

- Um único $h$ para todo o conjunto (sem largura adaptativa).
- A subida a partir de cada ponto é quadrática: inadequado para dezenas de milhares de pontos sem amostragem.
- A confiança é só uma fração de pontos próximos; não é uma probabilidade.
- Plano local: pensado para áreas de poucos km.

## Na avaliação do projeto

Acerta bem em duas entradas (0,6 m) e clusters limpos; vai mal em alongados e com poucos pontos.

## Referências

- Silverman (1986), *Density Estimation for Statistics and Data Analysis*.
- Fukunaga & Hostetler (1975); Comaniciu & Meer (2002), "Mean shift: a robust approach toward feature space analysis".
