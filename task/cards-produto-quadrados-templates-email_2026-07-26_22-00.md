# Cards de Produto Quadrados nos Templates de Email

**Data de Criação:** 2026-07-26 22:00
**Agente:** opencode

## Objetivo

Padronizar todos os templates de email que referenciam produtos para exibir cards visuais
no formato do `OrderDetailPage` da loja: imagem 64x64 quadrada, nome, cor/tamanho, qtd,
preço — em lista vertical com divisor entre items. Inclui os templates que hoje
só exibem texto (`PRODUCT_PRICE_DROP`, `STAFF_PRODUCT_REVIEW`).

## Decisões (aprovadas pelo usuário)

| Questão | Resultado |
|---------|-----------|
| Visual do card | Igual ao `OrderDetailPage` (64x64 quadrado, rounded discreto, `#eeeeee` border) |
| Migração dos cards existentes (ORDER_*) | Refatorar tudo — alinhar todos ao padrão |
| Badge de desconto PRICE_DROP | Badge topo-esquerda (pill vermelho `-XX% OFF`) |
| Card para staff (review) | Minimalista: imagem 48x48, nome + SKU inline |

## Arquivos a Modificar

### 1. EmailTemplateRenderer.java

**Métodos a adicionar/refatorar:**

1. `buildCustomerItemsHtml(List<OrderItem>)` — wrapper que empilha items em lista vertical
2. `buildCustomerItemRow(OrderItem)` — cada item na lista (imagem 64x64 quadrada, nome, cor/size, qtd, preço)
3. `buildCustomerProductCard(OrderItem, String productLink, String discountBadge)` — card de single-item com badge opcional (PRICE_DROP)
4. `buildStaffProductCard(OrderItem)` — card minimalista para staff (imagem 48x48, nome, SKU inline)
5. `buildStaffItemsTable(List<OrderItem>)` — **manter** (tabela técnica para STAFF_ORDER_*). Não refatorada.

**Bodies a atualizar:**

- `orderConfirmBody()` — usar nova lista `orderItemsSection()`
- `paymentConfirmedBody()` — idem
- `outForDeliveryBody()` — idem
- `shippedBody()` — idem
- `deliveredBody()` — idem
- `cancelledBody()` — idem
- `priceDropBody()` — usar `buildCustomerProductCard()` com badge (NOVO)
- `staffProductReviewBody()` — incluir `buildStaffProductCard()` antes do rating (NOVO)

**Bodies que usam `staffOrderItemsTable()` — manter (não refatorar):**
- `staffOrderPlacedBody()`
- `staffOrderCancelledBody()`

### 2. EmailTemplateService.java

- `getPreviewContext()`: adicionar `product_image` ao case `PRODUCT_PRICE_DROP` (linha 240)
- `getPreviewContext()`: adicionar `product_image` ao case `STAFF_PRODUCT_REVIEW` (linha 284)
- Garantir que `buildMockOrderItems()` inclui `productImage` que já está sendo passado

### 3. EmailTemplateRendererDDTTest.java

- Atualizar cenários `CustomerItemsExisting`, `CustomerItemsMixed,` `CustomerItemsEmpty`
  para refletir novo visual quadrado
- Remover asserções que validavam visual arredondado/antigo
- Adicionar cenário `priceDrop_UsesProductCard_WithImage`
- Adicionar cenário `staffProductReview_UsesMinimalistCard`

### 4. docs/spec/marketing-email.md

Atualizar seção 8 (Templates com Produtos):

```markdown
**Visual do card:**
- Imagem: 64×64px, container quadrado com `border:1px solid #eeeeee`, `padding:4px`
- Nome: Lato 14px semibold #333333
- Detalhes: Lato 12px #888888 (separador ` / `)
- Preço (unitário + total): Lato 14px bold #333333, alinhado à direita
- Divisor entre items: `1px solid #f0f0f0`
- Lista vertical, nunca grid

**Card de single item (PRICE_DROP, NEWSLETTER):**
- Imagem 80×80px, centralizada
- Badge `-XX% OFF` topo-esquerda (bg #E74C3C, branco, negrito 12px)
- Preço antigo tachado (#888888 line-through)
- Preço novo em destaque (#C9A24D 16px bold)
- CTA abaixo do card

**Card minimalista (staff - reviews, etc.):**
- Imagem 48×48px quadrada
- Nome em bold 14px
- SKU em monospace 12px #888888
```

### 5. Especificação visual (ref: OrderDetailPage.tsx:258-306)

```
┌──────────────────────────────────────────┐
│ ┌──────┐                                 │
│ │ IMG  │  Nome do Produto                │
│ │ 64px │  Cor / Tamanho                  │
│ └──────┘  Qtd: 2              R$ 380,00  │
├──────────────────────────────────────────┤  ← se mais itens
│ ┌──────┐                                 │
│ │ IMG  │  Próximo item...                │
│ └──────┘                                 │
└──────────────────────────────────────────┘
```

### 6. Caso special: PRICE_DROP

```
┌──────────────────────────────────────────┐
│  [-20% OFF]                              │
│  ┌──────┐                                │
│  │ IMG  │  Nome do Produto               │
│  │ 80px │  Cor / Tamanho                 │
│  └──────┘                                │
│  ~~R$ 199,90~~   R$ 159,90               │
│                                          │
│      [ APROVEITE AGORA ]                 │
└──────────────────────────────────────────┘
```

### 7. Caso special: STAFF_PRODUCT_REVIEW

```
┌───────────────────────────────────────────┐
│ ┌──────┐                                  │
│ │ IMG  │  Nome do Produto                 │
│ │ 48px │  SKU: ARU-12345                  │
│ └──────┘                                  │
├───────────────────────────────────────────┤
│ Nota: ★ ★ ★ ★ ★                           │
│ "Adorei o produto!"                       │
└───────────────────────────────────────────┘
```

## Critérios de Aceitação

- [ ] `mvn clean compile -q` passa sem erros (checkstyle + PMD zero erros)
- [ ] `mvn test -Dtest="EmailTemplateRendererDDTTest"` — 27+ testes verdes
- [ ] `PRODUCT_PRICE_DROP` body exibe card com imagem 80x80 quadrada + badge de desconto
- [ ] `STAFF_PRODUCT_REVIEW` body exibe card minimalista com imagem 48x48 + SKU
- [ ] Todos os ORDER_* bodies exibem lista vertical com padrão OrderDetailPage (imagem 64x64, nome, detalhes, qtd, preço)
- [ ] `STAFF_ORDER_PLACED` e `STAFF_ORDER_CANCELLED` mantêm tabela técnica (não refatorados)
- [ ] `docs/spec/marketing-email.md` atualizado

## Riscos

- **Baixo:** visual de emails existentes muda; admin pode customizar templates no banco
- **Nenhum:** não toca fluxo de envio real (`CommunicationService`, `EmailService`, `OrderService`)
