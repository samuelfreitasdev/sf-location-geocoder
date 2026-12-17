[English](README.md) | **Português**

# PsoSolver: enxame de partículas (PSO)

Nome no sistema: `PsoSolver` · Classes: `PsoSolver`, `ParticleSwarm`

## Resumo

Um enxame de 30 partículas se move por 120 iterações para minimizar uma perda robusta (Cauchy), que quase ignora
pontos distantes e por isso encontra a região mais densa. É estocástico.

## Analogia

Um bando de pássaros procurando comida. Cada um lembra o melhor lugar que já achou e sabe qual é o melhor do bando.

## A matemática, passo a passo

**O que significa "bom lugar"?** Damos uma **nota de erro** a cada lugar (quanto menor, melhor):

```text
L(p) = Σ ln(1 + (dᵢ / σ)²)
```

O `ln` impede que pontos distantes mandem na nota. Com `d = σ` o ponto soma 0,7; com `d = 100σ` soma só 9,2 (ao
quadrado puro somaria 10 000).

**O movimento.** Cada pássaro tem posição `x` e velocidade `v`:

```text
v = 0,72 × v                              // continuar na direção atual (inércia)
  + 1,49 × r₁ × (meu_melhor − x)          // voltar ao meu melhor lugar
  + 1,49 × r₂ × (melhor_do_bando − x)     // seguir o bando
x = x + v
```

`r₁` e `r₂` são sorteios entre 0 e 1.

**Exemplo numa reta:** `x = 0`, `v = 1`, meu melhor 2, melhor do bando 5, `r₁ = r₂ = 0,5`:
`v = 0,72 + 1,49 + 3,73 ≈ 5,9`.

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: 30 partículas; 120 iterações; semente opcional

1. converta para metros; σ = mediana(distâncias ao ponto mediano) / 1,177
2. crie 30 partículas: a primeira na mediana, as outras perto de pontos sorteados
3. repita 120 vezes, para cada partícula:
     atualize a velocidade (limitada a um máximo) e a posição
     calcule L; atualize o melhor próprio e o melhor do bando
4. resposta = melhor do bando
5. confiança = fração dos pontos a até 3σ
```

Limitar a velocidade evita que as partículas "voem para fora do mapa".

## Custo computacional

- **Tempo:** `O(P·I·n), com P = 30 partículas e I = 120 iterações`
- **Memória:** O(n + P)
- **Linear** em n: cerca de 3 600 × n cálculos de ponto.

| Etapa | Custo |
|---|---|
| σ (medianas) | O(n log n) |
| nota de uma posição | O(n) |
| P partículas × I iterações | O(P·I·n) |

Mais partículas ou iterações melhoram a busca e custam na mesma proporção. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

Qualquer problema em que você consegue **dar uma nota** a uma solução formada por números: ajustar parâmetros de um
modelo, posicionar antenas, calibrar um sensor. Troque `L` e o número de dimensões. Não precisa de derivadas.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### Algoritmo

Perda: $\sum_i \ln(1 + (d_i/s)^2)$, com $s$ estimado pela mediana das distâncias. Cada partícula combina inércia (0,72),
atração pela própria melhor posição e pela melhor do enxame (1,49).

Aceita uma semente (`seed`) para resultados reproduzíveis; sem ela, cada execução varia um pouco.

### Confiança

Fração de pontos a no máximo $3s$ da estimativa.

### Vantagens

- Aceita qualquer função de custo, sem derivadas.
- Ótimo com outliers (menor erro na avaliação).

### Desvantagens

- Sem medida de incerteza própria.
- Pior em locais alongados (~16 m).

### Limitações

- Assume um único local.
- Em áreas muito espalhadas pode precisar de mais partículas.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `Σ` | somatório: some para todos os itens |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `L(p)` | nota de erro da posição p |
| `d, dᵢ` | distância de um ponto (o de número i) até o centro |
| `σ (sigma)` | espalhamento típico (ruído) dos pontos em torno do centro |
| `v, x` | velocidade e posição de uma partícula |
| `r₁, r₂` | números sorteados entre 0 e 1 |
| `ln, log` | logaritmo natural |
| `P, I` | número de partículas e de iterações |
| `s` | escala de ruído usada na perda (o mesmo σ) |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
