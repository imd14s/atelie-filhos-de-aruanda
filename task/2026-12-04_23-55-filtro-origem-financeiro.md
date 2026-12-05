# Financeiro: filtro por origem recortando toda a tela

**Data de Criação:** 2026-12-04 23:55
**Agente:** opencode/DeepSeek V4.1 Flash
**Status:** Concluída (2026-12-05)
**Origem:** solicitação do usuário — "o filtro por origem tem que modificar todos os elementos da tela, não só elementos, vendas manuais e despesas operacionais"

---

## 1. Objetivo

Fazer o filtro de origem da aba Financeiro recortar **todos** os indicadores exibidos, para que o administrador consiga
avaliar a situação financeira e a viabilidade de investir em um canal específico. Antes, o filtro só afetava as listas de
vendas manuais e despesas; cards de KPI, gráfico diário, quebra por canal, top produtos e comparativo continuavam
consolidados.

## 2. Regra de negócio

- `GET /api/admin/finance/summary` passa a aceitar `originId` opcional.
- Com `originId` de uma origem comum, o resumo considera apenas as vendas manuais e despesas daquela origem e remove os
  pedidos pagos do site.
- Com `originId` da origem `SITE`, o resumo preserva o VGV dos pedidos pagos e remove as vendas manuais, mantendo as
  despesas marcadas como `SITE`.
- Os recortes de hoje, mês, período atual, período anterior, série diária, canais e top produtos usam a mesma base
  filtrada, garantindo consistência entre todos os cards.

## 3. Arquivos alterados

### Backend

- `backend/src/main/java/com/atelie/ecommerce/application/service/finance/FinanceSummaryService.java`
  - novo overload `summary(String period, UUID originId)`;
  - filtro de vendas manuais, despesas e pedidos do site antes da agregação;
  - reconhecimento da origem especial `SITE` via `SalesOriginGateway`.
- `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminFinanceController.java`
  - parâmetro opcional `originId` no endpoint de resumo.
- `backend/src/test/java/com/atelie/ecommerce/api/admin/FinanceControllerIntegrationTest.java`
  - cenário de recorte por origem comum (FEIRA) e por origem `SITE`.
- `backend/src/test/java/com/atelie/ecommerce/application/service/finance/FinanceSummaryComparisonDDTTest.java`
  - injeção do novo gateway no construtor do serviço.

### Dashboard

- `dashboard/src/services/FinanceService.ts`
  - `getSummary(period, originId?)` envia o filtro.
- `dashboard/src/pages/finance/FinancePage.tsx`
  - o mesmo `originFilter` alimenta o resumo e as listas.
- `dashboard/src/pages/finance/FinancePage.test.tsx`
  - T04 valida que o filtro refaz o resumo e as listas com o mesmo `originId`.

### Documentação

- `docs/spec/finance.md`
- `dashboard/docs/finance.md`
- `docs/MEMORIA.md`

## 4. Critérios de aceitação

- [x] KPIs, gráfico, canais, top produtos e comparativo mudam ao trocar a origem.
- [x] A lista de vendas manuais e a de despesas continuam recortadas pela origem.
- [x] Filtrar a origem `SITE` mantém o faturamento dos pedidos pagos.
- [x] Nenhuma alteração em dados da VELA MENINA, margem do site ou taxas de pagamento.
- [x] Backend compila, checkstyle/PMD sem violações e testes impactados verdes.
- [x] Dashboard sem `any`/`@ts-ignore`, com typecheck, lint e testes verdes.

## 5. Validação executada

- `mvn test -Dtest="FinanceControllerIntegrationTest,FinanceSummaryComparisonDDTTest"` — 25 testes, 0 falhas.
- `npm run typecheck` — sem erros.
- `npm run lint` — sem erros.
- `npx jest src/components/finance src/pages/finance --runInBand --testPathIgnorePatterns="/tests-e2e/"` — 14 testes,
  0 falhas.
