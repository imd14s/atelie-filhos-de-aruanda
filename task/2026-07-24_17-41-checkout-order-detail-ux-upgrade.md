# Checkout & Order Detail UX Upgrade

**Data de Criação:** 2026-07-24 17:41
**Agente:** opencode (mimo-v2.5-free)
**Branch:** `feature/order-detail-ux-upgrade` (a partir de `dev`)

---

## Visão Geral

Refatoração da página de detalhes do pedido (`OrderDetailPage.tsx`) e da listagem (`OrdersPage.tsx`) para alinhar com padrões profissionais de e-commerce. Inclui mudanças no backend para: simplificar tabela `shipping_quotes` (remover JSONB), suportar data estimada de entrega (via cotação real), histórico de status e total final pré-calculado. Correção de breadcrumbs em todas as páginas do store.

---

## Dependências e Ordem de Execução

1. **Simplificação `shipping_quotes`** (ponto 12) — PRIMEIRO, antes de tudo
2. **Backend** (pontos 4, 5, 7, 8) — dados precisam existir antes do frontend
3. **Store** (pontos 1, 2, 3, 6, 9, 10, 11) — dependem dos dados do backend
4. **Stepper e Timeline** (pontos 5 e 8) — compartilham `order_status_history`

---

## BACKEND — Mudanças

### Ponto 12: Simplificar tabela `shipping_quotes` (remover JSONB)

**Objetivo:** Substituir a coluna `response` (TEXT com JSON serializado) por tabela normal `shipping_quote_options` com colunas simples. Eliminar `ObjectMapper`, `CachedQuoteData` e serialização manual.

**Por que:** A tabela atual serializa a lista de opções de frete como JSON num campo TEXT. Isso força uso de `ObjectMapper`, cria record privado `CachedQuoteData`, e dificulta consultas. Colunas simples são mais fáceis de manter, consultar e testar.

**Nota:** O `jsonb` do `application-test.yml` NÃO pode ser removido — ainda é usado por `ServiceRoutingRuleEntity` e `AnalyticsEventEntity`.

**Arquivos a criar:**
- `backend/src/main/resources/db/migration/V8__normalize_shipping_quote_options.sql`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/shipping/entity/ShippingQuoteOptionEntity.java`

**Arquivos a modificar:**
- `backend/.../shipping/entity/ShippingQuoteEntity.java` — remover campo `response` e seu getter/setter
- `backend/.../shipping/repository/ShippingQuoteRepository.java` — adicionar `deleteByExpiresAtBefore`
- `backend/.../shipping/repository/ShippingQuoteOptionRepository.java` — NOVO repository
- `backend/.../shipping/JpaShippingQuoteGateway.java` — reescrever `save()` e `findById()` sem JSON, remover `CachedQuoteData` e `ObjectMapper`
- `backend/.../domain/shipping/gateway/ShippingQuoteCache.java` — interface NÃO muda

**Especificação:**

1. **Migration `V8__normalize_shipping_quote_options.sql`:**

```sql
CREATE TABLE shipping_quote_options (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    quote_id UUID NOT NULL REFERENCES shipping_quotes(id) ON DELETE CASCADE,
    option_name VARCHAR(100) NOT NULL,
    price NUMERIC(10,2) NOT NULL,
    delivery_time INTEGER,
    free_shipping BOOLEAN NOT NULL DEFAULT false,
    provider_code VARCHAR(50)
);

CREATE INDEX idx_sqo_quote ON shipping_quote_options(quote_id);

-- Remover coluna response da tabela shipping_quotes
ALTER TABLE shipping_quotes DROP COLUMN IF EXISTS response;
```

2. **Entidade `ShippingQuoteOptionEntity`:**

```java
@Entity
@Table(name = "shipping_quote_options")
public class ShippingQuoteOptionEntity {
    @Id private UUID id;
    @Column(name = "quote_id") private UUID quoteId;
    @Column(name = "option_name") private String optionName;
    @Column(name = "price") private BigDecimal price;
    @Column(name = "delivery_time") private Integer deliveryTime;
    @Column(name = "free_shipping") private boolean freeShipping;
    @Column(name = "provider_code") private String providerCode;
    // getters e setters
}
```

3. **`ShippingQuoteOptionRepository`:**

```java
public interface ShippingQuoteOptionRepository extends JpaRepository<ShippingQuoteOptionEntity, UUID> {
    List<ShippingQuoteOptionEntity> findByQuoteIdOrderByPriceAsc(UUID quoteId);
    void deleteByQuoteId(UUID quoteId);
}
```

4. **`ShippingQuoteEntity` — remover campo `response`:**

Remover:
```java
@Column(name = "response", columnDefinition = "jsonb", nullable = false)
private String response;
```
E seu getter/setter.

5. **`ShippingQuoteRepository` — adicionar cleanup:**

```java
void deleteByExpiresAtBefore(OffsetDateTime cutoff);
```

6. **`JpaShippingQuoteGateway` — reescrever sem JSON:**

Remover: `ObjectMapper`, `CachedQuoteData` record privado.

**`save()` — gravar opções como linhas separadas:**
```java
@Override
public UUID save(String zipCode, String itemsHash, boolean eligible,
        BigDecimal shippingCost, List<ShippingOptionVO> options) {
    ShippingQuoteEntity entity = new ShippingQuoteEntity();
    entity.setId(UUID.randomUUID());
    entity.setZipCode(zipCode);
    entity.setItemsHash(itemsHash);
    entity.setEligible(eligible);
    entity.setCreatedAt(OffsetDateTime.now());
    entity.setExpiresAt(OffsetDateTime.now().plusMinutes(QUOTE_TTL_MINUTES));
    repository.save(entity);

    if (options != null) {
        for (ShippingOptionVO option : options) {
            ShippingQuoteOptionEntity opt = new ShippingQuoteOptionEntity();
            opt.setId(UUID.randomUUID());
            opt.setQuoteId(entity.getId());
            opt.setOptionName(option.name());
            opt.setPrice(option.price());
            opt.setDeliveryTime(option.deliveryTime());
            opt.setFreeShipping(option.freeShipping());
            opt.setProviderCode(option.providerCode());
            optionRepository.save(opt);
        }
    }

    log.info("Cotação salva no cache com ID {} ({} opções)", entity.getId(),
            options != null ? options.size() : 0);
    return entity.getId();
}
```

**`findById()` — ler opções da tabela normal:**
```java
@Override
public Optional<CachedShippingQuote> findById(UUID quoteId) {
    if (quoteId == null) return Optional.empty();

    return repository.findByIdAndNotExpired(quoteId, OffsetDateTime.now())
            .map(entity -> {
                List<ShippingQuoteOptionEntity> optionEntities =
                    optionRepository.findByQuoteIdOrderByPriceAsc(quoteId);
                List<ShippingOptionVO> options = optionEntities.stream()
                    .map(opt -> new ShippingOptionVO(
                        null,
                        opt.getOptionName(),
                        opt.getPrice(),
                        opt.getDeliveryTime(),
                        opt.isFreeShipping(),
                        opt.getProviderCode()))
                    .toList();
                return new CachedShippingQuote(
                    entity.getId(),
                    entity.isEligible(),
                    BigDecimal.ZERO,
                    options);
            });
}
```

**Validação:**
- `mvn clean compile` sem erros
- `POST /api/shipping/quotes` salva opções como linhas separadas
- `GET /api/orders/{id}` com `shippingQuoteId` resolve frete corretamente
- Testes existentes de ShippingService e ShippingController passam
- `CachedQuoteData` e `ObjectMapper` não existem mais no gateway

**Arquivos afetados (resumo):**
- Removido: `CachedQuoteData` (record privado do gateway)
- Removido: `ObjectMapper` dependency do gateway
- Criado: `ShippingQuoteOptionEntity`, `ShippingQuoteOptionRepository`
- Modificado: `ShippingQuoteEntity` (sem `response`), `ShippingQuoteRepository` (+cleanup), `JpaShippingQuoteGateway` (reescrevido)

---

### Ponto 4: Adicionar `finalTotal` ao OrderResponse

**Objetivo:** Eliminar cálculo manual de `subtotal + shipping - discount` no frontend.

**Arquivos a modificar:**
- `backend/.../application/dto/order/OrderResponse.java`

**Especificação:**

1. Adicionar campo `BigDecimal finalTotal` ao record:
```java
public record OrderResponse(
    // ... campos existentes ...
    BigDecimal finalTotal
) {}
```

2. No mapper `Order` -> `OrderResponse`, usar `order.getFinalTotal()` (já existe).

3. **NÃO** criar migration — valor derivado, não persistido.

**Validação:**
- `OrderResponse` expõe `finalTotal` com valor correto
- Testes existentes não quebram (campo aditivo)

---

### Ponto 5 + 8: Tabela `order_status_history` + Timeline/Stepper

**Objetivo:** Histórico cronológico de mudanças de status. Suporta stepper visual (ponto 5) e timeline de eventos (ponto 8).

**Arquivos a criar:**
- `backend/.../persistence/order/OrderStatusHistoryEntity.java`
- `backend/.../domain/order/repository/OrderStatusHistoryRepository.java`
- `backend/.../resources/db/migration/V9__create_order_status_history.sql`

**Arquivos a modificar:**
- `backend/.../application/service/order/OrderService.java`
- `backend/.../application/dto/order/OrderResponse.java`

**Especificação:**

1. **Migration `V9__create_order_status_history.sql`:**

```sql
CREATE TABLE order_status_history (
    id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    order_id UUID NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
    status VARCHAR(30) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    description TEXT
);

CREATE INDEX idx_osh_order ON order_status_history(order_id);
CREATE INDEX idx_osh_created ON order_status_history(created_at);
```

2. **Entidade `OrderStatusHistoryEntity`:**
- `id` (UUID), `orderId` (UUID), `status` (OrderStatus), `createdAt` (OffsetDateTime), `description` (String nullable)

3. **Repository:** `OrderStatusHistoryRepository extends JpaRepository<OrderStatusHistoryEntity, UUID>`
- `List<OrderStatusHistoryEntity> findByOrderIdOrderByCreatedAtAsc(UUID orderId)`

4. **OrderService — registrar histórico em cada transição:**

| Método | Status | Descrição |
|--------|--------|-----------|
| `createOrder()` | PENDING | "Pedido realizado com sucesso" |
| `processPaymentNotification()` (approved) | PAID | "Pagamento confirmado" |
| `markAsShipped()` | SHIPPED | "Saiu para envio — {transportadora}" |
| `markAsOutForDelivery()` | OUT_FOR_DELIVERY | "A caminho da sua casa" |
| `markAsDelivered()` | DELIVERED | "Pedido entregue com sucesso" |
| `cancelOrder()` | CANCELED | "Pedido cancelado — {motivo}" |

Método auxiliar:
```java
private void recordStatusHistory(Order order, String description) {
    OrderStatusHistoryEntity entity = new OrderStatusHistoryEntity();
    entity.setOrderId(UUID.fromString(order.getId()));
    entity.setStatus(order.getStatus());
    entity.setCreatedAt(OffsetDateTime.now());
    entity.setDescription(description);
    orderStatusHistoryRepository.save(entity);
}
```

5. **OrderResponse — adicionar campos:**
```java
public record OrderResponse(
    // ... campos existentes ...
    BigDecimal finalTotal,
    List<OrderStatusHistoryItem> statusHistory,
    OffsetDateTime estimatedDeliveryDate
) {}

public record OrderStatusHistoryItem(
    OrderStatus status,
    String description,
    OffsetDateTime createdAt
) {}
```

**Validação:**
- Cada transição de status gera um registro na tabela
- `GET /api/orders/{id}` retorna `statusHistory` ordenado por data
- Testes de OrderService passam

---

### Ponto 7: Data estimada de entrega (via cotação real — SEM HARDCODE)

**Objetivo:** Exibir previsão de entrega usando o `deliveryTime` real retornado pela transportadora.

**Por que SEM HARDCODE:** O prazo varia por transportadora, serviço, destino e dimensões. PAC para SP pode ser 5 dias; para o Norte, 15. A cotação de frete já retorna `deliveryTime` (dias) em cada `ShippingOptionVO`. No `createOrder`, o `shippingQuoteId` já é usado para buscar a cotação cacheada — basta extrair o `deliveryTime` da opção selecionada e persistir no pedido.

**Dados disponíveis (após ponto 12):**
- A cotação cacheada agora tem `shipping_quote_options` com coluna `delivery_time`
- No `createOrder`, a opção já é matcheada por `shippingServiceId`
- `ShippingOptionVO` tem `deliveryTime` (Integer)

**Arquivos a criar:**
- `backend/.../resources/db/migration/V10__add_estimated_delivery_date_to_orders.sql`

**Arquivos a modificar:**
- `backend/.../persistence/order/OrderEntity.java` — +`estimatedDeliveryDate`
- `backend/.../domain/order/model/Order.java` — +`estimatedDeliveryDate`
- `backend/.../application/dto/order/OrderResponse.java` — +`estimatedDeliveryDate` (já incluído no ponto 5)
- `backend/.../application/service/order/OrderService.java` — extrair `deliveryTime` no `createOrder`

**Especificação:**

1. **Migration `V10__add_estimated_delivery_date_to_orders.sql`:**

```sql
ALTER TABLE orders ADD COLUMN estimated_delivery_date TIMESTAMPTZ;
```

2. **`OrderEntity` e `Order`:** Adicionar `OffsetDateTime estimatedDeliveryDate` com getter/setter/builder.

3. **`OrderService.createOrder()` — extrair deliveryTime da cotação:**

No bloco onde o frete é resolvido (match da opção por `shippingServiceId`), após obter a opção, extrair o prazo:

```java
if (matchedOption.isPresent()) {
    var option = matchedOption.get();
    finalShippingCost = option.price();
    resolvedServiceId = option.id();
    resolvedServiceName = option.name();

    // NOVO: extrair prazo de entrega da cotação real
    if (option.deliveryTime() != null && option.deliveryTime() > 0) {
        order.setEstimatedDeliveryDate(
            OffsetDateTime.now().plusDays(option.deliveryTime())
        );
    }
}
```

**Validação:**
- Após `createOrder` com `quoteId` válido, `estimatedDeliveryDate` está preenchido
- Se `deliveryTime` for nulo, campo fica `null` (sem erro)
- Pedidos antigos (sem data) retornam `null` sem erro

---

## STORE — Mudanças

### Ponto 1: Remover seção "Contato do Cliente"

**Objetivo:** Eliminar redundância — o usuário logado já sabe seus próprios dados.

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:** Remover o card inteiro "Contato do Cliente". Verificar se `Phone` do lucide-react é usado em outro lugar antes de remover o import.

---

### Ponto 2: Remover seção "Pagamento" separada

**Objetivo:** Eliminar duplicação — pagamento já aparece no Resumo Financeiro.

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:** Remover o card inteiro "Pagamento". Manter as linhas dentro do Resumo Financeiro que já exibem pagamento.

---

### Ponto 3: Breadcrumb completo — TODAS as páginas

**Objetivo:** Navegação hierárquica profissional em todas as páginas do store.

**Mapeamento de páginas com breadcrumb incorreto:**

| Página | Situação Atual | Correção |
|--------|---------------|----------|
| `OrderDetailPage.tsx` | `← Voltar para Compras` (1 nível) | Usar `<Breadcrumbs />` |
| `SubscriptionDetailPage.tsx` | `Voltar para planos` (1 nível) | Usar `<Breadcrumbs />` |
| `BlogPostPage.tsx` | `Voltar para o blog` (1 nível) | Usar `<Breadcrumbs />` |
| `CheckoutPage.tsx` | `Voltar para o Início` (1 nível) | Usar `<Breadcrumbs />` |
| `ProductPage.tsx` | `Loja > {produto}` (2 níveis, sem Home) | Usar `<Breadcrumbs />` |
| `CategoryPage.tsx` | `Loja > {categoria}` (2 níveis, sem Home) | Usar `<Breadcrumbs />` |
| `ContactPage.tsx` | `<Breadcrumbs hideVisually />` (sr-only) | Tornar visível |
| `AboutPage.tsx` | `<Breadcrumbs hideVisually />` (sr-only) | Tornar visível |

**Mudanças no componente `Breadcrumbs.tsx`:**

1. Adicionar rotas dinâmicas ao `routeNameMap`:
```typescript
'compras': 'Compras',
'blog': 'Blog',
'endereco': 'Endereços',
'cartoes': 'Cartões',
'configuracoes': 'Configurações',
```

2. Tratar segmentos UUID — mostrar apenas 8 primeiros chars com #:
```typescript
if (/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value)) {
    return `#${value.slice(0, 8).toUpperCase()}`;
}
```

**Mudanças por página:**
- Todas as 6 páginas com breadcrumb hardcoded → substituir por `<Breadcrumbs />`
- 2 páginas com `hideVisually` → remover prop

---

### Ponto 4: Usar `finalTotal` do backend

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:**
```tsx
const total = order.finalTotal ?? (subtotal + shipping - discount);
```

Atualizar `store/src/types/order.ts` — adicionar `finalTotal?: number`.

---

### Ponto 5: Stepper visual de progresso (Mensagens humanizadas)

**Objetivo:** Indicador visual empático com linguagem acessível.

**Arquivo a criar:** `store/src/components/OrderStepper.tsx`

**Mudança no `OrderDetailPage.tsx`:** Substituir badge de status pelo stepper.

**Especificação:**

```tsx
const steps = [
    { key: 'PENDING',           label: 'Recebido',     description: 'Aguardando confirmação do pagamento',  icon: Clock },
    { key: 'PAID',              label: 'Confirmado',   description: 'Pagamento aprovado! Preparando envio', icon: CreditCard },
    { key: 'SHIPPED',           label: 'Enviado',      description: 'Seu pedido saiu para entrega',         icon: Truck },
    { key: 'OUT_FOR_DELIVERY',  label: 'A Caminho',    description: 'Pedido a caminho da sua casa',         icon: Truck },
    { key: 'DELIVERED',         label: 'Entregue',     description: 'Recebido com sucesso!',                icon: CheckCircle },
];
```

**Regras de UX (Mobile-First):**
- Vertical em mobile, horizontal em md+
- Etapas concluídas: círculo verde preenchido + linha verde
- Etapa atual: círculo azul pulsante + label em negrito
- Etapas futuras: círculo cinza + linha tracejada
- `CANCELED`: stepper vermelho, última etapa "Cancelado"
- `aria-label` em cada etapa, `role="list"` no container
- Zero estilos inline — apenas Tailwind

---

### Ponto 6: Botão "Comprar Novamente"

**Arquivo:** `store/src/pages/OrdersPage.tsx`

**Mudança:**
1. Renomear `_HandleAddAllToCart` → `handleAddAllToCart`
2. Adicionar botão quando `order.status === 'DELIVERED'`
3. Importar `ShoppingCart` do lucide-react

---

### Ponto 7: Exibir data estimada de entrega

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:** Adicionar após stepper:
```tsx
{order.estimatedDeliveryDate && (order.status === 'SHIPPED' || order.status === 'OUT_FOR_DELIVERY') && (
    <div className="mt-4 flex items-center gap-2 text-sm text-gray-600">
        <Calendar size={16} className="text-blue-500" />
        <span>Previsão de entrega: <strong className="text-gray-800">
            {new Date(order.estimatedDeliveryDate).toLocaleDateString('pt-BR', { day: 'numeric', month: 'short' })}
        </strong></span>
    </div>
)}
```

Quando `estimatedDeliveryDate` for `null`, não exibir nada.

Atualizar `store/src/types/order.ts` — adicionar `estimatedDeliveryDate?: string`.

---

### Ponto 8: Timeline de eventos do pedido

**Arquivo a criar:** `store/src/components/OrderTimeline.tsx`

**Mudança no `OrderDetailPage.tsx`:** Adicionar seção "Histórico do Pedido" no painel lateral.

**Especificação:**
- Layout vertical com linha conectando eventos
- Cada evento: dot colorido + data/hora + descrição
- Ordenado do mais antigo para mais recente
- Só exibir se `order.statusHistory` tiver registros
- Mobile-first, zero estilos inline

---

### Ponto 9: Indicador de frete grátis

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:** No Resumo Financeiro, quando `shipping === 0`:
```tsx
{shipping === 0 && order.items && order.items.length > 0 && (
    <div className="flex justify-between text-green-600 text-xs">
        <span>Frete</span>
        <span className="font-bold">Grátis</span>
    </div>
)}
```

---

### Ponto 10: Botão de suporte sempre visível

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:** Link no painel lateral:
```tsx
<a href="https://wa.me/5511963212172" target="_blank" rel="noopener noreferrer"
   aria-label="Entrar em contato via WhatsApp"
   className="w-full mt-4 py-2.5 border border-gray-200 text-gray-500 text-[10px] font-bold uppercase tracking-widest rounded hover:bg-gray-50 transition-colors flex items-center justify-center gap-2">
    <MessageCircle size={14} /> Precisa de ajuda?
</a>
```

---

### Ponto 11: Empty state para pedidos sem rastreio

**Arquivo:** `store/src/pages/OrderDetailPage.tsx`

**Mudança:** Quando `SHIPPED` sem `trackingCode`:
```tsx
<div className="bg-gray-50 rounded-md border border-gray-200 p-6">
    <h3 className="text-sm font-bold text-gray-800 mb-2 flex items-center gap-2">
        <Truck size={14} /> Rastreio
    </h3>
    <p className="text-sm text-gray-500">
        O código de rastreio será disponibilizado assim que a transportadora processar o envio.
    </p>
</div>
```

---

## Critérios de Aceitação

| # | Critério | Validação |
|---|----------|-----------|
| 1 | Seção "Contato do Cliente" removida | Card não existe no DOM |
| 2 | Seção "Pagamento" removida do card lateral | Pagamento só aparece no Resumo |
| 3 | Breadcrumb completo em TODAS as páginas mapeadas | Home > Nivel1 > Nivel2 |
| 4 | `finalTotal` retornado pelo backend | `order.finalTotal` definido |
| 5 | Stepper com mensagens humanizadas | Labels empáticas, não técnicos |
| 5b | Stepper mobile-first | Vertical mobile, horizontal desktop |
| 6 | Botão "Comprar Novamente" visível | Aparece em DELIVERED |
| 7 | Data estimada via cotação real | Usa `deliveryTime` da API, zero hardcoded |
| 8 | Timeline de eventos | Lista cronológica de mudanças |
| 9 | Indicador de frete grátis | "Frete Grátis" quando custo = 0 |
| 10 | Link de suporte sempre visível | "Precisa de ajuda?" em qualquer status |
| 11 | Empty state sem rastreio | Mensagem quando SHIPPED sem trackingCode |
| 12 | Tabela `shipping_quotes` simplificada | Colunas simples, sem JSON, sem ObjectMapper |
| 12b | `CachedQuoteData` removido | Record privado não existe mais |
| 12c | `ObjectMapper` removido do gateway | Não usado para cotações |
| 13 | Zero estilos inline | Apenas Tailwind |
| 14 | `npm run typecheck` zero erros | Store |
| 15 | `npm run lint` zero erros | Store |
| 16 | `mvn clean compile` zero erros | Backend |
| 17 | Testes backend passam | `mvn test` |

---

## Arquivos Impactados (Resumo)

### Backend — Criar

| Arquivo | Descrição |
|---------|-----------|
| `backend/.../persistence/shipping/entity/ShippingQuoteOptionEntity.java` | Entidade JPA das opções de frete |
| `backend/.../persistence/shipping/repository/ShippingQuoteOptionRepository.java` | Repository das opções |
| `backend/.../resources/db/migration/V8__normalize_shipping_quote_options.sql` | Migration: tabela normal + remover response |
| `backend/.../persistence/order/OrderStatusHistoryEntity.java` | Entidade JPA do histórico |
| `backend/.../domain/order/repository/OrderStatusHistoryRepository.java` | Repository do histórico |
| `backend/.../resources/db/migration/V9__create_order_status_history.sql` | Migration tabela histórico |
| `backend/.../resources/db/migration/V10__add_estimated_delivery_date_to_orders.sql` | Migration data estimada |

### Backend — Modificar

| Arquivo | Mudança |
|---------|---------|
| `backend/.../persistence/shipping/entity/ShippingQuoteEntity.java` | Remover campo `response` |
| `backend/.../persistence/shipping/repository/ShippingQuoteRepository.java` | +`deleteByExpiresAtBefore` |
| `backend/.../persistence/shipping/JpaShippingQuoteGateway.java` | Reescrever sem JSON/ObjectMapper |
| `backend/.../application/dto/order/OrderResponse.java` | +finalTotal, +statusHistory, +estimatedDeliveryDate |
| `backend/.../application/dto/order/OrderStatusHistoryItem.java` | Novo record |
| `backend/.../application/service/order/OrderService.java` | +recordStatusHistory, +extrair deliveryTime |
| `backend/.../infrastructure/persistence/order/OrderEntity.java` | +estimatedDeliveryDate |
| `backend/.../domain/order/model/Order.java` | +estimatedDeliveryDate |

### Backend — Remover

| Arquivo | Motivo |
|---------|--------|
| `CachedQuoteData` (record privado do gateway) | Substituído por tabela normal |
| `ObjectMapper` (dependency do gateway) | Não mais necessário |

### Store — Criar

| Arquivo | Descrição |
|---------|-----------|
| `store/src/components/OrderStepper.tsx` | Stepper humanizado (mobile-first) |
| `store/src/components/OrderTimeline.tsx` | Timeline vertical |

### Store — Modificar

| Arquivo | Mudança |
|---------|---------|
| `store/src/components/Breadcrumbs.tsx` | +rotas dinâmicas, +tratamento UUID |
| `store/src/pages/OrderDetailPage.tsx` | Remover cards, breadcrumb, stepper, timeline, suporte, empty state |
| `store/src/pages/OrdersPage.tsx` | Ativar "Comprar Novamente" |
| `store/src/pages/SubscriptionDetailPage.tsx` | Breadcrumb via componente |
| `store/src/pages/blog/BlogPostPage.tsx` | Breadcrumb via componente |
| `store/src/pages/CheckoutPage.tsx` | Breadcrumb via componente |
| `store/src/pages/ProductPage.tsx` | Breadcrumb via componente |
| `store/src/pages/CategoryPage.tsx` | Breadcrumb via componente |
| `store/src/pages/ContactPage.tsx` | Breadcrumbs visível |
| `store/src/pages/AboutPage.tsx` | Breadcrumbs visível |
| `store/src/types/order.ts` | +finalTotal, +estimatedDeliveryDate, +statusHistory |

---

## Análise de Impacto — Ponto 12 (shipping_quotes)

### Arquivos AFETADOS pela remoção do campo `response`

| Arquivo | Impacto |
|---------|---------|
| `ShippingQuoteEntity.java` | Remove campo `response`, getter e setter |
| `JpaShippingQuoteGateway.java` | Reescreve `save()` e `findById()` sem JSON; remove `CachedQuoteData` + `ObjectMapper` |
| `ShippingQuoteRepository.java` | `deleteByExpiresAtBefore` já existe — adicionar cascade para options |
| `V8__normalize_shipping_quote_options.sql` | NOVA migration |
| `ShippingQuoteOptionEntity.java` | NOVA entidade |
| `ShippingQuoteOptionRepository.java` | NOVO repository |

### Arquivos NÃO afetados (seguros)

| Arquivo | Motivo |
|---------|--------|
| `ShippingQuoteCache.java` | Interface NÃO muda — `OrderService` e `ShippingController` consomem via interface |
| `ShippingController.java` | Consome via `ShippingQuoteCache` (interface) |
| `OrderService.java` | Consome via `ShippingQuoteCache` (interface) |
| `ShippingQuoteResponse.java` | NÃO expõe campo `response` — usa DTO separado |
| `V7__shipping_quotes.sql` | Migration histórica — não se edita |
| `application-test.yml` | `jsonb` domain continua necessário para `ServiceRoutingRuleEntity` e `AnalyticsEventEntity` |
| **Todos os testes** | NENHUM referencia `ShippingQuoteEntity` diretamente — mocks usam `ShippingService`/`ServiceOrchestrator` |
| **Frontend** | Usa apenas `quoteId`, nunca acessa tabela internamente |

### Por que é seguro

1. O campo `response` é **100% interno** — nunca aparece em DTOs, APIs ou testes
2. Nenhuma outra tabela tem FK para `shipping_quotes`
3. A interface `ShippingQuoteCache` continua idêntica — consumidores não sentem nada
4. A migration V8 cria `shipping_quote_options` com `ON DELETE CASCADE` — limpeza automática
