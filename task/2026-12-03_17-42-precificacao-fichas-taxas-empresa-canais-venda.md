# Precificação: Ficha com Custos de Produção, Taxas da Empresa e Canais de Venda

**Data de Criação:** 2026-12-03 17:42
**Agente:** opencode/Minimax-M3.1-Flash
**Status:** Concluída
**Conclusão:** 2026-12-03 — backend, painel, testes e documentação entregues (sem push da `dev`).
**Origem:** solicitação do usuário — "corrigir a montagem de ficha de precificação: deve conter apenas custos de produção (mão de obra, custo fixo, embalagem); ter um campo para as taxas fixas da empresa (DAS e site); ter um lugar para as taxas de venda por canal (Mercado Livre, TikTok...); o card mantém o visual e, ao clicar, abre modal com mais detalhes e a lista de sugestão de preço por canal"

---

## 1. Objetivo da Task

Separar o que é **custo do produto** do que é **taxa da empresa** e do que é **taxa do canal de venda**, mantendo a paridade de preço com a planilha `controle_de_estoque.xlsx` e entregando ao administrador a sugestão de preço para cada canal cadastrado.

### Decisões aprovadas pelo usuário

| Tema | Decisão |
|------|---------|
| Onde ficam as taxas fixas da empresa | Na nova aba **Canais de Venda** (seção "Taxas fixas da empresa") |
| Margem de lucro | **Por ficha**, preenchida com o padrão definido nas configurações da empresa |
| Taxas do canal | **Lista livre** de taxas (nome + tipo `%` ou `R$` + valor); soma dos `%` entra no cálculo |
| Testes existentes | **Autorizado** atualizar `PricingCalculationDDTTest` e `StockAndPricingIntegrationTest` |

---

## 2. Regras de Negócio (fonte da verdade: planilha `controle_de_estoque.xlsx`)

```
custoProducao = Σ(quantidadeUsada × custoUnitárioInsumo)
              + mãoDeObra + custoFixoRateado + embalagem

preçoBase  = (custoProducao + custoSite)
             ÷ (1 − (margem + impostos + taxaPagamento + perda))

preçoCanal = (custoProducao + custoSite + taxasFixasDoCanal)
             ÷ (1 − (margem + impostos + taxaPagamento + perda + taxasPercentuaisDoCanal))

valorLiquidoCanal = preçoCanal × (1 − taxasPercentuaisDoCanal) − taxasFixasDoCanal
margemEfetivaCanal = (valorLiquidoCanal − custoProducao − custoSite) ÷ preçoCanal
```

- Taxa variável ≥ 1 (denominador ≤ 0) → **400 Bad Request**.
- Arredondamento `HALF_UP`, 2 casas no preço, 4 casas nas taxas.
- Oráculos preservados (planilha): SABONETE 21,75 | VELAS RITUALÍSTICAS 22,72 | VELAS AROMÁTICAS 36,73 | ESCALDA-PÉ 24,76.
  - `custoProducao` SABONETE = 4,04715 (itens) + 1,00 + 0,60 + 1,20 = 6,84715; com custo do site 1,20 e taxas 50% + 5% + 5% + 3% → 8,04715 ÷ 0,37 = 21,74905405.
- Configuração inicial (semeada na migração, igual à "TABELA DE GASTOS" da planilha): margem padrão 50%, impostos 5%, custo do site R$ 1,20, taxa de pagamento 5%, perda 3%.

---

## 3. Arquivos a Criar/Modificar

### Backend — domínio
- `domain/finance/model/PricingSettings.java` (novo): margem padrão, impostos, custo do site, taxa de pagamento, perda.
- `domain/finance/model/SalesChannel.java` (novo): canal + lista de taxas.
- `domain/finance/model/SalesChannelFee.java` (novo): taxa do canal (descrição, tipo `PERCENT`/`FIXED`, percentual, valor).
- `domain/finance/model/ChannelPriceSuggestion.java` (novo): sugestão por canal (canal, % somado, R$ somado, preço, líquido, margem efetiva).
- `domain/finance/model/PricingCalculator.java` (alterado): cálculo de custo de produção, preço base e preço por canal.
- `domain/finance/model/PricingRecipe.java` (alterado): remove `siteCost`, `taxPercent`, `platformFeePercent`, `lossPercent`; mantém custos de produção e margem.

### Backend — application
- `application/dto/finance/PricingSettingsRequest.java` / `PricingSettingsResponse.java` (novos).
- `application/dto/finance/SalesChannelRequest.java` / `SalesChannelFeeRequest.java` / `SalesChannelResponse.java` / `SalesChannelFeeResponse.java` (novos).
- `application/dto/finance/ChannelPriceSuggestionResponse.java` (novo).
- `application/dto/finance/PricingRecipeRequest.java` / `PricingRecipeResponse.java` (alterados).
- `application/service/finance/PricingSettingsService.java` (novo).
- `application/service/finance/SalesChannelService.java` (novo).
- `application/service/finance/PricingService.java` (alterado).

### Backend — api
- `api/admin/AdminPricingSettingsController.java` (novo): `GET|PUT /api/admin/finance/pricing-settings`.
- `api/admin/AdminSalesChannelController.java` (novo): CRUD `/api/admin/finance/sales-channels`.
- `api/admin/AdminPricingRecipeController.java` (alterado): resposta passa a incluir sugestões por canal.

### Backend — infrastructure
- `infrastructure/persistence/finance/entity/PricingSettingsEntity.java`, `SalesChannelEntity.java`, `SalesChannelFeeEntity.java` (novos).
- `infrastructure/persistence/finance/JpaPricingSettingsRepository.java`, `JpaSalesChannelRepository.java` (novos).
- `infrastructure/persistence/finance/PricingSettingsPersistenceAdapter.java`, `SalesChannelPersistenceAdapter.java` (novos).
- `domain/finance/gateway/PricingSettingsGateway.java`, `SalesChannelGateway.java` (novos).
- `infrastructure/persistence/finance/entity/PricingRecipeEntity.java` (alterado).
- `infrastructure/persistence/finance/PricingRecipePersistenceAdapter.java` (alterado).
- `resources/db/migration/V19__pricing_settings_sales_channels.sql` (novo).

### Backend — testes
- `application/service/finance/PricingCalculationDDTTest.java` (atualizado, autorizado).
- `application/service/finance/ChannelPricingDDTTest.java` (novo).
- `api/admin/StockAndPricingIntegrationTest.java` (atualizado, autorizado).

### Dashboard
- `src/types/finance.ts` (alterado): `PricingSettings`, `SalesChannel`, `SalesChannelFee`, `ChannelPriceSuggestion` e payloads.
- `src/services/FinanceService.ts` (alterado): endpoints de configurações, canais e receitas.
- `src/components/finance/SalesChannelsTab.tsx` (novo): taxas da empresa + canais.
- `src/components/finance/SalesChannelModal.tsx` (novo): cadastro/edição de canal e taxas.
- `src/components/finance/PricingSettingsPanel.tsx` (novo): formulário das taxas fixas da empresa.
- `src/components/finance/RecipeDetailsModal.tsx` (novo): composição de custo + sugestões por canal.
- `src/components/finance/RecipeEditor.tsx` (alterado): apenas custos de produção.
- `src/components/finance/PricingTab.tsx` (alterado): card abre o modal de detalhes.
- `src/components/finance/SuggestedPriceCard.tsx` (alterado): preço base + canais.
- `src/pages/finance/FinancePage.tsx` (alterado): nova aba "Canais de Venda" (`?tab=canais`).

### Documentação
- `docs/spec/finance.md`, `backend/docs/finance.md`, `dashboard/docs/finance.md`, `docs/MAP_DASHBOARD.md`, `docs/MEMORIA.md`.

---

## 4. Especificação Técnica por Etapa

### Etapa 1 — Taxas fixas da empresa
1. Migration V19 cria `pricing_settings` (linha única) semeada com 0,50 / 0,05 / 1,20 / 0,05 / 0,03.
2. `PricingSettingsService.get()` devolve a linha existente (cria com padrão se não houver).
3. `update()` valida faixas (percentuais 0–1, valores ≥ 0) e registra auditoria `FINANCE`.
4. `GET|PUT /api/admin/finance/pricing-settings` com `@PreAuthorize("hasRole('ADMIN')")`.
5. Painel: `PricingSettingsPanel` com campos de margem padrão, impostos, custo do site, taxa de pagamento e perda; percentuais digitados em % e enviados como fração.

### Etapa 2 — Canais de venda
1. Migration V19 cria `sales_channels` e `sales_channel_fees` (taxa com `fee_type` `PERCENT`/`FIXED`).
2. `SalesChannelService` faz CRUD; `PUT` substitui o conjunto de taxas do canal.
3. Regras: nome obrigatório e único (case-insensitive); taxa `PERCENT` exige percentual 0–100% e valor nulo; taxa `FIXED` exige valor ≥ 0 e percentual nulo; canal sem taxas é aceito.
4. API `/api/admin/finance/sales-channels` (GET, POST, PUT, DELETE) — ADMIN.
5. Painel: aba "Canais de Venda" com a seção de taxas da empresa e a lista de canais (cards no mobile, tabela no desktop) + modal de cadastro.

### Etapa 3 — Ficha só com custos de produção e preço por canal
1. Migration V19: copia as taxas existentes das fichas para `pricing_settings` (valores da ficha mais antiga), zera e remove as 4 colunas de `pricing_recipes`.
2. `PricingCalculator` passa a expor:
   - `calculateProductionCost(items, labor, fixed, packaging)`;
   - `suggestPrice(productionCost, siteCost, margin, tax, paymentFee, loss, extraFixed, extraPercent)`;
   - `calculateChannelSuggestion(channel, ...)`.
3. `PricingService` carrega configurações e canais ativos e devolve, por ficha, o preço base e a lista de sugestões por canal.
4. Painel: `RecipeEditor` sem os campos de taxa; mostra as taxas da empresa em modo somente leitura; `PricingTab` abre `RecipeDetailsModal` ao clicar no card (botões de editar/excluir não disparam o modal).

---

## 5. Critérios de Aceitação / Validação

- [x] Ficha aceita apenas custos de produção (insumos, mão de obra, custo fixo, embalagem) e margem.
- [x] Taxas fixas da empresa cadastradas uma única vez e aplicadas em todas as fichas.
- [x] Canais de venda cadastrados com lista livre de taxas (`%` e `R$`).
- [x] Card da ficha mantém o visual e abre modal com composição e sugestões por canal.
- [x] Preço base mantém os oráculos da planilha (21,75 / 22,72 / 36,73 / 24,76).
- [x] Preço por canal calculado com comissão e taxas fixas do canal.
- [x] Denominador ≤ 0 retorna 400 com mensagem clara.
- [x] Endpoints exigem role ADMIN e não expõem entidades de infraestrutura.
- [x] `mvn test` completo verde (4512 testes) e `npm run typecheck`, `npm run lint` e testes do painel verdes.
- [ ] `scripts/pre-push.sh` — **não executado nesta entrega**: interrompido a pedido do usuário por demora excessiva; validado apenas o conjunto de testes impactados.
- [x] Specs (`docs/spec/finance.md`, docs do backend e do painel) e memória do projeto atualizadas.
- [x] Sem push da `dev`; alterações do usuário (`README.md`, `task.md`, `controle_de_estoque.xlsx`) preservadas.

### Evidências de validação

| Verificação | Resultado |
|-------------|-----------|
| `mvn test` (backend completo) | 4512 testes, 0 falhas, 0 erros — BUILD SUCCESS |
| `mvn test -Dtest=PricingCalculationDDTTest,ChannelPricingDDTTest,StockAndPricingIntegrationTest` | 24 testes verdes |
| `npm run typecheck` (dashboard) | limpo |
| `npm run lint` (dashboard) | limpo |
| `npx jest` (dashboard completo) | 59 suítes, 487 testes verdes |
| `npx jest src/pages/finance src/components/finance` | 2 suítes, 8 testes verdes |
| `scripts/pre-push.sh` | interrompido a pedido do usuário (demora excessiva) — validado apenas o conjunto impactado |
