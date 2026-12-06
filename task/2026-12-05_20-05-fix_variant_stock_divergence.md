# Venda recusada por "estoque insuficiente" com saldo visível

**Data de Criação:** 2026-12-05 20:05
**Agente:** Claude Code
**Branch:** `fix-variant-stock-source` (worktree `../atelie-fix-variant-stock-source`)
**Status:** Concluído — mergeado na `dev` local (2026-12-05); não enviado ao remoto

## Objetivo

O admin consegue registrar a venda de uma variante sempre que o estoque exibido for suficiente;
a loja não recusa pedidos com estoque visível; o histórico de estoque bate com o saldo.

## Diagnóstico

- Exibição usa `product_variants.stock`; a baixa (`InventoryPersistenceGateway.decrementStockWithValidation`)
  usava a soma de `inventory_movements`.
- Variante criada pelo painel, edição rápida e edição de produto gravavam `stock` sem movimento.
- Edição de produto somava a diferença duas vezes (`setStock` + `incrementStock` JPQL).

## Arquivos

- `backend/.../domain/inventory/InventoryGateway.java` — `recordMovement`.
- `backend/.../infrastructure/persistence/inventory/InventoryPersistenceGateway.java` — baixa com lock na variante
  e validação por `variant.stock`; `recordMovement`.
- `backend/.../application/service/inventory/InventoryService.java` — `recordStockAdjustment`.
- `backend/.../application/service/catalog/product/ProductVariantService.java` — movimento na criação/edição.
- `backend/.../application/service/catalog/product/ProductService.java` — `applyManualStock` (escrita única + movimento).
- `backend/src/main/resources/db/migration/V20__reconcile_variant_stock_movements.sql` — reconciliação.
- `backend/src/test/.../api/admin/VariantStockSourceOfTruthIntegrationTest.java` — novo.
- `docs/spec/inventory-stock.md`, `docs/MEMORIA.md`.

## Critérios de Aceitação

- [x] Variante com saldo 12 e sem histórico aceita venda de 1 un (saldo 11).
- [x] "Adicionar variante" com estoque inicial gera `IN`; venda funciona.
- [x] Edição rápida gera `IN`/`OUT` da diferença; venda acima do novo saldo → 409.
- [x] Edição de produto 12→15 resulta em 15 (não 18) e gera movimento.
- [x] Suítes impactadas verdes.
- [ ] `pre-push.sh` completo — pendente (roda quando solicitado ou antes de subir para a `main`). Última execução falhou só em `MarketingArchitectureDDTTest`, já corrigido na `dev` (prévia de e-mail).
- [ ] Após deploy em prod: consulta de divergência retorna 0 linhas.
