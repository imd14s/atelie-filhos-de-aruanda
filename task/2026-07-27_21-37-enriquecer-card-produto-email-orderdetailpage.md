# Enriquecer card de produto no email para aproximar do OrderDetailPage

**Data de Criação:** 2026-07-27 13:00
**Agente:** OpenCode

## Objetivo
Enriquecer visualmente os templates de email transacional de pedido para aproximar o `EmailTemplateRenderer` do layout e conteúdo do `OrderDetailPage` da loja (store). Mantendo stack HTML/tabela (não Tailwind, não MJML).

## Arquivos a Modificar

### Backend
- `EmailTemplateRenderer.java` — card wrapper, financial summary, delivery estimate, item row refinements
- `OrderService.java` — novos campos no context map para todos os 6 emails de pedido
- `EmailTemplateService.java` — novos campos no preview context
- `EmailTemplateRendererDDTTest.java` — testes para novo conteúdo

### Docs
- `docs/spec/marketing-email.md` — atualizar placeholders

## Especificação Técnica

### 1. EmailTemplateRenderer.java

**a) `orderItemsSection()` — wrapper card**
Envolver a lista de produtos em um container com:
- background white, border gray-200 (`#e5e7eb`), border-radius 6px
- Header row "Produtos Adquiridos" com bg gray-50 (`#f9fafb`), border-bottom gray-200
- Padding 16px 24px no header, items dentro sem padding extra

**b) `buildCustomerItemRow()` — refinamentos visuais**
- Padding do item: `24px` (p-6)
- Container de imagem: adicionar `background-color:#f9fafb` (gray-50)
- Borda do container imagem: `#e5e7eb` (gray-200) em vez de `#eeeeee`
- Nome do produto com `margin:0 0 1px`

**c) `orderDetailsBox()` → substituir por `orderFinancialSummary(Map<String, Object> context)`**
Manter o design de box com borda dourada à esquerda. Conteúdo enriquecido:
- Pedido #{{order_id}}
- Subtotal: {{subtotal_amount}}
- Frete: {{shipping_amount}} (ou "Grátis" condicional via context)
- Desconto: -{{discount_amount}} (condicional, só quando > 0)
- Total: {{total_amount}}
- Pagamento: {{payment_method_label}} (ex: "PIX (à vista)" ou "Cartão de Crédito - 3x")
- Previsão de entrega: {{estimated_delivery}} (condicional)

**d) Novo placeholder `shipping_detail`, `discount_detail`**
Para suportar condicionais semânticas via contexto.

**e) `paymentConfirmedBody()`, `deliveredBody()`, `cancelledBody()` — receber context**
Adicionar `Map<String, Object> context` às 3 methods para que possam passar para `orderFinancialSummary(context)`.

### 2. OrderService.java

**a) Helper `buildCustomerEmailContext(Order order)`**
Extrair factory method que monta os campos comuns:
- `customer_name`, `order_id`, `total_amount` (já existem)
- `subtotal_amount` → `"R$ " + CURRENCY.format(order.getTotalAmount())`
- `shipping_amount` → `"R$ " + CURRENCY.format(order.getShippingCost())` ou `"Grátis"` se 0
- `discount_amount` → `"R$ " + CURRENCY.format(order.getDiscount())` ou omitir se 0
- `payment_method_label` → mapear "pix" → "PIX (à vista)", "credit_card" → "Cartão de Crédito" (+ installments)
- `estimated_delivery` → data formatada "dd de mês" ou omitir se null
- `shipping_provider_detail` → "Correios — PAC" ou omitir se null
- `order_items` → já preenchido

Usar `NumberFormat.getCurrencyInstance(new Locale("pt", "BR"))` para formatação.

**b) Aplicar helper nos 6 pontos de criação de contexto:**
1. `createOrder()` → ORDER_CONFIRM
2. `approveOrder()` → ORDER_PAYMENT_CONFIRMED
3. `markAsShipped()` → ORDER_SHIPPED
4. `markAsOutForDelivery()` → ORDER_OUT_FOR_DELIVERY
5. `markAsDelivered()` → ORDER_DELIVERED
6. `cancelOrder()` → ORDER_CANCELLED

### 3. EmailTemplateService.java

**a) `getPreviewContext()` — adicionar novos placeholders**
Para os tipos ORDER_CONFIRM, ORDER_PAYMENT_CONFIRMED, ORDER_SHIPPED, ORDER_OUT_FOR_DELIVERY, ORDER_DELIVERED, ORDER_CANCELLED:
- `subtotal_amount: "R$ 25,47"`
- `shipping_amount: "R$ 15,90"` ou `"Grátis"`
- `discount_amount: "R$ 5,00"` ou omitir
- `payment_method_label: "PIX (à vista)"`
- `estimated_delivery: "15 de ago"`

### 4. Testes (EmailTemplateRendererDDTTest.java)

- Atualizar `CF04` (placeholder assertions) para incluir `subtotal_amount`
- Novo teste `CF15b`: `orderFinancialSummary` inclui subtotal, shipping, discount
- Novo teste `CF15c`: `orderFinancialSummary` oculta desconto quando ausente no context
- Validar que `estimated_delivery` aparece quando no context

## Critérios de Aceitação
1. `mvn compile -q` → OK (checkstyle + PMD zero erros)
2. `mvn test -Dtest="EmailTemplateRendererDDTTest"` → todos verdes
3. `mvn test` (marketing completo) → 0 failures
4. Placeholders novos documentados na spec
