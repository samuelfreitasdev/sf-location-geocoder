[English](README.md) | **Português**

# RansacSolver: consenso por amostragem aleatória (RANSAC)

Nome no sistema: `RansacSolver` · Classes: `RansacSolver`, `RansacEstimator`

## Resumo

Testa vários **candidatos a centro** (escolhidos entre as próprias observações) e fica com o que reúne o **maior
consenso**, isto é, o maior número de pontos a menos de um limiar de distância. Em seguida refina recentralizando na
média dos pontos de consenso. Os outliers nunca entram na média final. A semente aleatória é fixa, então o resultado
é reproduzível.

## A ideia (Fischler & Bolles, 1981)

RANSAC (*RAndom SAmple Consensus*) ajusta um modelo a dados com muitos outliers: em vez de usar todos os dados, propõe
modelos a partir de amostras mínimas e escolhe o que tem mais **inliers**. Aqui o "modelo" é só um centro, então a
amostra mínima é 1 ponto.

## Algoritmo

1. **Limiar automático:** $t = \max\!\big(1\,\text{m},\ 3\hat\sigma\big)$, com
   $\hat\sigma = \operatorname{mediana}(d_i)/1{,}177$, onde $d_i$ é a distância ao ponto mediano e
   $1{,}177=\sqrt{2\ln 2}$ relaciona a mediana de uma distância 2D (Rayleigh) a $\sigma$.
2. **Iterações:** $\min(200,\ 2n)$ vezes, sorteia uma observação $c$ e conta os inliers
   $\#\{i : \lVert z_i-c\rVert\le t\}$; guarda a de maior contagem.
3. **Refinamento (5 passos):** move o centro para a **média dos inliers** e recalcula os inliers.
4. Estimativa = centro final.

Quantas iterações bastam? Se a fração de inliers é $\omega$ e a amostra é de 1 ponto, a probabilidade de nunca sortear
um inlier em $k$ tentativas é $(1-\omega)^k$. Com $\omega=0{,}5$ e $k=200$ isso é praticamente zero.

## Confiança

Inliers finais divididos por $n$.

## Complexidade

$O(k\cdot n)$ com $k\le200$.

## Vantagens

- Tolera **muita contaminação** (a estimativa só depende do consenso).
- Simples, rápido e reproduzível (semente 42).
- A média final de inliers é precisa quando o limiar está certo.
- Em duas entradas escolhe o grupo maior sem ficar no meio.

## Desvantagens

- Resultado depende de um **limiar** (aqui automático, via $\hat\sigma$); um limiar ruim inclui ou exclui pontos demais.
- Probabilístico por natureza: outra semente pode escolher outro candidato (a diferença costuma ser pequena).
- Em dados alongados o limiar de 3σ (isotrópico) captura só parte da nuvem (~13 m de erro).

## Limitações

- Candidatos são observações, não pontos do espaço; com poucos pontos há poucas opções.
- Um centro, um limiar: não modela formas, nem vários locais.
- Sem raio de incerteza.
- Plano local, áreas de poucos km.

## Na avaliação do projeto

Segundo melhor erro médio (~3,4 m); empata com o Gmm em ruído alto e clusters limpos.

## Referências

- Fischler & Bolles (1981), "Random sample consensus: a paradigm for model fitting...", *CACM*.
- Hartley & Zisserman, *Multiple View Geometry*, cap. 4 (número de iterações).
