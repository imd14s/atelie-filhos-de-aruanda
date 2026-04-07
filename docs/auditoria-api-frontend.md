# 📋 Auditoria de APIs - Frontend vs Backend

## Resumo Executivo

Este documento lista todas as chamadas de API utilizadas pelo frontend da loja e identifica as mudanças necessárias para adequação ao backend.

---

## 1. CHAMADAS DE API DO FRONTEND (JA EXISTENTES NO BACKEND)

### 1.1 authService.ts ✅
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

### 1.2 productService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/products` | ✅ OK |
| GET | `/products/{id}` | ✅ OK |
| GET | `/categories` | ✅ OK |
| GET | `/reviews/product/{productId}` | ✅ OK |
| POST | `/reviews` | ✅ OK |
| POST | `/media/upload` | ✅ OK |

### 1.3 cartService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/cart` | ✅ OK |
| PUT | `/cart` | ✅ OK |
| DELETE | `/cart` | ✅ OK |

### 1.4 orderService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/checkout/process` | ✅ OK |
| GET | `/orders/me` | ✅ OK |
| GET | `/orders/{orderId}` | ✅ OK |
| PUT | `/orders/{orderId}/cancel` | ✅ OK |
| PUT | `/orders/{orderId}/delivered` | ✅ OK |
| POST | `/shipping/quote` | ✅ OK |
| GET | `/history/my` | ✅ OK |
| POST | `/history` | ✅ OK |
| DELETE | `/history/my` | ✅ OK |
| GET | `/config/public/mercado-pago/public-key` | ✅ OK |
| GET | `/config/public/mercado-pago/installments` | ✅ OK |

### 1.5 subscriptionService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/subscription-plans` | ✅ OK |
| GET | `/subscription-plans/{id}` | ✅ OK |
| GET | `/subscriptions/my` | ✅ OK |
| POST | `/subscriptions` | ✅ OK |
| PATCH | `/subscriptions/{id}/status` | ✅ OK |

### 1.6 blogService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| GET | `/blog/categories` | ✅ OK |
| GET | `/blog/posts` | ✅ OK |
| GET | `/blog/posts/{slug}` | ✅ OK |
| GET | `/blog/posts/{postId}/comments` | ✅ OK |
| POST | `/blog/posts/{postId}/comments` | ✅ OK |

### 1.7 contactService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/contact` | ✅ OK |

### 1.8 marketingService.ts ✅
| Método | Endpoint | Status |
|--------|----------|--------|
| POST | `/newsletter/subscribe` | ✅ OK |
| POST | `/marketing/coupons/validate` | ✅ OK |
| GET | `/marketing/coupons/my-coupons` | ✅ OK |

---

## 2. NOVOS ENDPOINTS FASE 4 - PRECISAM SER IMPLEMENTADOS NO FRONTEND

### 2.1 Planos Customizáveis (Subscription Plans)

O backend agora possui os seguintes endpoints que o frontend NÃO está utilizando:

| Método | Endpoint | Descrição | Ação no Frontend |
|--------|----------|-----------|------------------|
| GET | `/api/subscription-plans/active` | Listar planos ativos | **PRECISA adicionar** |
| POST | `/api/subscription-plans/{id}/calculate` | Calcular preço personalizado | **PRECISA adicionar** |
| GET | `/api/subscription-plans/{id}/templates` | Listar templates de um plano | **PRECISA adicionar** |
| POST | `/api/subscription-plans/{id}/templates` | Criar template (admin) | **PRECISA adicionar** (admin) |
| GET | `/api/subscription-plans/templates/{templateId}` | Buscar template | **PRECISA adicionar** |
| PUT | `/api/subscription-plans/templates/{templateId}` | Atualizar template (admin) | **PRECISA adicionar** (admin) |
| DELETE | `/api/subscription-plans/templates/{templateId}` | Deletar template (admin) | **PRECISA adicionar** (admin) |

### 2.2 Personalização de Assinaturas (Subscription Customization)

Novos endpoints para customização de planos:

| Método | Endpoint | Descrição | Ação no Frontend |
|--------|----------|-----------|------------------|
| GET | `/api/subscription-plans/{id}/customize` | Buscar personalização | **PRECISA adicionar** |
| POST | `/api/subscription-plans/{id}/customize` | Criar personalização | **PRECISA adicionar** |
| GET | `/api/subscription-plans/customize/calculate` | Calcular preço | **PRECISA adicionar** |
| POST | `/api/subscription-plans/customize/confirm` | Confirmar personalização | **PRECISA adicionar** |
| GET | `/api/subscription-plans/customizations` | Listar personalizações do usuário | **PRECISA adicionar** |
| GET | `/api/subscription-plans/customizations/{id}` | Buscar personalização específica | **PRECISA adicionar** |

---

## 3. MUDANÇAS NECESSÁRIAS NO FRONTEND

### 3.1 subscriptionService.ts - Atualizações Necessárias

```typescript
// Adicionar novos métodos ao subscriptionService.ts:

const subscriptionService = {
  // ... métodos existentes ...

  // NOVOS MÉTODOS FASE 4:
  
  // Planos ativos
  getActivePlans: (): Promise<SubscriptionPlan[]> =>
    api.get('/subscription-plans/active', { headers: TENANT_HEADER }).then(r => r.data),

  // Calcular preço
  calculatePrice: (planId: string, data: CalculateRequest): Promise<CalculateResponse> =>
    api.post(`/subscription-plans/${planId}/calculate`, data, { headers: TENANT_HEADER }).then(r => r.data),

  // Templates
  getTemplates: (planId: string): Promise<SubscriptionPlanTemplate[]> =>
    api.get(`/subscription-plans/${planId}/templates`, { headers: TENANT_HEADER }).then(r => r.data),

  getTemplate: (templateId: string): Promise<SubscriptionPlanTemplate> =>
    api.get(`/subscription-plans/templates/${templateId}`, { headers: TENANT_HEADER }).then(r => r.data),

  // Customização
  customize: (planId: string, data: CustomizationRequest): Promise<SubscriptionCustomization> =>
    api.post(`/subscription-plans/${planId}/customize`, data, { headers: TENANT_HEADER }).then(r => r.data),

  calculateCustomization: (params: CalculateCustomizationParams): Promise<CustomizationCalculateResponse> =>
    api.get('/subscription-plans/customize/calculate', { params, headers: TENANT_HEADER }).then(r => r.data),

  confirmCustomization: (data: CustomizationRequest, userId: string): Promise<SubscriptionCustomization> =>
    api.post(`/subscription-plans/customize/confirm?userId=${userId}`, data, { headers: TENANT_HEADER }).then(r => r.data),

  getUserCustomizations: (userId: string): Promise<SubscriptionCustomization[]> =>
    api.get('/subscription-plans/customizations', { params: { userId }, headers: TENANT_HEADER }).then(r => r.data),

  getCustomization: (id: string, userId: string): Promise<SubscriptionCustomization> =>
    api.get(`/subscription-plans/customizations/${id}`, { params: { userId }, headers: TENANT_HEADER }).then(r => r.data),
};
```

### 3.2 Types Necessários

Adicionar novos tipos em `frontend/src/types/subscription.ts`:

```typescript
export interface SubscriptionPlanTemplate {
  id: string;
  planId: string;
  minProducts: number;
  maxProducts: number;
  basePrice: number;
  preSelectedProductIds?: string[];
  availableFrequencies?: string[];
  allowCustomization: boolean;
  requireApproval: boolean;
  description?: string;
  active: boolean;
}

export interface SubscriptionCustomization {
  id: string;
  userId?: string;
  templateId: string;
  planId: string;
  selectedProductIds: string[];
  frequency: string;
  quantity: number;
  calculatedTotal: number;
  basePrice: number;
  discountAmount: number;
  shippingCost: number;
  status: 'DRAFT' | 'CONFIRMED' | 'ACTIVE' | 'CANCELLED';
  notes?: string;
  createdAt: string;
  updatedAt: string;
  planName?: string;
  planImageUrl?: string;
  minProducts?: number;
  maxProducts?: number;
  availableFrequencies?: string[];
}

export interface CalculateRequest {
  frequency: string;
  selectedProducts: { productId: string; quantity: number }[];
  shippingCost?: number;
  adminPaysShipping?: boolean;
}

export interface CalculateResponse {
  planId: string;
  planName: string;
  basePrice: number;
  productsPrice: number;
  subtotal: number;
  frequencyDiscountPercentage: number;
  frequencyDiscountAmount: number;
  subtotalWithDiscount: number;
  adminPaysShipping: boolean;
  shippingCost: number;
  finalPrice: number;
  isValid: boolean;
  validationMessage?: string;
}

export interface CustomizationRequest {
  templateId: string;
  planId: string;
  selectedProductIds: string[];
  frequency: string;
  quantity: number;
  notes?: string;
}

export interface CalculateCustomizationParams {
  templateId: string;
  planId: string;
  selectedProductIds?: string[];
  frequency?: string;
  quantity?: number;
}

export interface CustomizationCalculateResponse {
  templateId: string;
  planId: string;
  planName: string;
  planImageUrl?: string;
  minProducts: number;
  maxProducts: number;
  availableFrequencies: string[];
  selectedProductIds?: string[];
  frequency?: string;
  quantity: number;
  basePrice: number;
  productsPrice: number;
  discountPercentage: number;
  discountAmount: number;
  shippingCost: number;
  finalPrice: number;
  isValid: boolean;
  validationMessage?: string;
}
```

### 3.3 Páginas que Precisam de Atualização

1. **SubscriptionCheckoutPage.tsx** - Usar novos endpoints de cálculo
2. **AtelieSubscribePage.tsx** - Listar planos ativos e templates
3. **SubscriptionDetailPage.tsx** - Exibir personalizações do usuário
4. **SubscriptionsPage.tsx** - Exibir assinaturas ativas

---

## 4. VERIFICAÇÃO DE DUPLICATAS

### 4.1 addressService.ts (Duplicado)
O serviço `addressService.ts` é duplicado. O `authService.ts` já tem os mesmos métodos:
- `addressService.list()` → `authService.address.get()`
- `addressService.create()` → `authService.address.create()`
- `addressService.update()` → `authService.address.update()`
- `addressService.delete()` → `authService.address.delete()`

**Recomendação:** Remover `addressService.ts` e usar `authService.address.*`

### 4.2 cardService.ts (Duplicado)
O serviço `cardService.ts` é duplicado. O `authService.ts` já tem os mesmos métodos:
- `cardService.listCards()` → `authService.cards.get()`
- `cardService.saveCard()` → `authService.cards.create()` (não existe)
- `cardService.deleteCard()` → `authService.cards.delete()`

**Recomendação:** Refatorar para usar `authService.cards.*` ou manter por enquanto

---

## 5. RESUMO DE AÇÕES

| Ação | Prioridade | Esforço |
|------|------------|---------|
| Adicionar `getActivePlans` ao subscriptionService | Alta | 1h |
| Adicionar `calculatePrice` ao subscriptionService | Alta | 1h |
| Adicionar métodos de templates ao subscriptionService | Alta | 2h |
| Adicionar métodos de customização ao subscriptionService | Alta | 3h |
| Adicionar novos tipos TypeScript | Alta | 1h |
| Atualizar SubscriptionCheckoutPage | Média | 2h |
| Atualizar AtelieSubscribePage | Média | 2h |
| Atualizar SubscriptionDetailPage | Média | 1h |
| Remover duplicatas (addressService) | Baixa | 30min |

---

**Data da Auditoria:** 2026-04-07
**Status:** Parcialmente Implementado - Frontend precisa de atualizações para FASE 4