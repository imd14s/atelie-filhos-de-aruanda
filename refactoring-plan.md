# Plano de Refatoração - Nomenclatura de Variáveis

## Resumo das Violações Encontradas
**Total: 194 violações** em aproximadamente 70 arquivos

---

## Análise Detalhada por Variável e Contexto

### 1. Variável `e` (76 ocorrências) - EXCEÇÕES
**Contexto:** Sempre em blocos `catch (Exception e)`

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| DocumentRetentionScheduler.java:49 | Deleção de documentos expirados | `exception` |
| AffiliateServiceImpl.java:124 | Busca de afiliado | `exception` |
| GeminiIntegrationService.java:68,128,131,174,223 | Chamadas API Gemini | `exception` |
| AnalyticsService.java:115,291,293,295,318,321,324 | Queries de analytics | `exception` |
| PasswordResetService.java:54,80 | Envio de email de reset | `exception` |
| BlogService.java:242,296,348 | Notificações de blog | `exception` |
| ProductService.java:940 | Deleção Cloudinary | `exception` |
| CheckoutService.java:170 | Salvamento de cartão | `exception` |
| CleanupJob.java:53 | Cleanup de usuários | `exception` |
| DynamicConfigService.java:64 | Parsing de configuração | `exception` |
| ServiceRoutingRuleService.java:82 | Validação SPEL | `exception` |
| InvoiceService.java:25 | Emissão de nota fiscal | `exception` |
| N8nService.java:48 | Alerta de estoque baixo | `exception` |
| StockAlertService.java:70 | Busca de tenant atual | `exception` |
| CommunicationService.java:182 | Automação de comunicação | `exception` |
| EmailCampaignService.java:115,182 | Campanha de email | `exception` |
| EmailService.java:77,91 | Envio de email | `exception` |
| NewsletterService.java:74 | Inscrição newsletter | `exception` |
| MediaApplicationService.java:29 | Upload de mídia | `exception` |
| OrderService.java:188,295,341 | Operações de pedido | `exception` |
| ShippingAutomationService.java:64,170 | Automação de frete | `exception` |
| PaymentService.java:88 | Processamento de pagamento | `exception` |
| ReviewService.java:62 | Criação de review | `exception` |
| SubscriptionPlanService.java:63 | Salvamento de plano | `exception` |
| UserSubscriptionService.java:78,80 | Criação de assinatura | `exception` |
| ValidCNPJValidator.java:86 | Validação de dígitos | `exception` |
| ValidCPFValidator.java:59 | Validação de CPF | `exception` |
| AffiliatePersistenceMapper.java:145,155,165 | Conversão de enums | `exception` |
| JwtAuthenticationFilter.java:96,152 | Autenticação JWT | `exception` |
| LocalStorageService.java:66,78,117,136,163,180,258 | Operações de arquivo | `exception` |
| MelhorEnvioDriver.java:145,230,275,424,437 | Integração MelhorEnvio | `exception` |
| GenericWebhookDriver.java:54 | Execução de webhook | `exception` |
| JsonUtils.java:15 | Parsing JSON | `exception` |
| ServiceOrchestrator.java:83 | Conversão BigDecimal | `exception` |
| DriverConfigReader.java:18,54 | Leitura de configuração | `exception` |
| S3StorageService.java:50,61,82 | Operações S3 | `exception` |

**Ação:** Todas as 76 ocorrências → renomear `e` para `exception`

---

### 2. Variável `m` (16 ocorrências) - MÍDIA
**Contexto:** Item de mídia em lambdas de stream

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| ProductRequestMapper.java:64,85 | Mapeamento de atributos | `mediaItem` |
| ProductResponseMapper.java:63 | Mapeamento de mídia | `mediaItem` |
| ProductService.java:392 | Filtro de mídia em variantMap | `mediaItem` |
| ProductService.java:619,620 | Sincronização de mídia | `mediaItem` |
| ProductEntity.java:133,138,151 | Busca de imagem principal | `mediaItem` |
| ProductVariantEntity.java:116,117,125 | Busca de imagem em variante | `mediaItem` |
| Product.java:31 | Mapeamento de imagens em domínio | `mediaItem` |
| ProductVariant.java:37 | Mapeamento de imagens em variante | `mediaItem` |
| ProductPersistenceMapper.java:48 | Mapeamento de mídia | `mediaItem` |

**Ação:** Todas as 16 ocorrências → renomear `m` para `mediaItem`

---

### 3. Variável `c` (13 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| DocumentController.java:47,77 | Caractere em validação de documento | `documentChar` |
| BlogService.java:131 | Categoria em lambda | `blogCategory` |
| AffiliateMetricsServiceImpl.java:105,113 | Comissão em stream | `commission` |
| AnalyticsService.java:238 | Cliente em lambda | `customer` |
| AnalyticsConfigResponse.java:10,11,13,16,17,19 | Configuração em builder | `config` |

**Ação:** Renomear conforme contexto específico

---

### 4. Variável `p` (12 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| BlogController.java:63,74 | Post do blog em lambda | `blogPost` |
| SubscriptionPlanController.java:81,138,164 | Plano de assinatura | `plan` |
| BlogService.java:154,184,358 | Post do blog | `blogPost` |
| ProductViewHistoryService.java:50 | Produto em lambda | `product` |
| ReviewService.java:117 | Produto em lambda | `product` |
| JpaSubscriptionPlanGateway.java:75,105 | Plano em mapeamento | `plan` |

**Ação:** Renomear conforme contexto (blogPost, plan, product)

---

### 5. Variável `v` (10 ocorrências) - VARIANTES

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| ProductRequestMapper.java:57,77 | Variante em lambda | `variant` |
| ProductService.java:345,346,431,747 | Variante em stream/filter | `variant` |
| ProductService.java:770 | Evento de variante em filter | `variantEvent` |
| CouponService.java:176 | Resultado de validação | `validationResult` |

**Ação:** Renomear conforme contexto específico

---

### 6. Variável `r` (10 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| SubscriptionPlanController.java:131,157 | Regra de plano em lambda | `planRule` |
| UserSubscriptionService.java:61 | Requisição de assinatura | `subscriptionRequest` |
| JpaSubscriptionPlanGateway.java:68 | Requisição em mapper | `planRequest` |
| JpaSubscriptionPlanGateway.java:98 | Entidade em mapper | `planEntity` |
| MelhorEnvioDriver.java:343,351,352,375 | Resultado de cálculo | `calculationResult` |

**Ação:** Renomear conforme contexto específico

---

### 7. Variável `o` (10 ocorrências) - ORDERS/PEDIDOS

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| AnalyticsService.java:89,96,110,111,204,211,221 | Pedido em lambdas | `customerOrder` |
| ReviewService.java:109,111 | Pedido em stream | `customerOrder` |

**Ação:** `o` → `customerOrder`

---

### 8. Variável `u` (6 ocorrências) - USUÁRIOS

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| AffiliateServiceImpl.java:50,55 | Usuário afiliado em lambda | `affiliateUser` |
| CleanupJob.java:53 | Usuário não verificado | `unverifiedUser` |
| EmailCampaignService.java:174,175 | Usuário cliente em stream | `customerUser` |
| UserService.java:64 | Usuário staff em stream | `staffUser` |

**Ação:** Renomear conforme contexto específico

---

### 9. Variáveis `a` e `b` (6 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| OrderService.java:401,420,461,474 | Autoridade em anyMatch | `authority` |
| ShippingService.java:108 | Opções de frete em sort | `firstOption`, `secondOption` |

**Ação:**
- `a` (OrderService) → `authority`
- `a`, `b` (ShippingService) → `firstOption`, `secondOption`

---

### 10. Variável `i` (4 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| OrderService.java:175 | Item de pedido em stream | `orderItem` |
| AnalyticsService.java:239 | Índice de itens | `itemIndex` |
| UserSubscriptionService.java:125 | Item de assinatura | `subscriptionItem` |
| ReviewService.java:112 | Item de pedido | `orderItem` |

**Ação:** Renomear conforme contexto específico

---

### 11. Variáveis `v1` e `v2` (6 ocorrências - MERGE DE VARIANTES)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| ProductService.java:346,747,822 | Merge de variantes duplicadas no Collectors.toMap | `existingVariant`, `duplicateVariant` |

**Contexto:** Essas variáveis são usadas na função de merge do `Collectors.toMap` quando há chaves duplicadas. A função recebe `(v1, v2) -> v1` onde:
- `v1` é a variante já existente no mapa
- `v2` é a variante duplicada sendo processada

**Ação:**
- `v1` → `existingVariant`
- `v2` → `duplicateVariant`

---

### 12. Variável `sub` (3 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| EmailCampaignService.java:169,170 | Inscrito da newsletter | `newsletterSubscriber` |
| SubscriptionValidationService.java:19 | Assinatura do usuário | `userSubscription` |

**Ação:** Renomear conforme contexto

---

### 13. Variável `s` (3 ocorrências)

| Arquivo | Linha | Contexto Específico | Sugestão |
|---------|-------|---------------------|----------|
| CleanupJob.java:59,60 | Sessão de usuário | `userSession` |
| JpaProductSubscriptionGateway.java:80 | Assinatura de produto | `productSubscription` |

**Ação:** Renomear conforme contexto

---

### 14. Outras Variáveis

| Variável | Arquivo | Linha | Contexto Específico | Sugestão |
|----------|---------|-------|---------------------|----------|
| `row` | AnalyticsService.java:121 | Linha de resultado SQL | `resultRow` |
| `key` | ProductService.java:272 | Chave do map de propriedades | `propertyKey` |
| `key` | SystemConfigResponse.java:9 | Chave de configuração | `configKey` |
| `ev` | ProductService.java:206 | Evento de variante | `variantEvent` |
| `ev` | ProductService.java:770 | Variante existente em filter | `existingVariant` |
| `up` | TokenProvider.java:52 | UserPrincipal em lambda | `userPrincipal` |
| `opt` | OrderService.java:182 | Optional de estoque | `optionalStock` |
| `n` | MelhorEnvioDriver.java:274 | Nome da transportadora | `carrierName` |
| `br` | J3FlexCepService.java:42 | BufferedReader para CSV | `csvReader` |
| `f` | AnalyticsService.java:234 | Produto favorito | `favoriteProduct` |
| `cpf` | CreatePixPaymentRequest.java:11 | Documento CPF em construtor | **WHITELIST** - documento brasileiro |

---

## Casos Especiais - Enum Constants (PERMITIDAS)

| Arquivo | Linha | Constante | Contexto | Decisão |
|---------|-------|-----------|----------|---------|
| MovementType.java:4,5 | `IN`, `OUT` | Movimentação de estoque | **PERMITIR** - Constante de enum |
| EmailPriority.java:32 | `LOW` | Prioridade de email | **PERMITIR** - Constante de enum |
| ValidDocument.java:22 | `CPF` | Tipo de documento | **PERMITIR** - Constante de enum |

**Ação Necessária:** Atualizar regra PMD para ignorar constantes de enum (UPPER_CASE)

---

## Casos para Whitelist no PMD

| Variável | Contexto | Decisão |
|----------|----------|---------|
| `cpf` | Documento brasileiro em DTO | **ADICIONAR À WHITELIST** |
| `IN`, `OUT` | Constantes de enum MovementType | **IGNORAR no PMD** (UPPER_CASE) |
| `LOW` | Constante de enum EmailPriority | **IGNORAR no PMD** (UPPER_CASE) |
| `CPF` | Constante de enum DocumentType | **IGNORAR no PMD** (UPPER_CASE) |

---

## Resumo de Ações por Categoria

| Variável | Quantidade | Ação | Novo Nome Padrão |
|----------|------------|------|------------------|
| `e` | 76 | Renomear todos | `exception` |
| `m` | 16 | Renomear todos | `mediaItem` |
| `c` | 13 | Renomear conforme contexto | `documentChar`, `category`, `commission`, `customer`, `config` |
| `p` | 12 | Renomear conforme contexto | `blogPost`, `plan`, `product` |
| `v` | 10 | Renomear conforme contexto | `variant`, `validationResult` |
| `r` | 10 | Renomear conforme contexto | `planRule`, `subscriptionRequest`, `calculationResult` |
| `o` | 10 | Renomear todos | `customerOrder` |
| `u` | 6 | Renomear conforme contexto | `affiliateUser`, `customerUser`, `staffUser` |
| `a` | 4 | Renomear | `authority` |
| `a`, `b` | 2 | Renomear | `firstOption`, `secondOption` |
| `i` | 4 | Renomear conforme contexto | `orderItem`, `itemIndex`, `subscriptionItem` |
| `v1`, `v2` | 6 | Renomear | `existingVariant`, `duplicateVariant` |
| `sub` | 3 | Renomear | `newsletterSubscriber`, `userSubscription` |
| `s` | 3 | Renomear | `userSession`, `productSubscription` |
| Outros | 10+ | Analisar individualmente | - |

**Total:** ~194 violações em ~70 arquivos

---

## Atualização Necessária no PMD

O arquivo `pmd.xml` precisa ser ajustado para:

1. **Adicionar `cpf` à whitelist** - É um documento brasileiro legítimo e auto-explicativo
2. **Ignorar constantes de enum (UPPER_CASE)** - `IN`, `OUT`, `LOW`, `CPF`

A regra XPath deve ser modificada para excluir variáveis em maiúsculas (constantes de enum).

---

## Ordem de Execução Recomendada

1. **Fase 1:** Atualizar `pmd.xml` (whitelist cpf, ignorar enum constants)
2. **Fase 2:** Renomear `e` → `exception` (76 ocorrências - maior volume)
3. **Fase 3:** Renomear `m` → `mediaItem` (16 ocorrências)
4. **Fase 4:** Renomear `o` → `customerOrder` (10 ocorrências)
5. **Fase 5:** Renomear `v`, `p`, `c`, `r` conforme contexto
6. **Fase 6:** Renomear `v1`, `v2` → `existingVariant`, `duplicateVariant`
7. **Fase 7:** Renomear demais variáveis
8. **Fase 8:** Executar validação completa
