# 💳 Checkout & Payment - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Checkout & Payment** é o coração do funil de conversão, responsável por orquestrar a criação de pedidos e o processamento de pagamentos via Mercado Pago. Suporta múltiplos métodos de pagamento (PIX, cartão de crédito, cartão salvo) e integração com cupons de desconto.

### Problemas Resolvidos

- Processo de checkout fragmentado (pedido separado do pagamento)
- Dificuldade em rastrear transações
- Falta de suporte a pagamentos recorrentes
- Segurança insuficiente em processamentos de cartão

### Objetivos

1. Unificar criação de pedido + pagamento em um único endpoint
2. Suportar múltiplos métodos de pagamento (PIX, crédito, débido)
3. Gerenciar cartões salvos para compras futuras
4. Integrar cupons de desconto automaticamente
5. Processar webhooks de confirmação de pagamento
6. Emitir notas fiscais automaticamente pós-pagamento

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant F as Frontend (Loja)
    participant D as Dashboard Admin
    participant B as Backend API
    participant MP as Mercado Pago
    participant DB as Banco de Dados

    Note over F, B: Fluxo 1: Início Checkout
    F->>B: POST /api/checkout
    B->>DB: Valida estoque + cupom
    B->>DB: Cria Order (PENDING)
    B->>MP: Cria pagamento PIX/Card
    B-->>F: CheckoutResponse + paymentUrl/qrCode

    Note over F, MP: Fluxo 2: Pagamento
    F->>MP: Cliente paga (redirect ou QR)
    MP-->>F: Confirmação visual

    Note over MP, B: Fluxo 3: Webhook
    MP->>B: POST /api/webhooks/mercadopago
    B->>DB: Atualiza Order (PAID)
    B->>DB: Atualiza Comissão (se affiliate)
    B->>DB: Emite NF (se fiscal ativo)
    B-->>MP: 200 OK

    Note over F, B: Fluxo 4: Confirmação
    F->>B: GET /api/orders/{id}
    B-->>F: OrderResponse (PAID)

    Note over D, B: Fluxo 5: Gestão Admin
    D->>B: GET /api/admin/payments
    B-->>D: Lista de transações
    D->>B: POST /api/admin/payments/{id}/refund
    B->>MP: Estorna pagamento
    B->>DB: Atualiza Order (REFUNDED)
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | CheckoutService, PaymentService, OrderService, MercadoPago integration |
| **frontend (loja)** | Página de checkout, formulário de pagamento, confirmação |
| **dashboard-admin** | Gestão de pedidos, estorno, visualização de transações |

## APIs REST

### Checkout (`/api/checkout`) - RBAC: CUSTOMER, ADMIN, EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/checkout` | Processar checkout unificado |

### Order (`/api/orders`) - RBAC: CUSTOMER (own), ADMIN (all)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/orders` | Criar pedido |
| GET | `/api/orders` | Listar pedidos (Admin) |
| GET | `/api/orders/me` | Meus pedidos |
| GET | `/api/orders/{id}` | Detalhes do pedido |
| PATCH | `/api/orders/{id}/status` | Atualizar status |
| POST | `/api/orders/{id}/reverse-logistics` | Logística reversa |

### Payment Admin (`/api/admin/payments`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/payments` | Listar transações |
| GET | `/api/admin/payments/{id}` | Detalhes da transação |
| POST | `/api/admin/payments/{id}/refund` | Estornar pagamento |
| POST | `/api/admin/payments/{id}/capture` | Capturar pagamento |

### Customer Card (`/api/cards`) - RBAC: CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/cards` | Listar cartões salvos |
| POST | `/api/cards` | Salvar cartão |
| DELETE | `/api/cards/{id}` | Remover cartão |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `CheckoutService` | Orquestra checkout completo (validação, pedido, pagamento) |
| `PaymentService` | Integração com Mercado Pago (criar, estornar, buscar) |
| `OrderService` | Gestão do ciclo de vida do pedido |
| `MercadoPagoCustomerClient` | Cliente HTTP para API Mercado Pago |
| `MercadoPagoSecurityService` | Validação HMAC de webhooks |

## Regras de Negócio

### 1. Fluxo de Checkout

1. Validação de estoque (cada item)
2. Aplicação de cupom (se informado)
3. Cálculo de desconto
4. Criação do pedido (status: PENDING)
5. Processamento de pagamento
6. Retorno com QR Code (PIX) ou redirect URL (card)

### 2. Status do Pedido

```
PENDING → PAID (pagamento aprovado)
        → CANCELED (cancelado pelo cliente)
        → SHIPPED (enviado)
        → DELIVERED (entgue)
```

### 3. Status do Pagamento

| Status | Descrição |
|--------|-----------|
| `pending` | Aguardando pagamento (PIX) |
| `approved` | Pagamento aprovado |
| `in_process` | Em processamento |
| `rejected` | Recusado |
| `refunded` | Estornado |

### 4. Cupons e Descontos

- Apenas um cupom por pedido
- Cupons de creator (affiliate) não são cumulativos com outros cupons
- Desconto calculado sobre valor dos produtos (frete não incluído)

### 5. Estoque

- Estoque decrementado apenas após pagamento aprovado
- Webhook de pagamento é a fonte da verdade para decremento
- Caso payment-approved não seja recebido, job de reconciliation ajusta

## Segurança

- **HMAC Validation**: Webhooks Mercado Pago validados via X-Signature
- **Tokenização**: Cartões nunca armazenados diretamente (token MP)
- **HTTPS Only**: Todas as transações em ambiente seguro
- **PCI Compliance**: Dados de cartão processados diretamente pelo MP

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MERCADO_PAGO_ACCESS_TOKEN` | Token de acesso MP | Sim |
| `MERCADO_PAGO_PUBLIC_KEY` | Chave pública MP | Sim |
| `MERCADO_PAGO_WEBHOOK_SECRET` | Secret para validar webhook | Sim |
| `JWT_SECRET` | Secret para assinatura JWT | Sim |

## Testes DDT

### Cenários de Sucesso
- [CF] Checkout PIX com dados válidos
- [CF] Checkout cartão com parcelamento
- [CF] Checkout com cupom affiliate válido
- [CF] Checkout com cartão salvo

### Cenários de Falha
- [FE] Estoque insuficiente
- [FE] Cupom expirado ou inválido
- [FE] Pagamento recusado
- [SI] Tentativa de injeção de preço negativo
- [SA] Usuário tenta acessar pedido de outro

---

## Bloco para MASTER_INDEX.md

```markdown
### 💳 Checkout & Payment
- **Arquivo:** `docs/spec/checkout-payment.md`
- **Domínio:** Sales / Payment
- **Descrição:** Checkout unificado, processamento de pagamentos (PIX, cartão), gestão de cartões salvos
```
