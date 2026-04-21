## 4. BACKEND - Correções Checkstyle (PARA AGENTES)

### Configuração Lint
- **Comando:** `cd backend && mvn checkstyle:check`
- **Regra:** Mínimo 4 caracteres para nomes de variáveis, parâmetros e métodos
- **Padrão:** camelCase

### Violações Detectadas (~150+)

#### Agente Backend 1: Product & Category Services
**Arquivos:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/product/ProductService.java` (~50 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/product/ProductVariantService.java` (~2 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/product/GtinGeneratorService.java` (~4 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/category/CategoryService.java` (~3 violações)

**Violações comuns:**
- `v`, `ve` → `variantItem`, `variantEntity`
- `id` → `itemId`, `productId`, `categoryId` (parâmetros)
- `url` → `imageUrl`, `mediaUrl`
- `m` → `mediaItem`
- `p` → `productItem`

#### Agente Backend 2: Auth & User Services
**Arquivos:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/auth/AuthService.java` (~1 violação)
- `backend/src/main/java/com/atelie/ecommerce/application/service/user/UserService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/user/UserPromotionService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/user/UserDeletionService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/user/UserProfileService.java` (~0 violações)

**Violações comuns:**
- `now` → `currentDate`, `now`

#### Agente Backend 3: Affiliate Services
**Arquivos:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/AffiliateService.java` (~8 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/AffiliateCouponService.java` (~1 violação)
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/AffiliateCommissionService.java` (~1 violação)
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/impl/AffiliateServiceImpl.java` (~6 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/impl/AffiliateCommissionServiceImpl.java` (~2 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/impl/AffiliateCouponServiceImpl.java` (~1 violação)
- `backend/src/main/java/com/atelie/ecommerce/application/service/affiliate/impl/AffiliateMetricsServiceImpl.java` (~2 violações)

**Violações comuns:**
- `id` → `affiliateId`, `couponId`, `commissionId`
- `c` → `commissionItem`
- `val` → `commissionValue`

#### Agente Backend 4: Shipping & Config Services
**Arquivos:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/shipping/ShippingService.java` (~4 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/shipping/J3FlexCepService.java` (~3 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/shipping/MelhorEnvioAuthService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/config/DynamicConfigService.java` (~10 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/config/SystemConfigService.java` (~3 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/config/ServiceRoutingRuleService.java` (~2 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/config/ServiceProviderConfigService.java` (~3 violações)

**Violações comuns:**
- `cep` → `zipCode`
- `p` → `shippingProduct`
- `opt` → `shippingOption`
- `val` → `configValue`
- `key` → `configKey`, `settingKey`

#### Agente Backend 5: Other Services (Marketplace, Fiscal, etc)
**Arquivos:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/CouponService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/payment/PaymentService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/checkout/CheckoutService.java` (~0 violações)
- `backend/src/main/java/com/atelie/ecommerce/application/service/media/MediaApplicationService.java` (~1 violação)
- `backend/src/main/java/com/atelie/ecommerce/application/service/inventory/InventoryService.java` (~0 violações)

---

## Notas

- **Testes NÃO devem ser modificados** (fonte de verdade por pre.md)
- **Backend NÃO modificar sem autorização** (requer aprovação)
- Priorizar serviços (services/) primeiro, depois páginas

## 5. FRONTEND - Correções ESLint (PARA AGENTES)

### Situação Atual (após correção humana)
- **Total de erros:** 80 erros, 78 warnings
- **Já corrigido:** ~30 erros (por humana + 2 agentes)
- **RESTANTE:** ~50 erros (para outros agentes)

### Configuração Lint
- **Comando:** `cd frontend && npm run lint`
- **Regras ativas:**
  - `id-length`: mínimo 4 caracteres para identificadores
  - `no-unused-vars`: variáveis não usadas são erros
  - `prefer-const`: usar const quando não há reatribuição

### Erros Atuais (80 erros, 78 warnings)

---

### Agente Frontend 1: Componentes Core
**Arquivos (~28 erros):**
- `src/components/AuthModal.tsx` (~5 erros)
  - successMessage, showPassword → remover estados não usados
  - underscore props em callbacks não utilizados
- `src/components/CartDrawer.tsx` (~2 erros)
  - cart, quantityError → prefixar com underscore
- `src/components/Header.tsx` (~1 erro)
  - setState em effect (warning, não bloqueante)
- `src/components/CreatorGuard.tsx` (~1 erro)
  - fallback → prefixar com underscore
- `src/components/FilterSidebar.tsx` (~1 erro)
  - slug → prefixar com underscore
- `src/context/UIContext.tsx` (~4 erros)
  - _open, _cart, user → estados não usados (são parte da interface)
- `src/context/ToastContext.tsx` (~2 erros)
  - message, type → prefixar com underscore
- `src/context/FavoritesContext.tsx` (~4 erros)
  - productId, variantId, product → prefixar com underscore

**Comandos de verificação:**
```bash
cd frontend && npm run lint 2>&1 | grep "components/AuthModal\|components/CartDrawer\|components/Header\|context/UIContext\|context/ToastContext\|context/FavoritesContext"
```

**Correções comuns:**
- Variáveis não usadas → remover ou prefixar com `_`
- Parâmetros de callback não usados → prefixar com `_`
- Imports não utilizados → remover da linha de import

---

### Agente Frontend 2: Páginas Principais
**Arquivos (~18 erros):**
- `src/pages/CheckoutPage.tsx` (~5 erros)
  - translateMPError, cardForm, setFormKey → prefixar com underscore
  - NodeJS → adicionar tipo correto ou remover
  - CardFormInstance → verificar import
- `src/pages/ProductPage.tsx` (~4 erros)
  - added, availableAttributes → prefixar com underscore
  - _cardError → remover completamente
- `src/pages/OrdersPage.tsx` (~2 erros)
  - error, handleAddAllToCart → prefixar com underscore
- `src/pages/SavedCardsPage.tsx` (~2 erros)
  - e, err → prefixar com underscore
  - empty block → adicionar comentário ou usar variável
- `src/pages/ProfilePage.tsx` (~3 erros)
  - _updatedData, err → prefixar com underscore

**Comandos de verificação:**
```bash
cd frontend && npm run lint 2>&1 | grep "pages/CheckoutPage\|pages/ProductPage\|pages/OrdersPage\|pages/SavedCardsPage\|pages/ProfilePage"
```

**Correções específicas:**

#### CheckoutPage.tsx
```typescript
// Remover imports não usados
import { ... } from 'lucide-react';

// Prefixar funções não usadas
const _translateMPError = ...
const _cardForm = ...
const _setFormKey = ...

// Adicionar NodeJS ao ambiente ou usar tipo correto
// No vite-env.d.ts ou eslint.config.js
```

#### ProductPage.tsx
```typescript
// Remover estado added completamente se não usado
// OU usar em algum lugar do JSX
const [added, setAdded] = useState<boolean>(false);

// Remover availableAttributes completamente
// OU usar no componente
```

---

### Agente Frontend 3: Páginas Secundárias
**Arquivos (~12 erros):**
- `src/pages/ReviewsPage.tsx` (~2 erros)
  - Erro: variável antes de declarada → mover fetchReviews antes do useEffect
- `src/pages/SubscriptionsPage.tsx` (~2 erros)
  - Mesmo erro: variável antes deurada
- `src/pages/AddressesPage.tsx` (~1 erro)
  - Mesmo erro de variável
- `src/pages/SubscriptionDetailPage.tsx` (~1 erro)
  - serverMessage → prefixar com underscore
- `src/pages/VerifyNewsletter.tsx` (~1 erro)
  - setState em effect (react-hooks/set-state-in-effect)
- `src/pages/UnsubscribeNewsletter.tsx` (~1 erro)
  - Mesmo problema de setState em effect
- `src/pages/OrderDetailPage.tsx` (~1 erro)
  - NodeJS não definido

**Correção padrão (variável antes declarada):**
```typescript
// ERRADO (gera erro):
useEffect(() => { fetchData(); }, []);
const fetchData = () => { ... };

// CORRETO:
const fetchData = () => { ... };
useEffect(() => { fetchData(); }, []);
```

---

### Agente Frontend 4: Hooks & Utils
**Arquivos (~10 erros):**
- `src/main.tsx` (~2 erros)
  - Function type → usar tipo mais específico
- `src/utils/debounce.ts` (~3 erros)
  - args, value → prefixar com underscore
  - NodeJS não definido
- `src/utils/gtag.ts` (~1 erro)
  - arguments → usar rest parameters
- `src/utils/productUtils.ts` (~1 erro)
  - title → prefixar com underscore
- `src/hooks/useMercadoPago.ts` (~1 erro)
  - useMemo não usado
  - MercadoPagoInstance não definido

**Correção Utils:**
```typescript
// debounce.ts - adicionar NodeJS aos globals
/// <reference types="node" />

// gtag.ts - usar rest parameters
function trackEvent(...args: any[]) { ... }
```

---

### Agente Frontend 5: Services & Types
**Arquivos (~8 erros):**
- `src/services/cartService.ts` (~4 erros)
  - analyticsService → remover
  - error → prefixar
  - prefer-const: cartData, cart
  - userId → prefixar
- `src/services/contactService.ts` (~1 erro)
  - AxiosError não usado
- `src/types/mercadopago.d.ts` (~5 erros)
  - field, value, options, publicKey não usados

**Correção cartService:**
```typescript
// Remover analyticsService do import
import { cartService } from '../services/cartService';

// Usar const em vez de let
const cartData = ...
const cart = ...

// Prefixar parâmetros não usados
function getCart(userId: string) { ... }
function getCart(_userId: string) { ... }
```

---

### Comandos de Verificação Global
```bash
# Ver todos os erros
cd frontend && npm run lint

# Contar erros
cd frontend && npm run lint 2>&1 | grep "error   " | grep -v "warning" | wc -l

# Ver erros por arquivo
cd frontend && npm run lint 2>&1 | grep "^/home" | sort | uniq

# Ver erros por tipo
cd frontend && npm run lint 2>&1 | grep "error   " | awk '{print $NF}' | sort | uniq -c | sort -rn
```

---

### Checklist de Verificação por Agente

- [ ] Rodar `npm run lint` antes de iniciar
- [ ] Rodar `npm run lint` após cada correção
- [ ] Verificar se o código continua compilando (`npm run typecheck`)
- [ ] Não modificar testes (*.test.tsx)
- [ ] Não modificar arquivos que já estão funcionando
- [ ] Commitar alterações regularmente

---

### Notas Importantes

1. **Erros complexos (não bloquearãobuild):**
   - react-hooks/set-state-in-effect → warning apenas
   - react-refresh/only-export-components → warning apenas

2. **Erros que requerem atenção especial:**
   - NodeJS não definido → adicionar types/node ou usar tipo correcto
   - CardFormInstance → verificar em mercadopago.d.ts
   - Function type → substituir por tipos específicos

3. **Ordem recomendada:**
   1. Agente 1 (componentes core) - mais erros, impacto amplo
   2. Agente 2 (páginas principais) - alto uso
   3. Agente 3 (páginas secundárias) - correção padrão
   4. Agente 4 (hooks/utils) - tipos e configurações
   5. Agente 5 (services) - menor impacto

---

## Fim das Correções ESLint