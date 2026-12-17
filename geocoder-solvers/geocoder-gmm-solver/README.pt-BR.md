[English](README.md) | **Português**

# GmmSolver: gaussiana + fundo uniforme (EM)

Nome no sistema: `GmmSolver` · Classes: `GmmSolver`, `GmmEstimator`

## Resumo

Ajusta, com o algoritmo **EM** (Expectation-Maximization), uma mistura de **uma gaussiana** (o local verdadeiro com
ruído) e um **fundo uniforme** (geocódigos errados espalhados em qualquer lugar da caixa dos dados). A estimativa é a
média da gaussiana. É a versão determinística e rápida da ideia bayesiana do `MarkovSolver`. Foi o solver mais
preciso na avaliação do projeto.

## Analogia

Um professor recebe respostas de uma turma. A maioria respondeu a sério e algumas são chutes. Ele não sabe quais são
quais, então alterna: adivinha a chance de cada resposta ser séria e recalcula o gabarito dando mais peso às sérias.

## A matemática, passo a passo

**O problema.** Temos pontos, e cada um é de um de dois tipos: **bom** (perto do lugar, com o erro normal do GPS) ou
**erro** (qualquer lugar da região). Queremos o centro `μ` dos bons.

**A hipótese.** Os bons seguem uma curva do sino em volta de `μ`. Os erros se espalham igualmente por um retângulo de
área `A`, então a "chance" de um erro cair em qualquer metro quadrado é `1/A`.

Se a fração de pontos bons é `π` (aqui começa em 0,8), a chance de ver um ponto a uma distância `d` do centro é:

```text
bom  = π × exp(−d² / 2σ²) / (2πσ²)
erro = (1 − π) × 1/A
```

**A pergunta esperta.** Dado um ponto, qual a chance de ele ser bom? É a parte do "bom" no total:

```text
r = bom / (bom + erro)          // entre 0 e 1
```

Ponto perto do centro: `r` perto de 1. Ponto a quilômetros: `r` perto de 0.

**O dilema do ovo e da galinha.** Para saber `r` preciso do centro, e para achar o centro preciso de `r`. A saída é
chutar um centro e alternar até parar de mudar (algoritmo **EM**):

```text
novo centro = Σ(r × ponto) / Σ r              // média em que os suspeitos pesam pouco
novo σ²     = Σ(r × d²) / (2 × Σ r)           // o "2" é porque há duas direções, x e y
novo π      = Σ r / n
```

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: máximo de 200 iterações; tolerância de 0,1 mm

1. descarte pontos inválidos; com 0 ou 1 ponto, responda direto
2. converta para metros
3. centro = mediana de x e mediana de y; σ = mediana(distâncias) / 1,177; π = 0,8
4. repita até 200 vezes:
     passo E: calcule r de cada ponto
     passo M: recalcule centro, σ² e π
     pare se o centro andou menos de 0,1 mm
5. converta o centro para lat/lng; confiança = média dos r
```

Cuidados que o código toma: `σ` nunca é menor que 0,5 m (senão vira divisão por quase zero), `π` fica entre 0,01 e
0,99, e a área tem um mínimo de 1 km².

## Custo computacional

- **Tempo:** `O(n log n + k·n), com k ≤ 200`
- **Memória:** O(n)
- Na prática **linear**: dobrar os pontos dobra o trabalho.

| Etapa | Custo |
|---|---|
| converter para metros | O(n) |
| medianas (ordenar) | O(n log n) |
| cada iteração do EM (passos E e M) | O(n) |
| k iterações | O(k·n) |

O número de iterações `k` depende dos dados: grupos bem separados do ruído param cedo. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Serve sempre que os dados são "um padrão mais lixo": medir um valor com um sensor que às vezes falha, ou achar o preço
típico de um produto com anúncios absurdos. Troque a distância pela diferença entre valores e a área `A` pela faixa
possível. Para **vários** grupos, use uma curva do sino por grupo.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### O modelo

Cada observação $z_i$ vem de:

$$
p(z_i) = \pi\,\mathcal{N}(z_i;\mu,\sigma^2 I) \;+\; (1-\pi)\,\frac{1}{A}
$$

- $\mu,\sigma$: centro e ruído do componente "bom"; $\pi$: fração de pontos bons;
- $A$: área da caixa delimitadora dos pontos (com piso de $10^6\,\text{m}^2$), então o fundo tem densidade $1/A$.

### EM

Inicialização robusta: $\mu$ = mediana coordenada a coordenada; $\sigma$ a partir da mediana das distâncias, usando que
a mediana de uma distância 2D (Rayleigh) vale $\sigma\sqrt{2\ln 2}$; $\pi = 0{,}8$.

**Passo E**: responsabilidade, a probabilidade de o ponto pertencer à gaussiana:

$$
r_i = \frac{\pi\,\mathcal{N}(z_i;\mu,\sigma^2 I)}{\pi\,\mathcal{N}(z_i;\mu,\sigma^2 I) + (1-\pi)/A}
$$

**Passo M**: atualiza com média ponderada pelas responsabilidades:

$$
\mu = \frac{\sum_i r_i z_i}{\sum_i r_i},\qquad
\sigma^2 = \frac{\sum_i r_i\,\lVert z_i-\mu\rVert^2}{2\sum_i r_i},\qquad
\pi = \frac{\sum_i r_i}{n}
$$

Repete até $\mu$ mudar menos que 0,1 mm (máx. 200 iterações). $\sigma$ tem piso de 0,5 m e $\pi\in[0{,}01;\,0{,}99]$.

### Confiança

Média das responsabilidades $\bar r$: a parcela dos pontos explicada pelo cluster.

### Vantagens

- Fundo uniforme **modela explicitamente** os erros grosseiros: pontos distantes recebem $r_i\approx0$ e saem da média.
- Muito preciso em clusters limpos, com ruído alto e com outliers.
- Determinístico (inicialização robusta, sem sorteio) e rápido.
- Responsabilidades dão uma noção interpretável de "quem é ruído".

### Desvantagens

- Um único componente gaussiano isotrópico: **não representa duas entradas** nem formas alongadas tão bem
  (~6 m em alongados, contra 3,5 m do Markov).
- EM encontra um máximo **local**: a inicialização pela mediana ajuda, mas não garante o global.
- Sem incerteza posterior (não há raio de 95%).

### Limitações

- O fundo uniforme supõe erros espalhados na caixa dos dados; erros concentrados em outro lugar (um segundo
  endereço consistente) são tratados como ruído, e podem até dominar se forem maioria.
- Precisa de alguns pontos para estimar $\sigma$ de forma estável.
- Plano local, áreas de poucos km.

### Na avaliação do projeto

Melhor erro médio geral (~2,5 m; pior caso ~10 m) e primeiro lugar em clusters limpos, ruído alto e outliers.

### Referências

- Dempster, Laird, Rubin (1977), "Maximum likelihood from incomplete data via the EM algorithm".
- Bishop, *Pattern Recognition and Machine Learning*, cap. 9 (misturas e EM).
- Fraley & Raftery (2002), mistura com componente de ruído uniforme (*model-based clustering*).

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `σ²` | variância: o desvio padrão ao quadrado |
| `μ (mi)` | centro verdadeiro que se quer estimar |
| `π` | aqui: fração de pontos bons (no denominador 2πσ² é o 3,14159…) |
| `N(z; μ, σ²)` | curva do sino (distribuição normal) com centro μ e variância σ², avaliada em z |
| `r, rᵢ` | responsabilidade: chance de o ponto i ser bom |
| `A` | área do retângulo que envolve os pontos |
| `zᵢ` | o ponto observado de número i |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `p` | posição candidata no mapa |
| `exp(x), eˣ` | o número e (≈ 2,718) elevado a x |
| `‖a − b‖` | distância entre a e b |
| `∝` | proporcional a |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
| `∈` | pertence a (está dentro do intervalo) |
| `k` | número de iterações (repetições) |
| `^ (chapéu, ex.: μ̂, σ̂, f̂)` | valor estimado a partir dos dados |
| `I` (em σ²I) | matriz identidade: o mesmo espalhamento em todas as direções |
