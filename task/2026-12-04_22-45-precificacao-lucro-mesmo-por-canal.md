# Precificação: preço por canal preservando o mesmo lucro em reais

**Data de Criação:** 2026-12-04 22:45
**Agente:** opencode/DeepSeek V4.1 Flash
**Status:** Concluída (2026-12-04)
**Origem:** solicitação do usuário — "o valor do produto só pode subir para manter o mesmo lucro, independente do canal de venda"

---

## 1. Objetivo

Corrigir a regra de preço por canal de venda para que o preço final **preserve o mesmo lucro em reais (R$) do preço base do site**, em vez de preservar a margem percentual. Expor o lucro em reais na API e no painel, renomear o rótulo da margem e melhorar a conferência/memória de cálculo e o cadastro de insumos.

### Decisões aprovadas pelo usuário

| Tema | Decisão |
|------|---------|
| Regra do canal | **Preservar o lucro em R$** do site (não a margem %) |
| Margem | Renomear para **"margem de contribuição (sobre o preço de venda)"** e **mostrar o lucro em R$** |
| Backend | **Autorizado** alterar cálculo, testes DDT impactados e telas |
| Taxa de pagamento / custo do site por canal | **Não alterar** (decisão do usuário) |
| Dados da VELA MENINA | **Não alterar** |
| Branch | Trabalhar em worktree/branch própria; sem push/merge na `dev` sem autorização |

---

## 2. Regra de negócio nova

Preço base (inalterado, paridade com a planilha):

```
custoProducao = Σ(quantidade × custoUnitário) + mãoDeObra + fixos + embalagem
taxaEmpresa   = margem + impostos + taxaPagamento + perda
precoBase     = (custoProducao + custoSite) ÷ (1 − taxaEmpresa)
lucroBase     = precoBaseExato × margem            (arredondado 2 casas para exibição)
```

Preço por canal (novo):

```
taxasEmpresaSemMargem = impostos + taxaPagamento + perda
precoCanal = (custoProducao + custoSite + taxasFixasCanal + lucroBase)
             ÷ (1 − taxasEmpresaSemMargem − percentuaisCanal)
```

Consequências:
- Canal sem taxas reproduz o preço base (invariante matemática).
- O denominador não inclui mais a margem, porque o lucro desejado passa para o numerador.
- A margem percentual resultante do canal cai (ex.: VELA MENINA no Mercado Livre 15%: R$ 22,72 → R$ 27,45, lucro R$ 11,36, margem resultante ≈ 41,4%).
- Denominador ≤ 0 continua retornando **400** (`InvalidPricingException`).

### Oráculos

| Cenário | Custo base | Preço base | Lucro |
|---------|-----------|------------|-------|
| DDT (produção 13,50 + site 1,20; margem 50%; empresa 13%) | 14,70 | 39,73 | 19,86 |
| VELA MENINA (produção 7,2064266667 + site 1,20) | 8,4064266667 | 22,72 | 11,36 |

| Canal | Preço novo | Recebido | Margem resultante |
|-------|-----------|----------|-------------------|
| 13% | 46,71 | 40,64 | 0,4253 |
| 20% + R$ 1,50 | 53,83 | 41,56 | 0,3691 |
| Sem taxas | 39,73 | 39,73 | 0,5000 |
| Mercado Livre 15% (VELA) | 27,45 | 23,33 | 0,4138 |

---

## 3. Arquivos afetados

### Backend
- `domain/finance/model/PricingCalculator.java` — lucro base no `PricingSummaryResult`; nova fórmula de canal; denominador sem margem; preço exato auxiliar.
- `domain/finance/model/ChannelPriceSuggestion.java` — campo `profit`.
- `application/dto/finance/PricingRecipeResponse.java` — campo `profit`.
- `application/dto/finance/ChannelPriceSuggestionResponse.java` — campo `profit`.
- `application/service/finance/PricingService.java` — repassa o lucro base para o DTO.
- Testes autorizados: `ChannelPricingDDTTest`, `StockAndPricingIntegrationTest` (somente oráculos de canal/lucro).

### Dashboard
- `src/types/finance.ts` — `profit` em `PricingRecipe` e `ChannelPriceSuggestion`.
- `src/components/finance/RecipeDetailsModal.tsx` — lucro em R$, rótulo da margem, conferência dos insumos e memória de cálculo por canal.
- `src/components/finance/SuggestedPriceCard.tsx` — lucro em R$, rótulo e memória de cálculo na simulação.
- `src/components/finance/RecipeEditor.tsx` — insumo novo no topo, em branco com "SELECIONAR" e destaque; ficha nova em branco.
- `src/components/finance/SalesChannelModal.tsx` — taxa nova no topo, em branco e destacada.
- Testes novos (sem alterar os existentes): `RecipeEditor.test.tsx`, `RecipeDetailsModal.test.tsx`.

### Documentação
- `docs/spec/finance.md`, `backend/docs/finance.md`, `dashboard/docs/finance.md`, `docs/MEMORIA.md`.

---

## 4. Critérios de aceite

- [x] Preço base preserva os oráculos da planilha (21,75 / 22,72 / 36,73 / 24,76).
- [x] Canal sem taxas é igual ao preço base.
- [x] Canal com comissão preserva o lucro em R$ do site (lucro base idêntico no DTO).
- [x] Lucro em R$ exposto na API (ficha e canal) e exibido no painel.
- [x] Rótulo "margem de contribuição (sobre o preço de venda)" e lucro em reais visíveis.
- [x] Modal de detalhes mostra conferência dos insumos e memória de cálculo por canal.
- [x] "Adicionar insumo" insere linha em branco no topo, destacada, com "SELECIONAR"; ficha nova começa em branco.
- [x] "Adicionar taxa" do canal insere linha em branco no topo, destacada.
- [x] Denominador inválido retorna 400.
- [x] Testes impactados do backend verdes; typecheck, lint e testes novos do painel verdes.
- [x] Specs e memória sincronizadas.

