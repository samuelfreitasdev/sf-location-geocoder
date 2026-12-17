[English](README.md) | **Português**

# KdeSolver: moda da densidade por kernel (mean-shift)

Nome no sistema: `KdeSolver` · Classes: `KdeSolver`, `KernelDensityEstimator`

## Resumo

Constrói uma **superfície de densidade** a partir dos pontos (uma "montanha" suave onde há muitos pontos) e devolve o
**pico mais alto**. Não assume forma para a distribuição: só que o lugar verdadeiro é onde os pontos mais se
concentram. Determinístico.

## Analogia

Cada ponto despeja um montinho de areia no mapa. Onde há muitos pontos, os montinhos se somam e viram uma montanha. A
resposta é o topo mais alto.

## A matemática, passo a passo

**O montinho** é uma curva do sino: vale 1 no próprio ponto e cai com a distância. A altura da montanha num lugar `p` é
a soma de todos os montinhos:

```text
altura(p) = Σ exp( −dᵢ² / 2h² )
```

**`h` é a largura do montinho.** Pequeno demais, cada ponto vira um pico; grande demais, tudo vira um morro só. A regra
de Silverman escolhe `h = σ × n^(−1/6)`: quanto mais pontos, montinhos mais finos. Para os erros grosseiros não
alargarem `h`, `σ` é o menor entre o desvio padrão e a faixa central dos dados (do 25% ao 75%) dividida por 1,34.

**Como subir a montanha?** Com o **mean-shift**: fique num lugar, olhe os vizinhos dando mais peso aos próximos e mude
para a média ponderada deles. Repita.

```text
peso = exp(−d² / 2h²)
novo p = Σ(peso × ponto) / Σ peso
```

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: largura h automática; até 100 passos por subida

1. converta para metros; calcule h (no mínimo 0,5 m)
2. para cada ponto de partida:
     suba com mean-shift (até 100 passos, ou andar menos de 1 cm)
     meça a altura no topo alcançado
3. a resposta é o topo mais alto
4. confiança = fração dos pontos a até 4h do topo
```

Começar de todos os pontos garante que nenhum morro seja esquecido.

## Custo computacional

- **Tempo:** `O(k·n²), com k ≤ 100`
- **Memória:** O(n)
- **Quadrático**: 10 vezes mais pontos, 100 vezes mais trabalho. É o que pior escala aqui.

| Etapa | Custo |
|---|---|
| calcular h (ordenar) | O(n log n) |
| um passo de mean-shift | O(n) |
| uma subida de até k passos | O(k·n) |
| uma subida por ponto | O(k·n²) |

Para muitos pontos: subir de apenas uma amostra deles, ou usar uma grade. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Serve para mapas de calor, horários de pico (os dados são horas em vez de coordenadas) ou o preço mais comum de um
produto. Ajuste `h`, que é o parâmetro que mais muda o resultado.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### A ideia

Estimativa de densidade por kernel (KDE) coloca uma gaussiana pequena sobre cada observação e soma:

$$
\hat f(p) = \frac{1}{n\,h^2\,2\pi}\sum_{i=1}^{n}\exp\!\Big(-\tfrac{1}{2}\big\lVert (p-z_i)/h\big\rVert^2\Big)
$$

onde $h$ é a **largura de banda** (bandwidth). A moda global de $\hat f$ é a estimativa.

### Algoritmo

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

### Confiança

Fração dos pontos a no máximo $4h$ da moda (cerca de 2 sigmas, já que $h \approx \sigma/2$).

### Vantagens

- **Não paramétrico:** não supõe um único cluster nem gaussianidade.
- Naturalmente **multimodal**: com duas entradas devolve a mais densa, sem ficar no meio.
- Determinístico, sem sorteio nem semente.
- Robusto a outliers isolados (não criam pico relevante).

### Desvantagens

- Sensível à largura de banda: pequena demais cria picos espúrios, grande demais funde grupos.
- Em dados alongados a regra de Silverman (isotrópica) escolhe um $h$ que não serve às duas direções; é o pior solver
  nesse caso na avaliação (~49 m de erro).
- Com poucos pontos (< 5) a densidade é irregular e o pico, instável (~17 m no caso de 4 pontos).

### Limitações

- Um único $h$ para todo o conjunto (sem largura adaptativa).
- A subida a partir de cada ponto é quadrática: inadequado para dezenas de milhares de pontos sem amostragem.
- A confiança é só uma fração de pontos próximos; não é uma probabilidade.
- Plano local: pensado para áreas de poucos km.

### Na avaliação do projeto

Acerta bem em duas entradas (0,6 m) e clusters limpos; vai mal em alongados e com poucos pontos.

### Referências

- Silverman (1986), *Density Estimation for Statistics and Data Analysis*.
- Fukunaga & Hostetler (1975); Comaniciu & Meer (2002), "Mean shift: a robust approach toward feature space analysis".

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `h` | largura da banda: tamanho de cada montinho |
| `f(p)` | densidade (altura da montanha) na posição p |
| `p` | posição candidata no mapa |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `zᵢ` | o ponto observado de número i |
| `ω (ômega)` | fração de pontos bons |
| `exp(x), eˣ` | o número e (≈ 2,718) elevado a x |
| `π` | 3,14159… |
| `‖a − b‖` | distância entre a e b |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
| `^ (chapéu, ex.: μ̂, σ̂, f̂)` | valor estimado a partir dos dados |
| `k` | número de iterações (repetições) |
| `IQR` | faixa interquartil: largura dos 50% centrais dos dados |
| `std` | desvio padrão |
| `wᵢ` | peso do ponto i |
