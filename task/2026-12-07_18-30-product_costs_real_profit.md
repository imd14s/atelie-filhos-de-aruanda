# Custo dos produtos + lucro real por venda

**Data de Criação:** 2026-12-07 18:30
**Agente:** Claude Code (Opus 5.5)
**Branch/Worktree:** `real-profit` em `../atelie-real-profit`

## Objetivo
Parar de calcular lucro como "VGV × margem fixa". Cada produto do catálogo ganha um **custo** (de
produção pela ficha, ou de compra para revenda), só para o Financeiro — preço e loja não mudam. O lucro
de cada venda passa a ser **preço praticado − custo do produto − custos variáveis da venda** e a margem
realizada é **lucro ÷ preço**. A margem desejada continua só para sugerir preço na ficha.

Plano aprovado: `~/.claude/plans/onde-paramos-na-ultima-floofy-puppy-of-e72835d4-19ca-41f7-acb2-9ba856cfe6ac.md`.

## Especificação técnica
1. `SaleProfitCalculator` (domínio, puro): receita, custo, custos variáveis (impostos + perda +
   taxa de pagamento se não for dinheiro + % do canal; + taxas fixas do canal; + custo do site × qtd só
   no site), lucro e margem realizada; sem custo → nulos.
2. `product_costs` (histórico por variante): `PRODUCTION` (ficha) ou `RESALE` (custo de compra); custo
   vigente por data; nova linha a cada mudança (inclusive ficha recalculada).
3. Venda manual: custo unitário (sugerido pelo produto, editável), forma de pagamento, snapshot de
   taxas, lucro e margem realizados. Vendas antigas = "custo não informado".
4. Site: lucro por pedido pago = (total − frete) − custos dos itens (custo vigente na data) − taxas;
   pedido com item sem custo = "custo não informado".
5. Resumo: lucro só de vendas com custo, card "vendas sem custo", margem realizada; sai "margem do site".
6. Origem pode apontar para um canal com taxas.
7. Painel: aba "Custos dos produtos", `SaleModal` novo, selos e card de sem custo, origem com canal.

## Testes existentes alterados (autorizados no plano)
`FinanceCalculationDDTTest`, `FinanceControllerIntegrationTest`, `VariantStockSourceOfTruthIntegrationTest`
(margem/lucro), `FinancePage.test.tsx`, `SaleModal.test.tsx`.

## Critérios de aceitação
- [ ] Exemplo real: VELA MENINA custo 7,21; venda dinheiro R$ 25 → lucro 15,79 (63,16%); cartão R$ 15 → 5,84 (38,93%).
- [ ] Custo de produto em histórico; pedido antigo usa custo da data.
- [ ] Preço do produto e loja inalterados.
- [ ] Backend compila; testes novos e impactados verdes; arquitetura verde.
- [ ] Painel: typecheck e lint zerados; testes verdes.
- [ ] Spec, MEMORIA e índice atualizados.

## Status
- [ ] Em andamento
