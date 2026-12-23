[English](INTERVIEW.md)

# Resumo para entrevista

Para revisar na véspera. Cada solver tem a ideia, quando usar, o ponto fraco e uma pergunta provável. Os detalhes estão no
documento de cada um.

## O problema em uma frase

Há várias coordenadas (latitude e longitude) registradas para um mesmo endereço, algumas com o erro normal do GPS e outras
completamente erradas; queremos o lugar mais provável.

## Palavras que você vai usar

- **Solver:** um método que recebe os pontos e devolve um lugar.
- **Outlier:** um ponto errado, muito longe dos outros.
- **Média:** soma dividida pela quantidade. **Mediana:** o valor do meio da lista ordenada.
- **Robusto:** que quase não muda quando há outliers.
- **Determinístico:** a mesma entrada dá sempre a mesma resposta. **Estocástico:** usa sorteios.
- **Grupo (cluster):** pontos próximos uns dos outros.
- **Confiança:** número de 0 a 1 que diz quanto o solver confia na resposta.

## Por que não usar a média?

Um único ponto muito longe arrasta a média. No [exemplo comum](FUNDAMENTALS.pt-BR.md#o-exemplo-comum), ela erra por mais
de 10 metros, e todos os nove solvers ficam dentro do grupo.

## Os nove

### GeoMedianSolver

**Ideia:** o lugar em que a soma das distâncias até os pontos é a menor. Chega lá por médias em que ponto perto pesa mais.
**Use:** como base simples e fácil de explicar. **Fraco:** com dois grupos, pode cair entre eles.
**Pergunta: por que resiste a outliers?** Cada ponto puxa a resposta com a mesma força, esteja perto ou longe; na média,
quem está longe puxa mais. [Detalhes](geocoder-geomedian-solver/README.pt-BR.md)

### RansacSolver

**Ideia:** sorteia um ponto como candidato, conta quantos estão perto dele, fica com o mais votado e tira a média dos
votantes. **Use:** quando há muitos pontos errados. **Fraco:** depende de escolher bem a distância do voto.
**Pergunta: por que sortear funciona?** Se metade dos pontos é boa, a chance de 10 sorteios seguidos serem todos ruins é de
cerca de 1 em 1000. [Detalhes](geocoder-ransac-solver/README.pt-BR.md)

### DbscanSolver

**Ideia:** junta pontos que têm vizinhos suficientes em grupos; o resto é ruído; responde a média do maior grupo.
**Use:** quando há grupos separados, como duas entradas. **Fraco:** o raio de vizinhança é delicado, e com pouquíssimos
pontos não há grupo. **Pergunta: precisa dizer quantos grupos existem?** Não, ele os descobre.
[Detalhes](geocoder-dbscan-solver/README.pt-BR.md)

### KdeSolver

**Ideia:** cada ponto põe um montinho no mapa; os montinhos se somam; responde o topo mais alto. **Use:** quando importa o
lugar mais frequente. **Fraco:** fica lento com muitos pontos, e a largura do montinho muda o resultado.
**Pergunta: o que acontece se o montinho for largo demais?** Os grupos se fundem em um só morro, e o topo pode cair entre
eles. [Detalhes](geocoder-kde-solver/README.pt-BR.md)

### GmmSolver

**Ideia:** supõe que cada ponto é bom (perto do centro, seguindo uma curva em sino) ou erro (em qualquer lugar); calcula a
chance de cada um ser bom, corrige o centro e repete. **Use:** quando quer rapidez e uma confiança interpretável.
**Fraco:** com um mau primeiro chute, pode se prender a um grupo errado. **Pergunta: que método é esse?** O EM, sigla em
inglês de "esperança e maximização": estimar as chances, depois ajustar os valores. [Detalhes](geocoder-gmm-solver/README.pt-BR.md)

### MarkovSolver

**Ideia:** um passeio aleatório que passa mais tempo nos lugares que explicam melhor os pontos; a resposta é a média do
passeio. **Use:** quando precisa dizer "está a menos de X metros com 95% de chance". **Fraco:** é o que mais faz contas.
**Pergunta: como sabe que o passeio deu certo?** Roda 4 passeios e compara: se chegam à mesma região (R-hat abaixo de 1,1),
confia. [Detalhes](geocoder-markov-solver/README.pt-BR.md)

### BootstrapSolver

**Ideia:** repete o cálculo 200 vezes, cada vez com os pontos sorteados podendo repetir; a variação das respostas mede a
dúvida. **Use:** para ter uma margem de erro de forma simples. **Fraco:** com poucos pontos, a margem é pouco confiável.
**Pergunta: o que significa o raio de 95%?** 95% das repetições caíram a até essa distância da resposta.
[Detalhes](geocoder-bootstrap-solver/README.pt-BR.md)

### PsoSolver

**Ideia:** 30 exploradores voam pelo mapa, puxados pelo melhor lugar que cada um achou e pelo melhor do grupo. **Use:**
quando a nota de um lugar é complicada e não há fórmula direta. **Fraco:** não garante achar o melhor, e há vários números
a ajustar. **Pergunta: o que impede todos de irem cedo demais para o mesmo lugar?** O embalo e os sorteios mantêm a
exploração, mas sem garantia. [Detalhes](geocoder-pso-solver/README.pt-BR.md)

### AnnealingSolver

**Ideia:** um explorador que no começo aceita piorar, e cada vez menos à medida que a "temperatura" cai. **Use:** quando há
vários lugares "quase bons" que prenderiam uma busca que só melhora. **Fraco:** depende da velocidade de resfriamento.
**Pergunta: por que aceitar piorar?** Para conseguir sair de um lugar bom e chegar a um melhor.
[Detalhes](geocoder-annealing-solver/README.pt-BR.md)

## Perguntas gerais

**Qual você escolheria?** Depende da pergunta: simplicidade, `GeoMedianSolver`; margem de erro, `MarkovSolver` ou
`BootstrapSolver`; grupos separados, `DbscanSolver`.

**Como comparou os métodos?** Com casos de teste em que o lugar certo é conhecido, medindo o erro em metros. Veja
[a avaliação](../docs/evaluation.pt-BR.md). Os casos são gerados pelo projeto, não são entregas reais.

**Por que os exemplos não usam só ruído de curva do sino?** Porque o erro real do GPS não é tão bem-comportado: algumas
leituras ficam muito longe (caudas pesadas) e a nuvem inteira pode ser puxada para um lado (viés), por exemplo entre prédios
altos. Os 30 exemplos incluem os dois. O viés é o mais sério: nenhum solver o corrige só com os pontos, então o erro esperado
o inclui. Veja [a avaliação](../docs/evaluation.pt-BR.md#por-que-os-exemplos-não-são-só-curva-do-sino).

**O que significa O(n²)?** Que, ao dobrar a quantidade de pontos, o trabalho fica cerca de 4 vezes maior.
