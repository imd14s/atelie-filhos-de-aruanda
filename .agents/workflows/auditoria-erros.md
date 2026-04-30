# Auditoria de Erros - Backend Tests

**Data:** 2026-04-30  
**Status:** 93.2% aprovação (2163/2689)  
**Falhas:** 89 failures + 10 errors = 99 testes falhando

---

## Distribuição dos Erros por Categoria

| Categoria | Task | Qtd | Prioridade | Status |
|-----------|------|-----|------------|--------|
| Mapeamento/Null | 22 | 4 | MÁXIMA | 🔴 Pendente |
| Autenticação | 23 | 12 | MÁXIMA | 🔴 Pendente |
| Lógica Negócio (500) | 24 | 25+ | MÁXIMA | 🔴 Pendente |
| Validação URL | 25 | 4 | ALTA | 🟡 Pendente |
| Mock/Stubbing | 26 | 10+ | ALTA | 🟡 Pendente |
| equals/hashCode | 27 | 8 | MÉDIA | 🟢 Pendente |
| NullPointerException | 28 | 7 | MÁXIMA | 🔴 Pendente |
| Integração DB | 29 | 8 | ALTA | 🟡 Pendente |
| Newsletter Msg | 30 | 1 | BAIXA | 🟢 Pendente |
| Validação Senha | 31 | 1 | ALTA | 🟡 Pendente |
| Shipping/Frete | 32 | 6 | ALTA | 🟡 Pendente |

---

## Detalhamento por Task

### Task 22: Mapeamento e Campos Nulos (4 testes)

**AdminStaffNotificationControllerTest.listStaffUsers_ShouldMapFieldsCorrectly:217**
- Erro: `$.name` expected:<Test User> but was:<null>
- Causa: Mapper não mapeando campo name
- Solução: Verificar AdminUserMapper

**ProductControllerIntegrationTest.uploadImage_ShouldSucceed:128**
- Erro: No value at JSON path "$.imageId"
- Causa: Endpoint não retornando imageId
- Solução: Corrigir response do upload

**ProductImageControllerIntegrationTest.uploadImage_ValidFile_ShouldSucceed:61**
- Erro: No value at JSON path "$.imageId"
- Causa: Mesmo erro anterior
- Solução: Corrigir retorno de imageId

**ProductManagementControllerIntegrationTest.listAll_ValidRequest_ShouldReturnProducts:96**
- Erro: $.content[0].title expected:<Test Product> but was:<null>
- Causa: ProductResponseMapper não mapeando title
- Solução: Corrigir mapeamento de title

---

### Task 23: Autenticação (12 testes)

**AffiliatePublicControllerDDTTest (6 testes)**
- Todos retornando 401 ao invés de 200/201/400/404/409
- Causa: SecurityContext não configurado
- Solução: Adicionar @WithMockUser ou mockar UserDetails

**CustomerCardControllerDDTTest (6 testes)**
- Todos retornando 403 ao invés de 200/204/422
- Causa: ROLE_CUSTOMER não configurada
- Solução: Configurar roles corretas

---

### Task 24: Lógica de Negócio - 500 Errors (25+ testes)

**AffiliateControllerDDTTest (9 testes)**
- getCommissions, getCoupon, getMetrics, getProfile, sendMessage
- Todos retornando 500
- Causa: NPE ou service não implementado
- Ação: Ler stack trace completo e corrigir

**SubscriptionCouponControllerDDTTest (9 testes)**
- getCoupons, validateCoupon, useCoupon
- Todos retornando 500
- Causa: SubscriptionCouponService com NPE

**UserSubscriptionControllerDDTTest (10 testes)**
- createSubscription, getMySubscriptions, updateStatus
- Todos retornando 500
- Causa: UserSubscriptionService com NPE

**PaymentSettingsControllerTest (2 testes)**
- toggle, update
- Retornando 500
- Causa: PaymentSettingsService com erro

**SubscriptionCustomizationControllerDDTTest (2 testes)**
- customize com campos inválidos
- Retornando 422 ao invés de 400
- Causa: Validação retornando código errado

---

### Task 25: Validação de URL de Mídia (4 testes)

**ReviewMediaValidationDDTTest**
- validate_ReviewCreateRequest_MediaScenarios (2 testes)
- validate_ReviewMediaRequest_Scenarios (2 testes)
- Erro: "URL de mídia inválida. Use apenas URLs do Cloudinary ou Google Avatar."
- Causa: Regex muito restritiva
- Solução: Ajustar padrão para aceitar URLs Cloudinary válidas

---

### Task 26: Mock/Stubbing (10+ testes)

**ProductInventoryDDTTest (2 testes)**
- Erro: Wanted but not invoked: inventoryService.addMovement
- Causa: Service não chamando addMovement
- Solução: Implementar chamada ao inventoryService

**ProductServiceCoverageTest (2 testes)**
- Erro: wanted findByCategoryId, got searchAndFilter
- Causa: Implementação mudou
- Solução: Atualizar stubbing

**ProductServiceDDTTest (3 testes)**
- Erro: wanted fullTextSearch, findByCategoryId
- Causa: Implementação usa searchAndFilter
- Solução: Atualizar expectativas

**UserProfileServiceDDTTest (1 teste)**
- Erro: Wanted but not invoked: mediaGateway.delete
- Causa: Service não deleta foto antiga
- Solução: Implementar delete

---

### Task 27: equals/hashCode e toString (8 testes)

**Domain Models Afetados:**
- Affiliate, AffiliateCommission, AffiliateCoupon
- BlogPost
- UserAddress
- EmailCampaign
- MediaAsset

**Solução:** Implementar equals, hashCode, toString corretamente

---

### Task 28: NullPointerException (7 testes)

**ProductServiceDDTTest (2 testes)**
- Erro: Cannot invoke "String.contains" because getDescription() is null
- Solução: Null check ou garantir description não nulo

**ProductServiceCoverUniquenessDDTTest (1 teste)**
- Erro: getMedia() returns null
- Solução: Inicializar Set<Media> vazio

**ProductServiceTest (1 teste)**
- Mesmo erro anterior

**ProductMediaIntegrityTest (4 testes)**
- Erro: JsonNode.get("...").asText() NPE
- Causa: Response JSON não contém campo esperado
- Solução: Corrigir response

---

### Task 29: Integração Banco (8 testes)

**AffiliateMetricsServiceDDTTest (2 testes)**
- Erro: Affiliate não encontrado
- Causa: Dados não persistidos
- Solução: @Transactional ou flush

**ProductCatalogIntegrationDDTTest (5 testes)**
- Erro: Missing expected SKU
- Causa: Vazamento de estado
- Solução: Isolar dados de teste

**OrderControllerIntegrationTest (1 teste)**
- Erro: No value present
- Causa: Optional vazio
- Solução: Tratar Optional

---

### Task 30: Newsletter Message (1 teste)

**NewsletterControllerIntegrationTest.shouldSubscribe_AuthenticatedUser:87**
- Erro: Mensagem divergente (entity-mail vs e-mail)
- Solução: Ajustar mensagem

---

### Task 31: Validação de Senha (1 teste)

**UserProfileControllerIntegrationTest.changePassword_ValidRequest_ShouldReturnOk:64**
- Erro: 422 ao invés de 200
- Causa: Senha não atende política
- Solução: Usar senha válida

---

### Task 32: Shipping/Frete (6 testes)

**ShippingControllerDDTTest (3 testes)**
- Erro: provider null, freeShippingApplied false
- Causa: Provider não configurado
- Solução: Mockar providers

**ShippingDDTTest (2 testes)**
- Erro: eligible false, provider null
- Causa: Config missing
- Solução: Configurar ou mockar

**ShippingServiceDDTTest (1 teste)**
- Erro: result is null
- Causa: Service retornando null
- Solução: Retornar resultado vazio

---

## Instruções para Múltiplos Agentes

### Agente 1: Tasks 22 e 28 (Mapeamento e NPE)
- Foco: Corrigir mappers e NPEs em ProductService
- Arquivos: ProductResponseMapper, AdminUserMapper, ProductService

### Agente 2: Task 23 (Autenticação)
- Foco: Configurar SecurityContext em testes DDT
- Arquivos: AffiliatePublicControllerDDTTest, CustomerCardControllerDDTTest

### Agente 3: Task 24 (Lógica 500)
- Foco: Corrigir NPEs em services de assinatura e afiliado
- Arquivos: AffiliateService, SubscriptionCouponService, UserSubscriptionService

### Agente 4: Tasks 25 e 32 (Validação e Shipping)
- Foco: Ajustar regex de URL e configurar shipping providers
- Arquivos: ReviewMediaRequest, ShippingService

### Agente 5: Tasks 26 e 27 (Mock e equals)
- Foco: Atualizar stubs e implementar equals/hashCode
- Arquivos: Domain models e testes de stubbing

### Agente 6: Task 29 (Integração DB)
- Foco: Corrigir isolamento de testes e persistência
- Arquivos: AffiliateMetricsServiceDDTTest, ProductCatalogIntegrationDDTTest

---

## Validação

Após correção de cada task, rodar:
```bash
cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test
```

Documentar todas correções no `docs/MEMORIA.md`.
