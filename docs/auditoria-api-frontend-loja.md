# 📋 Auditoria de APIs - Frontend LOJA (Ecommerce)

## Resumo Executivo

Este documento lista apenas as chamadas de API relevantes para o **frontend da loja** (não-admin). Endpoints de administração, dashboard e gestão não são incluídos.

---

## 1. ENDPOINTS JA UTILIZADOS PELO FRONTEND ✅

### 1.1 authService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/auth/register` | ✅ OK |
| POST | `/auth/verify` | ✅ OK |
| POST | `/auth/login` | ✅ OK |
| POST | `/auth/sessions/google` | ✅ OK |
| GET | `/auth/me` | ✅ OK |
| POST | `/auth/logout` | ✅ OK |
| POST | `/auth/password-reset/request` | ✅ OK |
| POST | `/auth/password-reset/reset` | ✅ OK |
| GET | `/addresses` | ✅ OK |
| POST | `/addresses` | ✅ OK |
| PUT | `/addresses/{id}` | ✅ OK |
| DELETE | `/addresses/{id}` | ✅ OK |
| GET | `/customer/cards` | ✅ OK |
| DELETE | `/customer/cards/{id}` | ✅ OK |
| GET | `/favorites` | ✅ OK |
| POST | `/favorites` | ✅ OK |

### 1.2 productService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/products` | ✅ OK |
| GET | `/products/{id}` | ✅ OK |
| GET | `/categories` | ✅ OK |
| GET | `/reviews/product/{productId}` | ✅ OK |
| POST | `/reviews` | ✅ OK |
| POST | `/media/upload` | ✅ OK |

### 1.3 cartService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/cart` | ✅ OK |
| PUT | `/cart` | ✅ OK |
| DELETE | `/cart` | ✅ OK |

### 1.4 orderService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/checkout/process` | ✅ OK |
| GET | `/orders/me` | ✅ OK |
| GET | `/orders/{orderId}` | ✅ OK |
| PUT | `/orders/{orderId}/cancel` | ✅ OK |
| PUT | `/orders/{orderId}/delivered` | ✅ OK |
| POST | `/shipping/quotes` | ✅ OK |
| GET | `/history/my` | ✅ OK |
| POST | `/history` | ✅ OK |
| DELETE | `/history/my` | ✅ OK |
| GET | `/config/public/mercado-pago/public-key` | ✅ OK |
| GET | `/config/public/mercado-pago/installments` | ✅ OK |

### 1.5 subscriptionService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/subscription-plans` | ✅ OK |
| GET | `/subscription-plans/{id}` | ✅ OK |
| GET | `/subscriptions/my` | ✅ OK |
| POST | `/subscriptions` | ✅ OK |
| PATCH | `/subscriptions/{id}/status` | ✅ OK |

### 1.6 blogService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/blog/categories` | ✅ OK |
| GET | `/blog/posts` | ✅ OK |
| GET | `/blog/posts/{slug}` | ✅ OK |
| GET | `/blog/posts/{postId}/comments` | ✅ OK |
| POST | `/blog/posts/{postId}/comments` | ✅ OK |

### 1.7 contactService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/contact` | ✅ OK |

### 1.8 marketingService.ts
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/newsletter/subscriptions` | ✅ OK |
| POST | `/marketing/coupons/validations` | ✅ OK |
| GET | `/marketing/coupons/me` | ✅ OK |

---

## 2. NOVOS ENDPOINTS FASE 4 - LOJA

### 2.1 Planos de Assinatura (SubscriptionPlanController)

Endpoints que o frontend da loja PRECISA usar:

| Método | Endpoint | Descrição | Necessário? |
|--------|----------|-----------|-------------|
| GET | `/subscription-plans/active` | Lista planos ativos | ✅ SIM - Home/Checkout |
| POST | `/subscription-plans/{id}/calculate` | Calcular preço | ✅ SIM - Checkout |

### 2.2 Customização (SubscriptionCustomizationController)

| Método | Endpoint | Descrição | Necessário? |
|--------|----------|-----------|-------------|
| GET | `/subscription-plans/{id}/templates` | Templates disponíveis | ✅ SIM |
| GET | `/subscription-plans/customize/calculate` | Calcular personalização | ✅ SIM |
| POST | `/subscription-plans/{id}/customize` | Criar personalização | ✅ SIM |
| POST | `/subscription-plans/customize/confirm` | Confirmar | ✅ SIM |
| GET | `/subscription-plans/customizations` | Minhas customizações | ✅ SIM |

---

## 3. MUDANÇAS NECESSARIAS NO FRONTEND LOJA

### 3.1 subscriptionService.ts - Adicionar:

```typescript
// subscriptionService.ts - adicionar métodos:

getActivePlans: () => 
  api.get('/subscription-plans/active', { headers: TENANT_HEADER }).then(r => r.data),

calculatePrice: (planId: string, data: {
  frequency: string;
  selectedProducts?: { productId: string; quantity: number }[];
  shippingCost?: number;
  adminPaysShipping?: boolean;
}) => 
  api.post(`/subscription-plans/${planId}/calculate`, data, { headers: TENANT_HEADER }).then(r => r.data),

getTemplates: (planId: string) =>
  api.get(`/subscription-plans/${planId}/templates`, { headers: TENANT_HEADER }).then(r => r.data),

calculateCustomization: (params: {
  templateId: string;
  planId: string;
  selectedProductIds?: string[];
  frequency?: string;
  quantity?: number;
}) =>
  api.get('/subscription-plans/customize/calculate', { params, headers: TENANT_HEADER }).then(r => r.data),

createCustomization: (planId: string, data: {
  templateId: string;
  planId: string;
  selectedProductIds: string[];
  frequency: string;
  quantity: number;
  notes?: string;
}) =>
  api.post(`/subscription-plans/${planId}/customize`, data, { headers: TENANT_HEADER }).then(r => r.data),

confirmCustomization: (data: any, userId: string) =>
  api.post(`/subscription-plans/customize/confirm?userId=${userId}`, data, { headers: TENANT_HEADER }).then(r => r.data),

getUserCustomizations: (userId: string) =>
  api.get('/subscription-plans/customizations', { params: { userId }, headers: TENANT_HEADER }).then(r => r.data),
```

---

## 4. DUPLICATAS ENCONTRADAS

### 4.1 addressService.ts (Desnecessário)
Duplicado do `authService.address.*` - **pode remover**

### 4.2 cardService.ts (Desnecessário)
Duplicado do `authService.cards.*` - **pode remover**

---

## 5. RESUMO

| Categoria | Total | OK | Precisa Adicionar |
|-----------|-------|----|-------------------|
| Endpoints existentes | 50+ | ✅ 50+ | 0 |
| Novos FASE 4 | 7 | ❌ 0 | 7 |

### Ações Necessárias:
1. ✅ Nenhum endpoint existente precisa de mudança
2. ❌ Adicionar 7 novos métodos ao subscriptionService.ts
3. ⚠️ Remover services duplicados (opcional)

---

**Data:** 2026-04-07
**Escopo:** Frontend LOJA apenas (sem admin/dashboard)