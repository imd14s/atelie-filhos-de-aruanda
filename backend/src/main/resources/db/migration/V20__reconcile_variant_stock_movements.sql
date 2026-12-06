-- =============================================================================
-- V20: Reconciliação do histórico de movimentações com o saldo das variantes
--
-- Cadastro de variante pelo painel, edição rápida e edição de produto gravavam
-- product_variants.stock sem registrar movimentação. A baixa de estoque
-- validava pela soma do histórico e recusava vendas com saldo visível
-- (ex.: 12 un exibidas, venda de 1 un recusada).
--
-- O saldo exibido (product_variants.stock) é a fonte de verdade e NÃO é
-- alterado aqui. Para cada variante divergente é inserido um único movimento
-- de ajuste (IN se faltam entradas, OUT se sobram) para que a soma do
-- histórico volte a coincidir com o saldo.
-- =============================================================================
INSERT INTO public.inventory_movements (id, product_id, variant_id, quantity, reason, reference_id, created_at, movement_type)
SELECT gen_random_uuid(),
       divergent.product_id,
       divergent.variant_id,
       ABS(divergent.stock - divergent.movement_sum),
       'Reconciliação de saldo',
       'V20__reconcile_variant_stock_movements',
       now(),
       CASE WHEN divergent.stock > divergent.movement_sum THEN 'IN' ELSE 'OUT' END
FROM (
    SELECT variant.id AS variant_id,
           variant.product_id,
           COALESCE(variant.stock, 0) AS stock,
           COALESCE((
               SELECT SUM(CASE movement.movement_type
                              WHEN 'IN' THEN movement.quantity
                              WHEN 'OUT' THEN -movement.quantity
                              ELSE 0
                          END)
               FROM public.inventory_movements movement
               WHERE movement.variant_id = variant.id
           ), 0) AS movement_sum
    FROM public.product_variants variant
    WHERE variant.product_id IS NOT NULL
) divergent
WHERE divergent.stock <> divergent.movement_sum;
