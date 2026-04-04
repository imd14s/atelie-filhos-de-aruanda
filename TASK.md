# 🛡️ AUDITORIA MEGA E PLANO DE REFATORAÇÃO (Backend API & Clean Architecture)

> [!IMPORTANT]
> **REGRAS DE CONDUTA DO AGENTE NESTA REVISÃO:**
> 1. Tolerância ZERO para o tipo `Map` em representações de Request ou Response na camada de API. Use apenas `DTOs` estritamente tipados.
> 2. Padrão Absoluto **RESTful**: Todos os endpoints de criação usam `POST`, atualizações completas `PUT`, atualizações parciais `PATCH`, e deleções `DELETE`. As URLs não devem conter verbos (ex: `/create`, `/update`, `/reset`).
> 3. Respeito MÁXIMO da **Clean Architecture**: Nenhum arquivo da pasta `/api` pode importar diretórios ou pacotes originários de `/infrastructure` ou `/serviceengine`. Controladores da API só veem Mappers, Serviços (`/application`) e DTOs.
> 4. A camada `/application` NÃO deve importar Entities de `/infrastructure`. Deve trabalhar apenas com Domain Models e Ports/Gateways.
> 5. Scripts Inflexíveis: O projeto inteiro só se dá por concluído se o `pre-push.sh` do Java e o tipagem restrita do TypeScript (Dashboard/Frontend) passarem 100%.
> 6. Todo `@DeleteMapping` deve retornar `204 No Content` (`ResponseEntity.noContent().build()`), NUNCA `200 OK`.
> 7. Todo erro deve ser tratado pelo `GlobalExceptionHandler`. Controladores NÃO fazem `try/catch` local.
> 8. Respostas de erro devem usar o DTO padronizado `ErrorResponse`, NUNCA strings brutas como `body("mensagem")`.
> 9. **SEGURANÇA OBRIGATÓRIA:** TODO Controller administrativo DEVE ter `@PreAuthorize("hasRole('ADMIN')")` no nível de classe. Endpoints públicos são PROIBIDOS para dados sensíveis.
> 10. `@Transactional` pertence EXCLUSIVAMENTE à camada `Service/Application`. Controllers são stateless.
> 11. TODO `@RequestBody` DEVE ter `@Valid` para ativar as constraints do Jakarta Bean Validation.
> 12. TODO `POST` de criação DEVE retornar `201 Created` (HttpStatus.CREATED), não `200 OK`. Proibido `status(201)` magic number.
> 13. FQCN (Fully Qualified Class Names) nunca devem ser usados inline no código. Use imports corretamente.
> 14. **DIREÇÃO DE DEPENDÊNCIA:** `Application` NÃO importa NADA de `API`. Exceções de domínio pertencem ao pacote `domain.exception`. Services operam APENAS com Domain Models, nunca com DTOs da API.
> 15. Proibido o uso de valores Hardcoded ou URIs estáticas. Obtenha valores e URLs sempre através de `@Value` e `application.yml`. 

## Objetivo
Erradicar práticas anti-profissionais remanescentes do projeto backend, centralizar a lógica em Application Services e promover endpoints RESTful perfeitos. Analisar e mitigar os impactos causados nas interfaces consumidas por Web (React/Vite). **25 categorias** de violação foram identificadas com **12 fases** de correção obrigatórias, incluindo uma **Fase 0 de EMERGÊNCIA** para correção de vulnerabilidades de segurança.

---

## ⚠️ Pontos Encontrados - Anti-Patterns e Violações

---

### 1. 🚨 Violação do Padrão REST e Semântica de URL

| Controller | Endpoint Atual | Violação | Correção RESTful |
|---|---|---|---|
| `PasswordResetController` | `POST /api/auth/password-reset/reset` | Verbo `reset` na URL | `POST /api/auth/password-reset/confirm` ou `PUT /api/auth/password-reset` |
| `ProductAiController` | `POST /{id}/ai/generate-description` | Verbo `generate` na URL | `POST /api/products/{id}/ai-descriptions` |
| `ProductAiController` | `POST /{id}/ai/remove-background` | Verbo `remove` na URL | `POST /api/products/{id}/ai-background-removals` |
| `ProductController` | `POST /api/products/upload-image` | Verbo `upload` na URL | `POST /api/products/images` |
| `MediaController` | `POST /api/media/upload` | Verbo `upload` na URL | `POST /api/media` (raiz do recurso) |
| `ShippingController` | `POST /api/shipping/quote` | Verbo `quote` na URL | `POST /api/shipping/quotes` (recurso plural) |
| `ShippingController` | `POST /api/shipping/configs/refresh` | Verbo `refresh` na URL | `POST /api/shipping/configs` com ação implícita |
| `CheckoutController` | `POST /api/checkout/process` | Verbo `process` na URL | `POST /api/checkout` (raiz do recurso) |
| `EmailCampaignController` | `POST /{id}/start` | Verbo `start` na URL | `PATCH /api/marketing/campaigns/{id}/status` com body `{"status":"STARTED"}` |
| `EmailCampaignController` | `POST /{id}/cancel` | Verbo `cancel` na URL | `PATCH /api/marketing/campaigns/{id}/status` com body `{"status":"CANCELLED"}` |
| `AdminReviewController` | `PUT /{id}/approve` | Verbo `approve` na URL + PUT indevido | `PATCH /api/admin/reviews/{id}/status` com body `{"status":"APPROVED"}` |
| `AdminReviewController` | `PUT /{id}/reply` | Verbo `reply` na URL + PUT indevido | `POST /api/admin/reviews/{id}/replies` (sub-recurso) |
| `PaymentSettingsController` | `PATCH /{id}/toggle` | Verbo `toggle` na URL | `PATCH /api/settings/payment/{id}` com body `{"enabled": true}` |
| `OrderController` | `PATCH /{id}/cancel` | Verbo `cancel` na URL | `PATCH /api/orders/{id}/status` com body `{"status":"CANCELLED"}` |
| `OrderController` | `PATCH /{id}/approve` | Verbo `approve` na URL | `PATCH /api/orders/{id}/status` com body `{"status":"APPROVED"}` |
| `OrderController` | `PATCH /{id}/ship` | Verbo `ship` na URL | `PATCH /api/orders/{id}/status` com body `{"status":"SHIPPED"}` |
| `OrderController` | `PATCH /{id}/delivered` | Verbo `delivered` na URL | `PATCH /api/orders/{id}/status` com body `{"status":"DELIVERED"}` |
| `OrderController` | `PATCH /{id}/out-for-delivery` | Verbo `out-for-delivery` na URL | `PATCH /api/orders/{id}/status` com body `{"status":"OUT_FOR_DELIVERY"}` |
| `AdminOrderController` | `POST /{id}/cancel` | Verbo `cancel` na URL + POST indevido | `PATCH /api/admin/orders/{id}/status` |
| `AdminOrderController` | `POST /{id}/refund` | Verbo `refund` na URL + POST indevido | `POST /api/admin/orders/{id}/refunds` (sub-recurso) |
| `AdminOrderController` | `POST /{id}/shipping-label` | Verbo `shipping-label` na URL | `POST /api/admin/orders/{id}/labels` (sub-recurso) |
| `EmailQueueController` | `POST /{id}/retry` | Verbo `retry` na URL | `POST /api/marketing/email-queue/{id}/retries` (sub-recurso) |
| `EmailQueueController` | `POST /retry-failed` | Verbo `retry-failed` na URL | `POST /api/marketing/email-queue/retries` (sub-recurso) |
| `NewsletterController` | `POST /subscribe` | Verbo `subscribe` na URL | `POST /api/newsletter/subscriptions` |
| `NewsletterController` | `POST /unsubscribe` | Verbo `unsubscribe` na URL | `DELETE /api/newsletter/subscriptions` |
| `NewsletterController` | `POST /verify` | Verbo `verify` na URL | `POST /api/newsletter/verifications` |
| `AuthController` | `POST /api/auth/verify` | Verbo `verify` na URL | `POST /api/auth/verifications` |
| `AuthController` | `POST /api/auth/resend-verification` | Verbo `resend` na URL | `POST /api/auth/verification-codes` |
| `AdminBlogController` | `PATCH /comments/{id}/reply` | Verbo `reply` na URL | `POST /api/admin/blog/comments/{id}/replies` (sub-recurso) |
| `ReviewController` | `GET /check-reviewed` | Verbo `check` na URL | `GET /api/catalog/reviews/status?orderId=...&productId=...` |

---

### 2. 🗃️ Uso Antiprofissional de `Map<String, Object>` na Camada API

| Arquivo | Local | Descrição da Violação |
|---|---|---|
| `ProductAiController` | `ResponseEntity<Map<String, String>>` + `Map.of(...)` | Retorna Maps brutos em AMBOS os métodos. Deve usar DTOs como `AiDescriptionResponse`, `AiBackgroundRemovalResponse`. |
| `MediaController` | `ResponseEntity.status(500).body(Map.of("error", ...))` | Erro tratado com Map bruto ao invés do `GlobalExceptionHandler` + `ErrorResponse`. |
| `AdminRuleController` | `ResponseEntity<?>` + `body("Regra Inválida: ...")` | Response wildcard com string bruta ao invés de `ErrorResponse` DTO. |
| `AdminConfigController` | `ResponseEntity<?>` + `body("configKey is required")` | Response wildcard com string bruta ao invés de validação Jakarta e `ErrorResponse`. |
| `PublicConfigController` | `ResponseEntity<Object>` para installments | `ResponseEntity<Object>` é antiprofissional. Deve ser um DTO tipado `InstallmentsResponse`. |
| `PaymentProviderResponse` | `Map<String, Object> config` e `installments` | DTO de API contém Maps não tipados, quebrando inferência de tipos no Swagger/Frontend. |
| `AnalyticsEventRequest` | `Map<String, Object> metadata` | DTO de entrada com Map genérico, impedindo validação e tipagem no Frontend. |
| `DemographicMetricsResponse` | `Map<String, Long> devices, locations, ageGroups, genderGroups` | **4 Maps** no mesmo DTO! Deve usar `List<MetricEntry>` record com `name` e `count`. |
| `PaymentResponse` | `Map<String, Object> metadata` | DTO de pagamento com Map genérico. Deve usar `PaymentMetadata` record tipado. |

---

### 3. 🗃️ Uso Antiprofissional de `Map<String, Object>` na Camada Domain

> [!WARNING]
> Maps no Domain Model contaminam TODAS as camadas que consomem esses modelos.

| Arquivo | Campo | Descrição |
|---|---|---|
| `PaymentProvider` | `config`, `installments` | Domain Model com Maps genéricos. Deve usar records tipados (`PaymentConfig`, `InstallmentConfig`). |
| `ShippingProvider` | `config`, `rules`, `headers` | 3 Maps genéricos no mesmo Model! Precisa de `ShippingConfig`, `ShippingRuleSet`, `ShippingHeaders`. |
| `TransactionResult` | `rawPayload` | Map usado para transportar payload bruto do gateway. Necessário mas deve ser isolado. |
| `TransactionSearchResult` | `List<Map<String, Object>> transactions` | Lista inteira de Maps! Deve ser `List<TransactionSummary>`. |
| `AbandonedCartConfig` | `triggers` (`List<Map>`), `metadata` (`Map`) | Domain Model totalmente desestruturado. Precisa de `TriggerConfig` record + `AbandonedCartMetadata`. |
| `RouteContext` | `Map<String, Object> attributes` | Domain record contendo Map genérico. |
| `ServiceContext` | `Map<String, Object> attributes` | Mesmo problema do RouteContext. |

---

### 4. 🔴 Vazamento Arquitetônico CRÍTICO: API → Infrastructure (Clean Architecture Leak)

> [!CAUTION]
> TODA importação de `infrastructure` dentro de `/api` é uma violação gravíssima de Clean Architecture.

| Arquivo na Camada API | Import Proibido | Descrição |
|---|---|---|
| `AuditController` | `infrastructure.persistence.audit.entity.AuditLogEntity` | Controller importa Entity de banco! |
| `AdminProviderController` | `infrastructure.persistence.service.mapper.ServiceProviderPersistenceMapper` | Controller importa Mapper de persistência. Import presente mas não utilizado. |
| `MediaController` | `infrastructure.service.media.MediaStorageService` | Controller acessa diretamente um serviço de infraestrutura. Deve existir um Application Service intermediário. |
| `AdminBootstrap` | `infrastructure.persistence.auth.JpaUserRepository` + `UserEntity` | Classe de config acessa diretamente JPA e Entity. Deve usar Application Service. |
| `UserSubscriptionMapper` | `infrastructure.persistence.subscription.entity.SubscriptionEntity` + `SubscriptionItemEntity` | Mapper da API fazendo bind direto com Entity! Deve mapear Domain Models. |
| `ProductFavoriteMapper` | `infrastructure.persistence.marketing.entity.ProductFavoriteEntity` | Mapper da API recebendo Entity ao invés de Domain Model. |
| `ProductViewHistoryMapper` | `infrastructure.persistence.marketing.entity.ProductViewHistoryEntity` | Mapper da API recebendo Entity ao invés de Domain Model. |

---

### 5. 🔴 Vazamento Arquitetônico CRÍTICO: Application → Infrastructure (Clean Architecture Leak)

> [!CAUTION]
> A camada Application deve depender APENAS de Domain Models e Ports/Gateways, NUNCA de Entities ou JPA Repositories diretamente.

| Arquivo na Camada Application | Quantidade de Imports Proibidos | Classes Importadas |
|---|---|---|
| `AuditService` | 5 | `JpaAuditLogRepository`, `AuditAction`, `AuditLogEntity`, `AuditResource`, `TenantContext` |
| `CartService` | 10 | `JpaUserRepository`, `UserEntity`, `CartEntity`, `CartItemEntity`, `JpaCartRepository`, `CartPersistenceMapper`, `JpaProductRepository`, `JpaProductVariantRepository`, `ProductEntity`, `ProductVariantEntity` |
| `UserSubscriptionService` | 7 | `JpaUserRepository`, `JpaUserAddressRepository`, `JpaProductRepository`, `SubscriptionEntity`, `SubscriptionItemEntity`, `JpaSubscriptionPlanRepository`, `JpaSubscriptionRepository` |
| `SubscriptionPlanService` | 5 | `SubscriptionPlanEntity`, `SubscriptionPlanProductEntity`, `SubscriptionFrequencyRuleEntity`, `ProductEntity`, `JpaSubscriptionPlanRepository` |
| `UserDeletionService` | 10 | `JpaUserRepository`, `UserEntity`, `JpaCartRepository`, `JpaUserAddressRepository`, `JpaProductFavoriteRepository`, `JpaProductQuestionRepository`, `JpaProductSubscriptionRepository`, `JpaProductViewHistoryRepository`, `JpaOrderRepository`, `JpaReviewRepository` |
| `UserPromotionService` | 2 | `JpaUserRepository`, `UserEntity` |
| `AdminProviderService` | 4 | `JpaServiceProviderConfigRepository`, `JpaServiceProviderRepository`, `ServiceProviderPersistenceMapper`, `ServiceProviderEntity` |
| `BlogService` | 1 | `MediaStorageService` |
| `ReviewService` | 1 | `MediaStorageService` |
| `GeminiIntegrationService` | 1 | `MediaStorageService` |
| `NewsletterService` | 2 | `AuditAction`, `AuditResource` |
| `UserPrincipal` | 1 | `UserEntity` |
| `MultichannelSyncListener` | 1 | `JpaProductRepository` |

### Onda 4: Segurança e Mídia 🛡️ [CONCLUÍDO]
- [x] **CP-4.1 (Segurança):** Desacoplar `UserPrincipal` de `UserEntity`.
- [x] **CP-4.2 (Mídia):** Extrair interface de domínio `MediaGateway`.
- [x] **CP-4.3 (Mídia):** Refatorar `GeminiIntegrationService` para usar `MediaGateway`.
- [x] **CP-4.4 (Mídia):** Refatorar `BlogService`, `ReviewService` e `UserDeletionService` para usar `MediaGateway`.
- [x] **CP-4.5 (Estabilidade):** Garantir build íntegro após refatoração de mídia.

---

### 6. 🚫 Tratamento de Erros Antiprofissional (catch genérico em Controllers)

> [!WARNING]
> Controllers NÃO devem fazer `try/catch`. Erros devem ser propagados para o `GlobalExceptionHandler`.

| Controller | Quantidade de `catch(Exception)` | Problema Específico |
|---|---|---|
| `WebhookController` | 4 | `catch(Exception e) {}` — catch vazio que engole erros silenciosamente! |
| `EmailTemplateController` | 3 | Catch genérico para retornar `notFound()`, mascarando erros reais. |
| `EmailSignatureController` | 2 | Catch em `save()` e `listAll()` que faz re-throw — código inútil. |
| Onda 4 | Segurança e Mídia | 100% | Finalizado o desacoplamento de MediaGateway e UserPrincipal. |
| Onda 5 | Testes DDT | 100% | Implementação de testes baseados em dados para Product, Order, Payment e ReviewServices. |
| `ReviewController` | 1 | Catch silencioso em `mapToResponse()` — mesma prática antiprofissional. |
| `ShippingController` | 1 | Catch genérico que faz re-throw — código desnecessário. |
| `MediaController` | 1 | Catch que retorna `status(500).body(Map.of(...))` — erro manual bruto. |
| `ReflectionPropertyUtils` | 6 | Múltiplos `catch(Exception ignored)` — reflexão com engolimento de erro massivo. |
| `ProductSubscriptionController` | 3 | `catch(IllegalArgumentException)`, `catch(SecurityException)` — deve usar `GlobalExceptionHandler`. |

---

### 7. 📛 DELETE Retornando `200 OK` ao invés de `204 No Content`

> O padrão RESTful exige que operações `DELETE` bem-sucedidas retornem `204 No Content`.

| Controller | Endpoint | Status Retornado | Correto |
|---|---|---|---|
| `EmailSignatureController` | `DELETE /{id}` | `200 OK` | `204 No Content` |
| `UserProfileController` | `DELETE /api/users/profile` | `200 OK` | `204 No Content` |

---

### 8. 🎭 Domain Models Expostos Diretamente como Request/Response

> [!WARNING]
> Controllers NUNCA devem aceitar ou retornar Domain Models (`@RequestBody EmailTemplate`, `@RequestBody EmailCampaign`). Sempre use DTOs segregados.

| Controller | Método | Classe Exposta | Deve Usar |
|---|---|---|---|
| `EmailTemplateController` | `create()`, `update()` | `EmailTemplate` (Domain) como `@RequestBody` e Response | `EmailTemplateCreateRequest`, `EmailTemplateResponse` DTOs |
| `EmailCampaignController` | `createCampaign()`, `updateCampaign()`, `listAll()` | `EmailCampaign` (Domain) como `@RequestBody` e Response | `CampaignCreateRequest`, `CampaignResponse` DTOs |
| `EmailSignatureController` | `save()`, `listAll()`, `findById()` | `EmailSignature` (Domain) como `@RequestBody` e Response | `SignatureCreateRequest`, `SignatureResponse` DTOs |
| `AdminConfigController` | `listAll()` | `SystemConfig` (Domain) como Response direta | `SystemConfigResponse` DTO |
| `PaymentSettingsController` | `update()` | `PaymentProvider` (Domain) como `@RequestBody` | `PaymentProviderUpdateRequest` DTO |
| `AbandonedCartController` | `getConfig()`, `updateConfig()` | `AbandonedCartConfig` (Domain) como `@RequestBody` e Response | `AbandonedCartConfigRequest`, `AbandonedCartConfigResponse` DTOs |
| `EmailQueueController` | `listAll()`, `retry()` | `EmailQueue` (Domain) como Response direta e em lista | `EmailQueueResponse` DTO |
| `AnalyticsSettingsController` | `updateSettings()` | `AnalyticsSettings` (Domain) como `@RequestBody` | `AnalyticsSettingsUpdateRequest` DTO |
| `AuthController` | `verify()` | `ResponseEntity<String>` com string bruta | `VerificationResponse` DTO |

---

### 9. 🔐 VULNERABILIDADE DE SEGURANÇA: Ausência de `@PreAuthorize` em Controllers Administrativos

> [!CAUTION]
> Controllers que manipulam dados administrativos estão ABERTOS ao público sem autenticação, permitindo que qualquer usuário anônimo acesse endpoints sensíveis.

| Controller | Endpoints Expostos | Risco |
|---|---|---|
| `AnalyticsController` | **TODOS** (dashboard, funnel, retention, demographics, performance, events) | Qualquer pessoa pode ver métricas internas do negócio. |
| `DashboardController` | `GET /api/dashboard/summary`, `GET .../automation/status` | Resumo financeiro exposto sem autenticação! |
| `InventoryController` | `GET /{variantId}`, `POST /{variantId}` (ajuste de estoque) | Qualquer pessoa pode **ALTERAR ESTOQUE** sem autenticação! |
| `EmailCampaignController` | **TODOS** (create, list, start, cancel, delete) | Campanha de e-mail criada/enviada sem autorização. |
| `EmailTemplateController` | **TODOS** (create, update, delete, list) | Templates de e-mail expostos publicamente. |
| `EmailSignatureController` | **TODOS** (save, list, delete, preview) | Assinaturas de e-mail manipuláveis sem auth. |
| `EmailQueueController` | **TODOS** (list, retry, delete, retry-failed) | Fila de e-mails exposta e manipulável publicamente. |
| `AbandonedCartController` | **TODOS** (getConfig, updateConfig) | Configuração de carrinho abandonado pública. |
| `MarketingMetricsController` | `GET /api/marketing/metrics` | Métricas de marketing expostas sem auth. |
| `AdminProviderController` | **TODOS** (listAll, create, update, patch, delete) | Provedores de serviço manipuláveis sem auth! |
| `AdminOrderController` | Herda `@PreAuthorize`, mas `POST /{id}/shipping-label` gera label sem body tipado | Menor, mas label sem validação. |
| `ContactController` | `POST /api/contact` | Público por design, mas sem `@Valid` — aceita payload vazio. |

---

### 10. 🏗️ `@Transactional` na Camada de Controller (Leak de Responsabilidade)

> [!WARNING]
> Transações (`@Transactional`) pertencem à camada Service/Application, NUNCA à camada Controller. Controllers devem ser stateless e livres de lógica transacional.

| Controller | Local | Problema |
|---|---|---|
| `ProductFavoriteController` | `@Transactional(readOnly = true)` no nível da classe + `@Transactional` em `addFavorite()` e `removeFavorite()` | Controller gerenciando transação JPA diretamente. Mover para `ProductFavoriteService`. |
| `AdminBootstrap` | `@Transactional` em `run()` | Classe de configuração da camada API executando transações diretamente com `JpaUserRepository`. |

---

### 11. 🧨 `ResponseStatusException` Manual ao invés de Exceções de Domínio

> [!WARNING]
> Controllers que lançam `ResponseStatusException` diretamente acoplam a camada API ao modelo HTTP. Deve-se lançar exceções de domínio e tratá-las no `GlobalExceptionHandler`.

| Controller | Quantidade | Tipos Lançados |
|---|---|---|
| `ProductFavoriteController` | 1 | `ResponseStatusException(UNAUTHORIZED)` — deve usar `@PreAuthorize` declarativo |
| `ProductSubscriptionController` | 4 | `UNAUTHORIZED`, `BAD_REQUEST`, `NOT_FOUND`, `FORBIDDEN` — todas manuais |

---

### 12. 📦 Record DTO Inline Declarado Dentro de Controller

> Controllers NÃO devem conter definições de DTO inline. DTOs devem residir em pacotes `dto/` dedicados.

| Controller | Record Inline | Deve Migrar Para |
|---|---|---|
| `ProductFavoriteController` | `public record FavoriteRequest(UUID productId)` (linha 93) | `api/marketing/dto/FavoriteRequest.java` |

---

### 13. 📝 FQCN (Fully Qualified Class Name) Inline no Código

> [!NOTE]
> Usar FQCN inline no corpo de métodos ou campos indica imports esquecidos e prejudica a legibilidade.

| Controller | Local | FQCN Usado |
|---|---|---|
| `OrderController` | Campo `orderMapper` (linha 31-32) | `com.atelie.ecommerce.api.order.mapper.OrderMapper` inline |
| `OrderController` | `getMyOrders()` (linha 57) | `java.util.List` inline |
| `ProductViewHistoryController` | Campo `historyService` (linha 25, 28) | `com.atelie.ecommerce.application.service.marketing.ProductViewHistoryService` inline 2x |
| `FiscalController` | `create()` (linha 53) | `org.springframework.http.HttpStatus` inline |
| `AdminBlogController` | `@Valid` em 4 métodos | `@jakarta.validation.Valid` inline ao invés de import |

---

### 14. 🔄 POST Retornando `200 OK` em Criações (Deve ser `201 Created`)

> O padrão RESTful exige que operações de criação (`POST`) bem-sucedidas retornem `201 Created`.

| Controller | Endpoint | Status Retornado | Correto |
|---|---|---|---|
| `ContactController` | `POST /api/contact` | `200 OK` | `201 Created` |
| `EmailCampaignController` | `POST /api/marketing/campaigns` | `200 OK` | `201 Created` |
| `EmailSignatureController` | `POST /api/marketing/signatures` | `200 OK` | `201 Created` |
| `EmailTemplateController` | `POST /api/marketing/email-templates` | `200 OK` | `201 Created` |
| `ProductQuestionController` | `POST /api/questions` | `200 OK` | `201 Created` |
| `AnalyticsController` | `POST /api/analytics/events` | `200 OK` | `201 Created` |
| `InventoryController` | `POST /{variantId}` (adjustStock) | `200 OK` | `201 Created` |
| `AdminBlogController` | `createCategory()`, `createPost()` | `status(201)` magic number | Usar `HttpStatus.CREATED` constante |
| `UserAddressController` | `POST /api/addresses` | `200 OK` | `201 Created` |

---

### 15. 🔍 Ausência de `@Valid` em `@RequestBody` — Requests sem Validação

> [!WARNING]
> Sem `@Valid`, as constraints do Jakarta Bean Validation (`@NotNull`, `@NotBlank`, etc.) são IGNORADAS, permitindo payloads inválidos.

| Controller | Endpoint | Classe do Body | Problema |
|---|---|---|---|
| `ContactController` | `POST /api/contact` | `ContactRequest` | Aceita payload totalmente vazio. |
| `AbandonedCartController` | `PUT /api/marketing/abandoned-carts` | `AbandonedCartConfig` | Config recebida sem validação. |
| `EmailCampaignController` | `POST`, `PUT` | `EmailCampaign` | Domain Model sem validação. |
| `EmailSignatureController` | `POST` | `EmailSignature` | Domain Model sem validação. |
| `EmailQueueController` | Nenhum body validado | N/A | Não usa `@Valid` em nenhum endpoint. |
| `AnalyticsSettingsController` | `PUT` | `AnalyticsSettings` | Domain Model sem validação. |
| `AnalyticsController` | `POST /events` | `AnalyticsEventRequest` | Evento recebido sem validação. |
| `ProductViewHistoryController` | `POST /api/history` | `HistoryRequest` | Request sem validação. |
| `OrderController` | `PATCH /{id}/cancel` | `String reason` como `@RequestBody` | String bruta sem DTO e sem validação. |
| `AdminProviderController` | `PATCH /{id}` | `Boolean enabled` como `@RequestBody` | Primitivo wrapper como body — deve ser um DTO. |

---

### 16. 💥 `new RuntimeException` Genérica ao invés de Exceções de Domínio

> [!CAUTION]
> `RuntimeException` é genérica demais e não pode ser tratada semanticamente pelo `GlobalExceptionHandler`. Deve-se usar exceções de domínio como `BusinessException`, `NotFoundException`, `PaymentProcessingException`, etc.

| Arquivo | Qtd | Tipo de Uso |
|---|---|---|
| `MercadoPagoPaymentDriver` | 8 | `throw new RuntimeException("Mercado Pago API Error: ...")` — deve usar `PaymentProcessingException` |
| `MelhorEnvioAuthService` | 5 | `throw new RuntimeException("Falha na Cotação...")` — deve usar `ShippingException` |
| `CloudinaryService` | 2 | `throw new RuntimeException("Falha ao ler/upload...")` — deve usar `MediaStorageException` |
| `MelhorEnvioClient` | 1 | `throw new RuntimeException("Melhor Envio API Error...")` — deve usar `ShippingException` |
| `PaymentService` | 1 | `throw new RuntimeException("Falha no pagamento...")` — deve usar `PaymentProcessingException` |
| `OrderService` | 2 | `throw new RuntimeException("Não foi possível localizar...")` — deve usar `NotFoundException` |
| `SubscriptionPlanService` | 1 | `throw new RuntimeException("Falha ao salvar imagem...")` — deve usar `MediaStorageException` |
| `CustomerMessageService` | 1 | `throw new RuntimeException("Mensagem não encontrada")` — deve usar `NotFoundException` |
| `AiConfigService` | 1 | `.orElseThrow(() -> new RuntimeException(...))` — deve usar `NotFoundException` |
| `JpaCartRepositoryAdapter` | 3 | `throw new RuntimeException("User/Product/Variant not found...")` — deve usar `NotFoundException` |
| `JpaProductVariantRepositoryAdapter` | 1 | `throw new RuntimeException("Product not found...")` — deve usar `NotFoundException` |

**Total: 26 instâncias** de `RuntimeException` genérica que devem ser substituídas por exceções semânticas.

---

### 17. 🔀 Vazamento Arquitetônico REVERSO: Application → API (Inversão de Dependência)

> [!CAUTION]
> A camada `application` NÃO deve importar NADA da camada `api`. Exceções de domínio como `BusinessException` e `NotFoundException` devem residir em `domain.exception`, não em `api.common.exception`. DTOs da API não podem ser usados por Services.

**17a. Services importando Exceções da API (devem estar no Domain)**

| Arquivo na Application | Exceções Importadas da API |
|---|---|
| `ReviewService` | `BusinessException`, `NotFoundException` |
| `GeminiIntegrationService` | `BusinessException` |
| `CartService` | `BusinessException` |
| `PaymentService` | `NotFoundException`, `ForbiddenException` |
| `BlogService` | `BusinessException`, `NotFoundException` |
| `CheckoutService` | `NotFoundException` |
| `UserSubscriptionService` | `NotFoundException` |
| `SubscriptionPlanService` | `NotFoundException` |
| `AdminUserService` | `ConflictException`, `NotFoundException` |
| `CustomerAddressService` | `NotFoundException` |
| `UserProfileService` | `BusinessException`, `NotFoundException` |
| `AdminProviderService` | `NotFoundException` |
| `AdminOrderService` | `NotFoundException` |
| `ShippingService` | `NotFoundException` |
| `OrderService` | `NotFoundException` |
| `AuthService` | `NotFoundException`, `BusinessException` |

**Correção:** Mover `BusinessException`, `NotFoundException`, `ForbiddenException`, `ConflictException`, `UnauthorizedException` para `domain.exception` e atualizar imports.

**17b. Services importando DTOs da API**

| Arquivo na Application | DTOs da API Importados |
|---|---|
| `AnalyticsService` | 7 DTOs: `CustomerCartItem`, `CustomerFavoriteItem`, `CustomerProfileResponse`, `DashboardMetricsResponse`, `FunnelMetricsResponse`, `DemographicMetricsResponse`, `ProductPerformanceResponse`, `PerformanceMetricsResponse`, `RetentionMetricsResponse` |
| `DashboardService` | `DashboardSummaryResponse` |
| `MarketingMetricsService` | `MarketingMetricsResponse` |
| `ProductFavoriteService` | `FavoriteRankingDTO` |
| `CheckoutService` | `CheckoutProcessRequest`, `CheckoutResponse`, `CreateOrderItemRequest`, `CreateOrderRequest`, `PaymentResponse` |
| `PaymentService` | `PaymentResponse` |
| `MercadoPagoCustomerClient` | `CardResponse` |
| `CartService` | `CartItemSyncRequestDTO` |
| `AdminProviderService` | `ServiceProviderRequest` |
| `UserSubscriptionService` | `SubscriptionRequestDTO` |
| `AdminUserService` | `AdminUserUpdateRequest`, `CreateUserDTO` |

**Correção:** Services devem operar apenas com Domain Models e retornar Domain Models. DTOs são da responsabilidade exclusiva da camada API (Controllers + Mappers).

**17c. Services importando `DynamicConfigService` da camada API**

| Arquivo na Application | Import |
|---|---|
| `EmailService` | `api.config.DynamicConfigService` |
| `EmailCampaignService` | `api.config.DynamicConfigService` |
| `BlogService` | `api.config.DynamicConfigService` |
| `CleanupJob` | `api.config.DynamicConfigService` |
| `N8nService` | `api.config.DynamicConfigService` |
| `ReverseLogisticsService` | `api.config.DynamicConfigService` |
| `ShippingAutomationService` | `api.config.DynamicConfigService` |
| `InvoiceService` | `api.config.DynamicConfigService` |
| `PriceDropNotificationService` | `api.config.DynamicConfigService` |

**Correção:** `DynamicConfigService` deve ser movido para a camada `application` (ou ter uma interface/port no `domain`). Ele atualmente reside em `api.config`, o que causa inversão de dependência.

---

### 18. 🧹 `catch(Exception)` Massivo na Camada Application + Infrastructure

> [!WARNING]
> Além dos Controllers (Categoria 6), as camadas Application e Infrastructure também usam `catch(Exception)` em massa, engolindo exceções, re-lançando `RuntimeException`, ou silenciando erros.

| Camada | Quantidade | Piores Ofensores |
|---|---|---|
| **Application** | **43 instâncias** | `MercadoPagoCustomerClient` (8), `MelhorEnvioAuthService` (6), `BlogService` (2), `GeminiIntegrationService` (4), `OrderService` (1), `ProductService` (2), `CommunicationService` (1), `EmailCampaignService` (2), `CheckoutService` (1), `ShippingService` (1), `PasswordResetService` (1), `AuthService` (1), `NewsletterService` (1), `SubscriptionService` (1), `CouponService` (1, **ignored!**), e outros |
| **Infrastructure** | **30+ instâncias** | `MercadoPagoPaymentDriver` (12, com 5 `catch(Exception ignore)`!), `MelhorEnvioDriver` (5, com 1 `catch(Exception e) {}`), `JpaOrderRepositoryAdapter` (3), `ServiceOrchestrator` (1), `DriverConfigReader` (2), `MediaStorageService` (1), `EncryptionUtility` (1) |

**Destaque de Engolimentos (Silenciosos):**
- `CouponService.java:134` — `catch (Exception ignored) {}` — erro COMPLETAMENTE silenciado
- `ProductService.java:579` — `catch (Exception ignored) {}` — erro COMPLETAMENTE silenciado
- `MelhorEnvioDriver.java:296` — `catch (Exception e) {}` — erro COMPLETAMENTE silenciado
- `WebhookController.java:151` — `catch (Exception e) {}` — erro COMPLETAMENTE silenciado (já documentado)
- `MercadoPagoPaymentDriver.java:86,411,437,459,496` — 5x `catch (Exception ignore)` — erros de PAGAMENTO silenciados!

---

### 19. 📊 `Map<String, Object>` Pandêmico na Camada Application

> [!CAUTION]
> O uso de `Map<String, Object>` na camada Application é MASSIVO e vai muito além do documentado na API/Domain. Services inteiros constróem payloads complexos com Maps aninhados ao invés de usar objetos tipados.

| Service | Qtd de Maps | Contexto |
|---|---|---|
| `ShippingAutomationService` | **12** | Payload inteiro do Melhor Envio construído com Maps aninhados (`cartPayload`, `from`, `to`, `volumes`, `products`, `checkoutPayload`, `printPayload`) |
| `ReverseLogisticsService` | **6** | Logística reversa inteira com Maps (`request`, `customer`, `seller`, `items`, `volumes`) |
| `GeminiIntegrationService` | **16+** | API do Gemini chamada com Maps aninhados (`textPart`, `inlineData`, `imagePart`, `content`, `requestBody`, `generationConfig`, `resultMap`) |
| `MelhorEnvioAuthService` | **7** | Config JSON parseado para Maps genéricos |
| `CommunicationService` | **2+** | Context de templates como `Map<String, Object>` |
| `MercadoPagoCustomerClient` | **4** | Bodies de API do MercadoPago como Maps |
| `ShippingService` | **5** | Request e response de cotação como Maps |
| `PaymentSettingsService` | **3** | Mascaramento de config com Maps |
| `CheckoutService` | **2** | `cardData` extraído de Map genérico com cast `(Map<String, Object>)` não-tipado |
| `StaffNotificationService` | **1** | Context de notificação como Map |
| `N8nService` | **1** | Payload de webhook como Map |
| `OrderService` | **4** | Context de notificações com Maps |

**Total: 60+ instâncias.** Correção: Criar records/DTOs tipados (`MelhorEnvioCartRequest`, `GeminiTxtPart`, `ShippingQuoteRequest`, etc.)

---

### 20. 📝 FQCN Inline Massivo na Camada Application

> [!NOTE]
> Além dos Controllers (Categoria 13), Services também usam FQCN inline extensivamente.

| Service | Exemplos de FQCN Inline |
|---|---|
| `DynamicConfigService` | `org.slf4j.Logger` e `org.slf4j.LoggerFactory` usados inline (linha 11) ao invés de `@Slf4j` ou import |
| `CommunicationService` | `com.atelie.ecommerce.infrastructure.persistence.marketing.entity.EmailQueueEntity` inline no corpo do método (linha 99) |
| `CustomerMessageService` | `java.util.Map<String, Object>` e `java.util.HashMap<>()` inline 2x (linhas 36, 71) |
| `BlogService` | `java.util.Map.of(...)` (linha 247), `java.util.Map<String, Object>` + `java.util.HashMap<>()` (linha 307), `java.time.LocalDateTime.now()` (linha 296) |

---

### 21. 🧪 `TODO`, Stubs e Código Morto em Produção

> [!WARNING]
> Existem estratégias que são stubs (métodos vazios) e TODOs que indicam funcionalidade NÃO implementada em produção, além de TODOs de dívida técnica.

| Arquivo | Problema |
|---|---|
| `TinyFiscalStrategy.java:19` | `// TODO: Implementar chamada à API do Tiny` — **método completamente vazio em produção!** |
| `ENotasFiscalStrategy.java:19` | `// TODO: Implementar chamada à API do eNotas` — **método completamente vazio em produção!** |
| `BlingFiscalStrategy.java:19,25` | `// TODO: Implementar chamada à API v3 do Bling` + `// TODO: Buscar PDF via API do Bling` — **dois métodos vazios!** |
| `MarketingMetricsService.java:21` | `// TODO: Refactor once EmailQueue gateway is ready` — dívida técnica explícita |
| `UserGateway.java:52,58` | 2x `// TODO: Remover após refatoração completa` — interfaces de legado |
| `ProductGateway.java:22` | `// TODO: Remover após refatoração completa` — interface de legado |
| `EmailQueueJob.java:84` | `Thread.sleep(2000)` — **sleep hardcoded em produção!** Deve usar `@Scheduled(fixedDelay)` ou semáforos |

---

### 22. 🖨️ Uso Antiprofissional de `System.out` ou `System.err`
> [!WARNING]
> Erros em produção devem ser mapeados via Loggers configurados (ex: `@Slf4j`) pare enviar a sistemas de monitoramento (ELK, Datadog), nunca jogados no standard output.

| Arquivo | Quantidade | Observação |
|---|---|---|
| `GeminiIntegrationService` | 3 | Usa `System.err.println()` ao invés de `log.error()` |
| `RuleMatcher` | 1 | Usa `System.err.println()` ao invés de `log.error()` |

**Correção:** Adicionar `@Slf4j` na classe e usar `log.error("...", e)`.

---

### 23. 🔀 Vazamento de Infraestrutura para a API (Entities nos Mappers)
> [!CAUTION]
> A camada de `api` (Controllers, DTOs, Mappers) não deve conhecer NADA sobre `infrastructure` (JPA Entities). Um `Mapper` da API tem o dever de converter **`Domain Model` <-> `DTO`**, mas estão convertendo diretamente `Entity` <-> `DTO`, acoplando o frontend ao modelo do banco de dados.

| Arquivo na API | Entidades (Infraestrutura) Vazadas |
|---|---|
| `UserSubscriptionMapper` | `SubscriptionEntity`, `SubscriptionItemEntity` |
| `ProductFavoriteMapper` | `ProductFavoriteEntity` |
| `ProductViewHistoryMapper` | `ProductViewHistoryEntity` |
| `AuditController` | `AuditLogEntity` |
| `AdminBootstrap` | `UserEntity` |

**Correção:** 
1. Repositórios devem retornar Modelos de Domínio (`Subscription`, `ProductFavorite`, `AuditLog`).
2. Mappers da API convertem de Domínio para DTOs.
3. Repositórios fazem o map interno de Entidade JPA para Domínio.

---

## 💣 Mapeamento de Impacto nos Clientes (Frontend/Dashboard)


> [!WARNING]
> Mudar endpoints no backend causará cascata de quebras 404 e Bad Request.

### Frontend Loja (React/Vite)
- **Checkout:** O endpoint `POST /api/checkout/process` será simplificado para `POST /api/checkout`. Os hooks de checkout devem atualizar a URL.
- **Shipping:** O endpoint `POST /api/shipping/quote` mudará para `POST /api/shipping/quotes`. Ajustar `useShipping` hooks.
- **Password Reset:** O form de recuperação de senha que bate em `POST /reset` mudará de rota.
- **Media Upload:** Endpoint `POST /api/media/upload` mudará para `POST /api/media`.
- **Product AI:** Endpoints de IA para produtos terão URLs novas. Dashboard AI hooks devem atualizar.
- **Payment Installments:** O tipo de retorno mudará de `Object` para um DTO tipado — as interfaces TS de installments devem ser criadas.
- **Favoritos e Histórico:** As respostas que hoje contêm referências a Entity passarão a usar Domain Model — alterações de shape são possíveis.
- **Orders:** TODOS os endpoints de mudança de status (`/cancel`, `/approve`, `/ship`, `/delivered`, `/out-for-delivery`) mudarão para `PATCH /{id}/status`.
- **Newsletter:** Endpoints `/subscribe`, `/unsubscribe` e `/verify` mudarão para padrão de sub-recurso.
- **Auth:** `POST /verify` e `POST /resend-verification` mudarão de URL.
- **Reviews:** `GET /check-reviewed` mudará para `GET /status`.

### Dashboard Admin (React/Vite)
- **Reviews:** Os botões "Aprovar" e "Responder" que usam `PUT /{id}/approve` e `PUT /{id}/reply` mudarão para `PATCH ... /status` e `POST ... /replies`.
- **Campaigns:** Botões "Iniciar" e "Cancelar" mudarão de `POST /{id}/start` e `POST /{id}/cancel` para `PATCH /{id}/status`.
- **Payment Settings:** O toggle que usa `PATCH /{id}/toggle` mudará para `PATCH /{id}` com body.
- **Providers:** O import morto de `ServiceProviderPersistenceMapper` será removido — sem impacto no Frontend.
- **Email Templates:** O shape das requests e responses mudará de Domain Model direto para DTOs — as interfaces TS devem ser recriadas.
- **Tipagem Geral:** Todos os Maps no Response passarão a ser objetos tipados. As interfaces TS `any` devem ser convertidas para types específicos.
- **Orders Admin:** `POST /{id}/cancel`, `POST /{id}/refund`, `POST /{id}/shipping-label` mudarão de método e/ou URL.
- **Email Queue:** Endpoints de retry mudarão de URL.
- **Analytics/Dashboard/Inventory:** Todos precisarão enviar token de autenticação (headers `Authorization`) que antes não eram necessários.
- **Blog Admin:** `PATCH /comments/{id}/reply` mudará para `POST .../replies`.

---

## 📈 Táticas de Correção (Fases de Refatoração OBRIGATÓRIAS)

---

### Fase 0: EMERGÊNCIA — Correção de Vulnerabilidades de Segurança
- `[x]` **[CP-0.1]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `AnalyticsController` (nível de classe).
- `[x]` **[CP-0.2]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `DashboardController` (nível de classe).
- `[x]` **[CP-0.3]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `InventoryController` (nível de classe).
- `[x]` **[CP-0.4]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `EmailCampaignController` (nível de classe).
- `[x]` **[CP-0.5]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `EmailTemplateController` (nível de classe).
- `[x]` **[CP-0.6]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `EmailSignatureController` (nível de classe).
- `[x]` **[CP-0.7]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `EmailQueueController` (nível de classe).
- `[x]` **[CP-0.8]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `AbandonedCartController` (nível de classe).
- `[x]` **[CP-0.9]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `MarketingMetricsController` (nível de classe).
- `[x]` **[CP-0.10]** Adicionar `@PreAuthorize("hasRole('ADMIN')")` no `AdminProviderController` (nível de classe).

| Fase 0 | Auditoria de Segurança & Integridade | **Concluído** | 100% | Auditoria de todos os `@PreAuthorize` e implementação de Matriz de Segurança DDT. |
| Fase 1 | Segregação Arquitetural (API/Application) | **Concluído** | 100% | CP-1.1, CP-1.2, CP-1.3, CP-1.4, CP-1.5 concluídos. Isolamento total da API. |
| Fase 2 | Segregação Arquitetural (Infrastructure) | **Concluído** | 100% | CP-2.1 ao CP-2.8 concluídos. Refatoração massiva de Application Services e Testes DDT finalizada. |

---

### Fase 1: Segregação Arquitetural — Vazamentos API → Infrastructure
- `[x]` **[CP-1.1]** Remover import de `AuditLogEntity` do `AuditController`. Criar `AuditLog` Domain Model e refatorar `AuditService` para retornar o Domain Model.
- `[x]` **[CP-1.2]** Remover import de `ServiceProviderPersistenceMapper` do `AdminProviderController`.
- `[x]` **[CP-1.3]** Criar `MediaApplicationService` na camada `application` como intermediário. `MediaController` deixa de importar `MediaStorageService` (infrastructure).
- `[x]` **[CP-1.4]** Refatorar `AdminBootstrap` para usar um `UserApplicationService` ao invés de `JpaUserRepository` + `UserEntity`.
- `[x]` **[CP-1.5]** Refatorar `UserSubscriptionMapper`, `ProductFavoriteMapper`, `ProductViewHistoryMapper` para receber Domain Models ao invés de Entities. (Assinaturas Concluído)

---

### Fase 2: Segregação Arquitetural — Vazamentos Application → Infrastructure
- `[x]` **[CP-2.1]** Criar Ports/Gateways (interfaces) no `domain` para cada repositório JPA usado diretamente na `application` (`UserGateway`, `CartGateway`, `AuditGateway`, `SubscriptionGateway`, etc.).
- `[x]` **[CP-2.2]** Implementar os Gateways na camada `infrastructure` com os JPA Repositories existentes.
- `[x]` **[CP-2.3]** Refatorar `CartService` para usar `CartGateway` ao invés de `JpaCartRepository` + Entities.
- `[x]` **[CP-2.4]** Refatorar `AuditService` para usar `AuditGateway` ao invés de `JpaAuditLogRepository` + `AuditLogEntity`.
- `[x]` **[CP-2.5]** Refatorar `UserSubscriptionService`, `SubscriptionPlanService`, `UserDeletionService`, `UserPromotionService` para usar Gateways.
- `[x]` **[CP-2.6]** Refatorar `AdminProviderService` para usar `ServiceProviderGateway`.
- `[x]` **[CP-2.7]** Refatorar `UserPrincipal` para não depender de `UserEntity`.
- `[x]` **[CP-2.8]** Criar `MediaGateway` (Port) e refatorar `BlogService`, `ReviewService`, `GeminiIntegrationService`.

---

### Fase 3: Expurgo do `Map<String, Object>` — Camada API [CONCLUÍDA - 100% GREEN] ✅
- `[x]` **[CP-3.1]** Criar `AiDescriptionResponse` e `AiBackgroundRemovalResponse` DTOs. Refatorar `ProductAiController`.
- `[x]` **[CP-3.2]** Remover `Map.of("error", ...)` do `MediaController` — delegar ao `GlobalExceptionHandler`.
- `[x]` **[CP-3.3]** Substituir `ResponseEntity<?>` por DTOs tipados em `AdminRuleController` e `AdminConfigController`.
- `[x]` **[CP-3.4]** Criar `InstallmentsResponse` DTO. Refatorar `PublicConfigController` para não retornar `ResponseEntity<Object>`.
- `[x]` **[CP-3.5]** Substituir `Map<String, Object>` em `PaymentProviderResponse` por `PaymentConfigResponse` e `InstallmentConfigResponse`.
- `[x]` **[CP-3.6]** Substituir `Map<String, Object>` em `AnalyticsEventRequest` por `AnalyticsEventMetadata` DTO tipado.
- `[x]` **[CP-3.7]** Substituir `Map<String, Long>` em `DemographicMetricsResponse` por `List<MetricEntry>` record.
- `[x]` **[CP-3.8]** Substituir `Map<String, Object>` em `PaymentResponse.metadata` por `PaymentMetadata` record tipado.

### Fase 4: Expurgo do `Map<String, Object>` — Camada Domain [CONCLUÍDA - 100% GREEN] ✅
- `[x]` **[CP-4.1]** Criar `PaymentConfig` e `InstallmentConfig` records. Refatorar `PaymentProvider`.
- `[x]` **[CP-4.2]** Criar `ShippingConfig`, `ShippingRuleSet`, `ShippingHeaders` records. Refatorar `ShippingProvider`.
- `[x]` **[CP-4.3]** Criar `TransactionSummary` record. Refatorar `TransactionSearchResult`.
- `[x]` **[CP-4.4]** Criar `TriggerConfig` e `AbandonedCartMetadata` records. Refatorar `AbandonedCartConfig`.

---

### Fase 5: Santificação RESTful — Correção de URLs e Verbos HTTP
- [x] **[CP-5.1]** Refatorar `PasswordResetController`: `POST /reset` → `PUT /api/auth/password-reset` ou `POST .../confirm`.
- [x] **[CP-5.2]** Refatorar `ProductAiController`: remover verbos das URLs.
- [x] **[CP-5.3]** Refatorar `MediaController` e `ProductController`: remover `/upload` e `/upload-image`.
- [x] **[CP-5.4]** Refatorar `ShippingController`: `/quote` → `/quotes`, remover `/configs/refresh`.
- [x] **[CP-5.5]** Refatorar `CheckoutController`: `/process` → raiz do recurso.
- [x] **[CP-5.6]** Refatorar `EmailCampaignController`: `/start` e `/cancel` → `PATCH .../status`.
- [x] **[CP-5.7]** Refatorar `AdminReviewController`: `/approve` e `/reply` → `PATCH .../status` e `POST .../replies`.
- [x] **[CP-5.8]** Refatorar `PaymentSettingsController`: `/toggle` → `PATCH /{id}` com body.
- [x] **[CP-5.9]** Corrigir status codes de DELETE: `EmailSignatureController` e `UserProfileController` devem retornar `204`.
- [x] **[CP-5.10]** Refatorar `OrderController`: 5 endpoints de verbo (`/cancel`, `/approve`, `/ship`, `/delivered`, `/out-for-delivery`) → `PATCH /{id}/status`.
- [x] **[CP-5.11]** Refatorar `AdminOrderController`: `/cancel` → `PATCH .../status`, `/refund` → `POST .../refunds`, `/shipping-label` → `POST .../labels`.
- [x] **[CP-5.12]** Refatorar `EmailQueueController`: `/retry` → `POST .../retries`, `/retry-failed` → `POST .../retries`.
- [x] **[CP-5.13]** Refatorar `NewsletterController`: `/subscribe` → `POST .../subscriptions`, `/unsubscribe` → `DELETE`, `/verify` → `POST .../verifications`.
- [x] **[CP-5.14]** Refatorar `AuthController`: `/verify` → `.../verifications`, `/resend-verification` → `.../verification-codes`.
- [x] **[CP-5.15]** Refatorar `AdminBlogController`: `PATCH /comments/{id}/reply` → `POST .../replies`.
- `[x]` **[CP-5.16]** Refatorar `ReviewController`: `GET /check-reviewed` → `GET .../status`.
- `[x]` **[CP-5.17]** Refatorar `CouponController`: `/validate` → `/validations` (POST) com DTO dedicado.

---

### Fase 6: Limpeza de Padrões — DTOs, Error Handling, Disciplina
- [x] **[CP-6.1]** Criar DTOs para `EmailTemplate`, `EmailCampaign`, `EmailSignature`, `SystemConfig`, `PaymentProvider`, `AbandonedCartConfig`, `EmailQueue`, `AnalyticsSettings` (Request + Response).
- [x] **[CP-6.2]** Remover TODOS os `try/catch(Exception)` dos Controllers. Delegar ao `GlobalExceptionHandler`.
- [x] **[CP-6.3]** Substituir todas as respostas `body("string bruta")` por `ErrorResponse` DTO padronizado.
- [x] **[CP-6.4]** Avaliar e remover `ReflectionPropertyUtils` — padrão frágil baseado em reflexão que deve ser substituído por Mappers tipados.
- [x] **[CP-6.5]** Limpar imports não utilizados em todo o projeto (OrderService, MercadoPagoPaymentDriver, MelhorEnvioDriver, etc.).
- [x] **[CP-6.6]** Substituir `ResponseStatusException` manual em `ProductFavoriteController` e `ProductSubscriptionController` por exceções de domínio.
- [x] **[CP-6.7]** Mover `FavoriteRequest` record inline do `ProductFavoriteController` para `api/marketing/dto/FavoriteRequest.java`.
- [x] **[CP-6.8]** Limpar FQCN inline: `OrderController`, `ProductViewHistoryController`, `FiscalController`, `AdminBlogController`.
- [x] **[CP-6.9]** Criar DTO `OrderCancelRequest` (unificado em `OrderStatusUpdateRequest`) para substituir `String` como `@RequestBody`.
- [x] **[CP-6.10]** Criar DTO `ToggleStatusRequest` (StatusUpdateRequest) em reuso para substituir `Boolean` como `@RequestBody` em `AdminProviderController`.
- [x] **[CP-6.11]** Substituir `ResponseEntity<String>` por `VerificationResponse` DTO em `AuthController.verify()`.

---

### Fase 7: Hardening de Validação e Status Codes
- `[ ]` **[CP-7.1]** Adicionar `@Valid` em TODOS os `@RequestBody` que estão sem validação (10 Controllers identificados).
- `[ ]` **[CP-7.2]** Corrigir POST de criação retornando `200` → `201 Created` (9 endpoints identificados).
- `[ ]` **[CP-7.3]** Substituir `status(201)` magic number por `HttpStatus.CREATED` em `AdminBlogController`.
- `[ ]` **[CP-7.4]** Mover `@Transactional` de `ProductFavoriteController` e `AdminBootstrap` para os Application Services correspondentes.

---

### Fase 8: Relocalização de Exceções e Eliminação da Inversão Application → API
- [x] **[CP-8.1]** Mover `BusinessException`, `NotFoundException`, `ForbiddenException`, `ConflictException`, `UnauthorizedException`, `DuplicateResourceException` de `api.common.exception` para `domain.exception`.
- [x] **[CP-8.2]** Atualizar TODOS os imports nos Services (16+ classes) para apontar para `domain.exception`.
- [x] **[CP-8.3]** Atualizar `GlobalExceptionHandler` para importar de `domain.exception`.
- `[ ]` **[CP-8.4]** Mover `DynamicConfigService` de `api.config` para `application.service.config` (ou criar Port no Domain).
- `[ ]` **[CP-8.5]** Atualizar os 9 Services que importam `api.config.DynamicConfigService`.
- `[ ]` **[CP-8.6]** Refatorar Services que importam DTOs da API: criar Domain Models equivalentes para Analytics, Dashboard, Marketing, Checkout, Payment, etc.
- `[ ]` **[CP-8.7]** Refatorar `CommunicationService` para usar Gateway/Port ao invés de `JpaEmailQueueRepository` + `EmailQueueEntity` inline.

---

### Fase 9: Eliminação de `RuntimeException` Genérica
- `[ ]` **[CP-9.1]** Criar `PaymentProcessingException` no `domain.exception`. Substituir nos 8 pontos do `MercadoPagoPaymentDriver` + 1 em `PaymentService`.
- `[ ]` **[CP-9.2]** Criar `ShippingException` no `domain.exception`. Substituir nos 5 pontos do `MelhorEnvioAuthService` + 1 em `MelhorEnvioClient`.
- `[ ]` **[CP-9.3]** Criar `MediaStorageException` no `domain.exception`. Substituir nos 2 pontos do `CloudinaryService` + 1 em `SubscriptionPlanService`.
- `[ ]` **[CP-9.4]** Substituir `RuntimeException("...não encontrada")` por `NotFoundException` nos 5 pontos de `JpaCartRepositoryAdapter`, `JpaProductVariantRepositoryAdapter`, `CustomerMessageService`, `AiConfigService`.
- `[ ]` **[CP-9.5]** Substituir `RuntimeException` em `OrderService` (2 pontos) por `PaymentProcessingException` e `NotFoundException`.

---

### Fase 10: Profissionalização da Camada Application (catch/Map/FQCN/Stubs)
- `[ ]` **[CP-10.1]** Substituir 73+ `catch(Exception)` em Application/Infrastructure por exceções tipadas ou log+re-throw adequado.
- `[ ]` **[CP-10.2]** Eliminar TODOS os `catch(Exception ignored) {}` e `catch(Exception e) {}` silenciosos (7 instâncias).
- `[ ]` **[CP-10.3]** Criar records tipados para APIs externas: `MelhorEnvioCartRequest`, `MelhorEnvioShippingAddress`, `GeminiRequestBody`, `GeminiGenerationConfig`, etc.
- `[ ]` **[CP-10.4]** Substituir 60+ `Map<String, Object>` na Application por records tipados.
- `[ ]` **[CP-10.5]** Limpar FQCN inline em `DynamicConfigService`, `CommunicationService`, `CustomerMessageService`, `BlogService`.
- `[ ]` **[CP-10.6]** Marcar `TinyFiscalStrategy`, `ENotasFiscalStrategy`, `BlingFiscalStrategy` como `@ConditionalOnProperty` ou lançar `UnsupportedOperationException` nos stubs.
- `[ ]` **[CP-10.7]** Substituir `Thread.sleep(2000)` em `EmailQueueJob` por mecanismo de delay configurável.
- `[ ]` **[CP-10.8]** Limpar os 3 `TODO: Remover` dos Gateways (`UserGateway`, `ProductGateway`) após conclusão da migração.

---

### Fase 11: Sincronização dos Projetos Frontend (Cascata de Breaking Changes)
- `[ ]` **[CP-11.1]** Utilizar a Skill `frontend-architecture-guard` para mapear todos os hooks/services que consomem as rotas alteradas.
- `[ ]` **[CP-11.2]** Criar/atualizar interfaces TypeScript para todos os DTOs novos (AI, Media, Installments, Payment, etc.).
- `[ ]` **[CP-11.3]** Atualizar URLs nos API clients: Checkout, Shipping, Reviews, Campaigns, Password Reset, Orders, Newsletter, Auth.
- `[ ]` **[CP-11.4]** Remover usos de `any` nos tipos de resposta que antes recebiam Maps genéricos.
- `[ ]` **[CP-11.5]** Adicionar headers `Authorization` nos clientes que antes acessavam endpoints abertos (Analytics, Dashboard, Inventory, etc.).
- `[ ]` **[CP-11.6]** Executar `npm run typecheck` em ambos os projetos frontend para garantir 0 erros.

---

### Fase 12: Validação Final (Build Guard)
- [x] **[CP-12.1]** Executar `mvn clean compile` — zero erros.
- `[ ]` **[CP-12.2]** Executar `mvn test` — todos os testes passam (inclusive `CleanArchitectureTest`).
- `[ ]` **[CP-12.3]** Executar `pre-push.sh` — validação completa do ecossistema.
- `[ ]` **[CP-12.4]** Verificar que o Swagger/OpenAPI documenta corretamente todos os novos DTOs.
- `[ ]` **[CP-12.5]** Verificar que NENHUM `Map<String, Object>` remanescente existe fora de classes de `infrastructure` genuínas (drivers de API externa).
- `[ ]` **[CP-12.6]** Verificar que `grep -r "new RuntimeException" src/main/java` retorna 0 resultados.
