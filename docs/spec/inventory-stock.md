# 📦 Inventory & Stock - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Inventory & Stock** é responsável pela gestão de estoque de produtos (variantes), incluindo consulta de saldo, ajustes manuais, movimentos de estoque e alertas de estoque baixo. Integra-se com o fluxo de pedidos para decremento automático.

### Problemas Resolvidos

- Falta de visibilidade sobre níveis de estoque
- Dificuldade em rastrear movimentos de estoque
- Sem alertas para estoque baixo
- Descontrole entre estoque físicas e sistema

### Objetivos

1. Consultar saldo de estoque por variante
2. Registrar movimentos (entrada, saída, ajuste)
3. Rastrear histórico de movimientos
4. Configurar alertas de estoque baixo
5. Integrar com pedidos para decremento automático

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant O as OrderService
    participant I as InventoryService
    participant A as Admin Dashboard
    participant DB as Banco de Dados

    Note over O, I: Fluxo 1: Pedido Pago
    O->>I: decrementStock(orderId)
    I->>DB: Cria movimento OUT
    I->>DB: Decrementa variant.stock

    Note over A, I: Fluxo 2: Ajuste Manual
    A->>I: POST /api/inventory/{variantId}
    I->>DB: Cria movimento ADJUST
    I->>DB: Atualiza variant.stock

    Note over A, I: Fluxo 3: Alerta
    I->>I: Job scheduler (verifica estoque)
    I->>DB: Busca variantes < threshold
    I->>A: Envia notificação Admin
```

## APIs REST

### Inventory (`/api/inventory`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/inventory/{variantId}` | Consultar saldo |
| POST | `/api/inventory/{variantId}` | Ajustar estoque |

### Stock Alerts (`/api/admin/stock-alerts`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/stock-alerts/config` | Ver configuração de alertas |
| PUT | `/api/admin/stock-alerts/config` | Atualizar configuração |
| POST | `/api/admin/stock-alerts/test` | Testar alerta |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `InventoryService` | Gestão de estoque e movimentos |
| `StockAlertService` | Alertas de estoque baixo |
| `StockAlertJob` | Job agendado para verificar níveis |

## Regras de Negócio

### 1. Tipos de Movimento

| Tipo | Descrição | Impacto no Saldo |
|------|-----------|-------------------|
| `IN` | Entrada de mercadoria | + |
| `OUT` | Saída (pedido) | - |
| `ADJUST` | Ajuste manual | +/- |

### 2. Fluxo de Pedido

- Estoque decrementado APENAS após pagamento aprovado
- Webhook de pagamento é a fonte da verdade
- Se webhook falha, job de reconciliation corrige

### 3. Alertas de Estoque

- Threshold configurável por variante ou global
- Notificação enviada para admins configurados
- Job scheduler executa a cada hora

### 4. Rastreabilidade

- Todo movimento registrado com:
  - Timestamp
  - Tipo (IN/OUT/ADJUST)
  - Quantidade
  - Reason (opcional)
  - ReferenceId (ID do pedido/NF)

## Request/Response Examples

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
  "stock": 150
}
```

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `STOCK_ALERT_THRESHOLD` | Threshold global de alerta | Não |
| `STOCK_CHECK_INTERVAL` | Intervalo do job (minutos) | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Consultar saldo existente
- [CF] Ajuste de entrada
- [CF] Ajuste de saída
- [CF] Configurar alertas

### Cenários de Falha
- [FE] Variante não encontrada
- [FE] Estoque negativo (não permitido)
- [SA] Usuário não-admin tenta acessar

---

## Bloco para MASTER_INDEX.md

```markdown
### 📦 Inventory & Stock
- **Arquivo:** `docs/spec/inventory-stock.md`
- **Domínio:** Inventory
- **Descrição:** Gestão de estoque, movimentos, ajustes e alertas de estoque baixo
```
