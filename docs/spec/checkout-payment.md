# 💳 Checkout & Payment - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Checkout & Payment** é o coração do funil de conversão, orquestrando a criação de pedidos e o processamento de pagamentos via Mercado Pago. Suporta PIX, cartão de crédito (com CardPaymentBrick), cartão salvo, cupons de desconto e integração com webhooks para confirmação assíncrona.

### Problemas Resolvidos

- Processo de checkout fragmentado (carrinho separado do pedido)
- Dificuldade em rastrear transações e status de pagamento
- Falta de suporte a múltiplos métodos de pagamento (PIX, crédito)
- Segurança insuficiente em processamento de cartão
- Sem gestão de cartões salvos para compras futuras

### Objetivos

1. Unificar carrinho, checkout e pagamento em fluxo coeso
2. Suportar PIX e cartão de crédito via Mercado Pago
3. Gerenciar cartões salvos por cliente
4. Validar e aplicar cupons de desconto
5. Processar webhooks de confirmação de pagamento
6. Emitir notas fiscais automaticamente pós-pagamento
7. Suportar estorno (refund) via admin

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant D as Dashboard Admin
    participant B as Backend API
    participant MP as Mercado Pago
    participant DB as Banco de Dados

    Note over S, B: Fluxo 1: Carrinho
    S->>B: GET /api/cart
    B-->>S: CartResponse (itens, total)
    S->>B: PUT /api/cart (sync)
    B->>DB: Atualiza carrinho do usuário

    Note over S, B: Fluxo 2: Checkout
    S->>B: POST /api/checkout
    B->>DB: Valida estoque + cupom
    B->>DB: Decrementa estoque (PENDING)
    B->>DB: Cria Order (PENDING)
    B->>MP: Cria pagamento PIX com date_of_expiration=15min
    B-->>S: CheckoutResponse (orderId, qrCode, date_of_expiration)

    Note over S, MP: Fluxo 3: Pagamento (PIX)
    S->>S: Inicia countdown timer (15min)
    S->>MP: Abre app do banco via QR Code
    MP-->>S: Confirmação assíncrona

    Note over MP, B: Fluxo 4: Webhook
    MP->>B: POST /api/webhooks/mercadopago
    B->>B: Valida HMAC X-Signature
    B->>DB: Atualiza Order (PAID)
    B->>DB: Emite NF (se fiscal ativo)
    B-->>MP: 200 OK

    Note over MP, B: Fluxo 4b: Webhook (Rejeitado)
    MP->>B: POST /api/webhooks/mercadopago (status=rejected/cancelled)
    B->>B: Valida HMAC
    B->>DB: Atualiza Order (CANCELED)
    B->>DB: Restaura estoque (IN)

    Note over S, B: Fluxo 5: Confirmação
    S->>B: GET /api/orders/me
    B-->>S: Lista de pedidos do usuário

    Note over D, B: Fluxo 6: Admin
    D->>B: GET /api/admin/orders
    B-->>D: Lista paginada de pedidos
    D->>B: POST /api/admin/orders/{id}/refunds
    B->>MP: Estorna pagamento
    B->>DB: Atualiza Order (REFUNDED)
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | CheckoutService, PaymentService, OrderService, CartService, MercadoPago integration |
| **store (frontend)** | Carrinho, formulário de checkout, CardPaymentBrick, cartões salvos |
| **dashboard (admin)** | Gestão de pedidos, estorno, etiquetas, visualização de transações |

## APIs REST

### Cart (`/api/cart`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/cart` | Obter carrinho do usuário logado |
| PUT | `/api/cart` | Sincronizar carrinho (itens, quantidades) |
| DELETE | `/api/cart` | Limpar carrinho |

### Checkout (`/api/checkout`) - Público (guest checkout)

O checkout é **público por design**: o visitante finaliza a compra sem criar conta,
identificado pelo e-mail informado no formulário. Quando esse e-mail pertence a uma
conta **ativa e verificada**, o pedido já nasce vinculado ao `user_id` da conta; caso
contrário, fica identificado apenas pelo `customer_email`.

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/checkout` | Processar checkout unificado (cria pedido + inicia pagamento) |

> O histórico continua protegido: `GET /api/orders/**` segue **autenticado**. Não há
> rota pública de consulta de pedido — o visitante acompanha a compra pelo e-mail.

### Public Coupons (`/api/catalog/coupons`) - Público / Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/catalog/coupons/me` | Cupons disponíveis para o usuário logado |
| GET | `/api/catalog/coupons/strip` | Faixa de cupons curada pelo admin |
| POST | `/api/catalog/coupons/validations` | Validar cupom (público: o visitante valida enviando o e-mail do checkout) |

> Cupons exclusivos/de afiliado continuam exigindo login. Cupons públicos valem para
> visitantes; o limite "1x por usuário" é contado por e-mail quando não há conta.

### Admin Orders (`/api/admin/orders`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/orders` | Listar todos os pedidos |
| POST | `/api/admin/orders/{id}/refunds` | Estornar pedido |
| POST | `/api/admin/orders/{id}/labels` | Gerar etiqueta de envio |

### Admin Payments (`/api/admin/payments`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/payments` | Listar transações de pagamento |

### Customer Cards (`/api/customer/cards`) - CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/customer/cards` | Listar cartões salvos |
| POST | `/api/customer/cards` | Salvar cartão (tokenized) |
| DELETE | `/api/customer/cards/{id}` | Remover cartão salvo |

### Public Config (`/api/config/public/mercado-pago`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/config/public/mercado-pago/public-key` | Chave pública MP |
| GET | `/api/config/public/mercado-pago/installments` | Configuração de parcelas |

## Regras de Negócio

### PIX - Tempo de Expiração

- O PIX gerado tem **15 minutos de validade** (`date_of_expiration` setado no Mercado Pago)
- O frontend exibe um **countdown timer** em tempo real no componente `PixPaymentDisplay.tsx`
- Quando o timer expira, a UI mostra "PIX Expirado" visualmente
- O backend é notificado via webhook Mercado Pago com status `rejected`/`cancelled` quando o PIX expira
- O pedido é cancelado e o **estoque é restaurado** automaticamente

### Campos do Response

O `PaymentInfo` retornado no `CheckoutResponse` inclui:

- `metadata.date_of_expiration` (ISO 8601): data/hora de expiração do PIX, usada pelo frontend para o countdown

### Webhook (`/api/webhooks/mercadopago`) - Público (HMAC validado)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/webhooks/mercadopago` | Receber notificação de pagamento |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `CartService` | Gestão do carrinho (CRUD, sync, validação) |
| `CheckoutService` | Orquestra checkout completo (validação, pedido, pagamento) |
| `PaymentService` | Integração Mercado Pago (criar, estornar, buscar) |
| `OrderService` | Gestão do ciclo de vida do pedido |
| `MercadoPagoCustomerClient` | Cliente HTTP para API Mercado Pago |
| `MercadoPagoSecurityService` | Validação HMAC de webhooks |
| `InvoiceService` | Emissão de NF automática pós-pagamento |

## Regras de Negócio

### 1. Fluxo de Checkout

1. Carrinho é sincronizado via PUT /api/cart
2. Checkout valida estoque de cada item
3. Cupom de desconto validado e aplicado (se informado)
4. Cálculo de frete via POST /api/shipping/quotes
5. Criação do pedido (status: PENDING)
6. Processamento de pagamento via Mercado Pago
7. Retorno com QR Code (PIX) ou paymentId (card)

### 2. Ciclo de Vida do Pedido

```
PENDING → PAID (pagamento aprovado)
        → CANCELED (cancelado pelo cliente)
PAID → SHIPPED (enviado)
     → REFUNDED (estornado)
SHIPPED → DELIVERED (entregue)
```

### 3. Status de Pagamento (Mercado Pago)

| Status | Descrição |
|--------|-----------|
| `pending` | Aguardando pagamento |
| `approved` | Pagamento aprovado |
| `in_process` | Em processamento |
| `rejected` | Recusado |
| `refunded` | Estornado |
| `cancelled` | Cancelado |

### 4. Cupons e Descontos

- Apenas um cupom por pedido
- Cupons de afiliado não são cumulativos com outros cupons
- Desconto calculado sobre valor dos produtos (frete não incluso)
- Cupom validado via POST /api/catalog/coupons/validations
- **Limite por usuário** (normalmente 1x): para contas, contado por `user_id`; para
  visitantes, contado por `customer_email` (a mesma pessoa com dois e-mails equivale a
  dois "usuários" — paridade aceita com duas contas)
- **Limite global** do cupom é o próprio limite cadastrado no cupom
- **Cupons exclusivos/de afiliado exigem login**; cupons públicos funcionam para visitantes
- O uso é registrado em `coupon_usages` na **aprovação** do pagamento e liberado no
  **cancelamento**; para visitantes o registro guarda `customer_email` com `user_id` nulo

### 5. Estoque

- Estoque decrementado no checkout (status PENDING) — `OrderService.createOrder()`
- Estoque restaurado no cancelamento (webhook `rejected`/`cancelled` ou admin cancel) — `MovementType.IN`
- Sem job de reconciliation — fluxo orientado a eventos (webhook)

### 6. Cartões Salvos

- Cartões são tokenizados via Mercado Pago (nunca armazenados raw)
- Associados ao customer_id do Mercado Pago
- Podem ser reutilizados em compras futuras

### 7. Guest Checkout (compra sem conta)

1. O visitante preenche contato (nome, e-mail, telefone, CPF/CNPJ) e endereço no checkout
2. O **desconto PIX vale para todos** — visitantes e logados
3. No checkout, se o e-mail informado pertence a uma conta **ativa e verificada**, o pedido
   é criado já vinculado ao `user_id` dessa conta; senão, `user_id` fica nulo
4. Ao **verificar o e-mail** (ou criar conta com o mesmo e-mail), os pedidos e usos de cupom
   feitos como visitante são **vinculados retroativamente** à conta
   (`linkGuestOrdersByEmail` / `linkGuestUsagesByEmail`) — prova de posse do e-mail (LGPD)
5. Duas compras guest com o mesmo e-mail são permitidas (não há unicidade em `customer_email`)

## Security Considerations

- **HMAC Validation**: Webhooks validados via X-Signature (anti-spoofing)
- **Tokenização**: Cartões nunca armazenados diretamente (apenas token MP)
- **PCI Compliance**: Dados de cartão processados diretamente pelo MP (via CardPaymentBrick)
- **HTTPS Only**: Todas as transações em ambiente seguro
- **Rate Limiting**: Endpoints de checkout e cartão protegidos
- **Checkout público (guest)**: `/api/checkout` e `POST /api/catalog/coupons/validations`
  são `permitAll` por design. As barreiras passam a ser validação/sanitização de entrada,
  limite de cupom por e-mail e ownership do histórico — `GET /api/orders/**` segue autenticado
  e **não existe rota pública de consulta de pedido**

## Frontend Components

### Store (Frontend)

- **CartPage**: Visualização e edição do carrinho
- **CheckoutPage**: Formulário completo de checkout (endereço, pagamento, cupom). Aceita
  **visitantes sem conta** (guest checkout): o CTA principal finaliza o pedido direto, o
  desconto PIX vale para todos e cupons públicos podem ser aplicados sem login; o login
  vira um atalho discreto ("Entrar / Cadastrar").
  - **Botão "Finalizar Pedido" sempre ativo** (só desabilita durante o `loading`): a ausência de
    campos obrigatórios não bloqueia o clique.
  - Ao clicar, uma **validação local** (`store/src/utils/checkoutValidation.ts` →
    `validateCheckoutForm`) espelha os campos exigidos pelo backend e, se algo faltar, exibe um
    **banner no topo** (`role="alert"`) com a lista de pendências e rolagem suave até ele.
  - **Erros 422 por campo**: quando o backend devolve `response.data.errors` (mapa campo→mensagem
    pt-BR), o frontend prioriza essas mensagens (`extractFieldErrors` /
    `getFriendlyPaymentError`) em vez do `detail` genérico em inglês
    ("One or more fields have invalid values").
- **CardPaymentBrick**: Componente Mercado Pago para cartão de crédito
- **PixPayment**: Exibição do QR Code PIX
- **SavedCardsSelector**: Seleção de cartão salvo
- **OrderConfirmation**: Tela de confirmação pós-pagamento
- **OrderHistory**: Histórico de pedidos do usuário
- **cartService**: get, save, add, remove, updateQuantity, clear, migrate
- **orderService**: createOrder, getMyOrders, getOrderById, cancelOrder, calculateShipping
- **cardService**: listCards, saveCard, deleteCard

### Dashboard Admin

- **OrdersListPage**: Lista de pedidos com filtros
- **OrderDetailPage**: Detalhes do pedido, ações (refund, label)
- **PaymentsPage**: Transações de pagamento

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MERCADO_PAGO_ACCESS_TOKEN` | Token de acesso MP | Sim |
| `MERCADO_PAGO_PUBLIC_KEY` | Chave pública MP | Sim |
| `MERCADO_PAGO_WEBHOOK_SECRET` | Secret para validar webhook | Sim |
| `JWT_SECRET` | Secret para assinatura JWT | Sim |

---

## Bloco para MASTER_INDEX.md

```markdown
### 💳 Checkout & Payment
- **Arquivo:** `docs/spec/checkout-payment.md`
- **Domínio:** Sales / Payment
- **Descrição:** Checkout unificado, carrinho, processamento de pagamentos (PIX, cartão), cartões salvos e estorno
```
