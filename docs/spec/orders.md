# 📋 Order Management - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Order Management** gerencia o ciclo de vida completo dos pedidos: criação via checkout unificado, consulta pelo cliente e admin, atualização de status com RBAC, logística reversa, emissão de etiquetas e estorno (refund). O fluxo de status é unidirecional e cada transição possui regras de autorização.

### Problemas Resolvidos

- Pedidos criados manualmente sem integração com pagamento
- Dificuldade em rastrear status do pedido
- Cliente sem visibilidade do histórico de pedidos
- Admin sem ferramentas para gestão de status, refund e etiquetas
- Transições de status não validadas (ex: pular etapa)
- Estoque decrementado antes da confirmação do pagamento

### Objetivos

1. Criação de pedido via checkout unificado (POST /api/checkout)
2. Listagem de pedidos (admin) e históricos (cliente)
3. Transições de status unidirecionais com RBAC
4. Logística reversa e geração de etiquetas
5. Estorno via admin (refund)
6. Consulta de pagamentos pelo admin
7. Autorização por ownership (@orderAuthorizer.canAccess)
8. Estoque decrementado no checkout (PENDING), restaurado no cancelamento

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant C as Cliente (Store)
    participant A as Admin (Dashboard)
    participant B as Backend API
    participant MP as Mercado Pago
    participant DB as Banco de Dados

    Note over C, B: Fluxo 1: Criação (Checkout)
    C->>B: POST /api/checkout
    B->>DB: Valida estoque + cupom
    B->>DB: Decrementa estoque (PENDING)
    B->>DB: Cria Order (PENDING)
    B->>MP: Cria pagamento (PIX com 15min)
    B-->>C: CheckoutResponse (orderId, paymentInfo, date_of_expiration)

    Note over MP, B: Fluxo 2: Webhook Pagamento
    MP->>B: POST /api/webhooks/mercadopago (approved)
    B->>B: Valida HMAC
    B->>DB: Order → PAID

    Note over MP, B: Fluxo 2b: Webhook Rejeitado
    MP->>B: POST /api/webhooks/mercadopago (rejected/cancelled)
    B->>B: Valida HMAC
    B->>DB: Order → CANCELED
    B->>DB: Restaura estoque (IN)

    Note over C, B: Fluxo 3: Meus Pedidos
    C->>B: GET /api/orders/me
    B-->>C: Lista de pedidos do usuário
    C->>B: GET /api/orders/{id}
    B->>B: @orderAuthorizer.canAccess
    B-->>C: OrderDetailResponse

    Note over A, B: Fluxo 4: Admin
    A->>B: GET /api/admin/orders
    B-->>A: Lista paginada de pedidos

    Note over A, B: Fluxo 5: Status (Admin)
    A->>B: PATCH /api/orders/{id}/status
    B->>B: Valida transição + RBAC
    B->>DB: Atualiza status
    B-->>A: OrderResponse

    Note over A, B: Fluxo 7: Refund (Admin)
    A->>B: POST /api/admin/orders/{id}/refunds
    B->>MP: Estorna pagamento
    B->>DB: Order → REFUNDED
    B-->>A: RefundResponse

    Note over A, B: Fluxo 8: Etiquetas
    A->>B: POST /api/admin/orders/{id}/labels
    B->>B: Gera etiqueta via provedor
    B-->>A: Label URL

    Note over A, B: Fluxo 9: Logística Reversa
    A->>B: POST /api/orders/{id}/reverse-logistics
    B->>B: Cria label reversa
    B-->>A: ReverseLogisticsResponse
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | OrderService, CheckoutService, PaymentService, RefundService, LabelService, ReverseLogisticsService, OrderAuthorizer |
| **store (frontend)** | OrdersPage, OrderDetailPage, orderService.ts |
| **dashboard (admin)** | OrderDetailModal, OrdersList com actions (approve/ship/delivered/cancel/refund) |

## APIs REST

### Checkout (`/api/checkout`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/checkout` | Checkout unificado (cria pedido + inicia pagamento) |

### Orders (`/api/orders`) - Authenticated

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/orders` | Criar pedido (admin/API) | ADMIN |
| GET | `/api/orders` | Listar pedidos (todos) | ADMIN |
| GET | `/api/orders/me` | Meus pedidos (cliente) | CUSTOMER |
| GET | `/api/orders/{id}` | Detalhes do pedido | @orderAuthorizer.canAccess |
| PATCH | `/api/orders/{id}/status` | Atualizar status | @orderAuthorizer.canAccess |
| POST | `/api/orders/{id}/reverse-logistics` | Criar logística reversa | ADMIN |

### Admin Orders (`/api/admin/orders`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/orders` | Listar todos os pedidos (paginação) |
| POST | `/api/admin/orders/{id}/refunds` | Estornar pedido |
| POST | `/api/admin/orders/{id}/labels` | Gerar etiqueta de envio |

### Admin Payments (`/api/admin/payments`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/payments` | Listar transações de pagamento (paginação) |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `OrderService` | Ciclo de vida do pedido (criação, status, consulta) |
| `CheckoutService` | Orquestra checkout unificado (validação, payment, order) |
| `PaymentService` | Integração Mercado Pago (criar, buscar, estornar) |
| `RefundService` | Processo de estorno (reembolso) |
| `LabelService` | Geração de etiquetas de envio |
| `ReverseLogisticsService` | Logística reversa (criação de label reversa) |
| `OrderAuthorizer` | SpEL authorizer (@orderAuthorizer.canAccess) para ownership |

## Regras de Negócio

### 1. Status do Pedido

```
PENDING → PAID → SHIPPED → OUT_FOR_DELIVERY → DELIVERED
PENDING → CANCELED
PAID → CANCELED
PAID → REFUNDED (via admin)
```

| Status | Descrição | Quem pode definir |
|--------|-----------|-------------------|
| `PENDING` | Aguardando pagamento | Sistema (checkout) |
| `PAID` | Pagamento confirmado | Webhook / Admin |
| `SHIPPED` | Enviado | Admin |
| `OUT_FOR_DELIVERY` | Saiu para entrega | Admin |
| `DELIVERED` | Entregue | Admin |
| `CANCELED` | Cancelado | Admin (PENDING/PAID) |
| `REFUNDED` | Estornado | Admin (PAID) |

### 2. Regras de Transição

1. **Unidirecional**: não é possível voltar a status anterior
2. **DELIVERED não pode ser cancelado**
3. **CANCELED não pode ser pago**
4. Status críticos (PAID, REFUNDED) exigem role ADMIN
5. Status não-críticos (SHIPPED, OUT_FOR_DELIVERY, DELIVERED) podem ser alterados por EMPLOYEE
6. @orderAuthorizer.canAccess permite que dono do pedido ou ADMIN acessem

### 3. Estoque

1. Decrementado no checkout (status PENDING) — `OrderService.createOrder()`
2. Restaurado no cancelamento (webhook `rejected`/`cancelled` ou admin cancel) — usa `MovementType.IN`
3. Sem job de reconciliation — fluxo orientado a eventos (webhook)

### 4. Autorização (OrderAuthorizer)

- SpEL expression: `@orderAuthorizer.canAccess(#id, authentication)`
- Owner do pedido (quem criou) pode acessar GET /api/orders/{id}
- ADMIN pode acessar qualquer pedido
- Cliente só vê próprios pedidos (GET /api/orders/me)

### 5. Refund

1. Apenas ADMIN pode estornar
2. Pedido deve estar PAID
3. Estorno via Mercado Pago (reembolso ao cliente)
4. Status atualizado para REFUNDED após confirmação

### 6. Logística Reversa

1. Apenas ADMIN pode criar
2. Gera etiqueta reversa para coleta do produto
3. Integração com provedor de envio (Melhor Envio)

## Frontend Components

### Store (Frontend)

- **OrdersPage**: Histórico de pedidos do usuário (GET /api/orders/me)
- **OrderDetailPage**: Detalhes do pedido, status, tracking
- **orderService.ts**: getMyOrders, getOrderById, createOrder

### Dashboard Admin

- **OrdersList**: Lista de pedidos com busca/filtro por status, data, cliente, order ID
- **OrderDetailModal**: Modal com detalhes e ações (approve payment, mark shipped, mark delivered, cancel, refund)
- **PaymentsPage**: Transações de pagamento

## Security Considerations

- OrderAuthorizer valida ownership via SpEL
- Apenas ADMIN pode alterar status críticos (PAID, REFUNDED)
- Estorno via admin com validação de status
- Rate limiting em criação de pedidos
- Auditoria de todas as transições de status
- Webhook validado via HMAC

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MERCADO_PAGO_ACCESS_TOKEN` | Token acesso MP | Sim |
| `ORDER_CANCEL_WINDOW_HOURS` | Janela para cancelamento (horas) | Não |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Criar pedido via checkout | Carrículo válido | POST /api/checkout | 200 + OrderResponse |
| Cliente vê próprio pedido | Pedido existe | GET /api/orders/{id} (owner) | 200 + detalhes |
| Cliente vê pedido alheio | Pedido de outro | GET /api/orders/{id} (not owner) | 403 Forbidden |
| Transição inválida | Order DELIVERED | PATCH /api/orders/{id}/status → PAID | 400 Bad Request |
| Cancelar pedido PAID | Order PAID | PATCH /api/orders/{id}/status → CANCELED | 200 |
| Cancelar pedido DELIVERED | Order DELIVERED | PATCH /api/orders/{id}/status → CANCELED | 400 Bad Request |
| Refund sem role ADMIN | Role EMPLOYEE | POST /api/admin/orders/{id}/refunds | 403 Forbidden |
| Admin lista pedidos | Autenticado ADMIN | GET /api/admin/orders | 200 + lista paginada |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📋 Order Management
- **Arquivo:** `docs/spec/orders.md`
- **Domínio:** Sales / Orders
- **Descrição:** Ciclo de vida de pedidos, checkout unificado, transições de status com RBAC, refund, logística reversa e etiquetas
```
