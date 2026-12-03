# 💰 Backend — Módulo Financeiro, Estoque, Precificação e Insumos

## Objetivo Técnico

Expor os endpoints administrativos do controle financeiro, agregar VGV/lucro/despesas por período e manter estoque híbrido (variantes do catálogo + itens avulsos), insumos e fichas de precificação com paridade com a planilha `controle_de_estoque.xlsx`.

## Localização

```
backend/src/main/java/com/atelie/ecommerce/
├── api/admin/
│   ├── AdminFinanceController.java
│   ├── AdminStockItemController.java
│   ├── AdminPricingRecipeController.java
│   └── AdminSupplyController.java
├── application/
│   ├── dto/finance/
│   └── service/finance/
│       ├── FinanceService.java
│       ├── FinanceSummaryService.java
│       ├── StockItemService.java
│       ├── SupplyService.java
│       └── PricingService.java
├── domain/finance/
│   ├── gateway/
│   └── model/ (ManualSale, Expense, SalesOrigin, FinanceSettings,
│                FinanceSummary, Supply, PricingRecipe, PricingRecipeItem,
│                PricingCalculator, StockItem, StockMovement, StockMovementType)
└── infrastructure/persistence/finance/
backend/src/main/resources/db/migration/V17__create_finance_module.sql
backend/src/main/resources/db/migration/V18__create_stock_pricing_supplies.sql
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
| margin_percent / tax_percent / platform_fee_percent / loss_percent | NUMERIC(5,4) | 0 a 1 |
| labor_cost / fixed_cost / packaging_cost / site_cost | NUMERIC(12,2) | >= 0 |
| notes | VARCHAR(500) | opcional |

| Coluna (items) | Tipo | Restrição |
|----------------|------|-----------|
| recipe_id | UUID | FK `pricing_recipes`, ON DELETE CASCADE |
| supply_id | UUID | FK `supplies` |
| quantity | NUMERIC(12,3) | > 0 |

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
```

## Contrato de Interface (API)

| Método | Rota | Descrição | Status |
|--------|------|-----------|--------|
| GET | `/api/admin/finance/summary` | Resumo consolidado por período | 200 |
| GET/POST/PUT/DELETE | `/api/admin/finance/sales` | CRUD de vendas manuais | 200/201/204 |
| GET/POST/PUT/DELETE | `/api/admin/finance/expenses` | CRUD de despesas | 200/201/204 |
| GET/POST/PUT/DELETE | `/api/admin/finance/origins` | CRUD de origens | 200/201/204 |
| GET/PUT | `/api/admin/finance/settings` | Margem do site (fração) | 200 |
| GET/POST | `/api/admin/finance/stock-items` | Lista/cria itens avulsos | 200/201 |
| PUT/DELETE | `/api/admin/finance/stock-items/{id}` | Edita/exclui item | 200/204 |
| POST/GET | `/api/admin/finance/stock-items/{id}/movements` | Movimenta/histórico | 201/200 |
| GET/POST | `/api/admin/finance/recipes` | Lista/cria fichas | 200/201 |
| POST | `/api/admin/finance/recipes/simulate` | Simula ficha | 200 |
| PUT/DELETE | `/api/admin/finance/recipes/{id}` | Edita/exclui ficha | 200/204 |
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
  "siteCost": 0.8,
  "taxPercent": 0.06,
  "platformFeePercent": 0.04,
  "lossPercent": 0.02,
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
  "directCostsTotal": 17.02,
  "variableRateTotal": 0.62,
  "suggestedPrice": 44.79
}
```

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

- `PricingCalculationDDTTest` reproduz os oráculos da planilha (custo unitário e preço sugerido).
- `FinanceSummaryComparisonDDTTest` valida o comparativo com o período anterior e a margem do site.
- `StockAndPricingIntegrationTest` exercita insumos, fichas, itens avulsos, movimentações e o 400 de denominador inválido.
- `FinanceControllerIntegrationTest` valida o contrato financeiro e o bloqueio de roles inferiores.

### Falha

- Venda com estoque insuficiente retorna 409 e não altera o saldo.
- Insumo usado por ficha não pode ser excluído (409).
- Movimentação `OUT` maior que o saldo retorna 409 sem persistir a movimentação.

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
mvn test -Dtest="FinanceControllerIntegrationTest,FinanceSummaryComparisonDDTTest,PricingCalculationDDTTest,StockAndPricingIntegrationTest"
```
