[English](README.md) | **Português**

# MarkovSolver: modelo bayesiano com Metropolis-Hastings

Nome no sistema: `MarkovSolver` · Classes: `MarkovSolver`, `MetropolisHastings`

## Resumo

Trata a coordenada verdadeira como uma variável aleatória desconhecida e calcula sua **distribuição a posteriori** a
partir das observações. A estimativa é a média dessa distribuição; como bônus, o solver informa um **raio de 95%**
(região onde a coordenada verdadeira está com 95% de probabilidade) e um diagnóstico de convergência. A distribuição é
explorada por amostragem MCMC (cadeias de Markov), daí o nome.

É o único solver que responde "quão incerta é a estimativa?" de forma probabilística.

## Analogia

Procurar um objeto no escuro dando passos. Se o novo lugar explica melhor as pistas, você vai. Se explica pior, às vezes
vai mesmo assim. Depois de muito tempo, os lugares onde você mais esteve são os mais prováveis.

## A matemática, passo a passo

**A pergunta de Bayes.** Não perguntamos "qual é o centro?", e sim "quão provável é cada centro, dado o que vi?".

```text
chance do centro, dados os pontos  ∝  chance dos pontos, dado o centro  ×  crença prévia
```

(`∝` quer dizer "proporcional a". Aqui a crença prévia é neutra: qualquer lugar vale.)

**Chance de um ponto.** 80% das vezes ele é uma medida normal (sino estreito, largura `σ`, desconhecida) e 20% é um
erro (sino bem largo, `W`, a dispersão total dos dados):

```text
P(ponto) = 0,8 × sino(d, σ) + 0,2 × sino(d, W)
```

A chance de **todos** os pontos é o produto das chances. Multiplicar muitos números pequenos dá zero no computador,
então somamos os logaritmos (`ln(a×b) = ln a + ln b`).

**O passeio (Metropolis-Hastings).** Proponha um novo centro um pouco ao lado. Calcule `razão = P(novo) / P(atual)`.
Se for 1 ou mais, aceite. Se for 0,5, aceite com 50% de chance. No computador, com logaritmos:

```text
aceita se ln(sorteio entre 0 e 1) < lnP(novo) − lnP(atual)
```

**Conferindo se deu certo (R-hat).** Quatro caminhantes independentes. Se todos acabam na mesma região, `R-hat ≈ 1`.
Ele compara o espalhamento dentro de cada caminho com a diferença entre os caminhos.

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         e raio de 95% em metros
         (lista vazia: confiança 0; 1 ou 2 pontos: a média, confiança 1 ou 0,5)
PARÂMETROS: 4 cadeias; 1000 passos de aquecimento + 3000 guardados; semente opcional

1. com menos de 3 pontos, devolva a média (sem sorteio)
2. converta para metros; calcule a largura inicial e W (mínimo 20 m)
3. para cada uma das 4 cadeias:
     comece num ponto sorteado
     repita 4000 vezes:
        proponha nova posição; aceite ou não
        proponha novo σ (em escala de logaritmo); aceite ou não
        nas primeiras 1000 (aquecimento): ajuste o tamanho do passo para aceitar ~30%
        depois: guarde a posição
4. resposta = média das posições guardadas
5. raio de 95% = distância que contém 95% delas
6. calcule R-hat; se for 1,1 ou mais, confiança 0
```

O passo para de mudar depois do aquecimento, senão o sorteio deixa de ser estatisticamente válido.

## Custo computacional

- **Tempo:** `O(c·i·n), com c = 4 cadeias e i = 4000 passos`
- **Memória:** O(n + c·i)
- **Linear** em n, mas com uma **constante enorme**: cerca de 32 000 × n cálculos de ponto.

| Etapa | Custo |
|---|---|
| avaliar a posterior uma vez | O(n) |
| cada passo (posição e σ): duas avaliações | O(n) |
| 4 cadeias × 4000 passos | O(c·i·n) |
| ordenar as 12 000 amostras para o raio | fixo, não depende de n |

Por isso é o mais lento com poucos pontos, mesmo sendo linear. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Serve sempre que você consegue escrever "quão provável são meus dados se o valor for X": taxa de conversão, parâmetros
de uma epidemia, idade de uma amostra. Troque só a função `logPosterior`; o passeio e o R-hat continuam iguais.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### A ideia

Cada coordenada histórica é a verdade mais um erro (GPS, geocodificador, cliente que marcou no lugar errado). Em vez de
escolher uma regra (média, mediana...), escrevemos como os dados foram gerados e usamos o teorema de Bayes para inverter:

$$
p(\mu, \sigma \mid \text{dados}) \;\propto\; p(\text{dados} \mid \mu, \sigma)\; p(\mu)\; p(\sigma)
$$

- $\mu = (x, y)$: posição verdadeira, em metros num plano local (projeção equirretangular em torno do centróide, erro
  muito abaixo de 1 m em áreas de poucos km).
- $\sigma$: ruído típico das observações.
- Priors: $\mu$ uniforme (sem informação) e $\log\sigma$ uniforme em $[\ln 0{,}5;\ \ln 50\,000]$ (prior de escala,
  não privilegia nenhuma ordem de grandeza).

### Verossimilhança: mistura de escalas

Cada ponto $z_i$ vem de uma mistura de duas gaussianas isotrópicas **centradas em $\mu$**:

$$
p(z_i \mid \mu,\sigma) = (1-w)\,\mathcal{N}(z_i;\mu,\sigma^2 I) \;+\; w\,\mathcal{N}(z_i;\mu,W^2 I),
\qquad w = 0{,}2
$$

onde $W$ é a dispersão total (não robusta) dos dados, fixa. O componente largo dá **caudas pesadas**: um geocódigo
errado a 3 km tem probabilidade razoável sob o componente largo e, por isso, não puxa $\mu$ nem infla $\sigma$.
Esse é o mesmo princípio de uma distribuição t de Student, implementado como mistura de escala.

Em log-espaço (evita *underflow*; longitudes como -38° quebrariam densidades diretas):

$$
\log p(\text{dados}\mid\mu,\sigma) = \sum_i \ln\!\Big[(1-w)\tfrac{e^{-d_i^2/2\sigma^2}}{2\pi\sigma^2} + w\,\tfrac{e^{-d_i^2/2W^2}}{2\pi W^2}\Big],
\quad d_i=\lVert z_i-\mu\rVert
$$

### Amostragem: Metropolis-within-Gibbs

1. **Cadeias:** 4 cadeias independentes, cada uma começando em um ponto de dados sorteado e com $\log\sigma$ perturbado.
2. **Passo de posição:** propõe $\mu' = \mu + \epsilon\,\mathcal{N}(0, s_\mu^2 I)$ e aceita com probabilidade
   $\min\!\big(1,\ e^{\log p(\mu')-\log p(\mu)}\big)$ (proposta simétrica, então basta a razão das posteriores).
3. **Passo de escala:** igual, mas sobre $\log\sigma$ com passo $s_\sigma$.
4. **Burn-in (1 000 iterações):** os passos $s_\mu, s_\sigma$ são adaptados a cada 50 iterações para mirar 30% de
   aceitação, $s \leftarrow s\cdot e^{(\text{aceitação} - 0{,}3)}$. **Depois do burn-in os passos ficam congelados**, de modo que
   as 3 000 amostras retidas por cadeia formam uma cadeia de Markov válida.
5. **Estimativa:** média das amostras de todas as cadeias, reprojetada para lat/lng.

### Diagnóstico de convergência: R-hat de Gelman-Rubin

Com $m$ cadeias de $n$ amostras, $W$ é a variância média dentro das cadeias e $B$ a variância entre as médias:

$$
\hat R = \sqrt{\frac{\tfrac{n-1}{n}W + \tfrac{1}{n}B}{W}}
$$

Perto de 1 significa que as cadeias exploram a mesma distribuição. O solver usa o maior $\hat R$ entre $x$, $y$ e
$\log\sigma$; se $\hat R \ge 1{,}1$ a **confiança é zerada** (o resultado ainda é devolvido, mas sinalizado).

### Saídas

| Campo | Significado |
|---|---|
| coordenada | média a posteriori de $\mu$ |
| `confidence` | fração média de pontos atribuídos ao componente estreito (responsabilidade), ou 0 se $\hat R \ge 1{,}1$ |
| `radius95Meters` | percentil 95 da distância entre as amostras e a média: raio credível de 95% |
| `inliers` / `totalPoints` | `round(confidence * n)` / n |

Casos pequenos: 0 pontos válidos → vazio; 1 ou 2 pontos → média simples (confiança 1 ou 0,5), sem MCMC.

### Vantagens

- Quantifica a incerteza (raio de 95%) e verifica a própria convergência.
- Robusto a outliers moderados sem limiar manual: o modelo "aprende" $\sigma$ e quem é ruído.
- Estimativa suave (média posterior), sem depender de um único ponto observado.
- Modelo explícito: suposições visíveis e fáceis de estender (priors, pesos por fonte).

### Desvantagens

- **Não determinístico** (a menos que se passe `seed`): execuções diferentes dão resultados ligeiramente diferentes.
- O mais lento de todos (~50 ms para dezenas de pontos, contra poucos ms dos outros) e custo $O(\text{cadeias}\times\text{iterações}\times n)$.
- A média posterior **não é robusta a multimodalidade**: com duas entradas separadas fica entre elas.

### Limitações

- Assume **um único local verdadeiro** com ruído isotrópico (mesma dispersão em todas as direções). Locais alongados
  (campus, rua comprida) ficam com $\sigma$ superestimado numa direção.
- A fração de outliers é fixada em 20% e a escala larga é fixa; contaminações muito maiores que isso degradam o modelo.
- Projeção plana: válida para áreas de poucos km, não para dados espalhados por centenas de km.
- Priors não informativos: com poucos pontos (< 5) a posterior é larga e o raio de 95% grande (o que é correto, mas
  pouco útil).

### Na avaliação do projeto

Bom em casos alongados (o melhor deles) e com ruído alto; fraco em **duas entradas** (erro de dezenas de metros, pois
a média fica entre os dois grupos). Como é estocástico, os números variam entre execuções.

### Referências

- Gelman et al., *Bayesian Data Analysis*, 3ª ed. (MCMC, R-hat, misturas de escala).
- Metropolis et al. (1953); Hastings (1970), algoritmo de Metropolis-Hastings.
- Gelman & Rubin (1992), "Inference from iterative simulation using multiple sequences".

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `μ (mi)` | centro verdadeiro que se quer estimar |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `σ²` | variância: o desvio padrão ao quadrado |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `zᵢ` | o ponto observado de número i |
| `N(z; μ, σ²)` | curva do sino (distribuição normal) com centro μ e variância σ², avaliada em z |
| `W` | espalhamento total dos dados, largura do sino dos erros |
| `w` | peso do componente de erros (0,2) |
| `π` | 3,14159… |
| `∝` | proporcional a |
| `exp(x), eˣ` | o número e (≈ 2,718) elevado a x |
| `ln, log` | logaritmo natural |
| `R̂ (R-hat)` | indicador de concordância entre as cadeias (perto de 1 é bom) |
| `s_μ, s_σ` | tamanho do passo do passeio aleatório |
| `B, W (no R-hat)` | variância entre as cadeias e dentro delas |
| `‖a − b‖` | distância entre a e b |
| `∈` | pertence a (está dentro do intervalo) |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
| `c, i` | número de cadeias e de passos por cadeia |
| `I` (em σ²I) | matriz identidade: o mesmo espalhamento em todas as direções |
