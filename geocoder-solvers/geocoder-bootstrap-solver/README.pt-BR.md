[English](README.md) | **Português**

# BootstrapSolver: repetir a pesquisa 200 vezes

Classes no código: `BootstrapSolver`, `BootstrapEstimator`

## 1. O que este solver faz

Calcula o centro muitas vezes, cada vez com um sorteio diferente dos mesmos pontos. O quanto as respostas variam mostra o
tamanho da dúvida.

## 2. Antes de começar

Estas ideias valem para todos os solvers:

- **Entrada:** as coordenadas anotadas para um mesmo lugar, cada uma com latitude e longitude. **Saída:** uma única
  coordenada, a mais provável, e uma **confiança** de 0 a 1.
- **n:** o número de coordenadas na entrada. Se há 40 coordenadas, `n = 40`.
- **Metros em vez de graus:** antes das contas, cada coordenada vira uma posição `x` (metros para leste) e `y` (metros
  para norte) a partir do meio dos pontos. A resposta é convertida de volta no fim.
- **Distância:** entre duas posições é o teorema de Pitágoras: `√(diferença em x² + diferença em y²)`. O `²` quer dizer
  "o número vezes ele mesmo" e `√` é a raiz quadrada.
- **Média:** soma dividida pela quantidade. **Mediana:** o valor do meio depois de colocar em ordem. Em
  `10, 11, 12, 13, 100`, a média é 29,2 e a mediana é 12.
- **Ponto errado (outlier):** uma coordenada muito longe das outras.

Palavras próprias deste solver:

- **Amostra:** um conjunto sorteado a partir dos seus dados.
- **Com reposição:** depois de sorteado, o ponto volta para o saco e pode sair de novo.
- **Reamostragem:** sortear, com reposição, uma amostra do mesmo tamanho dos dados.
- **Mediana geométrica:** o ponto cuja soma das distâncias até a amostra é a menor.
- **Raio de 95%:** distância que contém 95 de cada 100 respostas.

## 3. A ideia em uma analogia

Para saber se uma pesquisa é confiável, você refaz a conta com grupos sorteados das próprias respostas e vê se o
resultado muda muito.

## 4. A matemática, passo a passo

### Passo 1: sortear com reposição

Com os dados `10, 11, 12, 13, 100`, um sorteio de 5 pode dar `10, 12, 12, 13, 100`: o 12 saiu duas vezes e o 11 não saiu.

![Três sorteios com reposição da lista de seis pontos e a mediana geométrica de cada um.](step-draw.pt-BR.svg)

*Figura: Três sorteios com reposição da lista de seis pontos e a mediana geométrica de cada um.*

Fontes: [1].

### Passo 2: calcular o centro de cada amostra

Para cada amostra achamos a mediana geométrica: começamos na média e repetimos uma média em que cada ponto pesa
`1 / distância`, até parar de mexer (método de Weiszfeld, explicado no
[GeoMedianSolver](../geocoder-geomedian-solver/README.pt-BR.md)).

Fontes: [2].

### Passo 3: juntar as 200 respostas

A **resposta final** é a mediana (o valor do meio) das 200 posições, feita separadamente na direção leste-oeste e na
norte-sul.

Fontes: [1].

### Passo 4: medir a dúvida

Medimos a distância de cada uma das 200 respostas até a resposta final e colocamos em ordem. A 190ª é o raio de 95%,
porque 190 é 95% de 200. Respostas juntas dão raio pequeno; espalhadas, raio grande.

![As 200 respostas, as distâncias delas até a mediana e o raio de 95% (a 190ª distância).](step-radius.pt-BR.svg)

*Figura: As 200 respostas, as distâncias delas até a mediana e o raio de 95% (a 190ª distância).*

Fontes: [3].

### O desenho

![Desenho de como o BootstrapSolver trata os pontos de exemplo](figure.pt-BR.svg)

O desenho usa o [exemplo comum](../FUNDAMENTALS.pt-BR.md#o-exemplo-comum): cinco medições boas (A a E, em azul) e uma errada
(F, em vermelho, tão longe que não cabe). Para esses pontos, o `BootstrapSolver` responde `x = 4,4` m e `y = 4,3` m.

## 5. O algoritmo

Abaixo está o algoritmo em **pseudocódigo**: uma receita em palavras, que não é uma linguagem de programação. Cada linha
numerada é explicada logo depois. Uma **amostra** é uma lista de `n` pontos sorteados da lista original, podendo repetir.

```text
ENTRADA: lista de n coordenadas (latitude, longitude)
SAÍDA:   uma coordenada (latitude, longitude), uma confiança de 0 a 1
         e um raio de 95% em metros
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)

1. converta os pontos para metros
2. repita 200 vezes:
     a) sorteie uma amostra
     b) calcule a mediana geométrica da amostra
     c) anote o resultado
3. resposta = mediana dos 200 resultados
4. calcule o raio de 95%
5. calcule a confiança
6. converta a resposta para latitude e longitude
```

### Linha 1: converter para metros

Cada ponto vira um par de números em metros: `x` (quanto está a leste do centro) e `y` (quanto está ao norte). O centro é a
média das latitudes (`lat0`) e das longitudes (`lng0`). Coordenadas inválidas (que não são números) são descartadas antes.
A conta, com exemplo: [Fundamentos, metros](../FUNDAMENTALS.pt-BR.md#metros).

A **distância** entre dois lugares é o comprimento da linha reta entre eles: de 3 m a leste e 4 m ao norte resultam 5 m
([como se calcula](../FUNDAMENTALS.pt-BR.md#distância)).

### Linha 2 a: sortear a amostra

Os pontos da lista têm posições numeradas de 0 a `n − 1`. Sorteiam-se `n` números de posição, um de cada vez, todos com a
mesma chance; um número já sorteado continua podendo sair. **Exemplo** com 5 pontos: sair `0, 2, 2, 3, 4` significa que o
ponto 2 entra duas vezes e o ponto 1 fica de fora.

![Os mesmos três sorteios no mapa: o tamanho do ponto mostra quantas vezes ele entrou.](step-resamples.pt-BR.svg)

*Figura: Os mesmos três sorteios no mapa: o tamanho do ponto mostra quantas vezes ele entrou.*

### Linha 2 b: a mediana geométrica da amostra

É o lugar em que a soma das distâncias até os pontos é a menor. Acha-se por tentativas que melhoram:

1. comece em `p` = média da amostra (soma dos `x` dividida por `n`, o mesmo para `y`);
2. para cada ponto da amostra, `peso = 1 / distância até p` (a distância usada nunca é menor que `0,000000001`, para não
   dividir por zero);
3. o `p` novo é a média em que cada ponto conta na proporção do peso:
   `(peso₁ × x₁ + peso₂ × x₂ + ...) / (peso₁ + peso₂ + ...)`, o mesmo para `y`;
4. repita os itens 2 e 3 até `p` andar menos de 0,001 m (1 mm), no máximo 100 vezes.

### Linha 3: juntar os 200 resultados

A **mediana** é o valor do meio de uma lista ordenada. Em `2, 3, 9` é `3`. Com quantidade par de valores, é a média dos
dois do meio: em `2, 3, 9, 50` é `(3 + 9) / 2 = 6`.

O `x` da resposta é a mediana dos 200 `x`; o `y` é a mediana dos 200 `y`.

### Linha 4: o raio de 95%

Meça a distância de cada um dos 200 resultados até a resposta e ordene da menor para a maior. O raio é a **190ª**, porque
190 é 95% de 200. **Exemplo:** se ela vale 3 m, 95% das repetições caíram a até 3 m da resposta.

![As 200 respostas, as distâncias delas até a mediana e o raio de 95% (a 190ª distância).](step-radius.pt-BR.svg)

*Figura: As 200 respostas, as distâncias delas até a mediana e o raio de 95% (a 190ª distância).*

### Linha 5: a confiança

Meça a distância de cada **ponto original** até a resposta e tire a mediana. O **limite** é o dobro dela (nunca menor que
1 m). A confiança é a fração dos pontos dentro do limite.

### Linha 6: voltar para latitude e longitude

Faz-se a conta da linha 1 ao contrário, de metros para graus ([fórmula](../FUNDAMENTALS.pt-BR.md#voltar-para-latitude-e-longitude)).

Fontes: [1], [3].

## 6. Quanto custa rodar

Aqui "custo" é **quanto trabalho** o computador faz, e como esse trabalho aumenta quando há mais coordenadas. Não é o
tempo em segundos, que depende do computador.

Contamos **cálculos de ponto**: cada um é olhar uma coordenada e fazer algumas continhas com ela (como medir uma
distância).

### As letras desta seção

| Letra | O que significa | Valor aqui |
|---|---|---|
| `n` | número de coordenadas na entrada | depende dos dados |
| `B` | número de reamostragens | 200 |
| `k` | passos para achar a mediana geométrica de uma amostra | no máximo 100 |

### Montando a conta

1. Um passo da mediana geométrica olha os `n` pontos da amostra: **n cálculos**.
2. Uma amostra usa até `k` passos: **k × n**.
3. São `B` amostras: **B × k × n**.
4. No pior caso: `200 × 100 × n = 20 000 × n`.

### Um exemplo com números

Com 40 pontos, no pior caso: `20 000 × 40 = 800 000` cálculos.

### A notação O

Programadores resumem o custo com a **notação O**: `O(…)` diz como o trabalho cresce, deixando de lado os números fixos.
Dentro dele, o ponto `·` significa "vezes".
`O(n)` quer dizer "dobrou os pontos, dobrou o trabalho"; `O(n²)` quer dizer "dobrou os pontos, o trabalho ficou 4 vezes
maior"; `n·log n` é o custo de colocar `n` números em ordem, um pouco mais que `n`.

Neste solver: `O(B·k·n)`. Cresce em linha reta com `n`, multiplicado por um número grande.

### Memória

É quanto espaço o computador precisa para guardar dados enquanto calcula.

Os `n` pontos e as `B` respostas: `O(n + B)`.

## 7. Pontos fortes

- Mede a incerteza sem supor nenhum formato para os dados.
- Aguenta pontos errados tanto quanto a mediana geométrica.
- As 200 amostras são independentes e poderiam rodar ao mesmo tempo.

## 8. Pontos fracos e limitações

- O centro é quase igual ao do GeoMedianSolver: o ganho é o raio.
- Com duas entradas, é puxado para a menor (cerca de 7 m).
- Com poucos pontos, o raio engana.
- Usa sorteio: varia um pouco a cada execução.

## 9. Usando em outro problema

É a ferramenta mais geral daqui: dá margem de erro para qualquer cálculo (média, taxa, resultado de um programa). Troque a
mediana geométrica pelo seu cálculo.

## 10. Como foi nos testes do projeto

Erro médio de cerca de 3,9 m.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de coordenadas na entrada |
| `x, y` | posição em metros para leste e para norte |
| `d, dᵢ` | distância até um ponto (o de número i) |
| `²` | o número vezes ele mesmo |
| `B` | número de reamostragens |
| `k` | número de repetições |
| `O(…)` | como o trabalho cresce quando a entrada cresce |
| `lat0, lng0` | média das latitudes e das longitudes: o centro |
| `cos` | cosseno: desconta o encolhimento do grau de longitude |
| `√` | raiz quadrada |

## Referências

Uma **referência** é uma obra publicada (artigo ou livro) que dá base ao que está escrito aqui. Os números entre colchetes, como [1], apontam para a lista abaixo. **DOI** é o número de identificação permanente de uma publicação: clicando nele abre a página da editora, mas o texto completo pode ser pago. Os títulos ficam no idioma original, para você conseguir procurá-los.

1. Efron, B. (1979). Bootstrap methods: another look at the jackknife. *The Annals of Statistics*, 7(1), 1–26. DOI: [10.1214/aos/1176344552](https://doi.org/10.1214/aos/1176344552)
    - Sustenta: o bootstrap: sortear com reposição muitas vezes para medir a incerteza de uma estimativa.
2. Weiszfeld, E. (1937). Sur le point pour lequel la somme des distances de n points donnés est minimum. *Tohoku Mathematical Journal*, 43, 355–386. English translation by F. Plastria (2009), *Annals of Operations Research*, 167, 7–41. DOI: [10.1007/s10479-008-0352-z](https://doi.org/10.1007/s10479-008-0352-z)
    - Sustenta: a média ponderada repetida (peso = 1 / distância) que encontra a mediana geométrica.
3. Efron, B.; Tibshirani, R. J. (1993). *An Introduction to the Bootstrap*. Chapman and Hall/CRC. DOI: [10.1201/9780429246593](https://doi.org/10.1201/9780429246593)
    - Sustenta: quantos sorteios fazer e como montar uma margem de 95% a partir dos resultados ordenados.

### O que é escolha deste projeto

O método vem das obras acima. Os itens abaixo são decisões deste projeto e **não** foram tirados delas:

- usar a mediana geométrica em cada amostra, 200 amostras, tirar a mediana das 200 respostas e o cálculo da confiança;
- o custo computacional da seção 6, contado a partir do código deste projeto;
- os resultados de testes da seção 10, produzidos por este projeto;
- a analogia da seção 3, escrita apenas para explicar.
