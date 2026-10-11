# Aprimoramento dos Templates de E-mail com Cards de Produto e Detalhes Técnicos

**Data de Criação:** 2026-07-18 21:58
**Agente:** OpenCode

## Objetivo

Melhorar os templates de e-mail transacional do sistema para exibir cards de produtos com imagem, nome, cor/tamanho, quantidade e preço nos e-mails do cliente (espelhando a seção "Produtos Adquiridos" da página de detalhes da compra), e uma tabela técnica com SKU e ID do produto nos e-mails de staff.

## Arquivos a Modificar

1. **`backend/.../EmailTemplateRenderer.java`** — Adicionar métodos de renderização de items HTML e atualizar bodies
2. **`backend/.../EmailContext.java`** — Adicionar factory `forStaffOrderCancelled` com totalAmount (já existe mas ajustar)
3. **`backend/.../OrderService.java`** — Passar items HTML via `Map<String, Object>` nos disparos de e-mail
4. **`backend/.../StaffNotificationService.java`** — Adicionar overload `notifyStaff` que aceita `Map<String, Object>`
5. **`docs/spec/marketing-email.md`** — Atualizar documentação com placeholders e descrição dos novos templates

## Especificação Técnica

### 1. EmailTemplateRenderer.java

#### Métodos a adicionar:

```java
// Gera HTML com cards de produto para cliente (imagem 64x64, nome, cor/size, qtd, preço)
public static String buildCustomerItemsHtml(List<OrderItem> items)

// Gera HTML com tabela técnica para staff (SKU, Product ID, Qtd, Valor)
public static String buildStaffItemsTable(List<OrderItem> items)
```

#### Bodies a atualizar (adicionar `{{{order_items}}}` onde couber):

- `orderConfirmBody()` — após greeting, antes de orderDetailsBox
- `paymentConfirmedBody()` — após greeting, antes do italicNote
- `outForDeliveryBody()` — após greeting, antes do trackingButton
- `shippedBody()` — após greeting, antes do trackingButton
- `deliveredBody()` — após greeting
- `cancelledBody()` — após greeting
- `staffOrderPlacedBody()` — substituir a linha de items pela tabela
- `staffOrderCancelledBody()` — incluir tabela de items

### 2. OrderService.java

Nos métodos de transição de status onde e-mails são disparados, substituir o uso de `EmailContext` por `Map<String, Object>` para incluir `order_items` com HTML pré-renderizado.

Disparos alterados:
- `markAsPaid()` → `ORDER_PAYMENT_CONFIRMED` (customer)
- `markAsShipped()` → `ORDER_SHIPPED` (customer)
- `markAsOutForDelivery()` → `ORDER_OUT_FOR_DELIVERY` (customer)
- Chamadas de staff → `STAFF_ORDER_PLACED`, `STAFF_ORDER_CANCELLED`

### 3. StaffNotificationService.java

Adicionar overload:
```java
public void notifyStaff(StaffNotificationType type, Map<String, Object> context)
```

Que internamente mapeia o `AutomationType` e chama `communicationService.sendAutomation(automationType, recipientEmail, context)`.

### 4. CommunicationService.java

**Nenhuma alteração necessária** — já suporta `sendAutomation(type, recipient, Map<String, Object>)`.

## Critérios de Aceitação

- [ ] `mvn clean compile` passa sem erros
- [ ] `mvn test` passa (testes existentes continuam funcionando)
- [ ] Customer email bodies exibem lista de produtos com imagem, nome, detalhes e preço
- [ ] Staff email bodies exibem tabela com SKU, ID do produto, quantidade e valor
- [ ] Fallback templates (sem template no banco) exibem os novos cards
