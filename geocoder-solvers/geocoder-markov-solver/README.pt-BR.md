[English](README.md) | **Português**

# MarkovSolver: modelo bayesiano com Metropolis-Hastings

Nome no sistema: `MarkovSolver` · Classes: `MarkovSolver`, `MetropolisHastings`

## Resumo

Trata a coordenada verdadeira como uma variável aleatória desconhecida e calcula sua **distribuição a posteriori** a
partir das observações. A estimativa é a média dessa distribuição; como bônus, o solver informa um **raio de 95%**
(região onde a coordenada verdadeira está com 95% de probabilidade) e um diagnóstico de convergência. A distribuição é
explorada por amostragem MCMC (cadeias de Markov), daí o nome.

É o único solver que responde "quão incerta é a estimativa?" de forma probabilística.

## A ideia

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

## Verossimilhança: mistura de escalas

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

## Amostragem: Metropolis-within-Gibbs

1. **Cadeias:** 4 cadeias independentes, cada uma começando em um ponto de dados sorteado e com $\log\sigma$ perturbado.
2. **Passo de posição:** propõe $\mu' = \mu + \epsilon\,\mathcal{N}(0, s_\mu^2 I)$ e aceita com probabilidade
   $\min\!\big(1,\ e^{\log p(\mu')-\log p(\mu)}\big)$ (proposta simétrica, então basta a razão das posteriores).
3. **Passo de escala:** igual, mas sobre $\log\sigma$ com passo $s_\sigma$.
4. **Burn-in (1 000 iterações):** os passos $s_\mu, s_\sigma$ são adaptados a cada 50 iterações para mirar 30% de
   aceitação, $s \leftarrow s\cdot e^{(\text{aceitação} - 0{,}3)}$. **Depois do burn-in os passos ficam congelados**, de modo que
   as 3 000 amostras retidas por cadeia formam uma cadeia de Markov válida.
5. **Estimativa:** média das amostras de todas as cadeias, reprojetada para lat/lng.

## Diagnóstico de convergência: R-hat de Gelman-Rubin

Com $m$ cadeias de $n$ amostras, $W$ é a variância média dentro das cadeias e $B$ a variância entre as médias:

$$
\hat R = \sqrt{\frac{\tfrac{n-1}{n}W + \tfrac{1}{n}B}{W}}
$$

Perto de 1 significa que as cadeias exploram a mesma distribuição. O solver usa o maior $\hat R$ entre $x$, $y$ e
$\log\sigma$; se $\hat R \ge 1{,}1$ a **confiança é zerada** (o resultado ainda é devolvido, mas sinalizado).

## Saídas

| Campo | Significado |
|---|---|
| coordenada | média a posteriori de $\mu$ |
| `confidence` | fração média de pontos atribuídos ao componente estreito (responsabilidade), ou 0 se $\hat R \ge 1{,}1$ |
| `radius95Meters` | percentil 95 da distância entre as amostras e a média: raio credível de 95% |
| `inliers` / `totalPoints` | `round(confidence * n)` / n |

Casos pequenos: 0 pontos válidos → vazio; 1 ou 2 pontos → média simples (confiança 1 ou 0,5), sem MCMC.

## Vantagens

- Quantifica a incerteza (raio de 95%) e verifica a própria convergência.
- Robusto a outliers moderados sem limiar manual: o modelo "aprende" $\sigma$ e quem é ruído.
- Estimativa suave (média posterior), sem depender de um único ponto observado.
- Modelo explícito: suposições visíveis e fáceis de estender (priors, pesos por fonte).

## Desvantagens

- **Não determinístico** (a menos que se passe `seed`): execuções diferentes dão resultados ligeiramente diferentes.
- O mais lento de todos (~50 ms para dezenas de pontos, contra poucos ms dos outros) e custo $O(\text{cadeias}\times\text{iterações}\times n)$.
- A média posterior **não é robusta a multimodalidade**: com duas entradas separadas fica entre elas.

## Limitações

- Assume **um único local verdadeiro** com ruído isotrópico (mesma dispersão em todas as direções). Locais alongados
  (campus, rua comprida) ficam com $\sigma$ superestimado numa direção.
- A fração de outliers é fixada em 20% e a escala larga é fixa; contaminações muito maiores que isso degradam o modelo.
- Projeção plana: válida para áreas de poucos km, não para dados espalhados por centenas de km.
- Priors não informativos: com poucos pontos (< 5) a posterior é larga e o raio de 95% grande (o que é correto, mas
  pouco útil).

## Na avaliação do projeto

Bom em casos alongados (o melhor deles) e com ruído alto; fraco em **duas entradas** (erro de dezenas de metros, pois
a média fica entre os dois grupos). Como é estocástico, os números variam entre execuções.

## Referências

- Gelman et al., *Bayesian Data Analysis*, 3ª ed. (MCMC, R-hat, misturas de escala).
- Metropolis et al. (1953); Hastings (1970), algoritmo de Metropolis-Hastings.
- Gelman & Rubin (1992), "Inference from iterative simulation using multiple sequences".
