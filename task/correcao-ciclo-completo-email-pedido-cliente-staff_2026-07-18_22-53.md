# Correção: Ciclo Completo de Emails de Pedido (Cliente + Staff)

**Data de Criação:** 2026-07-18 22:53
**Agente:** OpenCode

## Objetivo

Garantir que todos os 7 eventos do ciclo de vida do pedido notifiquem **tanto o cliente quanto o staff**, e corrigir o bug arquitetural do `CommunicationService` que impedia a entrega assíncrona com retry.

## Arquivos a Modificar

1. `backend/.../application/service/marketing/CommunicationService.java`
2. `backend/.../application/service/order/OrderService.java`
3. `backend/.../domain/marketing/model/AutomationType.java`
4. `backend/.../domain/notification/model/StaffNotificationType.java`
5. `backend/.../application/service/notification/StaffNotificationService.java`
6. `backend/.../application/service/marketing/EmailTemplateRenderer.java`

## Especificação Técnica

### Bloco 1: CommunicationService — Event-Driven Push

Substituir `emailQueueGateway.save(email)` por `emailQueueService.save(email)` na linha 168 do `sendAutomation()`.

Isso publica `EmailCreatedEvent`, que o `EmailEventListener` captura com `@Async` + `@TransactionalEventListener(AFTER_COMMIT)`, permitindo:
- Envio assíncrono sem bloquear a request
- Retry programado (3 tentativas com backoff 5min/10min/15min)
- Processamento mesmo para MEDIUM/LOW priority

### Bloco 2: OrderService — Emails ao Cliente

Adicionar chamadas a `communicationService.sendAutomation()` nos seguintes pontos:

| Método | Linha (aprox) | AutomationType | Contexto |
|--------|---------------|----------------|----------|
| `createOrder()` | ~299 (após staff) | `ORDER_CONFIRM` | `customer_name`, `order_id`, `total_amount`, `order_items` |
| `processPaymentNotification()` rejected | ~330 | `PAYMENT_REJECTED` | `customer_name`, `order_id`, `status_message`, `checkout_link` |
| `markAsDelivered()` | ~475 | `ORDER_DELIVERED` | `customer_name`, `order_id`, `order_items` |
| `cancelOrder()` | ~538 (após staff) | `ORDER_CANCELLED` | `customer_name`, `order_id`, `reason`, `order_items` |

### Bloco 3: Novos Enums + Templates Staff

**StaffNotificationType.java** — adicionar:
- `ORDER_PAYMENT_CONFIRMED("Pagamento Confirmado")`
- `ORDER_SHIPPED("Pedido Enviado")`
- `ORDER_OUT_FOR_DELIVERY("Pedido Saiu para Entrega")`
- `ORDER_DELIVERED("Pedido Entregue")`

**AutomationType.java** — adicionar:
- `STAFF_ORDER_PAYMENT_CONFIRMED`
- `STAFF_ORDER_SHIPPED`
- `STAFF_ORDER_OUT_FOR_DELIVERY`
- `STAFF_ORDER_DELIVERED`

**StaffNotificationService.mapToAutomationType()** — mapear os 4 novos.

**EmailTemplateRenderer.java** — adicionar 4 métodos de corpo staff (seguindo padrão `staffOrderPlacedBody`) + cases no `renderBody()`.

**CommunicationService.getDefaultTemplate()** — adicionar 4 cases.

### Bloco 4: OrderService — Notificações Staff

Adicionar chamadas a `staffNotificationService.notifyStaff()`:

| Método | StaffNotificationType |
|--------|----------------------|
| `approveOrder()` | `ORDER_PAYMENT_CONFIRMED` |
| `markAsShipped()` | `ORDER_SHIPPED` |
| `markAsOutForDelivery()` | `ORDER_OUT_FOR_DELIVERY` |
| `markAsDelivered()` | `ORDER_DELIVERED` |

## Critérios de Aceitação

1. `./scripts/backend.sh` passa com zero erros
2. Todos os testes existentes continuam verdes
3. Todo evento de pedido notifica cliente + staff
4. Nenhum email de automação fica PENDING sem processamento (event-driven)
