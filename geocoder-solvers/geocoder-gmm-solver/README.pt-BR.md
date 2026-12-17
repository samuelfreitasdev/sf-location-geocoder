[English](README.md) | **Português**

# GmmSolver: gaussiana + fundo uniforme (EM)

Nome no sistema: `GmmSolver` · Classes: `GmmSolver`, `GmmEstimator`

## Resumo

Ajusta, com o algoritmo **EM** (Expectation-Maximization), uma mistura de **uma gaussiana** (o local verdadeiro com
ruído) e um **fundo uniforme** (geocódigos errados espalhados em qualquer lugar da caixa dos dados). A estimativa é a
média da gaussiana. É a versão determinística e rápida da ideia bayesiana do `MarkovSolver`. Foi o solver mais
preciso na avaliação do projeto.

## O modelo

Cada observação $z_i$ vem de:

$$
p(z_i) = \pi\,\mathcal{N}(z_i;\mu,\sigma^2 I) \;+\; (1-\pi)\,\frac{1}{A}
$$

- $\mu,\sigma$: centro e ruído do componente "bom"; $\pi$: fração de pontos bons;
- $A$: área da caixa delimitadora dos pontos (com piso de $10^6\,\text{m}^2$), então o fundo tem densidade $1/A$.

## EM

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

## Confiança

Média das responsabilidades $\bar r$: a parcela dos pontos explicada pelo cluster.

## Complexidade

$O(n\cdot\text{iter})$: tipicamente ms.

## Vantagens

- Fundo uniforme **modela explicitamente** os erros grosseiros: pontos distantes recebem $r_i\approx0$ e saem da média.
- Muito preciso em clusters limpos, com ruído alto e com outliers.
- Determinístico (inicialização robusta, sem sorteio) e rápido.
- Responsabilidades dão uma noção interpretável de "quem é ruído".

## Desvantagens

- Um único componente gaussiano isotrópico: **não representa duas entradas** nem formas alongadas tão bem
  (~6 m em alongados, contra 3,5 m do Markov).
- EM encontra um máximo **local**: a inicialização pela mediana ajuda, mas não garante o global.
- Sem incerteza posterior (não há raio de 95%).

## Limitações

- O fundo uniforme supõe erros espalhados na caixa dos dados; erros concentrados em outro lugar (um segundo
  endereço consistente) são tratados como ruído, e podem até dominar se forem maioria.
- Precisa de alguns pontos para estimar $\sigma$ de forma estável.
- Plano local, áreas de poucos km.

## Na avaliação do projeto

Melhor erro médio geral (~2,5 m; pior caso ~10 m) e primeiro lugar em clusters limpos, ruído alto e outliers.

## Referências

- Dempster, Laird, Rubin (1977), "Maximum likelihood from incomplete data via the EM algorithm".
- Bishop, *Pattern Recognition and Machine Learning*, cap. 9 (misturas e EM).
- Fraley & Raftery (2002), mistura com componente de ruído uniforme (*model-based clustering*).
