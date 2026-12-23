[English](evaluation.md) | **Português**

# Avaliação e sugestão de solver

Um **solver** é um método que recebe várias coordenadas anotadas para um lugar e devolve a coordenada mais provável dele.
O projeto tem vários, e cada um erra de um jeito. Em vez de escolher no escuro, o serviço **mede** o erro de cada um em
casos em que a resposta certa é conhecida e **sugere** o melhor para o formato dos pontos.

## Palavras usadas aqui

- **Verdade:** a coordenada certa do lugar.
- **Erro:** a distância, em metros, entre a resposta do solver e a verdade.
- **Exemplo sintético:** um conjunto de pontos inventado pelo programa, em torno de uma verdade escolhida.
- **Outlier:** um ponto muito errado, longe dos outros.
- **Ruído:** o erro comum do GPS, que espalha os pontos.
- **Média:** soma dividida pela quantidade. **Mediana:** o valor do meio depois de colocar em ordem.
- **Determinístico:** dá sempre o mesmo resultado. **Estocástico:** usa sorteios, então o resultado varia.
- **Semente:** um número que fixa a sequência de sorteios, para eles se repetirem.
- **Curva do sino (gaussiana):** o formato usual do erro aleatório: muitos erros pequenos e pouquíssimos grandes.
- **Caudas pesadas:** formato em que erros grandes ainda são mais raros que os pequenos, mas bem mais comuns do que a curva
  do sino prevê.
- **Viés:** erro que empurra sempre para o mesmo lado, então tirar a média de mais pontos não o remove.
- **Cânion urbano:** rua entre prédios altos, onde os prédios bloqueiam os sinais do GPS e pioram a posição.

## Casos de teste

São 30 exemplos sintéticos (classe `SampleProblems`), em Fortaleza, São Paulo, Nova York e Inglaterra. A verdade de cada um
está no próprio nome (`truth lat,lng`). Todos são determinísticos, porque usam semente fixa. Os problemas reais ficam de
fora, porque não se conhece a verdade deles. Os exemplos vêm em dois lotes:

| Lote | Exemplos | Ruído | O que cobre |
|---|---|---|---|
| Primeiro | 15 | curva do sino | pontos juntos, ruído alto, pontos idênticos, poucos pontos, outliers a quilômetros, lugar comprido e duas entradas |
| Acrescentado | 15 | fora da curva do sino | 3 com poucos pontos, 3 alongados (em três direções diferentes), 2 com duas entradas, 3 de caudas pesadas, 2 em cânion urbano, 2 com viés |

Um teste exige pelo menos 4 exemplos de cada tipo de problema (os tipos são explicados adiante). Com só um ou dois, um
ranking diz mais sobre o exemplo do que sobre o solver: antes do segundo lote, "poucos pontos" tinha 1 exemplo e "alongado" tinha 2.

## Por que os exemplos não são só curva do sino

Os primeiros 15 exemplos sorteiam cada erro da curva do sino. Com tamanho típico de 5 m, cerca de 1 ponto em 100 cai a
15 m ou mais. É um problema fácil, e favorece solvers que supõem a curva do sino. A literatura sobre GPS real descreve um
ruído diferente, e o segundo lote reproduz três das diferenças:

1. **Caudas pesadas.** A maioria dos erros é pequena, mas de vez em quando surge um muito grande, bem mais vezes do que a
   curva do sino permite. Para sortear esses erros, os exemplos usam a **distribuição t de Student** [2][3] com 3 graus de
   liberdade. Para cada ponto e cada direção (leste e norte), o programa faz estes passos:
    1. sorteia um número `z` da curva do sino (média 0, tamanho típico 1);
    2. sorteia mais três números da curva do sino, eleva cada um ao quadrado, tira a média dos três quadrados e depois a
       raiz quadrada; chame o resultado de `s`;
    3. o erro naquela direção é `escala × z / s`, onde `escala` é um comprimento em metros escrito no nome do exemplo.

    Quando `s` calha de ser pequeno, `z / s` fica grande, e é daí que vêm os raros erros enormes. O 3 é a quantidade de
    números que entram em `s`: com menos, as caudas ficam mais pesadas. Com 3, a chance de o erro numa direção passar de
    3 × `escala` é de cerca de 5,8%, contra 0,27% na curva do sino. A referência [3] mostra como usar essa distribuição no
    lugar da curva do sino quando os erros têm caudas mais longas.
2. **Viés.** Forman [1], trabalhando com leituras de GPS de entregas passadas, relata que centroides e outros métodos de
   achar o centro não funcionam bem porque o ruído é consistentemente enviesado. Os dois exemplos *com viés* puxam a nuvem
   inteira 15 m e cerca de 25 m para longe da verdade. Tirar a média de mais pontos não ajuda, e nenhum solver consegue
   saber só pelos pontos onde está a verdade. O teste `a biased cloud cannot be fixed by any solver` confere que o erro de
   todos os solvers fica perto do viés.
3. **Cânions urbanos.** Groves [4] explica que, em áreas densas com prédios altos ou ruas estreitas, os prédios bloqueiam
   sinais, e a posição na direção transversal à rua fica bem pior do que ao longo dela. Nos exemplos isso vira um grupo
   principal de pontos com um ou dois grupos menores puxados para o lado (os exemplos de *cânion urbano*) e nuvens que se
   espalham numa direção a 45°, 90° ou 110° (os exemplos *alongados*).

O que continua sendo simplificação: as proporções de pontos, as distâncias, as escalas e os 3 graus de liberdade foram
escolhidos por este projeto para mostrar cada efeito, **não ajustados a medições**. Os exemplos mostram quais solvers são
frágeis a cada efeito; eles não preveem o erro numa rua real.

## Como o erro é medido

O programa (classe `SolverEvaluator`) roda cada solver em cada caso, com limite de 30 segundos, e mede a distância entre
a resposta e a verdade. Como a Terra é redonda, a distância é medida sobre uma esfera, pela **fórmula de haversine**. Ela
tem três passos:

1. Converter as latitudes e longitudes de graus para radianos (outra unidade de ângulo): multiplicar por `3,14159 / 180`.
2. Calcular um número `a` que diz o quanto os dois pontos estão afastados na esfera:

```text
a = sin²(Δlat / 2) + cos(lat1) × cos(lat2) × sin²(Δlng / 2)
```

`Δ` (letra grega "delta") significa "diferença": `Δlat` é a latitude de um menos a do outro. `sin` (seno) e `cos`
(cosseno) são funções de ângulos, e `sin²` é o seno vezes ele mesmo. `lat1` e `lat2` são as duas latitudes.

3. Transformar `a` em metros:

```text
distância = 2 × 6 371 008,8 × arcsin(√a)
```

`6 371 008,8` é o raio da Terra em metros, `√` é a raiz quadrada e `arcsin` é o caminho de volta do seno.

Para cada solver, o relatório mostra o erro médio, o erro mediano, o pior caso, as **falhas** (o programa deu erro, passou
dos 30 segundos ou não respondeu) e o tempo médio, no geral e por tipo de problema. Falhas não entram nas contas de erro,
e um solver que falhou em um tipo não pode ser o "melhor" dele.

## Como o tipo do problema é descoberto

A classe `ProblemClassifier` olha **só o formato dos pontos**, medidos em metros em um mapa plano. Ela usa três ideias:

- **Ponto mediano:** a mediana das posições leste-oeste junto com a mediana das posições norte-sul.
- **MAD:** meça a distância de cada ponto ao ponto mediano e tire a mediana (chame-a de `M`). Depois, veja o quanto cada
  distância difere de `M` e tire a mediana dessas diferenças. Esse último número é o MAD: o quanto as distâncias costumam
  variar, sem se deixar enganar por pontos absurdos [5][6].
- **Espalhamento principal:** quanto os pontos se espalham na direção em que mais se espalham (o comprimento da nuvem) e
  na direção perpendicular a ela (a largura).

As regras são testadas nesta ordem, e a primeira que valer decide:

| Tipo | Regra |
|---|---|
| `FEW_POINTS` (poucos pontos) | até 5 pontos |
| `MULTIMODAL` (dois grupos) | olhando só os pontos a até 300 m do ponto mediano, ao dividi-los em 2 grupos, os centros ficam a pelo menos 25 m, a distância entre eles é pelo menos 4 vezes o espalhamento de cada grupo, e cada grupo tem 15% dos pontos ou mais |
| `OUTLIERS` (pontos muito errados) | 5% ou mais dos pontos estão além do maior entre `M + 6 × MAD` e 40 m |
| `ELONGATED` (alongado) | o comprimento da nuvem é pelo menos 2,5 vezes a largura |
| `NOISY` (ruído alto) | `√(comprimento × largura)`, um espalhamento "médio", é de 15 m ou mais |
| `CLEAN` (limpo) | nenhuma das anteriores |

Esses limites são simples de propósito e ficam no arquivo `ProblemCategory.kt`.

## Como a sugestão é feita

A classe `SolverRecommender` descobre o tipo do problema e escolhe o solver com **menor erro médio**, sem falhas, nos
casos daquele tipo. Se não houver caso do tipo, usa o melhor no geral. A resposta traz o tipo, o solver, o erro esperado
e em quantos casos a sugestão se baseia. A tela do solver mostra a sugestão e já abre com ela selecionada. Para
programadores: `GET /api/problems/{id}/recommendation`.

## Limites

- São **30 casos sintéticos**, com pelo menos 4 de cada tipo: a sugestão é uma orientação, não uma garantia. O número de
  casos em que a sugestão se baseia vem junto com ela (campo `basedOnCases`).
- O ruído é mais realista que a curva do sino (caudas pesadas, viés, grupos puxados para o lado), mas continua inventado,
  com números escolhidos por este projeto. Para validar com dados reais é preciso ter a verdade de campo (por exemplo, o
  ponto de entrega confirmado), e então adicionar os casos em `SampleProblems`.
- O classificador olha só o **formato** dos pontos, então o viés é invisível para ele: uma nuvem com viés é classificada como
  uma nuvem junta, e o "erro esperado" desse tipo inclui o viés. Alguns formatos também caem num tipo vizinho: nos exemplos,
  dois grupos a 30 m um do outro são lidos como `ELONGATED`, e uma nuvem fina de 120 × 15 m é lida como `OUTLIERS`.
- Os solvers que usam sorteio (Markov, Bootstrap, PSO, Annealing) podem variar: o resultado e a sugestão podem variar entre execuções.
- O relatório fica em memória até `?refresh=true` ou reinício.

## Ver o resultado

Página **Avaliação** (`/evaluation`) ou `GET /api/evaluation`. Testes: `EvaluationTest` (core, solvers falsos) e
`SolverEvaluationTest` (solvers reais, sem banco).

## Referências

Uma **referência** é um trabalho publicado (artigo ou livro) que sustenta o que está escrito aqui. Os números entre colchetes,
como [1], apontam para a lista abaixo. Um **DOI** é o número de identificação permanente de uma publicação: clicar nele abre a
página da editora, embora o texto completo possa ser pago.

1. Forman, G. (2021). Getting your package to the right place: supervised machine learning for geolocation. In *Machine Learning and Knowledge Discovery in Databases. Applied Data Science Track* (ECML PKDD 2021), Lecture Notes in Computer Science, pp. 403–419. Springer. DOI: [10.1007/978-3-030-86514-6_25](https://doi.org/10.1007/978-3-030-86514-6_25)
    - Sustenta: o ruído das leituras de GPS de entregas passadas é consistentemente enviesado, então centroides e métodos parecidos não funcionam bem; a razão dos exemplos *com viés*.
2. Student (1908). The probable error of a mean. *Biometrika*, 6(1), 1–25. DOI: [10.2307/2331554](https://doi.org/10.2307/2331554)
    - Sustenta: a origem da distribuição t de Student.
3. Lange, K. L.; Little, R. J. A.; Taylor, J. M. G. (1989). Robust statistical modeling using the t distribution. *Journal of the American Statistical Association*, 84(408), 881–896. DOI: [10.1080/01621459.1989.10478852](https://doi.org/10.1080/01621459.1989.10478852)
    - Sustenta: usar a distribuição t no lugar da curva do sino para dados cujos erros têm caudas mais longas.
4. Groves, P. D. (2011). Shadow matching: a new GNSS positioning technique for urban canyons. *Journal of Navigation*, 64(3), 417–430. DOI: [10.1017/S0373463311000087](https://doi.org/10.1017/S0373463311000087)
    - Sustenta: em cânions urbanos os prédios bloqueiam os sinais dos satélites e a precisão na direção transversal à rua é ruim; a razão dos exemplos de *cânion urbano* e *alongados*.
5. Leys, C.; Ley, C.; Klein, O.; Bernard, P.; Licata, L. (2013). Detecting outliers: do not use standard deviation around the mean, use absolute deviation around the median. *Journal of Experimental Social Psychology*, 49(4), 764–766. DOI: [10.1016/j.jesp.2013.03.013](https://doi.org/10.1016/j.jesp.2013.03.013)
    - Sustenta: usar o desvio absoluto mediano (MAD) em vez do desvio padrão para apontar outliers.
6. Rousseeuw, P. J.; Croux, C. (1993). Alternatives to the median absolute deviation. *Journal of the American Statistical Association*, 88(424), 1273–1283. DOI: [10.1080/01621459.1993.10476408](https://doi.org/10.1080/01621459.1993.10476408)
    - Sustenta: o MAD como medida robusta de espalhamento, e suas alternativas.

### O que é escolha própria deste projeto

As ideias vêm dos trabalhos acima. Os pontos abaixo são decisões deste projeto e **não** foram tirados deles:

- os números dos exemplos: tamanhos, proporções, distâncias, ângulos, escalas, os 3 graus de liberdade e as sementes;
- os limites do classificador (por exemplo `6 × MAD`, 40 m, 5% dos pontos, 25 m e 4 vezes o espalhamento, razão 2,5, 15 m);
- escolher como sugestão o solver de menor erro médio em cada tipo;
- os resultados da avaliação, produzidos pelo código deste projeto.
