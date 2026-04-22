# Auditoria Checkstyle Backend - 851 Violações

## Resumo das Violações

| Tipo | Quantidade |
|------|------------|
| ImportOrder | 315 |
| ParameterName | 261 |
| MethodName | 49 |

---

## Agente 1: Corrigir ImportOrder

### Objetivo
Corrigir a ordem das importações para seguir o padrão: `java`, `javax`, `org`, `com`

### Grupos configurados no checkstyle.xml:
```
<property name="groups" value="java,javax,org,com"/>
```

### Erros comuns:
1. **"Ordem errada para a importação"** - Importação fora da ordem correta
2. **"Separação extra no grupo de importações"** - Linha em branco extra entre grupos

### Arquivos principais a corrigir (~150 arquivos):

**application/service:**
- auth/AuthService.java, PasswordResetService.java, UserApplicationService.java
- blog/BlogService.java
- cart/CartService.java
- catalog/category/CategoryService.java
- catalog/product/ProductService.java, ProductVariantService.java, GtinGeneratorService.java
- checkout/CheckoutService.java, CheckoutValidationService.java
- common/CleanupJob.java
- config/AiConfigService.java, PublicConfigService.java, ServiceProviderConfigService.java, ServiceRoutingRuleService.java, SystemConfigService.java
- crm/CustomerMessageService.java
- customer/UserAddressService.java
- dashboard/DashboardService.java
- feature/FeatureFlagService.java
- file/FileStorageService.java
- fiscal/FiscalIntegrationService.java, FiscalProviderFactory.java, InvoiceService.java, strategy/*.java
- integration/N8nService.java
- inventory/InventoryService.java, StockAlertService.java
- marketing/*.java (muitos arquivos)
- media/MediaApplicationService.java
- notification/StaffNotificationService.java
- order/OrderService.java, ReverseLogisticsService.java, ShippingAutomationService.java
- payment/PaymentService.java, MercadoPagoCustomerClient.java
- review/ReviewService.java
- settings/PaymentSettingsService.java
- shipping/ShippingService.java, J3FlexCepService.java
- subscription/*.java
- user/*.java

**domain:**
- customer/model/UserAddress.java

**infrastructure:**
- bootstrap/AdminBootstrap.java, AffiliateProgramSeeder.java
- config/OpenApiConfig.java, SchedulerConfig.java, security/SecurityConfig.java
- payment/MercadoPagoGatewayAdapter.java
- persistence/* (muitos arquivos)
- security/*.java
- service/*.java
- storage/S3StorageService.java
- tenant/TenantFilter.java

---

## Agente 2: Corrigir ParameterName

### Objetivo
Corrigir nomes de parâmetros que não seguem o padrão `^[a-z][a-zA-Z0-9]{3,}$` (mínimo 4 caracteres, camelCase)

### Erros comuns:
Parâmetros com menos de 4 caracteres: `id`, `dto`, `row`, `sub`, `sig`, `cep`, `url`, `t`, `now`

### Violações por arquivo:

**application/service/admin/AdminUserService.java:**
- Linha 78: parâmetro `id`
- Linha 109: parâmetro `id`

**application/service/admin/AdminProviderService.java:**
- Linha 47: parâmetro `id`
- Linha 80: parâmetro `id`
- Linha 103: parâmetro `id`
- Linha 126: parâmetro `id`

**application/service/blog/BlogService.java:**
- Linha 71: parâmetro `id`
- Linha 110: parâmetro `id`
- Linha 175: parâmetro `id`
- Linha 216: parâmetro `id`
- Linha 230: parâmetro `id`
- Linha 340: parâmetro `id`
- Linha 347: parâmetro `id`

**application/service/marketing/EmailQueueService.java:**
- Linha 34: parâmetro `id`
- Linha 45: parâmetro `id`
- Linha 88: parâmetro `now`

**application/service/marketing/NewsletterService.java:**
- Linha 137: parâmetro `id`

**application/service/marketing/SubscriptionService.java:**
- Linha 57: parâmetro `sub`
- Linha 108: parâmetro `sub`
- Linha 125: parâmetro `sub`

**application/service/marketing/CouponService.java:**
- Linha 64: parâmetro `id`
- Linha 74: parâmetro `id`
- Linha 94: parâmetro `id`
- Linha 102: parâmetro `id`

**application/service/marketing/EmailCampaignService.java:**
- Linha 40: parâmetros `id`, `dto`
- Linha 59: parâmetro `id`
- Linha 73: parâmetro `id`

**application/service/marketing/EmailTemplateService.java:**
- Linha 30: parâmetro `id`
- Linha 46: parâmetro `id`

**application/service/marketing/EmailSignatureService.java:**
- Linha 33: parâmetro `id`
- Linha 39: parâmetro `id`
- Linha 43: parâmetro `sig`

**application/service/subscription/SubscriptionPlanService.java:**
- Linha 44: parâmetro `id`
- Linha 78: parâmetro `id`
- Linha 104: parâmetro `id`
- Linha 110: parâmetro `id`
- Linha 143: parâmetro `id`

**application/service/subscription/SubscriptionCustomizationService.java:**
- Linha 182: parâmetro `id`

**application/service/subscription/SubscriptionAddressListener.java:**
- Linha 89: parâmetro `cep`

**application/service/subscription/SubscriptionPriceCalculator.java:**
- Linha 77: parâmetro `cep`

**application/service/subscription/UserSubscriptionService.java:**
- Linha 150: parâmetro `id`
- Linha 163: parâmetro `id`

**application/service/subscription/AdminActiveSubscriptionsService.java:**
- Linha 56: parâmetro `row`

**application/service/ai/GeminiIntegrationService.java:**
- Linha 183: parâmetro `url`
- Linha 232: parâmetro `t`

---

## Agente 3: Corrigir MethodName

### Objetivo
Corrigir nomes de métodos que não seguem o padrão `^[a-z][a-zA-Z0-9]{4,}$` (mínimo 5 caracteres, camelCase)

### Violações (49 métodos):

**application/service/admin/dto/AdminSummaryData.java:**
- Linha 15: método `of` (deve ter pelo menos 5 caracteres)

Verifique todos os arquivos com [MethodName] para outras violações.

---

## Regra Checkstyle Aplicada

Padrão ParameterName: `^[a-z][a-zA-Z0-9]{3,}$`
- Mínimo 4 caracteres
- Deve começar com letra minúscula
- Apenas letras e números

Padrão MethodName: `^[a-z][a-zA-Z0-9]{4,}$`
- Mínimo 5 caracteres
- Deve começar com letra minúscula
- Apenas letras e números

---

## Observações

1. A correção de `ParameterName` e `MethodName` pode quebrar código existente se os nomes forem usados em outros lugares
2. Para parâmetros curtos como `id`, considere renomear para `idValue`, `idParam`, etc.
3. Após correção, execute `mvn checkstyle:check` para validar