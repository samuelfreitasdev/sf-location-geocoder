[English](README.md) | **Português**

# BootstrapSolver: bootstrap da mediana geométrica

Nome no sistema: `BootstrapSolver` · Classes: `BootstrapSolver`, `BootstrapEstimator`

## Resumo

Reamostra as observações com reposição (200 vezes), calcula a mediana geométrica de cada amostra e devolve a mediana
(por coordenada) dessas estimativas. É estocástico e informa um **raio de 95%**.

## Analogia

Para saber se uma pesquisa é confiável, você sorteia novas amostras a partir das próprias respostas e vê se o resultado
muda muito.

## A matemática, passo a passo

**Reamostrar com reposição** é sortear `n` valores dos seus `n` dados, devolvendo cada um antes do próximo sorteio. De
`10, 11, 12, 13, 100` pode sair `10, 12, 12, 13, 100`: uns repetem, outros somem.

Cada amostra gera uma estimativa (aqui, a mediana geométrica). Com 200 delas:

- a **resposta** é a mediana das estimativas (em x e em y);
- o **raio de 95%** é a distância que cobre 190 das 200 (95%).

Se as 200 caem juntas, há certeza. Se espalham, há dúvida. Não é preciso supor nenhum formato para os dados.

## Implementação, passo a passo

```text
ENTRADA: lista de n coordenadas (lat, lng)
SAÍDA:   coordenada sugerida (lat, lng) e confiança entre 0 e 1
         e raio de 95% em metros
         (lista vazia: confiança 0; um só ponto: o próprio ponto, confiança 1)
PARÂMETROS: 200 reamostragens; semente opcional

1. converta para metros
2. repita 200 vezes:
     sorteie n índices entre 0 e n−1 (podem repetir)
     calcule a mediana geométrica desses pontos (Weiszfeld, até 100 passos)
3. resposta = mediana das 200 estimativas
4. raio = a 190ª menor distância entre as estimativas e a resposta
```

Use uma semente para testes reproduzíveis.

## Custo computacional

- **Tempo:** `O(B·k·n), com B = 200 e k ≤ 100`
- **Memória:** O(n + B)
- **Linear** em n, multiplicado por uma constante grande (até 20 000).

| Etapa | Custo |
|---|---|
| uma reamostragem | O(n) |
| mediana geométrica da amostra | O(k·n) |
| B reamostragens | O(B·k·n) |
| mediana e raio das estimativas | O(B log B) |
| confiança | O(n log n) |

As 200 reamostragens são independentes: poderiam rodar em paralelo. Sobre a notação, veja [como ler o custo](../README.pt-BR.md#custo-computacional).

## Reaproveitando em outro problema

É a ferramenta mais geral desta lista: dá margem de erro para **qualquer** cálculo (média, mediana, taxa, resultado de um
modelo). Troque a mediana geométrica pela sua estatística. Cuidado: com pouquíssimos dados a margem engana.

Novo em matemática? Comece pela [matemática básica](../README.pt-BR.md#matemática-básica-usada-em-todos-os-solvers).

## Referência técnica

### Algoritmo

1. Sorteia $n$ pontos com reposição.
2. Calcula a mediana geométrica da amostra (Weiszfeld).
3. Repete 200 vezes; a resposta é a mediana das estimativas.
4. O raio de 95% é a distância que contém 95% das estimativas em torno da resposta.

Aceita uma semente (`seed`) para resultados reproduzíveis; sem ela, cada execução varia um pouco.

### Confiança

Fração de pontos a no máximo $\max(2\cdot\text{mediana das distâncias},\ 1\text{ m})$ da estimativa.

### Vantagens

- Mede a incerteza sem assumir distribuição.
- Robusto como a mediana geométrica.

### Desvantagens

- Precisão quase igual à do `GeoMedianSolver`: o ganho é o raio, não o centro.
- Em duas entradas fica puxado para o grupo menor (~7 m).

### Limitações

- Assume um único local.
- Com poucos pontos o raio é pouco confiável.

## Legenda dos símbolos

| Símbolo | Significado |
|---|---|
| `n` | número de pontos |
| `O(…)` | notação O: como o custo cresce quando a entrada cresce |
| `B` | número de reamostragens (no R-hat, variância entre cadeias) |
| `k` | número de iterações (repetições) |
| `Σ` | somatório: some para todos os itens |
| `≈, ≤, ≥` | aproximadamente, menor ou igual, maior ou igual |
