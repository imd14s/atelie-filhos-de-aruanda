# Financeiro, Estoque, Auditoria e Variantes Mobile

**Data de Criação:** 2026-12-02 21:31
**Agente:** opencode/big-pickle
**Status:** Concluída em 2026-12-03
**Origem:** `task.md` (seções "Aba controle Financeiro", "corrigir a ordenação da pagina /settings/audit" e "sugestão de melhoria do sistema de card + lista")

---

## 1. Objetivo da Task

Entregar quatro frentes de trabalho independentes, na seguinte ordem de execução:

1. **Auditoria em ordem decrescente** — os erros e avisos mais recentes devem aparecer primeiro, com filtros de recurso e usuário funcionando.
2. **Gestão de variantes no celular** — substituir o modal com tabela horizontal por uma página dedicada em tela cheia, com cartões e edição simples.
3. **Módulo Financeiro** — registrar vendas fora do site e despesas, calcular VGV, lucro estimado, despesas e resultado por dia/mês e por período (7/30/90 dias), somando automaticamente as vendas pagas do site.
4. **Estoque, Precificação e Insumos** — replicar em uma única página com abas as funcionalidades da planilha `controle_de_estoque.xlsx`.

O Resumo do painel passa a consumir os mesmos números financeiros, sem recalcular regra em dois lugares.

---

## 2. Decisões Aprovadas pelo Usuário

| Tema | Decisão |
|------|---------|
| Escopo do VGV | Vendas manuais **+ pedidos pagos do site**, com quebra por canal |
| Fórmula do lucro | **Lucro estimado = VGV × margem informada** (paridade com a planilha) |
| Resultado | Lucro estimado − despesas do período |
| Estoque | **Híbrido**: produto do catálogo usa a variante real (venda manual dá baixa); itens avulsos têm lista própria |
| Variantes no celular | **Página dedicada em tela cheia**, com cartões e ações rápidas em painel inferior |

---

## 3. Etapa 0 (Bloqueante) — Concluir o merge pendente

A `dev` local está com um merge de `origin/dev` já resolvido e staged, mas **sem commit** (`MERGE_HEAD = edcf04ec`). Nenhuma frente abaixo pode começar antes disso.

### Procedimento

1. Confirmar ausência de conflitos: `git ls-files -u` deve retornar vazio.
2. Confirmar que as alterações do usuário ficam **fora** do índice:
   - `task.md` (conteúdo do pedido financeiro) permanece unstaged;
   - `README.md` (ajuste do `up --build`) permanece unstaged;
   - `controle_de_estoque.xlsx` permanece não rastreado.
3. Commitar somente o índice: `git commit --no-edit`.
4. **Não** rodar `git push` nesta task (decisão do usuário).
5. Validar o estado mesclado:
   - `git status` deve mostrar apenas `README.md`, `task.md` e a planilha fora do commit;
   - `git diff origin/dev..dev --stat` deve listar somente os 38 arquivos do trabalho de mobile do painel;
   - Backend: suíte já validada nesse estado (712 suítes / 4.446 testes, 0 falhas, 2 ignorados);
   - Dashboard e Store: rodar `npm run typecheck` e `npm run lint`; rodar testes das áreas afetadas pelo merge (outdoor, promoções, guest checkout, auditoria/alertas) e o build do painel via `scripts/dashboard.sh`.
6. Se algo falhar, corrigir apenas o que o merge introduziu. **Não alterar testes existentes sem autorização.**

### Critério de aceite da Etapa 0

- Commit de merge criado, `dev` 15 commits à frente de `origin/dev`, sem push.
- Typecheck/lint/testes verdes nos projetos impactados.

---

## 4. Frente 1 — Auditoria em Ordem Decrescente

### 4.1 Causa raiz identificada

- `backend/src/main/java/com/atelie/ecommerce/api/admin/AuditController.java` recebe `Pageable` sem ordenação padrão.
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/audit/JpaAuditLogRepository.java` não possui `ORDER BY`.
- `dashboard/src/pages/settings/AuditLogPage.tsx` e `dashboard/src/services/AuditService.ts` não ordenam no cliente.
- Resultado: a ordem depende do banco e os erros mais recentes não ficam no topo.
- **Bug adicional:** a tela envia `resource` e `performedBy`, mas o backend só aplica `action`, `startDate` e `endDate`.

### 4.2 Backend

Arquivos:

- `backend/src/main/java/com/atelie/ecommerce/api/admin/AuditController.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/audit/AuditService.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/audit/JpaAuditLogRepository.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/audit/gateway/JpaAuditGateway.java`
- `backend/src/main/java/com/atelie/ecommerce/domain/audit/gateway/AuditGateway.java`

Regras:

1. Ordenação padrão `timestamp DESC` e desempate por `id DESC` (logs de erro podem compartilhar o mesmo instante).
2. Se o cliente enviar `sort` explícito, respeitar; caso contrário aplicar o padrão no controller via `@PageableDefault` **e** fallback no serviço (defesa em profundidade).
3. Implementar filtros:
   - `resource`: comparação parcial, case-insensitive, sobre `AuditLogEntity.resource`;
   - `performedBy`: comparação parcial, case-insensitive, sobre `performedByUserName` e `performedByUserEmail`.
4. Normalizar o fuso: `ErrorLogService` grava `LocalDateTime.now()` e a auditoria grava `Instant`; converter tudo para `America/Sao_Paulo` na borda de leitura para a ordem não inverter na virada do dia.
5. Não alterar o contrato de resposta (`Page<AuditLogResponse>`).

### 4.3 Frontend

Arquivos:

- `dashboard/src/pages/settings/AuditLogPage.tsx`
- `dashboard/src/services/AuditService.ts`
- `dashboard/src/types/audit.ts` (se necessário)

Regras:

1. Ordenação defensiva na página exibida: `timestamp` decrescente, desempate por `id`.
2. Manter paginação; não ordenar apenas a página e fingir que é global — o backend é a fonte da ordem.
3. Texto de apoio indicando "mais recentes primeiro".

### 4.4 Testes obrigatórios

Backend (DDT):

- 3 registros criados fora de ordem → resposta em ordem decrescente.
- Dois registros com o mesmo `timestamp` → desempate por `id`.
- Filtro `resource` parcial e case-insensitive.
- Filtro `performedBy` por nome e por e-mail.
- Filtros combinados com período e ação.
- Paginação preservando a ordem entre páginas.

Frontend:

- Componente renderiza na ordem decrescente mesmo se o serviço devolver fora de ordem.
- Filtros continuam enviando os parâmetros e recarregando.

### 4.5 Critério de aceite

- Em `/settings/audit`, o primeiro registro é sempre o mais recente.
- Filtros de Recurso e Usuário funcionam.
- Nenhum teste existente é alterado sem autorização.

---

## 5. Frente 2 — Variantes no Celular

### 5.1 Problema atual

- `dashboard/src/pages/products/ProductsPage.tsx` usa tabela `min-w-[720px]` com rolagem horizontal.
- Clicar na linha abre `dashboard/src/components/products/ProductVariantsModal.tsx` (`max-w-6xl`) com cerca de 14 colunas editáveis e `overflow-x-auto`.
- No celular, o usuário precisa arrastar a tabela para achar o campo — exatamente a queixa registrada.

### 5.2 Referências de UX

- [NN/g — Mobile Tables](https://www.nngroup.com/articles/mobile-tables/): tabela no mobile exige cabeçalho fixo, primeira coluna fixa e seleção de dados.
- [NN/g — Bottom Sheets](https://www.nngroup.com/articles/bottom-sheet/): bottom sheet serve para interação curta; **não** para fluxo longo nem para telas empilhadas. Gerenciar variantes é fluxo longo → página.

### 5.3 Nova arquitetura de telas

Rotas (em `dashboard/src/App.tsx`):

| Rota | Tela |
|------|------|
| `/products/:productId/variants` | Lista de variantes do produto |
| `/products/:productId/variants/new` | Formulário de nova variante |
| `/products/:productId/variants/:variantId` | Formulário de edição da variante |

Componentes novos em `dashboard/src/components/products/`:

- `ProductVariantsPage.tsx` (ou em `pages/products/`): cabeçalho com foto, título, preço e estoque total do produto.
- `VariantCard.tsx`: foto, título, SKU, preço, estoque com cor de alerta e ações.
- `VariantFormScreen.tsx`: formulário completo em tela cheia (título, cor, tamanho, SKU, estoque, peso, dimensões, preço original, desconto, preço de venda, imagem).
- `VariantQuickEditSheet.tsx`: painel inferior para ajuste rápido de **estoque** e **preço** (interação curta).

Regras:

1. No mobile, a lista é de cartões; no desktop (`md:`), pode ser tabela — mas a **fonte de edição é a mesma página**, sem modal.
2. O modal atual deixa de ser usado e deve ser removido do fluxo (arquivo pode ser removido se não houver mais referência; verificar antes).
3. Lista de produtos no mobile vira cartões com foto, título, preço, estoque e menu de ações; desktop mantém a tabela.
4. Alvos de toque mínimos de 44x44 px; campos com fonte mínima de 16px; coluna única no formulário.
5. Reaproveitar:
   - `ProductService` (métodos existentes de variante);
   - `getImageUrl` e `getVariantImages` (fallback `/images/default.webp`);
   - `ProductImageLightbox` e `useProductImageLightbox`;
   - `calculateDiscountPercent` e `calculatePromotionalPrice` (`utils/variantPricing.ts`).

### 5.4 Testes obrigatórios

- Lista renderiza cartões com foto, título, SKU, preço e estoque.
- Navegação produto → variantes → edição e retorno.
- Salvar variante atualiza a lista e exibe toast de sucesso.
- Erro de API exibe mensagem e permite tentar novamente.
- Estado vazio (produto sem variantes) com ação "Adicionar variante".
- Em 320px não há rolagem horizontal (teste de classes/estrutura).
- Ajuste rápido de estoque/preço persiste via serviço.

### 5.5 Critério de aceite

- Nenhuma rolagem horizontal para editar variantes no celular.
- Edição completa e ações rápidas funcionando.
- Nenhum teste existente alterado sem autorização (não há teste atual referenciando o modal; confirmar antes de remover).

---

## 6. Frente 3 — Módulo Financeiro (Núcleo)

### 6.1 Fonte de verdade dos dados (planilha)

Abas e fórmulas confirmadas em `controle_de_estoque.xlsx`:

| Aba | Conteúdo | Fórmulas |
|-----|----------|----------|
| CONTROLE FINANCEIRO | Ganhos e despesas lado a lado | `VGV = SOMA(valores)`; `Lucro real = valor × margem`; `Receita total = SOMA(lucro) − SOMA(despesas)` |
| ESTOQUE | 4 blocos de produtos e quantidades | — |
| PRECIFICAÇÃO | Insumos por produto e preço sugerido | Custo = valor do insumo ÷ quantidade da embalagem × qtd usada; Preço = (custos + mão de obra + fixos + embalagem + site) ÷ (1 − (margem + impostos + taxa + perda)) |
| INSUMOS | Custo de compra por insumo | — |

Origens existentes: `FEIRA`, `MERCADO LIVRE`, `INSTAGRAM`. Margens observadas: 0% a 50%.

### 6.2 Migrations

Criar `backend/src/main/resources/db/migration/V17__create_finance_module.sql` (e `V18` se necessário para seed), seguindo o padrão das migrations existentes (UUID, `TIMESTAMPTZ`, `NUMERIC`).

#### `sales_origins`

| Coluna | Tipo | Restrição |
|--------|------|-----------|
| id | UUID | PK |
| name | VARCHAR(60) | NOT NULL, UNIQUE |
| active | BOOLEAN | NOT NULL DEFAULT true |
| created_at | TIMESTAMPTZ | NOT NULL |

Seed: FEIRA, MERCADO LIVRE, INSTAGRAM, WHATSAPP, SITE, OUTRO.

#### `manual_sales`

| Coluna | Tipo | Restrição |
|--------|------|-----------|
| id | UUID | PK |
| sale_date | DATE | NOT NULL |
| quantity | INTEGER | NOT NULL, CHECK > 0 |
| variant_id | UUID | NULL, FK `product_variants(id)` ON DELETE SET NULL |
| product_title | VARCHAR(200) | NOT NULL (snapshot) |
| product_sku | VARCHAR(100) | NULL |
| variant_label | VARCHAR(200) | NULL |
| product_image_url | VARCHAR(500) | NULL |
| unit_price | NUMERIC(12,2) | NOT NULL, CHECK >= 0 |
| gross_value | NUMERIC(12,2) | NOT NULL, CHECK >= 0 (VGV da venda) |
| origin_id | UUID | NOT NULL, FK `sales_origins(id)` |
| margin_percent | NUMERIC(5,4) | NOT NULL, CHECK 0..1 (fração; UI exibe %) |
| estimated_profit | NUMERIC(12,2) | NOT NULL |
| affects_stock | BOOLEAN | NOT NULL DEFAULT true |
| stock_applied | BOOLEAN | NOT NULL DEFAULT false |
| notes | VARCHAR(500) | NULL |
| created_by | UUID | NULL, FK `users(id)` |
| created_at | TIMESTAMPTZ | NOT NULL |
| updated_at | TIMESTAMPTZ | NULL |

Índices: `(sale_date)`, `(origin_id)`, `(variant_id)`.

#### `expenses`

| Coluna | Tipo | Restrição |
|--------|------|-----------|
| id | UUID | PK |
| expense_date | DATE | NOT NULL |
| reason | VARCHAR(200) | NOT NULL |
| origin_id | UUID | NOT NULL, FK `sales_origins(id)` |
| amount | NUMERIC(12,2) | NOT NULL, CHECK > 0 |
| notes | VARCHAR(500) | NULL |
| created_by | UUID | NULL |
| created_at / updated_at | TIMESTAMPTZ | |

Índice: `(expense_date)`.

#### `finance_settings` (linha única)

| Coluna | Tipo | Descrição |
|--------|------|-----------|
| id | UUID | PK |
| site_margin_percent | NUMERIC(5,4) | NULL — margem aplicada ao VGV do site; NULL = não entra no lucro |
| updated_at | TIMESTAMPTZ | |

### 6.3 Regras de negócio

1. **VGV manual** = soma de `gross_value` no período.
2. **VGV site** = soma de `totalAmount` dos pedidos com status `PAID`, `SHIPPED`, `OUT_FOR_DELIVERY` ou `DELIVERED` (pago, não cancelado), datados por `createdAt` (não existe campo de data de pagamento).
3. **VGV total** = VGV manual + VGV site.
4. **Lucro manual** = soma de `estimated_profit`, calculado como `gross_value × margin_percent` com `HALF_UP` e escala 2.
5. **Lucro site** = VGV site × `site_margin_percent`, quando configurado; caso contrário zero e a UI informa "margem do site não configurada".
6. **Despesas** = soma de `amount`.
7. **Resultado** = lucro manual + lucro site − despesas.
8. **Margem média** = lucro total ÷ VGV total (quando VGV > 0).
9. **Data da venda** não pode ser futura.
10. **Quantidade** mínima 1; **valor** mínimo 0 (permite brinde com margem 0); **margem** entre 0 e 1.
11. **Estoque:** se `variant_id != null` e `affects_stock`, dar baixa via `InventoryService.addMovement` (tipo `OUT`, motivo "Venda manual", referência = id da venda).
    - Estoque insuficiente → HTTP 409 com mensagem clara; a UI oferece "Registrar sem baixar estoque" (grava `affects_stock = false`).
    - Edição que altera quantidade → movimento compensatório `ADJUST`; exclusão → devolução `IN` quando `stock_applied`.
12. **Produto externo** (`variant_id = null`): salvar somente o snapshot textual; usar `/images/default.webp` na exibição quando não houver foto.
13. **Origem em uso** não pode ser excluída (HTTP 409).
14. **Fuso:** todos os cortes de dia e mês em `America/Sao_Paulo`.
15. **Auditoria:** toda criação/edição/exclusão registra `AuditAction.CREATE/UPDATE/DELETE` e novo `AuditResource.FINANCE`. Detalhes sem dados sensíveis.
16. **Acesso:** exclusivamente `ROLE_ADMIN` em todos os endpoints.

### 6.4 Estrutura de código (Clean Architecture)

Backend:

```
domain/finance/model/ManualSale.java
domain/finance/model/Expense.java
domain/finance/model/SalesOrigin.java
domain/finance/model/FinanceSummary.java
domain/finance/gateway/ManualSaleGateway.java
domain/finance/gateway/ExpenseGateway.java
domain/finance/gateway/SalesOriginGateway.java
domain/finance/gateway/FinanceSettingsGateway.java
domain/finance/gateway/SiteSalesGateway.java     (consulta pedidos pagos)
application/dto/finance/*.java                   (Requests/Responses)
application/service/finance/FinanceService.java  (CRUD, cálculo do lucro, estoque)
application/service/finance/FinanceSummaryService.java (agregações e séries)
api/admin/AdminFinanceController.java
infrastructure/persistence/finance/entity/*.java
infrastructure/persistence/finance/*Repository.java
infrastructure/persistence/finance/*Adapter.java
```

Regras de fronteira: `api` não conhece entidade JPA; `domain` não importa Spring/JPA. Mapeamento explícito Request → domínio → entidade.

### 6.5 Endpoints (todos ADMIN)

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/admin/finance/summary?period=7d\|30d\|90d` | Cards, séries, canais, top produtos/origens |
| GET | `/api/admin/finance/sales?page&size&startDate&endDate&originId&q` | Lista paginada |
| POST | `/api/admin/finance/sales` | Registrar venda |
| PUT | `/api/admin/finance/sales/{id}` | Editar venda |
| DELETE | `/api/admin/finance/sales/{id}` | Excluir venda (com devolução de estoque) |
| GET/POST/PUT/DELETE | `/api/admin/finance/expenses[/{id}]` | Despesas |
| GET/POST | `/api/admin/finance/origins` | Origens |
| GET/PUT | `/api/admin/finance/settings` | Margem do site |
| GET | `/api/admin/finance/summary/daily?period=...` | Série diária (se separado) |

Contrato de `summary`:

```json
{
  "period": "30d",
  "today": { "grossValue": 0, "result": 0, "expenses": 0, "averageMargin": 0 },
  "month": { "grossValue": 0, "result": 0, "expenses": 0, "averageMargin": 0 },
  "periodTotals": { "grossValueSite": 0, "grossValueManual": 0, "grossValueTotal": 0, "profitManual": 0, "profitSite": 0, "expenses": 0, "result": 0 },
  "dailySeries": [{ "date": "2026-12-01", "site": 0, "manual": 0, "expenses": 0 }],
  "origins": [{ "id": "uuid", "name": "FEIRA", "grossValue": 0, "profit": 0 }],
  "topProducts": [{ "title": "...", "quantity": 0, "grossValue": 0 }]
}
```

Validação com Bean Validation (`@NotNull`, `@Positive`, `@DecimalMin`, `@DecimalMax`, `@Size`), erros tratados pelo `GlobalExceptionHandler`.

### 6.6 Frontend do módulo

Tipos: `dashboard/src/types/finance.ts`
Serviço: `dashboard/src/services/FinanceService.ts`

Página: `dashboard/src/pages/finance/FinancePage.tsx` com abas internas controladas por estado/URL:

| Aba | Componente | Conteúdo |
|-----|------------|----------|
| Financeiro | `FinanceOverviewTab.tsx` | Cards Hoje/Mês/Período, filtro 7/30/90, gráfico VGV × despesas, lista de vendas e despesas |
| Estoque | `StockTab.tsx` | Variantes do site (saldo real, leitura + ajuste) e itens avulsos |
| Precificação | `PricingTab.tsx` | Fichas por produto e simulador de preço sugerido |
| Insumos | `SuppliesTab.tsx` | CRUD de insumos com custo unitário |

Formulários e componentes:

- `SaleModal.tsx`: busca de produto do catálogo (debounce), preenchimento automático de foto, título, variante, preço e promoção; campos editáveis; origem; margem; prévia do lucro; data; quantidade; opção "baixar estoque".
- `ExpenseModal.tsx`: data, motivo, origem, valor, observação.
- `StockItemModal.tsx`, `StockMovementModal.tsx`, `SupplyModal.tsx`, `RecipeEditor.tsx`, `SuggestedPriceCard.tsx`.

Rota em `dashboard/src/App.tsx`: `/financeiro`.
Menu em `dashboard/src/components/layout/DashboardLayout.tsx`: novo grupo **Financeiro** (ícones `Wallet`/`BarChart3`), com item **Financeiro**.

Regras de UI:

1. Mobile: cartões e tabela só no desktop; formulários em coluna única; campos com fonte ≥ 16px; alvos ≥ 44px.
2. Estados de carregando (skeleton), sucesso (toast), erro (mensagem específica com "tentar novamente") e vazio (com ação).
3. Valores monetários em `Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' })`; percentuais com 1 casa.
4. Nenhuma chamada HTTP fora de `services/`; nenhum `any`/`@ts-ignore`.

### 6.7 Resumo do painel

Em `dashboard/src/pages/dashboard/DashboardHome.tsx`:

- Adicionar bloco **Financeiro** consumindo `/admin/finance/summary` com o mesmo filtro 7/30/90 já existente.
- Cards: VGV total (site + manual), resultado, despesas, margem média.
- Comparativo com o período anterior (variação percentual).
- Gráfico de VGV diário separando site e manual, com despesas sobrepostas.
- Top origens e top produtos.
- Manter as métricas atuais do site; não duplicar cálculo.
- Alerta visual para produto com margem negativa e para despesas acima da média do período.

Referências usadas para o desenho: margem de contribuição, custo real da operação e lucratividade por canal ([guia de KPIs de e-commerce](https://ticilio.com/en/blog/ecommerce-kpis-and-metrics), [KPIs financeiros](https://dallascpa.net/blog/is-your-business-really-profitable-5-key-financial-metrics-every-owner-should-know)).

### 6.8 Testes obrigatórios

Backend (DDT):

| Cenário | Expectativa |
|---------|-------------|
| VGV 100, margem 0,5 | Lucro 50,00 |
| Margem 0 | Lucro 0,00 |
| Margem 1 | Lucro 100,00 |
| VGV 33,335 e margem 1 | Lucro 33,34 (HALF_UP) |
| Margem -0,1 ou 1,1 | 400 |
| Quantidade 0 ou negativa | 400 |
| Valor negativo | 400 |
| Data futura | 400 |
| Venda com variante e estoque insuficiente | 409 |
| Venda com `affectsStock=false` | Sem movimento de estoque |
| Exclusão de venda com baixa | Devolve estoque |
| Resumo com pedidos site + manuais | VGV total = soma; canais separados |
| Virada de dia 23:59:59 (SP) | Pertence ao dia correto |
| Virada de mês | Pertence ao mês correto |
| Períodos 7/30/90 | Limites corretos |
| Usuário não ADMIN | 403 |
| Origem em uso | 409 ao excluir |

Frontend:

- Abas navegam sem recarregar a página.
- Cards e gráfico renderizam com dados e com zeros.
- Formulário de venda preenche automático ao escolher produto do site.
- Produto externo aceita salvamento sem foto e exibe `default.webp`.
- Erro de API e estado vazio cobertos.
- Filtro 7/30/90 refaz a consulta.

### 6.9 Critério de aceite

- Registrar venda manual com e sem produto do site.
- VGV e resultado de hoje e do mês corretos, incluindo site.
- Filtros 7/30/90 funcionando.
- Resumo alimentado pela mesma fonte.
- Estoque baixado apenas quando aplicável.

---

## 7. Frente 4 — Estoque, Precificação e Insumos

### 7.1 Migrations adicionais (podem entrar em `V18`)

#### `supplies` (insumos)

| Coluna | Tipo |
|--------|------|
| id | UUID PK |
| name | VARCHAR(120) NOT NULL, UNIQUE |
| package_quantity | NUMERIC(12,3) NOT NULL, CHECK > 0 |
| unit | VARCHAR(20) NOT NULL |
| package_price | NUMERIC(12,2) NOT NULL, CHECK >= 0 |
| active | BOOLEAN NOT NULL DEFAULT true |
| created_at / updated_at | TIMESTAMPTZ |

#### `pricing_recipes` e `pricing_recipe_items`

`pricing_recipes`: id, name, product_variant_id (nullable), margin_percent, labor_cost, fixed_cost, packaging_cost, site_cost, tax_percent, platform_fee_percent, loss_percent, notes, timestamps.

`pricing_recipe_items`: id, recipe_id FK, supply_id FK, quantity NUMERIC(12,3) > 0.

#### `stock_items` e `stock_movements` (itens avulsos)

`stock_items`: id, name, unit, quantity, minimum_quantity, timestamps.

`stock_movements`: id, stock_item_id FK, movement_type (IN/OUT/ADJUST), quantity, reason, reference_id, created_by, created_at.

### 7.2 Regras

1. **Estoque do catálogo:** saldo lido de `InventoryService.getStock(variantId)`; ajuste rápido usa `POST /api/inventory/{variantId}` já existente.
2. **Itens avulsos:** CRUD + movimentos; saldo calculado ou mantido com atualização transacional.
3. **Custo unitário do insumo** = `package_price ÷ package_quantity`.
4. **Custo da ficha** = soma de `quantidade usada × custo unitário`.
5. **Preço sugerido** = `(custo da ficha + mão de obra + custos fixos + embalagem + site) ÷ (1 − (margem + impostos + taxa + perda))`.
   - Denominador ≤ 0 → erro de validação com mensagem clara.
   - Arredondamento `HALF_UP`, 2 casas.
6. Exibir a composição do custo (insumos, mão de obra, fixos, embalagem, site e percentuais).

### 7.3 Testes obrigatórios

- Custo unitário por medida (grama, ml, unidade).
- Preço sugerido igual ao valor da planilha para as fichas existentes (SABONETE 21,75; VELAS RITUALÍSTICAS 22,72; VELAS AROMÁTICAS 36,73; ESCALDA-PÉ 24,76 — conferir arredondamento).
- Denominador inválido → 400.
- Item avulso: entrada, saída, ajuste e saldo.
- Ajuste rápido de variante refletido na listagem.

### 7.4 Critério de aceite

- Abas Estoque, Precificação e Insumos funcionais.
- Preço sugerido reproduz a planilha.
- Sem duplicidade entre estoque do catálogo e itens avulsos.

---

## 8. Documentação Obrigatória

Criar/atualizar na mesma entrega:

- `docs/spec/finance.md` (novo) — visão global, fluxo, endpoints, regras, KPIs.
- `docs/spec/inventory-stock.md` — vínculo com vendas manuais e itens avulsos.
- `docs/spec/analytics.md` — bloco financeiro do Resumo.
- `docs/spec/admin-rbac.md` — ordenação e filtros da auditoria.
- `backend/docs/finance.md`, `dashboard/docs/finance.md`.
- `docs/MASTER_INDEX.md`, `docs/MAP_BACKEND.md`, `docs/MAP_DASHBOARD.md`, `docs/MAP_SCHEMA.md`.
- `docs/MEMORIA.md` — decisões (margem como fração, site via pedidos pagos, estoque híbrido, página de variantes).

---

## 9. Riscos e Mitigações

| Risco | Mitigação |
|-------|-----------|
| Duas verdades para estoque | Produto do catálogo sempre usa a variante real; itens avulsos são entidades separadas |
| Divergência entre planilha e sistema | Testes DDT com os valores da planilha como oráculo |
| "Lucro" confundir com lucro contábil | Nomear "Lucro estimado" e explicar a margem na UI |
| Venda site sem data de pagamento | Documentar que o corte usa `createdAt` até existir campo próprio |
| Ordenação quebrar paginação | Ordenar no backend, não no cliente |
| Modal de variantes com dois fluxos | Remover o modal do fluxo; uma única página para edição |
| Merge pendente | Etapa 0 bloqueante com backup `backup/dev-pre-sync-20261202` |

---

## 10. Fora de Escopo

- Importação automática da planilha `.xlsx` (avaliar depois do núcleo).
- Dados pessoais de cliente nas vendas manuais.
- Emissão fiscal, conciliação de cartão e baixa bancária.
- Alteração de testes existentes sem autorização.
- Push da `dev` para o remoto.

---

## 11. Autorizações Necessárias

1. Remoção do uso do `ProductVariantsModal` (não há teste atual referenciando o componente; confirmar antes de apagar o arquivo).
2. Se algum teste existente precisar mudar por causa da ordenação da auditoria ou da página de variantes, **pedir autorização antes de alterar**.

---

## 12. Ordem de Execução e Commits

| # | Entrega | Commits esperados |
|---|---------|-------------------|
| 0 | Merge pendente | `chore: conclude pending origin/dev merge` |
| 1 | Auditoria | backend (ordenação + filtros) e frontend (ordem + testes) |
| 2 | Variantes mobile | página/rotas, componentes, lista mobile, testes |
| 3 | Financeiro núcleo | migrations, domínio, endpoints, testes, tela e Resumo |
| 4 | Estoque/Precificação/Insumos | migrations, domínio, endpoints, telas, testes |
| 5 | Documentação | specs, mapas, memória |

Cada commit deve ser atômico e passar `typecheck`/`lint`/testes impactados antes do próximo.

---

## 13. Comandos de Validação

```bash
# Backend
cd backend
mvn clean compile
mvn test

# Dashboard
cd dashboard
npm run typecheck
npm run lint
npx jest --runInBand

# Store (impacto indireto do merge)
cd store
npm run typecheck
npm run lint

# Validação final
bash scripts/pre-push.sh
```

---

## 14. Checklist de Aceite Final

- [x] Merge pendente concluído, sem push.
- [x] Auditoria ordenada do mais recente para o mais antigo, com filtros de recurso e usuário.
- [x] Variantes editáveis no celular sem rolagem horizontal.
- [x] Venda manual registrada com produto do site e produto externo.
- [x] Despesas registradas e refletidas no resultado.
- [x] VGV e resultado de hoje, do mês e de 7/30/90 dias corretos.
- [x] Site somado ao VGV com quebra por canal.
- [x] Resumo alimentado pela mesma fonte financeira.
- [x] Abas Estoque, Precificação e Insumos com paridade com a planilha.
- [x] RBAC ADMIN validado em todos os endpoints.
- [x] Auditoria de ações financeiras registrada.
- [x] Specs, mapas e memória atualizados.
- [x] Typecheck, lint, testes e pre-push verdes.

---

## 15. Aprovação

Aprovada pelo usuário em 2026-12-02. Execução concluída em 2026-12-03 com as quatro frentes entregues,
`pre-push.sh` verde (Backend, Store e Dashboard) e validação final sem push da `dev`.
