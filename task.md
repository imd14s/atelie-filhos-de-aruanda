# Tarefas de Correção - Checkstyle Backend

## Resumo das Violações

| Tipo de Violação | Quantidade |
|------------------|------------|
| ImportOrder | 1693 |
| ParameterName | 479 |
| LocalVariableName | 159 |
| MethodName | 87 |
| UnusedImports | 117 |
| **Total** | **2535** |

---

## Task 1: Corrigir ImportOrder em Services do Domínio
**Arquivos:** ~50 arquivos

Corrigir ordem de imports nos arquivos do domínio:
- `domain/auth/*`
- `domain/catalog/*`
- `domain/order/*`
- `domain/payment/*`
- `domain/shipping/*`

**Padrão correto:**
```
1. java.*
2. javax.*
3. org.*
4. com.atelie.ecommerce.domain.*
5. com.atelie.ecommerce.application.*
6. com.atelie.ecommerce.infrastructure.*
7. com.atelie.ecommerce.api.*
```

---

## Task 2: Corrigir ImportOrder em Application Services
**Arquivos:** ~80 arquivos

Corrigir ordem de imports nos services:
- `application/service/catalog/*`
- `application/service/order/*`
- `application/service/checkout/*`
- `application/service/auth/*`
- `application/service/marketing/*`

### Task 2.1: catalog/product
- ProductService.java ✓
- ProductVariantService.java ✓
- GtinGeneratorService.java

### Task 2.2: order
- OrderService.java ✓

### Task 2.3: checkout
- CheckoutService.java ✓

### Task 2.4: auth
- AuthService.java ✓
- PasswordResetService.java ✓

### Task 2.5: marketing
- EmailCampaignService.java ✓
- CouponService.java
- CommunicationService.java

---

## Task 3: Corrigir ImportOrder em Controllers e DTOs
**Arquivos:** ~60 arquivos

Corrigir ordem de imports:
- `api/admin/*`
- `api/auth/*`
- `api/catalog/*`
- `application/dto/*`

### Task 3.1: api/admin/*
- AdminController.java
- AdminUserController.java
- AdminOrderController.java
- AdminConfigController.java

### Task 3.2: api/catalog/*
- ProductController.java
- CategoryController.java

### Task 3.3: application/dto/*
- ProductResponse.java
- OrderRequest.java

---

## Task 4: Corrigir UnusedImports
**Arquivos:** ~40 arquivos

Remover imports não utilizados (117 violações):
- ProductService.java
- ProductVariantService.java
- AffiliateServiceImpl.java
- PublicConfigService.java
- InvoiceService.java
- OrderService.java
- E outros...

### Task 4.1: ProductService
- Remover imports não utilizados

### Task 4.2: OrderService
- Remover imports não utilizados

---

## Task 5: Corrigir ParameterName (id, key, cep, etc)
**Arquivos:** ~80 arquivos

Renomear parâmetros com menos de 4 caracteres:
- `id` → `userId`, `orderId`, `productId`
- `key` → `configKey`, `settingKey`
- `cep` → `postalCode`, `zipCode`
- `p` → `product`, `param`
- `val` → `value`, `amount`

### Task 5.1: ProductService / ProductVariantService
- `id` → `productId`, `variantId`
- `p` → `productEntity`
- `url` → `imageUrl`

### Task 5.2: Affiliate Services
- `id` → `affiliateId`, `couponId`, `commissionId`
- `c` → `commission`
- `val` → `amount`

### Task 5.3: Shipping Services
- `cep` → `postalCode`
- `p` → `productEntity`
- `opt` → `shippingOption`

### Task 5.4: Config Services
- `key` → `configKey`, `settingKey`
- `val` → `configValue`
- `env` → `environment`
- `map` → `configMap`

### Task 5.5: Order Services
- `id` → `orderId`
- `to` → `targetObject`

### Task 5.6: Payment Services
- `val` → `amount`
- `bin` → `cardBin`
- `raw` → `rawData`
- `ts` → `timestamp`
- `v1`/`v2` → `version`
- `b`/`hex` → `bytes`/`hexValue`

### Task 5.7: Analytics Services
- `g` → `group`
- `age` → `ageGroup`
- `dtf` → `dateTimeFormatter`

---

## Task 6: Corrigir LocalVariableName
**Arquivos:** ~30 arquivos

Renomear variáveis locais curtas:
- `v` → `variant`, `value`
- `p` → `product`, `param`
- `url` → `imageUrl`, `productUrl`
- `img` → `image`
- `cid` → `categoryId`
- `cep` → `postalCode`

### Task 6.1: ProductService
- `req` → `request`
- `img` → `imageFile`
- `cid` → `fileName`
- `url` → `imageUrl`
- `m` → `media`
- `v` → `variant`
- `p` → `productEntity`

### Task 6.2: Auth Services
- `now` → `currentTime`

### Task 6.3: Affiliate Services
- `now` → `currentTime`
- `c` → `commission`
- `val` → `amount`

### Task 6.4: Shipping Services
- `cep` → `postalCode`
- `p` → `productEntity`
- `opt` → `shippingOption`

### Task 6.5: Config Services
- `val` → `configValue`
- `v` → `value`
- `key` → `configKey`
- `map` → `configMap`

---

## Task 7: Corrigir MethodName (nome de métodos)
**Arquivos:** ~35 arquivos

Renomear métodos com menos de 5 caracteres:
- `save` → `saveEntity` ou `saveData`
- `list` → `listAll` ou `listEntities`
- `get` → `getData` ou `getById`
- `init` → `initialize`
- `log` → `logEvent`
- `of` → `ofEntity` (factory methods)

### Task 7.1: CategoryService
- `list` → `listAll`

### Task 7.2: FileStorageService
- `save` → `saveFile`

### Task 7.3: EcommerceApplication
- `main` → `mainMethod` (ou exceção)
- `init` → `initialize`

---

## Task 8: Corrigir métodos especiales em Repositories
**Arquivos:** ~30 repositories

Corrigir nomes de métodos Spring Data:
- `save` → `saveEntity`
- `findByCategory_Id` → `findByCategoryId`

### Task 8.1: ProductRepository
- `findByCategory_Id` → `findByCategoryId`

### Task 8.2: ProductVariantRepository
- `findByCategory_Id` → `findByCategoryId`

### Task 8.3: OrderRepository
- `findByCategory_Id` → `findByCategoryId`

---

## Task 9: Corrigir DTOs e Response Objects
**Arquivos:** ~15 arquivos

Corrigir factory methods e getters:
- `of` → `ofEntity`
- `id`, `sku`, `name`, `url`, `type`, `size` em métodos

---

## Task 10: Corrigir Application Main e Config
**Arquivos:** 3 arquivos

- EcommerceApplication.java
- TokenProvider.java
- LocalStorageService.java

Corrigir:
- `main` → `mainMethod` (ou adicionar exceção)
- `init` → `initialize`

---

## Observações

1. **Exceções necessárias:** Para métodos nativos do Java/Spring como `main`, `save` (Spring Data), `get`, `set` (DTOs), considere adicionar exceções no checkstyle.xml

2. **Prioridade sugerida:**
   - Task 4 (UnusedImports) - Mais simples
   - Task 1-3 (ImportOrder) - Automatizável
   - Task 5-7 (Nomenclatura) - Requer análise
   - Task 8-10 (Métodos especiais) - Requer cuidado

3. **Recomendação:** Considere afrouxar as regras para:
   - Métodos `save` em repositories (Spring Data JPA)
   - Métodos `get/set` em DTOs
   - Parâmetro `id` em métodos de serviço
   - Parâmetros amplamente aceitos: `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin`
