# 💰 Backend — Módulo Financeiro, Estoque, Precificação, Canais de Venda e Insumos

## Objetivo Técnico

Expor os endpoints administrativos do controle financeiro, agregar VGV/lucro/despesas por período e manter estoque híbrido (variantes do catálogo + itens avulsos), insumos, fichas de precificação, taxas da empresa e canais de venda com paridade com a planilha `controle_de_estoque.xlsx`.

## Localização

```
backend/src/main/java/com/atelie/ecommerce/
├── api/admin/
│   ├── AdminFinanceController.java
│   ├── AdminStockItemController.java
│   ├── AdminPricingRecipeController.java
│   ├── AdminPricingSettingsController.java
│   ├── AdminSalesChannelController.java
│   └── AdminSupplyController.java
├── application/
│   ├── dto/finance/
│   └── service/finance/
│       ├── FinanceService.java
│       ├── FinanceSummaryService.java
│       ├── StockItemService.java
│       ├── SupplyService.java
│       ├── PricingService.java
│       ├── PricingSettingsService.java
│       └── SalesChannelService.java
├── domain/finance/
│   ├── gateway/
│   │   ├── PricingSettingsGateway.java
│   │   └── SalesChannelGateway.java
│   └── model/ (ManualSale, Expense, SalesOrigin, FinanceSettings,
│                FinanceSummary, Supply, PricingRecipe, PricingRecipeItem,
│                PricingCalculator, PricingSettings, SalesChannel,
│                SalesChannelFee, SalesChannelFeeType, ChannelPriceSuggestion,
│                StockItem, StockMovement, StockMovementType)
└── infrastructure/persistence/finance/
backend/src/main/resources/db/migration/V17__create_finance_module.sql
backend/src/main/resources/db/migration/V18__create_stock_pricing_supplies.sql
backend/src/main/resources/db/migration/V19__pricing_settings_sales_channels.sql
```

## Tecnologias e Bibliotecas

- Java 21 + Spring Boot (Web, Validation, Security, Data JPA).
- Bean Validation (`@Valid`, `@NotBlank`, `@PositiveOrZero`).
- PostgreSQL 15+ com `NUMERIC(12,2)` para dinheiro e `NUMERIC(12,3)` para quantidades.
- JUnit 5 + Mockito + Spring Boot Test para DDT e integração.

## Modelo de Dados (V18)

### `supplies`

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| id | UUID | PK | Identificador |
| name | VARCHAR(120) | UNIQUE, NOT NULL | Nome do insumo |
| package_quantity | NUMERIC(12,3) | > 0 | Quantidade da embalagem |
| unit | VARCHAR(20) | NOT NULL | GRAMA, ML, UNIDADE, LITRO, QUILOGRAMA, CENTIMETRO |
| package_price | NUMERIC(12,2) | >= 0 | Preço pago na embalagem |
| active | BOOLEAN | NOT NULL, default true | Disponível para fichas |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL | Auditoria temporal |

### `pricing_recipes` / `pricing_recipe_items`

| Coluna (recipes) | Tipo | Restrição |
|------------------|------|-----------|
| name | VARCHAR(160) | NOT NULL |
| product_variant_id | UUID | FK `product_variants`, ON DELETE SET NULL |
| margin_percent | NUMERIC(5,4) | 0 a 1 |
| labor_cost / fixed_cost / packaging_cost | NUMERIC(12,2) | >= 0 |
| notes | VARCHAR(500) | opcional |

> A V19 remove `site_cost`, `tax_percent`, `platform_fee_percent` e `loss_percent` da ficha: as taxas da empresa passaram para `pricing_settings` e as taxas por canal para `sales_channels`.

| Coluna (items) | Tipo | Restrição |
|----------------|------|-----------|
| recipe_id | UUID | FK `pricing_recipes`, ON DELETE CASCADE |
| supply_id | UUID | FK `supplies` |
| quantity | NUMERIC(12,3) | > 0 |

### `pricing_settings` (V19)

| Coluna | Tipo | Restrição | Descrição |
|--------|------|-----------|-----------|
| id | UUID | PK | Identificador |
| default_margin_percent | NUMERIC(5,4) | 0 a 1 | Margem padrão das novas fichas |
| tax_percent | NUMERIC(5,4) | 0 a 1 | Impostos (DAS) |
| site_cost | NUMERIC(12,2) | >= 0 | Custo fixo do site por venda |
| payment_fee_percent | NUMERIC(5,4) | 0 a 1 | Taxa de pagamento |
| loss_percent | NUMERIC(5,4) | 0 a 1 | Perda e devolução |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL | Auditoria temporal |

### `sales_channels` / `sales_channel_fees` (V19)

| Coluna (channels) | Tipo | Restrição | Descrição |
|-------------------|------|-----------|-----------|
| id | UUID | PK | Identificador |
| name | VARCHAR(120) | UNIQUE, NOT NULL | Nome do canal |
| active | BOOLEAN | NOT NULL, default true | Entra nas sugestões de preço |
| notes | VARCHAR(500) | opcional | Observações livres |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL | Auditoria temporal |

| Coluna (fees) | Tipo | Restrição | Descrição |
|---------------|------|-----------|-----------|
| id | UUID | PK | Identificador |
| channel_id | UUID | FK `sales_channels`, ON DELETE CASCADE | Canal dono da taxa |
| description | VARCHAR(160) | NOT NULL | Descrição da taxa |
| fee_type | VARCHAR(20) | PERCENT ou FIXED | Tipo da taxa |
| percent | NUMERIC(5,4) | 0 a 1 | Percentual quando `fee_type = PERCENT` |
| amount | NUMERIC(12,2) | >= 0 | Valor quando `fee_type = FIXED` |
| created_at / updated_at | TIMESTAMPTZ | NOT NULL | Auditoria temporal |

### `stock_items` / `stock_movements`

| Coluna (items) | Tipo | Restrição |
|----------------|------|-----------|
| name | VARCHAR(160) | UNIQUE, NOT NULL |
| unit | VARCHAR(20) | NOT NULL |
| quantity | NUMERIC(12,3) | >= 0 |
| minimum_quantity | NUMERIC(12,3) | >= 0 |

| Coluna (movements) | Tipo | Restrição |
|--------------------|------|-----------|
| stock_item_id | UUID | FK `stock_items`, ON DELETE CASCADE |
| movement_type | VARCHAR(20) | IN, OUT, ADJUST |
| quantity | NUMERIC(12,3) | — |
| reason | VARCHAR(200) | NOT NULL |
| reference_id | VARCHAR(100) | opcional |
| created_by | VARCHAR(64) | usuário autenticado |

### Esquema

```mermaid
erDiagram
    SUPPLIES ||--o{ PRICING_RECIPE_ITEMS : compoe
    PRICING_RECIPES ||--o{ PRICING_RECIPE_ITEMS : possui
    PRODUCT_VARIANTS |o--o{ PRICING_RECIPES : referencia
    STOCK_ITEMS ||--o{ STOCK_MOVEMENTS : historico
    SALES_CHANNELS ||--o{ SALES_CHANNEL_FEES : possui
```

## Contrato de Interface (API)

| Método | Rota | Descrição | Status |
|--------|------|-----------|--------|
| GET | `/api/admin/finance/summary` | Resumo consolidado por período | 200 |
| GET/POST/PUT/DELETE | `/api/admin/finance/sales` | CRUD de vendas manuais | 200/201/204 |
| GET/POST/PUT/DELETE | `/api/admin/finance/expenses` | CRUD de despesas | 200/201/204 |
| GET/POST/PUT/DELETE | `/api/admin/finance/origins` | CRUD de origens | 200/201/204 |
| GET/PUT | `/api/admin/finance/settings` | Legado: margem do site (não entra mais no lucro) | 200 |
| GET | `/api/admin/finance/product-costs?variantIds=` | Custo vigente + lucro/margem no preço atual (até 100) | 200 |
| GET | `/api/admin/finance/product-costs/missing` | Variantes ativas sem custo | 200 |
| GET | `/api/admin/finance/product-costs/{variantId}/history` | Histórico de custos | 200 |
| PUT | `/api/admin/finance/product-costs/{variantId}` | Define custo (`PRODUCTION`+ficha ou `RESALE`+compra); nova linha | 200/404/422 |
| GET/POST | `/api/admin/finance/stock-items` | Lista/cria itens avulsos | 200/201 |
| PUT/DELETE | `/api/admin/finance/stock-items/{id}` | Edita/exclui item | 200/204 |
| POST/GET | `/api/admin/finance/stock-items/{id}/movements` | Movimenta/histórico | 201/200 |
| GET/POST | `/api/admin/finance/recipes` | Lista/cria fichas | 200/201 |
| POST | `/api/admin/finance/recipes/simulate` | Simula ficha | 200 |
| PUT/DELETE | `/api/admin/finance/recipes/{id}` | Edita/exclui ficha | 200/204 |
| GET/PUT | `/api/admin/finance/pricing-settings` | Taxas fixas da empresa | 200 |
| GET/POST | `/api/admin/finance/sales-channels` | Lista/cria canais de venda | 200/201 |
| PUT/DELETE | `/api/admin/finance/sales-channels/{id}` | Edita/exclui canal | 200/204 |
| GET/POST | `/api/admin/finance/supplies` | Lista/cria insumos | 200/201 |
| PUT/DELETE | `/api/admin/finance/supplies/{id}` | Edita/exclui insumo | 200/204 |

### Regras de segurança

- `@PreAuthorize("hasRole('ADMIN')")` na classe de cada controller.
- Escritas recebem `@AuthenticationPrincipal UserPrincipal` e registram auditoria (`AuditResource.FINANCE`).
- DTOs `*Response` nunca expõem entidades JPA.

### Exemplo de simulação

```json
POST /api/admin/finance/recipes/simulate
{
  "name": "Sabonete de Lavanda",
  "marginPercent": 0.5,
  "laborCost": 3.5,
  "fixedCost": 1.2,
  "packagingCost": 2.0,
  "items": [
    { "supplyId": "uuid-supply", "quantity": 250 }
  ]
}
```

```json
200 OK
{
  "id": null,
  "name": "Sabonete de Lavanda",
  "suppliesCost": 9.52,
  "productionCostTotal": 16.22,
  "siteCost": 1.20,
  "variableRateTotal": 0.63,
  "suggestedPrice": 47.08,
  "profit": 23.54,
  "context": {
    "defaultMarginPercent": 0.50,
    "taxPercent": 0.05,
    "siteCost": 1.20,
    "paymentFeePercent": 0.05,
    "lossPercent": 0.03
  },
  "channelSuggestions": [
    {
      "channelId": "uuid-channel",
      "channelName": "Mercado Livre",
      "percentFees": 0.13,
      "fixedFees": 0.00,
      "suggestedPrice": 55.35,
      "netRevenue": 48.15,
      "effectiveMarginPercent": 0.4253,
      "profit": 23.54
    }
  ]
}
```

### Exemplo de venda manual com lucro real

```json
POST /api/admin/finance/sales
{ "saleDate": "2026-12-07", "quantity": 1, "productTitle": "Vela Menina", "unitPrice": 25.00,
  "originId": "uuid-feira", "unitCost": 7.21, "paymentMethod": "CASH", "affectsStock": false }
```

```json
201 Created
{ "grossValue": 25.00, "unitCost": 7.21, "paymentMethod": "CASH",
  "variableCosts": 2.00, "profit": 15.79, "realizedMargin": 0.6316,
  "marginPercent": null, "estimatedProfit": null }
```

> Lucro = receita − custo − custos variáveis (`SaleProfitCalculator`). A margem desejada da ficha só define o preço sugerido; a margem da venda é o resultado. Sem `unitCost` o lucro fica nulo ("custo não informado") e a venda sai do lucro do resumo.

> O preço base usa as taxas da empresa (`pricing_settings`). O preço de cada canal preserva o **mesmo lucro em reais** do site: o lucro entra no numerador e o denominador desconta apenas impostos, taxa de pagamento, perda e percentuais do canal (a margem não é cobrada duas vezes). Canais inativos não aparecem em `channelSuggestions`.

### Erros esperados

| Status | Quando |
|--------|--------|
| 400 | Preço sugerido com denominador ≤ 0 (`InvalidPricingException`) |
| 400 | Payload inválido (`MethodArgumentNotValidException` / JSON malformado) |
| 404 | Item, ficha, insumo, venda ou despesa inexistente |
| 409 | Nome duplicado, origem em uso ou saldo insuficiente |
| 422 | Regra de negócio genérica (`IllegalArgumentException`) |

## Garantia de Qualidade

### Sucesso

- `PricingCalculationDDTTest` reproduz os oráculos da planilha (custo unitário, custo de produção, preço base e lucro em reais).
- `ChannelPricingDDTTest` valida o preço por canal preservando o lucro (13%, 20% + R$ 1,50 e canal sem taxas), o valor recebido, o lucro preservado, a margem resultante e o denominador inválido.
- `FinanceSummaryComparisonDDTTest` valida o comparativo com o período anterior (lucro real).
- `SaleProfitCalculatorDDTTest`, `ManualSaleRealProfitDDTTest`, `ProductCostServiceDDTTest` e `FinanceSummaryRealProfitDDTTest` validam o lucro real, o custo dos produtos em histórico e o resumo com vendas sem custo.
- `AdminProductCostControllerIntegrationTest` valida os endpoints de custo, RBAC e o lucro do site ponta a ponta.
- `StockAndPricingIntegrationTest` exercita insumos, fichas, itens avulsos, movimentações, CRUD de canais, taxas da empresa, preço/lucro por canal, o 400 de denominador inválido e o RBAC.
- `FinanceControllerIntegrationTest` valida o contrato financeiro e o bloqueio de roles inferiores.

### Falha

- Venda com estoque insuficiente retorna 409 e não altera o saldo.
- Insumo usado por ficha não pode ser excluído (409).
- Movimentação `OUT` maior que o saldo retorna 409 sem persistir a movimentação.
- Nome de canal de venda duplicado retorna 409.
- Taxa percentual sem percentual (ou taxa fixa sem valor) retorna 400 com mensagem específica.

## Credenciais e Variáveis de Ambiente

| Chave | Descrição | Obrigatória |
|-------|-----------|-------------|
| `SPRING_DATASOURCE_URL` | URL do PostgreSQL | Sim |
| `SPRING_DATASOURCE_USERNAME` | Usuário do banco | Sim |
| `SPRING_DATASOURCE_PASSWORD` | Senha do banco | Sim |
| `JWT_SECRET` | Assinatura dos tokens do painel | Sim |

## Comandos

```bash
cd backend
mvn clean compile
mvn test -Dtest="FinanceControllerIntegrationTest,FinanceSummaryComparisonDDTTest,PricingCalculationDDTTest,ChannelPricingDDTTest,StockAndPricingIntegrationTest"
```
