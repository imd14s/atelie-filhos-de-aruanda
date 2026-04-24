# AUDITORIA FRONTEND LOJA vs BACKEND API - Planejamento de Correções

## RESUMO EXECUTIVO
Foram identificados **10 bugs CRÍTICOS**, **6 problemas HIGH**, **5 médios** e **15+ warnings**. O frontend apresenta divergências graves em sincronicidade de dados, tratamento de erros e formato de requisições/respostas.

---

## FASE 1 - Bugs Críticos de Runtime (P0) ⏳

| # | Task | Arquivo | Status |
|---|------|---------|--------|
| 1.1 | Corrigir `_error`/`error` em todos os catch blocks (~15 instâncias) | authService, orderService, creatorService, FavoritesContext, CartDrawer | ⬜ |
| 1.2 | Corrigir `msg` → `_message` em validateCoupon | marketingService.ts:44 | ⬜ |
| 1.3 | Adicionar try/catch em subscriptionService (7 métodos) | subscriptionService.ts | ⬜ |
| 1.4 | Adicionar try/catch em addressService (4 métodos) | addressService.ts | ⬜ |
| 1.5 | Adicionar try/catch em cardService (3 métodos) | cardService.ts | ⬜ |
| 1.6 | Adicionar try/catch em blog.service (5 métodos) | blog.service.ts | ⬜ |
| 1.7 | Adicionar try/catch em register, verify, requestPasswordReset, resetPassword | authService.ts | ⬜ |

## FASE 2 - Quebra de Contrato API (P0) ⏳

| # | Task | Arquivo | Detalhe | Status |
|---|------|---------|---------|--------|
| 2.1 | Corrigir `cartService.save()` | cartService.ts | Envelopar array em `{ items: [...] }` | ⬜ |
| 2.2 | Corrigir `validateCoupon()` | marketingService.ts | `cartTotal`→`total`, `productIds`→`items`, remover `userId` | ⬜ |
| 2.3 | Remover Content-Type manual do uploadMedia | productService.ts | Remover `Content-Type: multipart/form-data` (Axios gera boundary automaticamente) | ⬜ |
| 2.4 | Corrigir mapeamento shipping response | orderService.ts | `delivery_time`→`deliveryTime`, `free_shipping`→`freeShipping`, `cost`→`shippingCost` | ⬜ |
| 2.5 | Remover `/newsletter` de PUBLIC_ENDPOINTS | api.ts | Backend requer auth (`@PreAuthorize`) | ⬜ |

## FASE 3 - Tipos Frontend vs Backend DTOs (P1) ⏳

| # | Task | Arquivo | Detalhe | Status |
|---|------|---------|---------|--------|
| 3.1 | Alinhar `Product.categoryId` com backend `category` | types/product.ts | Backend serializa como `category` (UUID string) | ⬜ |
| 3.2 | Remover campos inexistentes no backend de Product | types/product.ts | `averageRating`, `totalReviews` não existem no ProductResponse | ⬜ |
| 3.3 | Adicionar campos faltantes em Product/Variant | types/product.ts | `weight`, `height`, `width`, `length`, `alertEnabled`, `createdAt` | ⬜ |
| 3.4 | Revisar `Variant` type vs `ProductVariantResponse` | types/product.ts | Confirmar `@JsonProperty("id")` no backend | ⬜ |
| 3.5 | Alinhar `Order` type com `OrderResponse` | types/order.ts | Campos faltantes/desalinhados | ⬜ |
| 3.6 | Alinhar `Subscription` type com DTOs backend | types/subscription.ts | `SubscriptionPlanResponse`/`UserSubscriptionResponse` | ⬜ |
| 3.7 | Alinhar `CreatorMetrics/Commission/Coupon` com DTOs | types/creator*.ts | Verificar campos vs backend | ⬜ |
| 3.8 | Alinhar `Address` type com `AddressResponse` | types/address.ts | Verificar campos vs backend | ⬜ |
| 3.9 | Alinhar `Payment` type com DTOs backend | types/payment.ts | Verificar campos vs backend | ⬜ |

## FASE 4 - Tratamento de Erros Global (P1) ⏳

| # | Task | Arquivo | Detalhe | Status |
|---|------|---------|---------|--------|
| 4.1 | Criar `extractErrorMessage(error: unknown): string` | services/errorUtils.ts (novo) | Lê `.detail` do RFC 7807 ErrorResponse | ⬜ |
| 4.2 | Adicionar redirect para login no 401 interceptor | api.ts | Usuário fica em estado quebrado sem redirect | ⬜ |
| 4.3 | Adicionar handler para 403 no interceptor | api.ts | Sem handler global para Forbidden | ⬜ |
| 4.4 | Substituir `error.response?.data?.message` por `extractErrorMessage` | Pages + Services | `.message` não existe no ErrorResponse RFC 7807, campo correto é `.detail` | ⬜ |
| 4.5 | Padronizar notificações: usar apenas toast | Pages diversas | Remover `show-alert` event paralelo | ⬜ |
| 4.6 | Traduzir mensagens de erro em inglês para PT-BR | Checkout, Orders, Profile pages | ~10 strings em inglês na loja PT-BR | ⬜ |

## FASE 5 - Ajustes Menores (P2) ⏳

| # | Task | Arquivo | Detalhe | Status |
|---|------|---------|---------|--------|
| 5.1 | Remover params `slug` e `marketplace` do getProducts | productService.ts | Backend não reconhece estes query params | ⬜ |
| 5.2 | Corrigir `analyticsService` metadata | analyticsService.ts | Usar campos do `AnalyticsEventMetadata` (pagePath, referrer, label, value, category) | ⬜ |
| 5.3 | Corrigir `contactService.throw error.response?.data` | contactService.ts | Usar extractErrorMessage em vez de throw ErrorResponse cru | ⬜ |
| 5.4 | Avaliar `fetchMe()` - usar `/auth/me` | authService.ts | `UserProfileResponse` não tem `token`, `document`, `documentType` | ⬜ |
| 5.5 | Validar `shipping.price` e `shipping.serviceId` no checkout | CheckoutPage | Backend requer `price` (@NotNull) e `serviceId` (@NotBlank) | ⬜ |

---

## DETALHAMENTO DOS PROBLEMAS CRÍTICOS

### C1. `_error` / `error` - Variável incorreta no catch (~15 instâncias)
- **Arquivos:** authService.ts, orderService.ts, creatorService.ts, FavoritesContext.tsx, CartDrawer.tsx
- **Problema:** `catch (_error)` mas o corpo referencia `error` → `ReferenceError` em runtime
- **Impacto:** O catch crasha, erros escapam como unhandled rejection

### C2. `marketingService.ts:44` - Variável `msg` indefinida
- **Problema:** `throw new Error(msg)` mas a variável se chama `_message`
- **Impacto:** `ReferenceError` ao validar cupom com erro

### C3. `cartService.save()` - Formato do body incorreto
- **Problema:** Frontend envia `CartItem[]` (array direto), backend espera `{ items: CartItemSyncRequestDTO[] }`
- **Impacto:** **400 Bad Request** - carrinho nunca sincroniza com backend

### C4. `marketingService.validateCoupon()` - Nomes de campos errados
- Frontend envia: `{ code, userId, cartTotal, productIds }`
- Backend espera: `{ code, total, items }`
- **Impacto:** **400 Bad Request** - `total` é `@NotNull`, chega como `null`. Cupom **nunca funciona**

### C5. `productService.uploadMedia()` - Content-Type multipart incorreto
- **Problema:** Seta `Content-Type: multipart/form-data` manualmente sem boundary
- **Impacto:** **415 Unsupported Media Type** ou **400 Bad Request** no upload

### C6. `orderService.calculateShipping()` - Mapeamento snake_case vs camelCase
- Frontend lê: `opt.delivery_time`, `opt.free_shipping`, `opt.original_price`
- Backend retorna: `deliveryTime`, `freeShipping`, (não tem `original_price`)
- **Impacto:** Prazo de entrega e frete grátis sempre `undefined`

### C7. `Product` type - Campos críticos faltando/incorretos
- `categoryId` → backend serializa como `category` (UUID string)
- `averageRating` e `totalReviews` → **não existem** no `ProductResponse`
- `slug` → backend não retorna
- **Impacto:** Dados undefined propagam pela UI

### C8. `Variant` type - `variantId` vs `id`
- Backend `ProductVariantResponse` usa `variantId`, mas `@JsonProperty("id")` corrige
- Campo `weight/height/width/length` → backend retorna, frontend não tipa

### C9. Newsletter - Endpoint público mas requer autenticação
- `/newsletter` está em PUBLIC_ENDPOINTS (sem Bearer token)
- Backend `NewsletterController.subscribe()` tem `@PreAuthorize("isAuthenticated()")`
- **Impacto:** **401 Unauthorized** para usuários não logados

### C10. 4 services SEM tratamento de erro
- `subscriptionService.ts` (7 métodos), `addressService.ts` (4), `cardService.ts` (3), `blog.service.ts` (5)
- **Impacto:** Unhandled promise rejection = crash React

---

## DETALHAMENTO DOS PROBLEMAS HIGH

### H1. Campo `message` vs `detail` no ErrorResponse
- Backend retorna RFC 7807: `{ type, title, status, detail, instance, timestamp }`
- Frontend acessa `error.response?.data?.message` (campo não existe)
- **Impacto:** Mensagens de erro do backend são INVISÍVEIS ao usuário

### H2. `fetchMe()` usa `/users/profile` em vez de `/auth/me`
- `UserProfileResponse` NÃO tem `token`, `document`, `documentType`
- `setSession()` espera `LoginResponse` com `token`

### H3. 401 não redireciona para login
- Interceptor limpa `localStorage.user` mas NÃO redireciona
- **Impacto:** Usuário fica em estado quebrado na página

### H4. 403 não tratado no interceptor
- Sem handler global para Forbidden

### H5. `orderService.createOrder()` - shipping.price e shipping.serviceId
- Backend `CheckoutShippingRequest` requer `price` (@NotNull) e `serviceId` (@NotBlank)
- Frontend pode não enviar estes campos no objeto shipping
- **Impacto:** Potencial 400 Bad Request no checkout

### H6. `contactService.ts` e `marketingService.ts` - Throw do ErrorResponse cru
- `throw error.response?.data` passa objeto RFC 7807 inteiro como erro
- Consumidores tentam `.message` (inexistente)
