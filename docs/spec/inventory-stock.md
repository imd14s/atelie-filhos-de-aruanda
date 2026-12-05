# 📦 Inventory & Stock - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Inventory & Stock** gerencia o estoque de produtos por variante, incluindo consulta de saldo, ajustes manuais, movimentação e alertas de estoque baixo. Integra-se com o fluxo de pedidos para decremento automático no momento da criação do pedido (status PENDING).

### Problemas Resolvidos

- Falta de visibilidade sobre níveis de estoque por variante
- Dificuldade em rastrear movimentos de estoque (entrada, saída, ajuste)
- Sem alertas para estoque baixo
- Descontrole entre estoque físico e sistema
- Sem histórico de movimentações

### Objetivos

1. Consultar saldo de estoque por variante
2. Registrar movimentos (IN, OUT, ADJUST)
3. Rastrear histórico completo de movimentações
4. Configurar alertas de estoque baixo com notificação staff
5. Decrementar estoque automaticamente em pedidos pagos

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant O as OrderService
    participant I as InventoryService
    participant A as Admin Dashboard
    participant DB as Banco de Dados
    participant N as StaffNotification

    Note over O, I: Fluxo 1: Pedido Criado (PENDING)
    O->>I: decrementStock(orderId)
    I->>DB: Cria movimento OUT
    I->>DB: Decrementa variant.stock

    Note over O, I: Fluxo 1b: Pedido Cancelado
    O->>I: restoreStock(orderId)
    I->>DB: Cria movimento IN
    I->>DB: Incrementa variant.stock

    Note over A, I: Fluxo 2: Ajuste Manual
    A->>I: POST /api/inventory/{variantId}
    I->>DB: Cria movimento ADJUST
    I->>DB: Atualiza variant.stock
    I-->>A: StockResponse

    Note over A, I: Fluxo 3: Consulta
    A->>I: GET /api/inventory/{variantId}
    I-->>A: Saldo + histórico

    Note over A, I: Fluxo 4: Alertas
    A->>I: GET /api/admin/stock-alerts/config
    I-->>A: Configuração atual
    A->>I: PUT /api/admin/stock-alerts/config
    I->>DB: Salva threshold/intervalo
    A->>I: POST /api/admin/stock-alerts/test
    I->>N: Dispara notificação teste
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | InventoryService, StockAlertService, StockAlertJob |
| **dashboard (admin)** | Consulta de estoque, ajustes, configuração de alertas |

## APIs REST

### Inventory (`/api/inventory/{variantId}`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/inventory/{variantId}` | Consultar saldo e movimentos da variante |
| POST | `/api/inventory/{variantId}` | Registrar movimento (ajuste manual) |

### Stock Alerts (`/api/admin/stock-alerts`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/stock-alerts/config` | Ver configuração de alertas |
| PUT | `/api/admin/stock-alerts/config` | Atualizar configuração |
| POST | `/api/admin/stock-alerts/test` | Testar alerta (notificação staff) |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `InventoryService` | Gestão de saldo e movimentos de estoque |
| `StockAlertService` | Configuração e disparo de alertas |
| `StockAlertJob` | Job agendado para verificar níveis de estoque |

## Regras de Negócio

### 1. Tipos de Movimento

| Tipo | Descrição | Impacto no Saldo |
|------|-----------|-------------------|
| `IN` | Entrada de mercadoria | + |
| `OUT` | Saída (pedido) | - |
| `ADJUST` | Ajuste manual (inventário) | +/- |

> Para variantes do catálogo o banco aceita apenas `IN`, `OUT` e `RESERVED` em
> `inventory_movements.movement_type`; ajustes manuais são gravados como `IN` ou `OUT`
> com a diferença, motivo "Ajuste manual de estoque".

### 1.1 Fonte de verdade do saldo (variantes do catálogo)

- O saldo é **`product_variants.stock`** — o mesmo número exibido no painel, na loja, no
  modal de venda manual e usado na validação do checkout.
- A **baixa** (`InventoryPersistenceGateway.decrementStockWithValidation`, usada por pedidos
  da loja e vendas manuais) trava a linha da variante (`findByIdWithLock`, `FOR UPDATE`) e
  valida contra `product_variants.stock`. A soma de `inventory_movements` **não** decide se
  há saldo; é histórico/auditoria.
- **Toda alteração de saldo gera movimento** para o histórico bater com o saldo:
  - Adicionar variante com estoque inicial (`POST /api/products/{id}/variants`) → `IN` do inicial.
  - Edição da variante (`PATCH /api/products/{id}/variants/{variantId}` com `stock`) → `IN`/`OUT` da diferença.
  - Edição do produto (`PATCH`/`PUT /api/products/{id}` com `variants[].stock`) → grava o
    novo saldo uma única vez e registra `IN`/`OUT` da diferença
    (`InventoryService.recordStockAdjustment`).
- Migration `V20__reconcile_variant_stock_movements` inseriu um movimento
  "Reconciliação de saldo" para cada variante cujo histórico divergia do saldo, sem alterar o saldo.
- Teste de referência: `VariantStockSourceOfTruthIntegrationTest`.

### 2. Fluxo de Pedido

- Estoque **decrementado no momento da criação do pedido** (status PENDING) — `OrderService.createOrder()`
- Estoque **restaurado** quando o pedido é cancelado (webhook `rejected`/`cancelled` ou admin cancela)
- Não há job de reconciliation — o fluxo é inteiramente orientado a eventos (webhook)
- O cancelamento usa `MovementType.IN` para reverter o estoque

### 3. Alertas de Estoque

- Threshold configurável (global ou por variante)
- Notificação enviada para staff via StaffNotificationService
- Job scheduler executa em intervalo configurável
- Teste manual via POST /api/admin/stock-alerts/test

### 4. Rastreabilidade

Todo movimento registrado com:
- Timestamp
- Tipo (IN/OUT/ADJUST)
- Quantidade
- Reason (opcional)
- ReferenceId (ID do pedido, NF, etc.)

## Request / Response Examples

### POST /api/inventory/{variantId}
```json
{
  "type": "ADJUST",
  "quantity": 10,
  "reason": "Inventário inicial",
  "referenceId": "INV-001"
}
```

### GET /api/inventory/{variantId}
```json
{
  "variantId": "uuid-variant",
  "stock": 150,
  "movements": [
    {
      "type": "IN",
      "quantity": 50,
      "reason": "Compra fornecedor",
      "createdAt": "2026-04-01T10:00:00Z"
    }
  ]
}
```

## Frontend Components

### Dashboard Admin

- **StockDetailPage**: Consulta de saldo e histórico por variante
- **StockAdjustForm**: Formulário de ajuste manual (tipo, quantidade, motivo)
- **StockAlertConfigPage**: Configuração de alertas (threshold, intervalo)
- **StockAlertTest**: Botão para testar alerta

## Integração com o Financeiro

### Estoque híbrido

| Origem | Fonte de verdade | Onde é ajustado |
|--------|------------------|-----------------|
| Produto do catálogo | `product_variants.stock` + `inventory_movements` | `POST /api/inventory/{variantId}` |
| Item avulso (embalagem, tecido, material) | `stock_items` + `stock_movements` | CRUD `/api/admin/finance/stock-items` |

Não há duplicidade: itens avulsos são entidades separadas e nunca representam uma variante publicada na loja.

### Vendas manuais e baixa de estoque

- Venda manual vinculada a uma variante pode dar baixa no estoque (`affectsStock = true`).
- A baixa reutiliza o `InventoryService`, valida contra `product_variants.stock` (ver 1.1), registra movimento `OUT` e marca a venda com `stockApplied = true`.
- Edição que reduz a quantidade ou exclusão da venda devolve o saldo com movimento `IN`.
- Estoque insuficiente retorna **409** e a venda não é gravada.

### Itens avulsos — API

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/finance/stock-items` | Lista itens em ordem alfabética |
| POST | `/api/admin/finance/stock-items` | Cria item (saldo inicial gera movimento IN) |
| PUT | `/api/admin/finance/stock-items/{id}` | Edita nome, unidade e mínimo sem mexer no saldo |
| DELETE | `/api/admin/finance/stock-items/{id}` | Exclui item e histórico |
| POST | `/api/admin/finance/stock-items/{id}/movements` | Registra IN, OUT ou ADJUST |
| GET | `/api/admin/finance/stock-items/{id}/movements` | Histórico do mais recente para o mais antigo |

### Regras dos itens avulsos

- `IN`/`OUT` exigem quantidade > 0; `OUT` não pode deixar saldo negativo (**409**).
- `ADJUST` define o saldo alvo (não pode ser negativo) e é usado em inventário.
- `lowStock = quantity <= minimumQuantity`, usado nos cards da aba Estoque.
- Nome único (case-insensitive); toda escrita é auditada com `resource = FINANCE`.

## Security Considerations

- Todos os endpoints de inventory exigem role ADMIN
- EMPLOYEE pode ver produtos mas não ajustar estoque
- Movimentos são imutáveis após registro (apenas append)
- Logs de auditoria para ajustes manuais

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `STOCK_ALERT_THRESHOLD` | Threshold global de alerta (unidades) | Não |
| `STOCK_CHECK_INTERVAL` | Intervalo do job (minutos) | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📦 Inventory & Stock
- **Arquivo:** `docs/spec/inventory-stock.md`
- **Domínio:** Inventory
- **Descrição:** Gestão de estoque, movimentos (IN/OUT/ADJUST), ajustes, itens avulsos de produção e alertas de estoque baixo
```
