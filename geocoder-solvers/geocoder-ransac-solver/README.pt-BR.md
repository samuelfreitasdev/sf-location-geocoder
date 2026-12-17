[English](README.md) | **Português**

# RansacSolver: consenso por amostragem aleatória (RANSAC)

Nome no sistema: `RansacSolver` · Classes: `RansacSolver`, `RansacEstimator`

## Resumo

Testa vários **candidatos a centro** (escolhidos entre as próprias observações) e fica com o que reúne o **maior
consenso**, isto é, o maior número de pontos a menos de um limiar de distância. Em seguida refina recentralizando na
média dos pontos de consenso. Os outliers nunca entram na média final. A semente aleatória é fixa, então o resultado
é reproduzível.

## Analogia

Uma eleição: cada ponto se candidata a "centro", e votam nele os pontos que moram perto. Vence o mais votado, e a
resposta final é o meio dos seus eleitores.

## A matemática, passo a passo

**O que é "perto"?** Primeiro medimos o ruído típico. Calcule a distância de cada ponto ao ponto mediano e pegue a
mediana dessas distâncias. Para um erro de GPS em duas dimensões, essa mediana vale `1,177 × σ`, então
`σ = mediana / 1,177`. O limiar é `t = 3σ` (no mínimo 1 m), que cobre quase todos os pontos bons.

**Por que sortear funciona?** Se metade dos pontos é boa, a chance de sortear um ruim é 0,5. A chance de sortear ruim
**10 vezes seguidas** é `0,5¹⁰ ≈ 0,001`. Com 200 tentativas, é praticamente impossível nunca acertar um bom.

**Exemplo.** Pontos `10, 11, 12, 13, 100` e `t = 3`: o candidato 100 tem 1 voto e o candidato 12 tem 4. Média dos
eleitores: `11,5`. O 100 nem entra na conta.

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: 200 sorteios no máximo; limiar t automático; semente 42

1. converta para metros; calcule t
2. repita mín(200, 2n) vezes:
     sorteie um ponto c
     conte quantos estão a até t de c
     se for o recorde, guarde c
3. repita 5 vezes: centro = média dos pontos a até t do centro
4. confiança = eleitores finais / n
```

O sorteio usa uma **semente fixa** (42), então a resposta se repete. O passo 3 melhora o candidato, que antes precisava
ser um dos pontos observados.

## Custo computacional

- **Tempo:** `O(n log n + m·n), com m = mín(200, 2n)`
- **Memória:** O(n)
- **Quadrático** até 100 pontos (m = 2n) e **linear** depois disso, porque os sorteios param em 200.

| Etapa | Custo |
|---|---|
| calcular o limiar (medianas) | O(n log n) |
| contar os votos de um candidato | O(n) |
| m candidatos | O(m·n) |
| 5 refinamentos | O(n) |

O teto de 200 sorteios é o que impede o custo de explodir. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

O RANSAC ajusta qualquer modelo a dados sujos. O que muda é a "amostra mínima": 1 ponto para um centro, 2 para uma reta,
3 para um círculo. A receita é sempre: sortear a amostra, montar o modelo, contar quem concorda, guardar o melhor.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### A ideia (Fischler & Bolles, 1981)

RANSAC (*RAndom SAmple Consensus*) ajusta um modelo a dados com muitos outliers: em vez de usar todos os dados, propõe
modelos a partir de amostras mínimas e escolhe o que tem mais **inliers**. Aqui o "modelo" é só um centro, então a
amostra mínima é 1 ponto.

### Algoritmo

1. **Limiar automático:** $t = \max\!\big(1\,\text{m},\ 3\hat\sigma\big)$, com
   $\hat\sigma = \operatorname{mediana}(d_i)/1{,}177$, onde $d_i$ é a distância ao ponto mediano e
   $1{,}177=\sqrt{2\ln 2}$ relaciona a mediana de uma distância 2D (Rayleigh) a $\sigma$.
2. **Iterações:** $\min(200,\ 2n)$ vezes, sorteia uma observação $c$ e conta os inliers
   $\#\{i : \lVert z_i-c\rVert\le t\}$; guarda a de maior contagem.
3. **Refinamento (5 passos):** move o centro para a **média dos inliers** e recalcula os inliers.
4. Estimativa = centro final.

Quantas iterações bastam? Se a fração de inliers é $\omega$ e a amostra é de 1 ponto, a probabilidade de nunca sortear
um inlier em $k$ tentativas é $(1-\omega)^k$. Com $\omega=0{,}5$ e $k=200$ isso é praticamente zero.

### Confiança

Inliers finais divididos por $n$.

### Vantagens

- Tolera **muita contaminação** (a estimativa só depende do consenso).
- Simples, rápido e reproduzível (semente 42).
- A média final de inliers é precisa quando o limiar está certo.
- Em duas entradas escolhe o grupo maior sem ficar no meio.

### Desvantagens

- Resultado depende de um **limiar** (aqui automático, via $\hat\sigma$); um limiar ruim inclui ou exclui pontos demais.
- Probabilístico por natureza: outra semente pode escolher outro candidato (a diferença costuma ser pequena).
- Em dados alongados o limiar de 3σ (isotrópico) captura só parte da nuvem (~13 m de erro).

### Limitações

- Candidatos são observações, não pontos do espaço; com poucos pontos há poucas opções.
- Um centro, um limiar: não modela formas, nem vários locais.
- Sem raio de incerteza.
- Plano local, áreas de poucos km.

### Na avaliação do projeto

Segundo melhor erro médio (~3,4 m); empata com o Gmm em ruído alto e clusters limpos.

### Referências

- Fischler & Bolles (1981), "Random sample consensus: a paradigm for model fitting...", *CACM*.
- Hartley & Zisserman, *Multiple View Geometry*, cap. 4 (número de iterações).

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `t` | limiar: distância máxima para um ponto votar |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `zᵢ` | o ponto observado de número i |
| `ω (ômega)` | fração de pontos bons |
| `k` | número de iterações (repetições) |
| `‖a − b‖` | distância entre a e b |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
| `^ (chapéu, ex.: μ̂, σ̂, f̂)` | valor estimado a partir dos dados |
