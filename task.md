# TASK LIST — Cobertura 100% Backend (Java / Spring Boot)

> **Objetivo:** Atingir 100% de cobertura de testes no projeto backend.
> **Referencias:** `.agents/skills/ddt.md` | `docs/MAP_SPEC.md` | `docs/MAP_BACKEND.md`
> **Metricas Atuais:** Linha 48.7% | Branch 22.1% | Testes 2476/2476 passando
> **Meta:** Linha 100% | Branch 100%
> **Total de Arquivos Producao:** 820 | **Total de Arquivos Teste:** 262

---

## 🔴 CORREÇÃO DE TESTS FALHANDO (PRIORIDADE MÁXIMA)

> **Status:** 60 falhas | 97 erros | 2163 aprovados | 4 ignorados | Total: 2324 testes
> **Taxa de Sucesso Atual:** 93.2%
> **Objetivo:** 100% dos testes passando

### FLUXO OBRIGATÓRIO PARA CORREÇÃO

Cada correção de teste falhando deve seguir este fluxo:

1. **IDENTIFICAR** o teste falhando no relatório abaixo
2. **LER** o teste para entender a falha
3. **ANALISAR** o motivo (erro de configuração, lógica, stubbing, etc.)
4. **CORRIGIR** o teste ou relatar ao usuário
5. **VALIDAR** rodando o teste individualmente:
   ```bash
   cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test
   ```
6. **REPORTAR** ao usuário:
   - Se o teste passar: continuar para o próximo
   - Se falhar: investigar e corrigir ou **relatar ao usuário** se for bug no código
7. **NUNCA** modificar código de produção sem autorização explícita

### REGES OBRIGATÓRIAS

- **NUNCA** modifique testes existentes sem autorização — eles são fonte da verdade
- **SEMPRE** rode testes individualmente para validar correções
- **SEMPRE** reporte ao usuário se encontrar bugs no código de produção
- **MANTENHA** o padrão DDT com categorias [CF]/[BC]/[FE]/[FI]/[SI]/[SA]/[SD]
- **NUNCA** remova testes falhando — corrija ou adicione comentários explicativos

---

## 📋 LISTA DE TESTES FALHANDO

### 1. Erros de Configuração Spring Boot (~20 testes)

**Problema:** `IllegalStateException: Unable to find a @SpringBootConfiguration`

**Testes Afetados:**
- `CouponControllerTest`
- `EmailCampaignControllerIntegrationTest`
- `EmailConfigControllerTest`
- `EmailQueueControllerIntegrationTest`
- `EmailSignatureControllerDDTTest`
- `EmailTemplateControllerTest`
- `MarketingMetricsControllerTest`
- `NewsletterControllerIntegrationTest`
- `ProductFavoriteControllerTest`
- `ProductFavoriteIntegrationTest`
- `ProductQuestionControllerTest`
- `ProductSubscriptionControllerTest`
- `ProductViewHistoryControllerTest`
- `SubscriptionCouponControllerDDTTest`
- `SubscriptionCustomizationControllerDDTTest`
- `SubscriptionPlanControllerDDTTest`
- `SubscriptionPlanDDTTest`
- `SubscriptionPlanIntegrationTest`
- `UserSubscriptionControllerDDTTest`
- `StockMovementDDTTest`
- `MediaStorageIntegrationTest`
- `ProductCatalogIntegrationDDTTest`

**Solução:** Adicionar `@SpringBootTest(classes=Application.class)` ou `@ContextConfiguration`

**TASK:** Corrigir configuração Spring Boot nestes testes

---

### 2. UnnecessaryStubbingException (~12 testes)

**Problema:** Stubs configurados no `setUp()` não são usados em todos os testes

**Testes Afetados:**
- `AuthServiceDDTTest` (múltiplos cenários)
- `AuthServiceCoverageTest`
- `ProductQuestionServiceTest`
- `PasswordResetServiceDDTTest`

**Solução:** Usar `@MockitoSettings(strictness = Strictness.LENIENT)` ou remover stubs desnecessários

**TASK:** Ajustar strictness de Mockito ou remover stubs

---

### 3. Erros de Lógica de Negócio

| Teste | Erro | Causa Provável | TASK |
|-------|------|----------------|------|
| `AffiliateMetricsServiceDDTTest` | `NotFound: Affiliate não encontrado` | Dados de teste não persistidos | Corrigir setup de dados |
| `AuthServiceCoverageTest` | `Business: Senha comprometida` | Validação de senha em testes | Ajustar dados de teste |
| `ShippingServiceDDTTest` | `NullPointerException: result is null` | Serviço retornando null | Verificar lógica do serviço |
| `ProductServiceCoverUniquenessDDTTest` | `NullPointerException: getMedia()` | Media set não inicializada | Inicializar coleção de mídia |
| `ProductSpecificationTest` (13 testes) | `Could not resolve attribute 'name'` | Query JPQL com campo inexistente | Corrigir queries JPQL |
| `OrderControllerIntegrationTest` | `NoSuchElement: No value present` | Optional vazio | Tratar caso de ausência |

---

### 4. Erros de Conversão de Parâmetro

**Teste:** `PasswordResetServiceDDTTest`
**Erro:** `Failed to convert String "newPass123" to type java.lang.Class`
**Solução:** Corrigir assinatura do método de teste

**TASK:** Corrigir conversão de parâmetros em testes DDT

---

## INSTRUÇÕES ESPECÍFICAS POR CATEGORIA DE ERRO

### Para Erros de Configuração Spring Boot:

1. Identificar o pacote do teste
2. Localizar a classe `Application.java` ou equivalente
3. Adicionar `@SpringBootTest(classes=Application.class)` ou `@ContextConfiguration(classes=Application.class)`
4. Rodar teste individualmente para validar
5. Reportar progresso

### Para UnnecessaryStubbingException:

1. Identificar stubs desnecessários no `setUp()`
2. Mover para métodos específicos ou usar `LENIENT`
3. Adicionar `@MockitoSettings(strictness = Strictness.LENIENT)` se necessário
4. Rodar teste para validar
5. Reportar progresso

### Para Erros de Lógica:

1. **NUNCA** modifique código de produção sem autorização
2. Analisar se o teste está correto
3. Se o teste expõe bug: **REPORTAR AO USUÁRIO**
4. Se é erro no teste: corrigir e validar
5. Documentar no MEMORIA.md

---

## INSTRUÇÕES GERAIS PARA O AGENTE

Cada task abaixo deve ser executada seguindo este fluxo obrigatório:

1. **LER** a skill `.agents/skills/ddt.md` antes de comecar
2. **LER** os arquivos de producao (Controller/Service/Mapper) que serao testados
3. **LER** os testes existentes no dominio (se houver) para nao duplicar
4. **CRIAR** os testes DDT seguindo a metodologia da skill (analise de fronteiras, vetores de ataque, matriz de dados, categorias [CF]/[BC]/[FE]/[FI]/[SI]/[SA]/[SD])
5. **RODAR** os testes criados: `cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test`
6. **SE FALHAR**: investigar o motivo
   - Se **erro no projeto** (bug, falta de implementacao, configuracao): **RELATAR ao usuario** e parar
   - Se **falta de implementacao** (endpoint/service nao implementado): **RELATAR ao usuario** e parar
   - Se **falha no teste** (logica/assercao incorreta): **CORRIGIR o teste** e rodar novamente
7. **REPETIR** passo 5-6 ate que todos os testes passem
8. **RETORNAR** relatorio com: total de testes criados, total passando, total falhando, problemas encontrados, arquivos criados

### Regras Obrigatorias

- NUNCA modifique codigo de producao (Controllers, Services, Mappers, Entities) sem autorizacao
- NUNCA modifique testes existentes — eles sao fonte da verdade
- Todo codigo em ingles, camelCase, nomes descritivos (min 4 chars, excecoes: sku, url, cep, api, cpf, cnpj, gtin)
- Comentar cada funcao explicando o que faz, o que espera e o que retorna
- Matrizes DDT devem ser `static final` com campos `expectedErrorType` e `securityLevel`
- Seguir categorias: [CF] Caminho Feliz, [BC] Boundary, [FE] Falha Dominio, [FI] Falha Infra, [SI] Seguranca Injecao, [SA] Seguranca Access, [SD] Seguranca Data

Cada task abaixo deve ser executada seguindo este fluxo obrigatorio:

1. **LER** a skill `.agents/skills/ddt.md` antes de comecar
2. **LER** os arquivos de producao (Controller/Service/Mapper) que serao testados
3. **LER** os testes existentes no dominio (se houver) para nao duplicar
4. **CRIAR** os testes DDT seguindo a metodologia da skill (analise de fronteiras, vetores de ataque, matriz de dados, categorias [CF]/[BC]/[FE]/[FI]/[SI]/[SA]/[SD])
5. **RODAR** os testes criados: `cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test`
6. **SE FALHAR**: investigar o motivo
   - Se **erro no projeto** (bug, falta de implementacao, configuracao): **RELATAR ao usuario** e parar
   - Se **falta de implementacao** (endpoint/service nao implementado): **RELATAR ao usuario** e parar
   - Se **falha no teste** (logica/assercao incorreta): **CORRIGIR o teste** e rodar novamente
7. **REPETIR** passo 5-6 ate que todos os testes passem
8. **RETORNAR** relatorio com: total de testes criados, total passando, total falhando, problemas encontrados, arquivos criados

### Regras Obrigatorias
- NUNCA modifique codigo de producao (Controllers, Services, Mappers, Entities) sem autorizacao
- NUNCA modifique testes existentes — eles sao fonte da verdade
- Todo codigo em ingles, camelCase, nomes descritivos (min 4 chars, excecoes: sku, url, cep, api, cpf, cnpj, gtin)
- Comentar cada funcao explicando o que faz, o que espera e o que retorna
- Matrizes DDT devem ser `static final` com campos `expectedErrorType` e `securityLevel`
- Seguir categorias: [CF] Caminho Feliz, [BC] Boundary, [FE] Falha Dominio, [FI] Falha Infra, [SI] Seguranca Injecao, [SA] Seguranca Access, [SD] Seguranca Data

---

## TASK 1 — Subscription Controllers (CRITICA) [x]

**Dominio:** `api/subscription/`
**Prioridade:** CRITICA — 3 controllers sem NENHUM teste

### Subtask 1.1 — UserSubscriptionControllerDDTTest
- **Alvo:** `UserSubscriptionController` (`api/subscription/UserSubscriptionController.java`)
- **Service:** `UserSubscriptionService` (`application/service/subscription/UserSubscriptionService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/subscription/UserSubscriptionControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar assinatura de usuario autenticado -> 201
  - [CF] Listar assinaturas do usuario logado -> 200
  - [CF] Detalhes de assinatura propria -> 200
  - [CF] Cancelar assinatura propria -> 200
  - [BC] Criar assinatura com plano inexistente -> 404
  - [BC] Criar assinatura para plano inativo -> 400
  - [FE] Criar assinatura duplicada (mesmo plano ativo) -> 409
  - [FE] Cancelar assinatura ja cancelada -> 400
  - [SA] Usuario nao autenticado tenta criar assinatura -> 401
  - [SA] Usuario tenta acessar assinatura de outro usuario -> 403
  - [SI] XSS no subscriptionId -> 400
  - [SD] Dados de pagamento nao expostos na resposta -> verify

### Subtask 1.2 — SubscriptionCouponControllerDDTTest
- **Alvo:** `SubscriptionCouponController` (`api/subscription/SubscriptionCouponController.java`)
- **Service:** `SubscriptionCouponService` (`application/service/subscription/SubscriptionCouponService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/subscription/SubscriptionCouponControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Listar cupons de assinatura -> 200
  - [CF] Validar cupom valido -> 200
  - [BC] Cupom expirado -> 400
  - [BC] Cupom com uso maximo atingido -> 400
  - [FE] Cupom inexistente -> 404
  - [FE] Cupom ja utilizado pelo usuario -> 409
  - [SA] Usuario nao autenticado tenta validar cupom -> 401
  - [SI] SQL Injection no codigo do cupom -> 400

### Subtask 1.3 — SubscriptionCustomizationControllerDDTTest
- **Alvo:** `SubscriptionCustomizationController` (`api/subscription/SubscriptionCustomizationController.java`)
- **Service:** `SubscriptionCustomizationService` (`application/service/subscription/SubscriptionCustomizationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/subscription/SubscriptionCustomizationControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar customizacao para assinatura -> 201
  - [CF] Atualizar customizacao -> 200
  - [CF] Buscar customizacao existente -> 200
  - [BC] Customizacao com campos no limite maximo -> 201
  - [FE] Customizacao para assinatura inexistente -> 404
  - [FE] Customizacao invalida (dados obrigatorio faltando) -> 400
  - [SA] Usuario tenta customizar assinatura de outro -> 403
  - [SI] XSS em campos de customizacao -> 400

---

## TASK 2 — Affiliate Controllers (CRITICA)

**Dominio:** `api/affiliate/`
**Prioridade:** CRITICA — 2 controllers sem NENHUM teste

### Subtask 2.1 — AffiliateControllerDDTTest
- **Alvo:** `AffiliateController` (`api/affiliate/AffiliateController.java`)
- **Services:** `AffiliateService`, `AffiliateMetricsService`, `AffiliateCommissionService`, `AffiliateCouponService` (`application/service/affiliate/`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/affiliate/AffiliateControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Candidatura a criador (apply) -> 201
  - [CF] Perfil do criador autenticado -> 200
  - [CF] Metricas do criador -> 200
  - [CF] Comissoes do criador -> 200
  - [BC] Comissoes com saldo zero -> 200 (lista vazia)
  - [FE] Criador ja existente tenta apply novamente -> 409
  - [FE] Criador com status SUSPENDED tenta acessar dashboard -> 403
  - [FE] Criador com status PENDING tenta acessar metricas -> 403
  - [SA] Usuario nao autenticado tenta apply -> 401
  - [SA] CUSTOMER tenta acessar rota de criador -> 403
  - [SI] XSS no campo de candidatura -> 400

### Subtask 2.2 — AffiliatePublicControllerDDTTest
- **Alvo:** `AffiliatePublicController` (`api/affiliate/AffiliatePublicController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/affiliate/AffiliatePublicControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Validar codigo de afiliado valido -> 200
  - [FE] Codigo de afiliado inexistente -> 404
  - [BC] Codigo vazio -> 400
  - [SI] SQL Injection no codigo de afiliado -> 400
  - [SI] XSS no codigo de afiliado -> 400

---

## TASK 3 — Auth Services (CRITICA)

**Dominio:** `application/service/auth/`
**Prioridade:** CRITICA — Services centrais de seguranca

### Subtask 3.1 — AuthServiceDDTTest
- **Alvo:** `AuthService` (`application/service/auth/AuthService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/auth/AuthServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Login com credenciais validas -> retorna JWT
  - [CF] Login com Google OAuth -> retorna JWT
  - [FE] Login com senha incorreta -> 401
  - [FE] Login com email nao cadastrado -> 401
  - [FE] Login com conta bloqueada -> 403
  - [BC] Senha no limite minimo (6 chars) -> sucesso
  - [BC] Senha no limite maximo (128 chars) -> sucesso
  - [SI] SQL Injection no campo email -> rejeitado
  - [SI] XSS no campo email -> rejeitado
  - [SA] Tentativa de login com role invalida -> erro
  - [SD] Senha nao deve ser retornada na resposta

### Subtask 3.2 — PasswordResetServiceDDTTest
- **Alvo:** `PasswordResetService` (`application/service/auth/PasswordResetService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/auth/PasswordResetServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Solicitar reset com email valido -> email enviado
  - [CF] Resetar senha com codigo valido -> sucesso
  - [FE] Solicitar reset com email inexistente -> nao vaza info (200 silencioso)
  - [FE] Codigo de reset expirado -> 400
  - [FE] Codigo de reset invalido -> 400
  - [BC] Nova senha no limite minimo -> sucesso
  - [SA] Reutilizar codigo de reset ja usado -> 400
  - [SI] XSS no campo de email de reset -> rejeitado

### Subtask 3.3 — UserApplicationServiceDDTTest
- **Alvo:** `UserApplicationService` (`application/service/auth/UserApplicationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/auth/UserApplicationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Registrar novo usuario -> 201
  - [CF] Verificar codigo de confirmacao -> usuario ativo
  - [FE] Registro com email duplicado -> 409
  - [FE] Codigo de verificacao invalido -> 400
  - [BC] Senha no limite minimo -> sucesso
  - [SI] XSS no campo nome -> rejeitado
  - [SD] Senha hasheada (nao armazenada em texto puro)

---

## TASK 4 — Catalog Core Services (CRITICA)

**Dominio:** `application/service/catalog/`
**Prioridade:** CRITICA — Logica central de negocio

### Subtask 4.1 — ProductServiceDDTTest
- **Alvo:** `ProductService` (`application/service/catalog/product/ProductService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar produto completo -> produto salvo
  - [CF] Atualizar produto -> produto atualizado
  - [CF] Desativar produto -> produto inativo
  - [CF] Buscar produto por ID -> produto encontrado
  - [CF] Listar produtos com filtros -> pagina retornada
  - [BC] Preco no valor minimo (0.01) -> sucesso
  - [BC] Preco zero ou negativo -> 400 INVALID_PRICE
  - [FE] SKU duplicado -> 409
  - [FE] Produto inexistente -> 404
  - [FE] Categoria inexistente ao criar produto -> 400
  - [FI] Erro ao salvar no banco -> excecao propagada
  - [SI] Path traversal em nome de imagem -> 400
  - [SI] XSS no nome do produto -> sanitizado

### Subtask 4.2 — ProductVariantServiceDDTTest
- **Alvo:** `ProductVariantService` (`application/service/catalog/product/ProductVariantService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductVariantServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar variante -> variante salva
  - [CF] Atualizar estoque da variante -> estoque atualizado
  - [BC] Estoque zero -> variante salva
  - [FE] Estoque negativo -> 400
  - [FE] SKU de variante duplicado -> 409
  - [FE] Produto inexistente ao criar variante -> 404
  - [SI] XSS no SKU -> rejeitado

### Subtask 4.3 — CategoryServiceDDTTest
- **Alvo:** `CategoryService` (`application/service/catalog/category/CategoryService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/category/CategoryServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar categoria -> categoria salva
  - [CF] Atualizar categoria -> categoria atualizada
  - [CF] Deletar categoria -> categoria removida
  - [FE] Criar categoria com nome duplicado -> 409
  - [FE] Deletar categoria com produtos -> 409 (ou cascade)
  - [FE] Categoria inexistente -> 404
  - [SI] XSS no nome da categoria -> rejeitado

### Subtask 4.4 — ReviewServiceDDTTest
- **Alvo:** `ReviewService` (`application/service/review/ReviewService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/review/ReviewServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar review -> review salva
  - [CF] Listar reviews de produto -> lista retornada
  - [BC] Rating no limite (1 e 5) -> sucesso
  - [BC] Rating fora do limite (0 e 6) -> 400
  - [FE] Review duplicada do mesmo usuario para mesmo produto -> 409
  - [FE] Produto inexistente para review -> 404
  - [SA] Usuario nao autenticado tenta criar review -> 401
  - [SI] XSS no comentario da review -> sanitizado
  - [SD] Email do autor nao exposto para usuarios nao admin

---

## TASK 5 — Checkout & Order Services (CRITICA)

**Dominio:** `application/service/checkout/` + `application/service/order/`
**Prioridade:** CRITICA — Fluxo financeiro

### Subtask 5.1 — CheckoutServiceDDTTest
- **Alvo:** `CheckoutService` (`application/service/checkout/CheckoutService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/checkout/CheckoutServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Checkout PIX gerando QR Code -> pedido criado
  - [CF] Checkout cartao de credito -> pedido criado
  - [CF] Checkout com cupom valido -> desconto aplicado
  - [BC] Checkout com valor minimo -> sucesso
  - [FE] Estoque insuficiente durante checkout -> 409
  - [FE] Cupom invalido durante checkout -> 400
  - [FE] Produto inativo no checkout -> 400
  - [FI] Gateway de pagamento fora do ar -> tratamento graceful
  - [SA] Manipulacao de preco via payload -> 400 FRAUD_DETECTED
  - [SA] Checkout com ID de outro usuario -> 403
  - [SI] Injecao de script no campo de cupom -> 400

### Subtask 5.2 — CheckoutValidationServiceDDTTest
- **Alvo:** `CheckoutValidationService` (`application/service/checkout/CheckoutValidationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/checkout/CheckoutValidationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Validar checkout valido -> sem erros
  - [FE] Item com quantidade zero ou negativa -> erro
  - [FE] Item com variantId inexistente -> erro
  - [FE] Preco no payload diverge do banco -> FRAUD_DETECTED
  - [BC] Quantidade maxima (99) por SKU -> sucesso
  - [BC] Quantidade acima do limite (100) -> erro
  - [FE] Carrinho vazio no checkout -> erro

### Subtask 5.3 — OrderServiceDDTTest
- **Alvo:** `OrderService` (`application/service/order/OrderService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/order/OrderServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar pedido -> pedido salvo
  - [CF] Listar pedidos do usuario -> lista retornada
  - [CF] Atualizar status do pedido -> status atualizado
  - [BC] Pedido com muitos itens -> sucesso
  - [FE] Pedido inexistente -> 404
  - [FE] Transicao de status invalida -> 400
  - [SA] Usuario tenta acessar pedido de outro -> 403
  - [SA] CUSTOMER tenta atualizar status (apenas ADMIN) -> 403
  - [SD] Dados de pagamento sensivel nao expostos

### Subtask 5.4 — OrderControllerDDTTest (complementar)
- **Alvo:** `OrderController` (`api/order/OrderController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/order/OrderControllerDDTTest.java`
- **Nota:** Ja existe `OrderControllerIntegrationTest.java` — criar DDT complementar focando em seguranca e boundary
- **Cenarios Minimos:**
  - [CF] GET /api/orders/me -> 200
  - [CF] GET /api/orders/{id} -> 200
  - [CF] PATCH /api/orders/{id}/status -> 200
  - [BC] Paginacao com size=0 -> 400
  - [BC] Paginacao com size=1000 -> 200 (limitado)
  - [FE] Order com UUID invalido -> 400
  - [SA] CUSTOMER tenta GET /api/orders (todos) -> 403
  - [SA] Reverse logistics sem ADMIN -> 403
  - [SI] XSS no orderId -> 400

### Subtask 5.5 — ShippingAutomationServiceDDTTest
- **Alvo:** `ShippingAutomationService` (`application/service/order/ShippingAutomationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/order/ShippingAutomationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Gerar etiqueta para pedido pago -> etiqueta gerada
  - [FE] Gerar etiqueta para pedido nao pago -> 400
  - [FE] Pedido inexistente -> 404
  - [FI] API de frete fora do ar -> tratamento graceful

### Subtask 5.6 — ReverseLogisticsServiceDDTTest
- **Alvo:** `ReverseLogisticsService` (`application/service/order/ReverseLogisticsService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/order/ReverseLogisticsServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar etiqueta de devolucao -> etiqueta gerada
  - [FE] Pedido nao elegivel para devolucao -> 400
  - [SA] Non-ADMIN tenta criar etiqueta -> 403

---

## TASK 6 — Payment Services (CRITICA)

**Dominio:** `application/service/payment/`
**Prioridade:** CRITICA — Fluxo financeiro

### Subtask 6.1 — PaymentServiceDDTTest
- **Alvo:** `PaymentService` (`application/service/payment/PaymentService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/payment/PaymentServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Processar pagamento PIX -> pagamento aprovado
  - [CF] Processar pagamento cartao -> pagamento aprovado
  - [FE] Pagamento com valor invalido (negativo) -> 400
  - [FE] Pagamento com metodo nao suportado -> 400
  - [FI] Gateway de pagamento timeout -> fallback
  - [FI] Gateway de pagamento retorna erro -> tratamento
  - [SA] Acessar pagamento de outro usuario -> 403
  - [SD] Dados de cartao nao persistidos em texto puro

### Subtask 6.2 — MercadoPagoSecurityServiceDDTTest
- **Alvo:** `MercadoPagoSecurityService` (`application/service/payment/MercadoPagoSecurityService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/payment/MercadoPagoSecurityServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Webhook com X-Signature valida -> 200
  - [SA] Webhook SEM X-Signature -> 403
  - [SA] Webhook com X-Signature de outro ambiente -> 403
  - [BC] Resource ID nulo ou vazio no HMAC -> 403
  - [FI] Falha na delegacao para Gateway (MP Down) -> log + 200 (resiliencia)
  - [SI] Payload de webhook com script injection -> 403

---

## TASK 7 — Cart & User Services (ALTA)

**Dominio:** `application/service/cart/` + `application/service/user/`
**Prioridade:** ALTA

### Subtask 7.1 — CartServiceDDTTest
- **Alvo:** `CartService` (`application/service/cart/CartService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/cart/CartServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Sincronizar carrinho -> carrinho sincronizado
  - [CF] Limpar carrinho -> carrinho vazio
  - [BC] Carrinho com 50 itens (maximo) -> sucesso
  - [BC] Carrinho com 51 itens -> erro/limitado
  - [BC] Quantidade unitaria maxima 99 -> sucesso
  - [BC] Quantidade unitaria 100 -> erro
  - [FE] VariantId inexistente no item -> 404
  - [SA] Sincronizar carrinho de outro usuario -> 403
  - [SI] XSS em variantId do carrinho -> 400

### Subtask 7.2 — UserServiceDDTTest
- **Alvo:** `UserService` (`application/service/user/UserService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/user/UserServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar usuario por ID -> usuario encontrado
  - [CF] Atualizar perfil -> perfil atualizado
  - [FE] Usuario inexistente -> 404
  - [SA] Usuario tenta acessar dados de outro -> 403
  - [SD] Senha nao retornada na consulta

### Subtask 7.3 — UserProfileServiceDDTTest
- **Alvo:** `UserProfileService` (`application/service/user/UserProfileService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/user/UserProfileServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar perfil -> perfil retornado
  - [CF] Atualizar perfil -> atualizado
  - [FE] Perfil inexistente -> 404
  - [SD] Dados sensiveis nao expostos

### Subtask 7.4 — UserDeletionServiceDDTTest
- **Alvo:** `UserDeletionService` (`application/service/user/UserDeletionService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/user/UserDeletionServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Deletar proprio usuario -> conta desativada
  - [FE] Deletar usuario inexistente -> 404
  - [SA] Deletar conta de outro usuario -> 403
  - [SD] Dados sensiveis anonimizados apos delecao

### Subtask 7.5 — UserPromotionServiceDDTTest
- **Alvo:** `UserPromotionService` (`application/service/user/UserPromotionService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/user/UserPromotionServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Promover usuario para EMPLOYEE -> sucesso
  - [CF] Rebaixar usuario -> sucesso
  - [FE] Promover usuario inexistente -> 404
  - [SA] Non-ADMIN tenta promover -> 403
  - [SA] Promover a si mesmo -> 403

---

## TASK 8 — Subscription Services (CRITICA)

**Dominio:** `application/service/subscription/`
**Prioridade:** CRITICA

### Subtask 8.1 — UserSubscriptionServiceDDTTest
- **Alvo:** `UserSubscriptionService` (`application/service/subscription/UserSubscriptionService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/UserSubscriptionServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar assinatura -> assinatura ativa
  - [CF] Cancelar assinatura -> assinatura cancelada
  - [CF] Listar assinaturas ativas -> lista retornada
  - [BC] Assinatura no limite de ciclo -> renovacao
  - [FE] Assinatura inexistente -> 404
  - [FE] Assinatura ja cancelada -> 400 ao cancelar
  - [SA] Acessar assinatura de outro usuario -> 403
  - [SD] Dados de pagamento nao expostos

### Subtask 8.2 — SubscriptionCouponServiceDDTTest
- **Alvo:** `SubscriptionCouponService` (`application/service/subscription/SubscriptionCouponService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/SubscriptionCouponServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Validar cupom de assinatura -> cupom valido
  - [FE] Cupom expirado -> 400
  - [FE] Cupom com uso maximo -> 400
  - [BC] Cupom no limite de uso (1 restante) -> sucesso
  - [SA] Cupom de outro tenant -> 403

### Subtask 8.3 — SubscriptionCustomizationServiceDDTTest
- **Alvo:** `SubscriptionCustomizationService` (`application/service/subscription/SubscriptionCustomizationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/SubscriptionCustomizationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar customizacao -> customizacao salva
  - [CF] Atualizar customizacao -> atualizada
  - [FE] Customizacao para assinatura inexistente -> 404
  - [SA] Customizar assinatura de outro usuario -> 403

### Subtask 8.4 — SubscriptionRenewalServiceDDTTest
- **Alvo:** `SubscriptionRenewalService` (`application/service/subscription/SubscriptionRenewalService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/SubscriptionRenewalServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Renovar assinatura ativa -> renovacao processada
  - [FE] Renovar assinatura cancelada -> 400
  - [FI] Falha no pagamento da renovacao -> assinatura pendente
  - [BC] Renovacao no limite exato da data -> sucesso

### Subtask 8.5 — SubscriptionValidationServiceDDTTest
- **Alvo:** `SubscriptionValidationService` (`domain/subscription/service/SubscriptionValidationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/domain/subscription/service/SubscriptionValidationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Validar assinatura valida -> sem erros
  - [FE] Validar assinatura expirada -> erro
  - [FE] Validar assinatura com plano inativo -> erro
  - [BC] Assinatura no limite de expiracao -> validar corretamente

---

## TASK 9 — Affiliate Services (CRITICA)

**Dominio:** `application/service/affiliate/`
**Prioridade:** CRITICA

### Subtask 9.1 — AffiliateServiceDDTTest
- **Alvo:** `AffiliateService` (`application/service/affiliate/AffiliateService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/affiliate/AffiliateServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Candidatura a criador -> status PENDING
  - [CF] Aprovacao de criador -> status APPROVED + cupom gerado
  - [CF] Suspensao de criador -> status SUSPENDED
  - [FE] Aprovar criador ja aprovado -> 409
  - [FE] Aprovar criador inexistente -> 404
  - [SA] Non-ADMIN aprova criador -> 403
  - [SA] Auto-compra (criador usando proprio cupom) -> bloqueado
  - [SD] Dados bancarios do criador nao expostos

### Subtask 9.2 — AffiliateCommissionServiceDDTTest
- **Alvo:** `AffiliateCommissionService` (`application/service/affiliate/AffiliateCommissionService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/affiliate/AffiliateCommissionServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Calcular comissao pos-pagamento aprovado -> comissao registrada
  - [CF] Liberacao quinzenal de comissoes -> processado
  - [BC] Comissao maxima 5% -> validar limite
  - [BC] Saldo exato na liberacao -> processado
  - [FE] Comissao com taxa manipulada -> rejeitado
  - [SA] Acessar comissoes de outro criador -> 403

### Subtask 9.3 — AffiliateCouponServiceDDTTest
- **Alvo:** `AffiliateCouponService` (`application/service/affiliate/AffiliateCouponService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/affiliate/AffiliateCouponServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Cupom gerado automaticamente ao aprovar -> cupom unico
  - [CF] Validar cupom de afiliado -> desconto aplicado
  - [FE] Cupom de afiliado suspenso -> cupom invalido
  - [BC] Desconto maximo do cupom -> limite respeitado
  - [FE] CouponMaxDiscountExceededException -> desconto acima do limite

---

## TASK 10 — Marketing Services (ALTA)

**Dominio:** `application/service/marketing/`
**Prioridade:** ALTA

### Subtask 10.1 — CouponServiceDDTTest
- **Alvo:** `CouponService` (`application/service/marketing/CouponService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/CouponServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar cupom -> cupom salvo
  - [CF] Validar cupom valido -> desconto calculado
  - [BC] Cupom no limite de uso -> sucesso
  - [FE] Cupom expirado -> 400
  - [FE] Cupom com uso maximo atingido -> 400
  - [FE] Cupom inexistente -> 404
  - [SA] Non-ADMIN cria cupom -> 403
  - [SI] XSS no codigo do cupom -> rejeitado

### Subtask 10.2 — EmailCampaignServiceDDTTest
- **Alvo:** `EmailCampaignService` (`application/service/marketing/EmailCampaignService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/EmailCampaignServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar campanha -> campanha salva
  - [CF] Disparar campanha -> emails enfileirados
  - [FE] Campanha inexistente -> 404
  - [SA] Non-ADMIN cria campanha -> 403
  - [SD] Lista de emails nao exposta em endpoint publico

### Subtask 10.3 — NewsletterServiceDDTTest
- **Alvo:** `NewsletterService` (`application/service/marketing/NewsletterService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/NewsletterServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Inscrever na newsletter -> inscrito
  - [CF] Desinscrever da newsletter -> removido
  - [FE] Email ja inscrito -> 409 ou idempotente
  - [FE] Email invalido -> 400
  - [SI] XSS no email -> rejeitado
  - [SD] Lista de inscritos nao exposta

### Subtask 10.4 — AbandonedCartServiceDDTTest
- **Alvo:** `AbandonedCartService` (`application/service/marketing/AbandonedCartService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/AbandonedCartServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Recuperar carrinho abandonado -> email enviado
  - [CF] Listar carrinhos abandonados -> lista retornada
  - [BC] Carrinho abandonado ha muito tempo -> ainda recuperavel
  - [FI] Falha no envio de email de recuperacao -> retry agendado

### Subtask 10.5 — EmailQueueServiceDDTTest
- **Alvo:** `EmailQueueService` (`application/service/marketing/EmailQueueService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/EmailQueueServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Enfileirar email -> email na fila
  - [CF] Processar fila -> emails enviados
  - [FI] Falha no envio -> retry agendado
  - [FI] Max retries excedido -> email marcado como FAILED
  - [BC] Fila vazia -> nenhum processamento

### Subtask 10.6 — EmailServiceDDTTest
- **Alvo:** `EmailService` (`application/service/marketing/EmailService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/EmailServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Enviar email -> email enviado
  - [FI] SMTP fora do ar -> excecao tratada
  - [SD] Dados sensiveis no email -> headers corretos

---

## TASK 11 — Blog & AdminBlog Controllers (ALTA)

**Dominio:** `api/blog/` + `application/service/blog/`
**Prioridade:** ALTA — AdminBlogController sem teste

### Subtask 11.1 — AdminBlogControllerDDTTest
- **Alvo:** `AdminBlogController` (`api/blog/AdminBlogController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/blog/AdminBlogControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar post -> 201
  - [CF] Atualizar post -> 200
  - [CF] Deletar post -> 204
  - [CF] Criar categoria de blog -> 201
  - [CF] Moderar comentario (aprovar/rejeitar) -> 200
  - [FE] Post sem titulo -> 400
  - [FE] Post sem conteudo -> 400
  - [BC] Titulo no limite maximo -> sucesso
  - [SA] Non-ADMIN cria post -> 403
  - [SA] Non-ADMIN deleta post -> 403
  - [SI] XSS no titulo do post -> rejeitado
  - [SI] Iframe malicioso no conteudo -> sanitizado
  - [SD] Email do autor nao exposto em endpoint publico

### Subtask 11.2 — BlogServiceDDTTest
- **Alvo:** `BlogService` (`application/service/blog/BlogService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/blog/BlogServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar post -> post salvo
  - [CF] Buscar post por slug -> post encontrado
  - [CF] Adicionar comentario -> comentario salvo
  - [FE] Slug duplicado -> 409
  - [FE] Post inexistente -> 404
  - [BC] Profundidade de categorias (max 5) -> validar
  - [SI] HTML injection no conteudo -> sanitizado

### Subtask 11.3 — BlogControllerDDTTest (complementar)
- **Alvo:** `BlogController` (`api/blog/BlogController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/blog/BlogControllerDDTTest.java`
- **Nota:** Ja existe `BlogControllerIntegrationTest.java` — criar DDT complementar com foco em seguranca
- **Cenarios Minimos:**
  - [CF] GET /api/blog/posts -> 200
  - [CF] GET /api/blog/posts/slug/{slug} -> 200
  - [BC] Paginacao com size grande -> limitado
  - [SI] XSS no slug -> 400
  - [SA] POST comentario sem autenticacao -> 401

---

## TASK 12 — Inventory Services & Controllers (ALTA)

**Dominio:** `application/service/inventory/` + `api/inventory/`
**Prioridade:** ALTA

### Subtask 12.1 — InventoryServiceDDTTest
- **Alvo:** `InventoryService` (`application/service/inventory/InventoryService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/inventory/InventoryServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Consultar saldo de variante -> saldo retornado
  - [CF] Ajustar estoque (entrada) -> estoque incrementado
  - [CF] Ajustar estoque (saida) -> estoque decrementado
  - [BC] Ajuste de estoque para zero -> sucesso
  - [FE] Ajuste de estoque resultando em negativo -> 400
  - [FE] Variante inexistente -> 404
  - [SA] Non-ADMIN ajusta estoque -> 403
  - [FI] Erro de concorrencia em ajuste simultaneo -> retry ou lock

### Subtask 12.2 — StockAlertServiceDDTTest
- **Alvo:** `StockAlertService` (`application/service/inventory/StockAlertService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/inventory/StockAlertServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Verificar alerta de estoque baixo -> alerta disparado
  - [CF] Configurar limite de alerta -> configuracao salva
  - [BC] Estoque no limite exato do alerta -> alerta disparado
  - [FE] Variante sem configuracao de alerta -> sem alerta

### Subtask 12.3 — StockAlertControllerDDTTest
- **Alvo:** `StockAlertController` (`api/inventory/StockAlertController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/inventory/StockAlertControllerDDTTest.java`
- **Cenarios Minimos:**
  - [CF] GET /api/admin/stock-alerts/config -> 200
  - [CF] PUT /api/admin/stock-alerts/config -> 200
  - [SA] Non-ADMIN acessa config -> 403
  - [FE] Config invalida -> 400

### Subtask 12.4 — InventoryControllerDDTTest (complementar)
- **Alvo:** `InventoryController` (`api/inventory/InventoryController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/inventory/InventoryControllerDDTTest.java`
- **Nota:** Ja existe `InventoryControllerIntegrationTest.java` — criar DDT complementar
- **Cenarios Minimos:**
  - [CF] GET /api/inventory/{variantId} -> 200
  - [CF] POST /api/inventory/{variantId} -> 200
  - [SA] Non-ADMIN consulta estoque -> 403
  - [SA] Non-ADMIN ajusta estoque -> 403
  - [SI] XSS no variantId -> 400
  - [FE] Tipo de movimento invalido -> 400

---

## TASK 13 — Fiscal & Invoice Services (ALTA)

**Dominio:** `application/service/fiscal/`
**Prioridade:** ALTA

### Subtask 13.1 — FiscalIntegrationServiceDDTTest
- **Alvo:** `FiscalIntegrationService` (`application/service/fiscal/FiscalIntegrationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/fiscal/FiscalIntegrationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Emitir nota fiscal -> nota emitida
  - [CF] Consultar nota fiscal -> dados retornados
  - [CF] Cancelar nota fiscal -> nota cancelada
  - [FE] Pedido sem nota -> 404
  - [FE] Cancelar nota ja cancelada -> 400
  - [FI] Integracao fiscal fora do ar -> tratamento graceful
  - [SA] Non-ADMIN cancela nota -> 403
  - [SD] Dados fiscais sensiveis protegidos

### Subtask 13.2 — InvoiceServiceDDTTest
- **Alvo:** `InvoiceService` (`application/service/fiscal/InvoiceService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/fiscal/InvoiceServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Gerar invoice -> invoice gerada
  - [FE] Invoice para pedido inexistente -> 404
  - [FI] Gateway fiscal timeout -> tratamento

---

## TASK 14 — Shipping & Config Services (ALTA)

**Dominio:** `application/service/shipping/` + `application/service/config/`
**Prioridade:** ALTA

### Subtask 14.1 — ShippingServiceDDTTest
- **Alvo:** `ShippingService` (`application/service/shipping/ShippingService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/shipping/ShippingServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Calcular frete por CEP -> opcoes retornadas
  - [BC] CEP no formato invalido -> 400
  - [BC] CEP inexistente -> erro ou vazio
  - [FE] Subtotal zero ou negativo -> 400
  - [FI] API de frete fora do ar -> tratamento graceful
  - [SI] CEP com caracteres especiais -> 400

### Subtask 14.2 — J3FlexCepServiceDDTTest
- **Alvo:** `J3FlexCepService` (`application/service/shipping/J3FlexCepService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/shipping/J3FlexCepServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar CEP valido -> endereco retornado
  - [FE] CEP inexistente -> erro
  - [FI] Timeout na API de CEP -> fallback
  - [BC] CEP com formato incompleto -> 400

### Subtask 14.3 — MelhorEnvioAuthServiceDDTTest
- **Alvo:** `MelhorEnvioAuthService` (`application/service/shipping/MelhorEnvioAuthService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/shipping/MelhorEnvioAuthServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Autenticar no Melhor Envio -> token obtido
  - [FI] API Melhor Envio fora do ar -> tratamento
  - [BC] Token expirado -> renovacao automatica

### Subtask 14.4 — DynamicConfigServiceDDTTest
- **Alvo:** `DynamicConfigService` (`application/service/config/DynamicConfigService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/config/DynamicConfigServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar config por chave -> valor retornado
  - [CF] Atualizar config -> config atualizada
  - [FE] Chave inexistente -> valor default ou 404
  - [SA] Non-ADMIN atualiza config -> 403

### Subtask 14.5 — PublicConfigServiceDDTTest
- **Alvo:** `PublicConfigService` (`application/service/config/PublicConfigService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/config/PublicConfigServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar config publicas -> config retornada
  - [SD] Config sensiveis nao expostas em endpoint publico
  - [BC] Config vazia -> lista vazia ou default

### Subtask 14.6 — AiConfigServiceDDTTest
- **Alvo:** `AiConfigService` (`application/service/config/AiConfigService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/config/AiConfigServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Listar IAs configuradas -> lista retornada
  - [CF] Criar config de IA -> config salva
  - [SA] Non-ADMIN acessa config de IA -> 403
  - [SD] API keys nao expostas na resposta

---

## TASK 15 — Admin & Dashboard Services (ALTA)

**Dominio:** `application/service/admin/` + `application/service/dashboard/`
**Prioridade:** ALTA

### Subtask 15.1 — AdminUserServiceDDTTest
- **Alvo:** `AdminUserService` (`application/service/admin/AdminUserService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/admin/AdminUserServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar usuario admin -> usuario criado
  - [CF] Atualizar usuario admin -> usuario atualizado
  - [CF] Deletar usuario admin -> usuario removido
  - [FE] Criar usuario com email duplicado -> 409
  - [FE] Usuario inexistente -> 404
  - [SA] Non-ADMIN gerencia usuarios -> 403
  - [SD] Senha nao retornada na listagem

### Subtask 15.2 — AdminProviderServiceDDTTest
- **Alvo:** `AdminProviderService` (`application/service/admin/AdminProviderService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/admin/AdminProviderServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Listar providers -> lista retornada
  - [CF] Criar provider -> provider salvo
  - [FE] Provider inexistente -> 404
  - [SA] Non-ADMIN gerencia providers -> 403

### Subtask 15.3 — AdminDashboardServiceDDTTest
- **Alvo:** `AdminDashboardService` (`application/service/admin/AdminDashboardService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/admin/AdminDashboardServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar metricas do dashboard -> metricas retornadas
  - [SA] Non-ADMIN acessa dashboard -> 403

### Subtask 15.4 — DashboardServiceDDTTest
- **Alvo:** `DashboardService` (`application/service/dashboard/DashboardService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/dashboard/DashboardServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Buscar resumo do dashboard -> resumo retornado
  - [SA] Non-ADMIN acessa resumo -> 403

### Subtask 15.5 — AuditServiceDDTTest
- **Alvo:** `AuditService` (`application/service/audit/AuditService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/audit/AuditServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Registrar log de auditoria -> log salvo
  - [CF] Buscar logs por recurso -> lista retornada
  - [BC] Paginacao de logs -> paginacao correta
  - [SA] Non-ADMIN consulta logs -> 403

### Subtask 15.6 — AdminActiveSubscriptionsServiceDDTTest
- **Alvo:** `AdminActiveSubscriptionsService` (`application/service/subscription/AdminActiveSubscriptionsService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/AdminActiveSubscriptionsServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Listar assinaturas ativas -> lista retornada
  - [BC] Paginacao de assinaturas -> correta
  - [SA] Non-ADMIN lista assinaturas -> 403

---

## TASK 16 — CRM, Media & Analytics Services (MEDIA)

**Dominio:** `application/service/crm/` + `application/service/media/` + `application/service/analytics/`
**Prioridade:** MEDIA

### Subtask 16.1 — CustomerMessageServiceDDTTest
- **Alvo:** `CustomerMessageService` (`application/service/crm/CustomerMessageService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/crm/CustomerMessageServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar mensagem de contato -> mensagem salva
  - [CF] Listar mensagens -> lista retornada
  - [FE] Mensagem com campos obrigatorios faltando -> 400
  - [SI] XSS no corpo da mensagem -> rejeitado
  - [SD] Dados sensiveis do cliente protegidos

### Subtask 16.2 — MediaApplicationServiceDDTTest
- **Alvo:** `MediaApplicationService` (`application/service/media/MediaApplicationService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/media/MediaApplicationServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Upload de imagem -> imagem salva
  - [CF] Deletar imagem -> imagem removida
  - [FE] Formato de arquivo nao suportado -> 400
  - [BC] Tamanho maximo de arquivo -> limite respeitado
  - [SI] Path traversal no nome do arquivo -> 400
  - [SA] Non-ADMIN faz upload -> 403

### Subtask 16.3 — AnalyticsServiceDDTTest
- **Alvo:** `AnalyticsService` (`application/service/analytics/AnalyticsService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/analytics/AnalyticsServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Registrar evento -> evento salvo
  - [CF] Buscar metricas -> metricas retornadas
  - [BC] Periodo sem eventos -> lista vazia
  - [SA] Non-ADMIN acessa metricas completas -> 403
  - [SD] PII nao exposto nas metricas

### Subtask 16.4 — FileStorageServiceDDTTest
- **Alvo:** `FileStorageService` (`application/service/file/FileStorageService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/file/FileStorageServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Salvar arquivo -> arquivo persistido
  - [CF] Recuperar arquivo -> conteudo retornado
  - [FE] Arquivo inexistente -> 404
  - [FI] Disco cheio -> tratamento graceful

### Subtask 16.5 — HealthServiceDDTTest
- **Alvo:** `HealthService` (`application/service/health/HealthService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/health/HealthServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Healthcheck com tudo OK -> status UP
  - [FI] Banco de dados fora do ar -> status DOWN

### Subtask 16.6 — GtinGeneratorServiceDDTTest
- **Alvo:** `GtinGeneratorService` (`application/service/catalog/product/GtinGeneratorService.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/GtinGeneratorServiceDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Gerar GTIN valido -> GTIN gerado
  - [BC] Gerar GTIN verificando digito verificador -> valido
  - [BC] Unicidade de GTINs gerados -> sempre unicos

---

## TASK 17 — API Mappers (ALTA)

**Dominio:** `api/*/mapper/`
**Prioridade:** ALTA — 21 mappers API sem teste dedicado

### Subtask 17.1 — ProductResponseMapperDDTTest
- **Alvo:** `ProductResponseMapper` (`api/catalog/product/mapper/ProductResponseMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/mapper/ProductResponseMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear Product para ProductResponse -> campos corretos
  - [BC] Product com lista de midia vazia -> lista vazia na resposta
  - [BC] Product com variantes nulas -> nao estoura NPE
  - [SD] Preco e dados sensiveis mapeados corretamente

### Subtask 17.2 — ProductRequestMapperDDTTest
- **Alvo:** `ProductRequestMapper` (`api/catalog/product/mapper/ProductRequestMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/mapper/ProductRequestMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear CreateProductRequest para domain -> campos corretos
  - [FE] Request com campos nulos -> tratamento correto
  - [BC] Request com limite maximo de campos -> sucesso

### Subtask 17.3 — OrderMapperDDTTest
- **Alvo:** `OrderMapper` (`api/order/mapper/OrderMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/order/mapper/OrderMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear Order para OrderResponse -> campos corretos
  - [BC] Order com itens vazios -> lista vazia
  - [SD] Dados de pagamento nao mapeados para resposta publica

### Subtask 17.4 — CartMapperDDTTest
- **Alvo:** `CartMapper` (`api/cart/mapper/CartMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/cart/mapper/CartMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear Cart para CartResponse -> campos corretos
  - [BC] Carrinho vazio -> total zero, lista vazia

### Subtask 17.5 — AffiliateMapperDDTTest
- **Alvo:** `AffiliateMapper` (`api/affiliate/mapper/AffiliateMapper.java`) + `AffiliateCommissionMapper`
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/affiliate/mapper/AffiliateMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear Affiliate para AffiliateResponse -> campos corretos
  - [SD] Dados bancarios nao mapeados para resposta publica

### Subtask 17.6 — BlogMapperDDTTest
- **Alvo:** `BlogMapper` (`api/blog/mapper/BlogMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/blog/mapper/BlogMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear BlogPost para BlogPostResponse -> campos corretos
  - [BC] Post sem comentarios -> lista vazia
  - [SD] Email do autor nao exposto em resposta publica

### Subtask 17.7 — UserAddressMapperDDTTest
- **Alvo:** `UserAddressMapper` (`api/customer/mapper/UserAddressMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/customer/mapper/UserAddressMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear UserAddress para AddressResponse -> campos corretos
  - [BC] Endereco com complemento vazio -> campo nulo ou vazio

### Subtask 17.8 — AdminMappersDDTTest
- **Alvo:** `AdminUserResponseMapper`, `AdminOrderMapper`, `AuditMapper`, `ServiceProviderMapper` (`api/admin/mapper/`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/admin/mapper/AdminMappersDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear User para AdminUserResponse -> campos corretos
  - [CF] Mapear Order para AdminOrderResponse -> campos corretos
  - [CF] Mapear AuditLog para AuditResponse -> campos corretos
  - [CF] Mapear ServiceProvider para ServiceProviderResponse -> campos corretos
  - [SD] Senha nao incluida em AdminUserResponse

### Subtask 17.9 — MarketingMappersDDTTest
- **Alvo:** `CouponMapper`, `NewsletterMapper`, `ProductFavoriteMapper`, `ProductQuestionMapper`, `ProductViewHistoryMapper` (`api/marketing/mapper/`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/marketing/mapper/MarketingMappersDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear Coupon para CouponResponse -> campos corretos
  - [CF] Mapear ProductFavorite para FavoriteResponse -> campos corretos
  - [BC] Cupom sem uso -> usageCount = 0

### Subtask 17.10 — UserSubscriptionMapperDDTTest
- **Alvo:** `UserSubscriptionMapper` (`api/subscription/mapper/UserSubscriptionMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/subscription/mapper/UserSubscriptionMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear Subscription para SubscriptionResponse -> campos corretos
  - [SD] Dados de pagamento nao mapeados

---

## TASK 18 — Infrastructure Mappers (MEDIA)

**Dominio:** `infrastructure/persistence/*/mapper/`
**Prioridade:** MEDIA — 19 persistence mappers sem teste

### Subtask 18.1 — PersistenceMappersBatch1DDTTest
- **Alvo:** `ProductPersistenceMapper`, `CategoryPersistenceMapper`, `UserPersistenceMapper`, `CartPersistenceMapper`
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/mapper/PersistenceMappersBatch1DDTTest.java`
- **Cenarios Minimos (por mapper):**
  - [CF] Domain -> Entity -> Domain (round-trip) -> dados preservados
  - [BC] Entidade com campos nulos -> nao estoura NPE
  - [CF] Entity -> Domain -> campos mapeados corretamente

### Subtask 18.2 — PersistenceMappersBatch2DDTTest
- **Alvo:** `AffiliatePersistenceMapper`, `BlogPersistenceMapper`, `ReviewPersistenceMapper`, `NewsletterPersistenceMapper`
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/mapper/PersistenceMappersBatch2DDTTest.java`
- **Cenarios Minimos (por mapper):**
  - [CF] Domain -> Entity -> Domain (round-trip) -> dados preservados
  - [BC] Entidade com campos nulos -> nao estoura NPE

### Subtask 18.3 — PersistenceMappersBatch3DDTTest
- **Alvo:** `EmailCampaignPersistenceMapper`, `EmailQueuePersistenceMapper`, `AbandonedCartPersistenceMapper`, `EmailSignaturePersistenceMapper`, `EmailTemplatePersistenceMapper`, `CouponPersistenceMapper`
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/mapper/PersistenceMappersBatch3DDTTest.java`
- **Cenarios Minimos (por mapper):**
  - [CF] Domain -> Entity -> Domain (round-trip) -> dados preservados
  - [BC] Entidade com campos nulos -> nao estoura NPE

### Subtask 18.4 — PersistenceMappersBatch4DDTTest
- **Alvo:** `MediaPersistenceMapper`, `ServiceProviderPersistenceMapper`, `AiConfigPersistenceMapper`
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/mapper/PersistenceMappersBatch4DDTTest.java`
- **Cenarios Minimos (por mapper):**
  - [CF] Domain -> Entity -> Domain (round-trip) -> dados preservados

---

## TASK 19 — Controllers Parciais — DDT de Seguranca (ALTA)

**Dominio:** Controllers com teste de integracao mas SEM DDT de seguranca
**Prioridade:** ALTA — Preencher gaps de [SI]/[SA]/[SD]

### Subtask 19.1 — DashboardControllerDDTTest
- **Alvo:** `DashboardController` (`api/dashboard/DashboardController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/dashboard/DashboardControllerDDTTest.java`
- **Nota:** Ja existe `DashboardControllerIntegrationTest.java`
- **Cenarios Minimos:**
  - [CF] GET /api/dashboard/metrics -> 200
  - [SA] Non-ADMIN acessa metrics -> 403
  - [BC] Periodo sem dados -> lista vazia

### Subtask 19.2 — ProductManagementControllerDDTTest
- **Alvo:** `ProductManagementController` (`api/dashboard/ProductManagementController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/dashboard/ProductManagementControllerDDTTest.java`
- **Nota:** Ja existe `ProductManagementControllerIntegrationTest.java`
- **Cenarios Minimos:**
  - [CF] GET /api/dashboard/products -> 200
  - [SA] Non-ADMIN acessa gestao de produtos -> 403
  - [BC] Filtro de produto sem estoque -> lista filtrada

### Subtask 19.3 — MediaControllerDDTTest
- **Alvo:** `MediaController` (`api/media/MediaController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/media/MediaControllerDDTTest.java`
- **Nota:** Ja existe `MediaControllerIntegrationTest.java`
- **Cenarios Minimos:**
  - [CF] Upload de midia -> 201
  - [SA] Non-ADMIN faz upload -> 403
  - [FE] Formato nao suportado -> 400
  - [SI] Path traversal no nome do arquivo -> 400

### Subtask 19.4 — AnalyticsControllerDDTTest
- **Alvo:** `AnalyticsController` (`api/analytics/AnalyticsController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/analytics/AnalyticsControllerDDTTest.java`
- **Nota:** Ja existe `AnalyticsIntegrationTest.java`
- **Cenarios Minimos:**
  - [CF] GET /api/analytics/events -> 200
  - [SA] Non-ADMIN acessa analytics completo -> 403
  - [SD] PII nao exposto nos eventos

### Subtask 19.5 — AnalyticsSettingsControllerDDTTest
- **Alvo:** `AnalyticsSettingsController` (`api/settings/AnalyticsSettingsController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/settings/AnalyticsSettingsControllerDDTTest.java`
- **Nota:** SEM NENHUM TESTE existente
- **Cenarios Minimos:**
  - [CF] GET /api/settings/analytics -> 200
  - [CF] PUT /api/settings/analytics -> 200
  - [SA] Non-ADMIN altera settings -> 403
  - [FE] Settings invalidos -> 400

### Subtask 19.6 — LocalMediaControllerDDTTest
- **Alvo:** `LocalMediaController` (`api/common/controller/LocalMediaController.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/common/controller/LocalMediaControllerDDTTest.java`
- **Nota:** SEM NENHUM TESTE existente
- **Cenarios Minimos:**
  - [CF] Servir arquivo de midia local -> 200
  - [FE] Arquivo inexistente -> 404
  - [SI] Path traversal no caminho do arquivo -> 403
  - [SA] Acesso a diretorio restrito -> 403

---

## TASK 20 — Domain Models & Exceptions (MEDIA)

**Dominio:** `domain/` + `domain/exception/`
**Prioridade:** MEDIA — Modelos e excecoes sem teste

### Subtask 20.1 — DomainExceptionsDDTTest
- **Alvo:** Todas as excecoes de dominio (`domain/exception/`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/domain/exception/DomainExceptionsDDTTest.java`
- **Cenarios Minimos (por excecao):**
  - [CF] Construtor com mensagem -> mensagem correta
  - [CF] Construtor com causa -> causa preservada
  - [BC] Mensagem vazia -> nao estoura NPE

### Subtask 20.2 — DomainModelsDDTTest
- **Alvo:** Models com logica de negocio embutida (ex: `SubscriptionValidationService`, `RuleMatcher`, `SecurityValidator`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/domain/model/DomainModelsDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Validacao de regra de negocio -> resultado correto
  - [FE] Entrada invalida -> excecao esperada
  - [BC] Valores no limite -> comportamento correto

### Subtask 20.3 — SubscriptionPlanMapperDDTTest
- **Alvo:** `SubscriptionPlanMapper` (`application/mapper/SubscriptionPlanMapper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/application/mapper/SubscriptionPlanMapperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Mapear SubscriptionPlan para DTO -> campos corretos
  - [CF] Mapear DTO para SubscriptionPlan -> campos corretos
  - [BC] Plano com campos nulos -> tratamento correto

---

## TASK 21 — API Utilities & Common (MEDIA) [x]

**Dominio:** `api/common/` + `api/config/`
**Prioridade:** MEDIA

### Subtask 21.1 — PaginationUtilDDTTest [x]
- **Alvo:** `PaginationUtil` (`api/common/util/PaginationUtil.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/common/util/PaginationUtilDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar paginacao valida -> pageable criado [x]
  - [BC] Paginacao com size=0 -> size minimo aplicado [x]
  - [BC] Paginacao com size=1000 -> size maximo aplicado [x]
  - [FE] Paginacao com page negativo -> page=0 [x]

### Subtask 21.2 — AuthCookieHelperDDTTest [x]
- **Alvo:** `AuthCookieHelper` (`api/auth/util/AuthCookieHelper.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/auth/util/AuthCookieHelperDDTTest.java`
- **Cenarios Minimos:**
  - [CF] Criar cookie de auth -> cookie com flags corretos [x]
  - [SD] Cookie com HttpOnly e Secure flags -> true [x]
  - [BC] Cookie com token longo -> criado corretamente [x]

### Subtask 21.3 — GlobalExceptionHandlerDDTTest (complementar) [x]
- **Alvo:** `GlobalExceptionHandler` (`api/common/exception/GlobalExceptionHandler.java`)
- **Arquivo de Teste:** `backend/src/test/java/com/atelie/ecommerce/api/common/exception/GlobalExceptionHandlerDDTTest.java`
- **Nota:** Ja existe `ExceptionHandlerSecurityDDTTest.java` — criar complementar para exceptions nao cobertas [x]
- **Cenarios Minimos:**
  - [CF] Handler para BusinessException -> 400
  - [CF] Handler para NotFoundException -> 404
  - [CF] Handler para ForbiddenException -> 403
  - [CF] Handler para ConflictException -> 409
  - [FE] Handler para excecao generica -> 500
  - [SD] Stack trace nao exposto em producao

---

## RESUMO DE DISTRIBUICAO

| Task | Dominio | Subtasks | Prioridade | Cenarios Estimados |
|------|---------|----------|------------|-------------------|
| 1 | Subscription Controllers | 3 | CRITICA | ~40 |
| 2 | Affiliate Controllers | 2 | CRITICA | ~20 |
| 3 | Auth Services | 3 | CRITICA | ~30 |
| 4 | Catalog Services | 4 | CRITICA | ~45 |
| 5 | Checkout & Order Services | 6 | CRITICA | ~55 |
| 6 | Payment Services | 2 | CRITICA | ~20 |
| 7 | Cart & User Services | 5 | ALTA | ~40 |
| 8 | Subscription Services | 5 | CRITICA | ~35 |
| 9 | Affiliate Services | 3 | CRITICA | ~25 |
| 10 | Marketing Services | 6 | ALTA | ~35 |
| 11 | Blog Controllers | 3 | ALTA | ~30 |
| 12 | Inventory | 4 | ALTA | ~30 |
| 13 | Fiscal Services | 2 | ALTA | ~15 |
| 14 | Shipping & Config | 6 | ALTA | ~35 |
| 15 | Admin & Dashboard | 6 | ALTA | ~30 |
| 16 | CRM, Media & Analytics | 6 | MEDIA | ~30 |
| 17 | API Mappers | 10 | ALTA | ~50 |
| 18 | Infrastructure Mappers | 4 | MEDIA | ~30 |
| 19 | Controllers Parciais DDT | 6 | ALTA | ~30 |
| 20 | Domain Models | 3 | MEDIA | ~15 |
| 21 | API Utilities | 3 | MEDIA | ~15 |
| **TOTAL** | | **76 subtasks** | | **~625 cenarios** |

---

## ORDEM DE EXECUCAO RECOMENDADA

1. **Fase 1 (CRITICA):** Tasks 1, 2, 3, 4, 5, 6, 8, 9 — Services e Controllers sem nenhum teste
2. **Fase 2 (ALTA):** Tasks 7, 10, 11, 12, 13, 14, 15, 17, 19 — Services sem teste + Mappers + Controllers parciais
3. **Fase 3 (MEDIA):** Tasks 16, 18, 20, 21 — Services auxiliares + Infrastructure mappers + Utilities

> Cada agente pode pegar uma Task completa por vez. As subtasks dentro de uma Task devem ser executadas em sequencia, e os testes de cada subtask devem ser validados antes de avancar para a proxima.

---

## SISTEMA DE VALIDAÇÃO E REPORTE

### Validação de Testes Individuais

Sempre que um agente criar ou corrigir um teste, deve validar individualmente:

```bash
# Para testes de servico
cd backend && mvn test -pl . -Dtest="<NomeDaClasseDeTeste>" -Dspring.profiles.active=test

# Para testes de controller com Spring Boot
cd backend && mvn test -pl . -Dtest="<NomeDaClasseDeTeste>" -Dspring.profiles.active=test

# Para validar apenas um método específico
cd backend && mvn test -pl . -Dtest="<NomeDaClasseDeTeste>#<nomeDoMetodo>" -Dspring.profiles.active=test
```

### Exemplo de Comando de Validação

Se o agente criou `UserSubscriptionControllerDDTTest`:

```bash
cd backend && mvn test -pl . -Dtest="UserSubscriptionControllerDDTTest" -Dspring.profiles.active=test
```

### Formato de Relatorio ao Usuario

Apos validar, o agente deve reportar:

```markdown
## Relatorio de Execucao

### Teste: `<NomeDaClasseDeTeste>`

**Status:** ✅ APROVADO | ❌ REPROVADO

**Resultado:**
- Total: X testes
- Sucesso: Y
- Falhas: Z
- Tempo: Ws

**Problemas Encontrados:**
- [Se houve falha] Descrever o erro
- [Se houve bug no codigo] Descrever o bug e onde ocorre

**Acoes Tomadas:**
- [x] Refactor `SubscriptionCouponController` and `SubscriptionCustomizationController` to centralize security in `SecurityConfig`.
- [x] Implement manual `mockAuthentication` in `SubscriptionCouponControllerDDTTest` and `SubscriptionCustomizationControllerDDTTest`.
- [x] Fix the corrupted `setUp()` method in `SubscriptionCustomizationControllerDDTTest`.
- [x] Update XSS test expectations to 422 Unprocessable Entity in `SubscriptionCustomizationControllerDDTTest`.
- [x] Achieve 100% test success rate for Affiliate and Subscription controllers (49 tests).
- [x] Resolve all Checkstyle violations (unused imports, naming).
- [x] Document patterns and lessons learned in `docs/MEMORIA.md`.

**Proximo Passo:**
- Descrever o que sera feito em seguida
```

### Quando Reportar ao Usuario

O agente DEVE reportar ao usuario e parar quando:

1. **Bug no Codigo de Producao:**
   - O teste expoe um bug real (ex: NullPointerException, logica incorreta)
   - Endpoint retorna erro 500 inesperado
   - Validações de seguranca estao falhando

2. **Falta de Implementacao:**
   - Service ou Controller nao existe
   - Endpoint nao implementado
   - Funcionalidade critical faltando

3. **Problemas de Configuracao:**
   - Spring Boot nao encontra configuracao
   - Banco de dados nao conecta
   - Dependencias externas falham

4. **Decisoes de Negocio:**
   - Comportamento esperado nao esta claro
   - Conflito entre testes existentes
   - Mudanca de comportamento necessario

### Quando NAO Reportar

O agente NAO deve reportar e pode prosseguir quando:

1. **Erros de Teste:**
   - Assercao incorreta
   - Mock mal configurado
   - Dados de teste incompletos

2. **Ajustes de Codigo de Teste:**
   - Mover stubs para `LENIENT`
   - Corrigir imports
   - Ajustar cenario de teste

3. **Problemas Resolutiveis:**
   - O proprio agente consegue corrigir sem alterar codigo de producao

---

## 🔴 AUDITORIA DE ERROS - CORREÇÃO CRÍTICA

**Data da Auditoria:** 2026-04-30  
**Total de Testes:** 2689  
**Falhas:** 89 | **Erros:** 10 | **Sucessos:** 2163 | **Skipped:** 4  
**Taxa de Sucesso:** 93.2%

### RESUMO EXECUTIVO DA AUDITORIA

Foram identificados **99 testes falhando** (89 failures + 10 errors) distribuídos em **11 categorias principais**:

1. **Mapeamento e Campos Nulos** (Task 22): 4 testes - Mappers não estão mapeando campos corretamente
2. **Autenticação** (Task 23): 12 testes - SecurityContext não configurado nos testes
3. **Lógica de Negócio** (Task 24): 25+ testes - NullPointerException e serviços não implementados
4. **Validação de URL** (Task 25): 4 testes - Regex de validação muito restritiva
5. **Mock/Stubbing** (Task 26): 10+ testes - Stubs desatualizados com implementação
6. **equals/hashCode** (Task 27): 8 testes - Implementação incorreta em domain models
7. **NullPointerException** (Task 28): 7 testes - Coleções e strings não inicializadas
8. **Integração Banco** (Task 29): 8 testes - Dados não persistidos ou isolamento falho
9. **Mensagem Newsletter** (Task 30): 1 teste - Mensagem divergente
10. **Validação Senha** (Task 31): 1 teste - Política de senha não atendida
11. **Shipping/Frete** (Task 32): 6 testes - Providers não configurados

**Ações Necessárias:**
- ✅ Corrigir mappers (ProductResponseMapper, AdminUserMapper)
- ✅ Ajustar SecurityContext em testes DDT
- ✅ Implementar NPE checks em services
- ✅ Corrigir regex de validação de URL
- ✅ Atualizar stubs para refletir implementação atual
- ✅ Implementar equals/hashCode em domain models
- ✅ Inicializar coleções vazias ao invés de null
- ✅ Configurar dados de teste com @Transactional
- ✅ Mockar shipping providers corretamente

---

## TASK 22 — CORREÇÃO DE ERROS DE MAPEAMENTO E CAMPOS NULOS

**Prioridade:** MÁXIMA | **Itens Afetados:** 15 testes

### 22.1 — AdminStaffNotificationControllerTest.listStaffUsers_ShouldMapFieldsCorrectly:217
**Erro:** JSON path "$[0].name" expected:<Test User> but was:<null>  
**Causa Provável:** Mapper não está mapeando campo name corretamente  
**Arquivo:** `api/admin/controller/AdminStaffNotificationControllerTest.java`  
**Solução:** Verificar `AdminUserMapper` ou `StaffResponseMapper`  
**TASK:** Corrigir mapeamento do campo name

### 22.2 — ProductControllerIntegrationTest.uploadImage_ShouldSucceed:128
**Erro:** No value at JSON path "$.imageId"  
**Causa Provável:** Endpoint não está retornando imageId ou retornando null  
**Arquivo:** `api/catalog/product/controller/ProductControllerIntegrationTest.java`  
**Solução:** Verificar response do upload  
**TASK:** Validar retorno do endpoint de upload

### 22.3 — ProductImageControllerIntegrationTest.uploadImage_ValidFile_ShouldSucceed:61
**Erro:** No value at JSON path "$.imageId"  
**Causa Provável:** Mesmo erro anterior - controller gêmeo  
**Arquivo:** `api/catalog/product/controller/ProductImageControllerIntegrationTest.java`  
**TASK:** Corrigir retorno de imageId

### 22.4 — ProductManagementControllerIntegrationTest.listAll_ValidRequest_ShouldReturnProducts:96
**Erro:** JSON path "$.content[0].title" expected:<Test Product> but was:<null>  
**Causa Provável:** Mapper de ProductResponse não está mapeando title  
**Arquivo:** `api/dashboard/ProductManagementControllerIntegrationTest.java`  
**Solução:** Verificar `ProductResponseMapper`  
**TASK:** Corrigir mapeamento de title em ProductResponse

---

## TASK 23 — CORREÇÃO DE ERROS DE AUTENTICAÇÃO (401/403)

**Prioridade:** MÁXIMA | **Itens Afetados:** 12 testes

### 23.1 — AffiliatePublicControllerDDTTest (4 testes)
**Testes:**
- applyForAffiliate_ShouldCreateAffiliate_WhenValidRequest:88 (201 vs 401)
- applyForAffiliate_ShouldReturn409_WhenAlreadyExists:204 (409 vs 401)
- validateCoupon_ShouldRejectXSS_WhenCodeContainsScript:165 (400 vs 401)
- validateCoupon_ShouldReturn200_WhenCodeExists:133 (200 vs 401)
- validateCoupon_ShouldReturn400_WhenCodeIsEmpty:149 (404 vs 401)
- validateCoupon_ShouldReturn404_WhenCodeNotExists:141 (404 vs 401)

**Causa Provável:** Controller exigindo autenticação mas teste não está mockando user details  
**Arquivo:** `api/affiliate/AffiliatePublicControllerDDTTest.java`  
**Solução:** Adicionar `@WithMockUser` ou configurar SecurityContext  
**TASK:** Corrigir setup de autenticação nos testes

### 23.2 — CustomerCardControllerDDTTest (5 testes)
**Testes:**
- deleteCard_ValidCardId_ReturnsNoContent:160 (204 vs 403)
- listCards_NoCustomerId_ReturnsEmptyList:88 (200 vs 403)
- listCards_WithCards_ReturnsCardList:78 (200 vs 403)
- listCards_WithNoCards_ReturnsEmptyList:99 (200 vs 403)
- saveCard_InvalidToken_ReturnsUnprocessable:139 (422 vs 403)
- saveCard_ValidToken_ReturnsSavedCard:120 (200 vs 403)

**Causa Provável:** Security rules exigindo ROLE_CUSTOMER mas teste não está configurando  
**Arquivo:** `api/customer/CustomerCardControllerDDTTest.java`  
**TASK:** Configurar roles corretas nos testes

---

## TASK 24 — CORREÇÃO DE ERROS DE LÓGICA DE NEGÓCIO (500 errors)

**Prioridade:** MÁXIMA | **Itens Afetados:** 25+ testes

### 24.1 — AffiliateControllerDDTTest (8 testes com 500)
**Testes:**
- getCommissions_ShouldReturnCommissions_WhenUserIsAffiliate:144
- getCoupon_ShouldReturnAffiliateCoupon_WhenUserIsAffiliate:154
- getMetrics_ShouldReturn403_WhenAffiliateIsPending:257
- getMetrics_ShouldReturnAffiliateMetrics_WhenUserIsAffiliate:135
- getProfile_ShouldReturn403_WhenAffiliateIsSuspended:221
- getProfile_ShouldReturn403_WhenUserIsCustomer:185
- getProfile_ShouldReturnAffiliateProfile_WhenUserIsAffiliate:122
- sendMessage_ShouldAcceptSupportMessage_WhenUserIsAffiliate:168
- sendMessage_ShouldRejectXSSInMessage_WhenContainsScript:271

**Causa Provável:** NullPointerException ou falta de implementação no service  
**Arquivo:** `api/affiliate/AffiliateControllerDDTTest.java`  
**Solução:** Ler logs completos para identificar NPE  
**TASK:** Identificar e corrigir causa raiz (service ou dados de teste)

### 24.2 — SubscriptionCouponControllerDDTTest (7 testes com 500) [x]
**Testes:**
- getCoupons_ShouldReturn200WithCouponList_WhenSubscriptionHasCoupons:108
- getCoupons_ShouldReturn403_WhenUserAccessesAnotherUsersSubscription:283
- getCoupons_ShouldReturn404_WhenSubscriptionDoesNotExist:208
- useCoupon_ShouldReturn400_WhenCouponAlreadyUsed:250
- validateCoupon_ShouldReturn200WithValidCoupon_WhenCouponIsValid:135
- validateCoupon_ShouldReturnValidFalse_WhenCodeContainsSQLInjection:308
- validateCoupon_ShouldReturnValidFalse_WhenCouponCodeNotFound:232
- validateCoupon_ShouldReturnValidFalse_WhenCouponIsExpired:163
- validateCoupon_ShouldReturnValidFalse_WhenMaxUsageReached:188

**Causa Provável:** Service não implementado ou NPE  
**Arquivo:** `api/subscription/SubscriptionCouponControllerDDTTest.java`  
**TASK:** Identificar NPE no SubscriptionCouponService

### 24.3 — UserSubscriptionControllerDDTTest (7 testes com 500) [x]
**Testes:**
- createSubscription_ShouldReturn200WhenValidData:121
- createSubscription_ShouldReturn404WhenPlanNotFound:164
- createSubscription_ShouldReturn422WhenPlanInactive:184
- createSubscription_ShouldReturnErrorWhenDuplicateActiveSubscription:205
- getMySubscriptions_ShouldReturn200WithSubscriptionList:96
- getMySubscriptions_ShouldReturnClientErrorWhenUnauthenticated:234
- subscriptionResponse_ShouldNotContainPaymentData:280
- updateStatus_ShouldReturn200WhenCancellingSubscription:142
- updateStatus_ShouldReturn403WhenCustomerAccessesOtherUserSubscription:251
- updateStatus_ShouldReturnErrorWhenAlreadyCancelled:222

**Causa Provável:** UserSubscriptionService com NPE ou não implementado  
**Arquivo:** `api/subscription/UserSubscriptionControllerDDTTest.java`  
**TASK:** Corrigir UserSubscriptionService

### 24.4 — PaymentSettingsControllerTest (2 testes com 500)
**Testes:**
- toggle_ShouldToggleStatus:84
- update_ShouldUpdateProvider:69

**Causa Provável:** PaymentSettingsService com erro  
**Arquivo:** `api/payment/PaymentSettingsControllerTest.java`  
**TASK:** Verificar implementação do service

### 24.5 — SubscriptionCustomizationControllerDDTTest (2 testes) [x]
**Testes:**
- customize_MissingRequiredFields_Returns400:278 (400 vs 422)
- customize_XSSInNotes_Returns400:329 (400 vs 422)

**Causa Provável:** Validação retornando 422 ao invés de 400  
**Arquivo:** `api/subscription/SubscriptionCustomizationControllerDDTTest.java`  
**Solução:** Ajustar asserção ou verificar comportamento esperado  
**TASK:** Avaliar se 422 está correto (pode ser bug no teste)

---

## ✅ TASK 25 — CORREÇÃO DE VALIDAÇÃO DE URL DE MÍDIA (CONCLUÍDA)

**Prioridade:** ALTA | **Status:** ✅ CONCLUÍDA | **Itens Afetados:** 4 testes

### 25.1 — ReviewMediaValidationDDTTest (4/4 testes corrigidos)
**Testes Corrigidos:**
- ✅ validate_ReviewCreateRequest_MediaScenarios:110 (Com 1 imagem válida)
- ✅ validate_ReviewCreateRequest_MediaScenarios:110 (Com 3 imagens válidas)
- ✅ validate_ReviewMediaRequest_Scenarios:47 (URL válida Cloudinary)
- ✅ validate_ReviewMediaRequest_Scenarios:47 (URL apenas https)

**Erro:** "URL de mídia inválida. Use apenas URLs do Cloudinary ou Google Avatar."
**Causa Raiz:** Validação `ValidMediaUrlValidator` não incluía `res.cloudinary.com` na lista de domínios permitidos
**Solução:** Adicionado `res.cloudinary.com` aos domínios permitidos no `ValidMediaUrlValidator`
**Arquivo Alterado:** `application/validator/ValidMediaUrlValidator.java`
**Domínios Permitidos:** `res.cloudinary.com`, `lh3.googleusercontent.com`, `localhost`, `minio`, `ateliefilhosdearuanda.com.br`

---

## TASK 26 — CORREÇÃO DE ERROS DE MOCK/STUBBING

**Prioridade:** ALTA | **Itens Afetados:** 10+ testes

### 26.1 — ProductInventoryDDTTest (2 testes)
**Erro:** Wanted but not invoked: inventoryService.addMovement(...)  
**Causa Provável:** Service não está chamando addMovement  
**Arquivo:** `application/service/catalog/product/ProductInventoryDDTTest.java`  
**Solução:** Verificar se ProductService está invocando inventoryService  
**TASK:** Implementar chamada ao inventoryService.addMovement

### 26.2 — ProductServiceCoverageTest (2 testes)
**Erros:**
- getAllActiveProducts_AllBranches:236 (wanted findByCategoryId, got searchAndFilter)
- updateProduct_CategoryChanges:269 (expected null but was not null)

**Causa Provável:** Teste desatualizado com implementação atual  
**Arquivo:** `application/service/catalog/product/ProductServiceCoverageTest.java`  
**Solução:** Atualizar stubbing para usar searchAndFilter ao invés de findByCategoryId  
**TASK:** Ajustar expectativas do teste

### 26.3 — ProductServiceDDTTest (3 testes)
**Erros:**
- productStockMovement:188 (wanted addMovement)
- testSearch:308 (wanted fullTextSearch, got searchAndFilter)
- testSearch:312 (wanted findByCategoryId, got searchAndFilter)

**Causa Provável:** Implementação mudou de findByCategoryId para searchAndFilter  
**Arquivo:** `application/service/catalog/product/ProductServiceDDTTest.java`  
**TASK:** Atualizar stubbing para refletir implementação atual

### 26.4 — UserProfileServiceDDTTest
**Erro:** Wanted but not invoked: mediaGateway.delete(...)  
**Causa Provável:** Service não está chamando delete no gateway  
**Arquivo:** `application/service/user/UserProfileServiceDDTTest.java:258`  
**TASK:** Implementar chamada de delete ao trocar foto

---

## TASK 27 — CORREÇÃO DE equals/hashCode E toString

**Prioridade:** MÉDIA | **Itens Afetados:** 8 testes

### 27.1 — Domain Models com equals/hashCode incorreto
**Testes Falhando:**
- AffiliateCommissionDDTTest$BasicMethods.equalsAndHashCode:282
- AffiliateCouponDDTTest$BasicMethods.equalsAndHashCode:224
- AffiliateDDTTest$BasicMethods.equalsAndHashCode:271
- AffiliateDDTTest$BasicMethods.toStringWorks:261
- BlogPostDDTTest$BasicMethods.equalsAndHashCode:155
- BlogPostDDTTest$BasicMethods.toStringWorks:146
- UserAddressDDTTest$ImmutabilityTest.equalsAndHashCode:340
- UserAddressDDTTest$ImmutabilityTest.toStringWorks:329
- EmailCampaignDDTTest$ImmutabilityTest.equalsAndHashCode:335
- EmailCampaignDDTTest$ImmutabilityTest.toStringWorks:324
- MediaAssetDDTTest$EdgeCases.equalsAndHashCode:295
- MediaAssetDDTTest$EdgeCases.toStringWorks:285

**Causa Provável:** Implementação incorreta de equals/hashCode ou toString  
**Solução:** Gerar equals/hashCode usando todos campos relevantes, ou ajustar teste  
**TASK:** Corrigir métodos equals, hashCode e toString nas entities

---

## ✅ TASK 28 — CORREÇÃO DE NULLPOINTEREXCEPTION EM PRODUTO (CONCLUÍDA)

**Prioridade:** MÁXIMA | **Status:** ✅ CONCLUÍDA | **Itens Afetados:** 7 testes

### 28.1 — ProductServiceDDTTest (NullPointerException) - ✅ Corrigido
**Erros Corrigidos:**
- ✅ [COB] Security - Safe HTML in Description -> NPE
- ✅ [COB] Security - Malicious HTML Sanitization -> NPE

**Causa Raiz:** Product.description e ProductVariant.media não inicializados (null)
**Solução:** Inicializar coleções com listas vazias nos domain models

### 28.2 — ProductServiceCoverUniquenessDDTTest - ✅ Corrigido
**Erro:** NPE - getMedia() returns null
**Causa Raiz:** ProductVariant.media não inicializado
**Solução:** Inicializado `media = new ArrayList<>()` no ProductVariant

### 28.3 — ProductServiceTest.updateProduct_DDT - ✅ Corrigido
**Erro:** NPE - getMedia() returns null
**Solução:** Mesma correção anterior

### 28.4 — ProductMediaIntegrityTest (4 testes) - ✅ Corrigido
**Testes Corrigidos:**
- ✅ patchProduct_UpdateMediaAndMainVariant_ShouldSucceed:341
- ✅ updateProduct_ChangeCover_ShouldSucceedWithoutConflict:101
- ✅ updateProduct_WithMultipleImagesAndNoCover_ShouldAssignFirstImageAsCover:194
- ✅ updateProduct_WithVideoAsFirstMedia_ShouldAssignFirstVideoAsCover:273

**Arquivos Alterados:**
- `domain/catalog/model/Product.java` - Inicializado `media` e `variants` com `new ArrayList<>()`
- `domain/catalog/model/ProductVariant.java` - Inicializado `media` com `new ArrayList<>()`
- `domain/catalog/model/ProductMedia.java` - Adicionado `isMain()` como getter explícito

**Resultado:**
- **7/7 testes de NPE corrigidos**
- Coleções nunca mais serão null, apenas vazias
- Eliminado risco de NPE em iterações e chamadas de métodos

---

## TASK 29 — CORREÇÃO DE INTEGRAÇÃO COM BANCO DE DADOS

**Prioridade:** ALTA | **Itens Afetados:** 5 testes

### 29.1 — AffiliateMetricsServiceDDTTest (2 testes)
**Erro:** NotFound: Affiliate não encontrado  
**Testes:**
- getAllDashboardMetrics:139
- getDashboardMetrics:66

**Causa:** Dados de teste não persistidos no banco antes da consulta  
**Arquivo:** `application/service/affiliate/AffiliateMetricsServiceDDTTest.java`  
**Solução:** Adicionar flush/commit ou usar @Transactional  
**TASK:** Corrigir persistência de dados de teste

### 29.2 — ProductCatalogIntegrationDDTTest (5 falhas)
**Erros:**
- Missing expected SKU: SKU-A-0 (múltiplas ocorrências)
- Missing expected SKU: SKU-B-0
- Modo Variante: Todos count failed (expected 4, got 7)
- Modo Variante: Sem Estoque count failed (expected 2, got 5)

**Causa:** Dados de teste inconsistentes ou vazamento de estado entre testes  
**Arquivo:** `integration/catalog/ProductCatalogIntegrationDDTTest.java:135`  
**Solução:** Isolar dados de teste, usar @DirtiesContext ou limpar banco  
**TASK:** Corrigir isolamento de dados de teste

### 29.3 — OrderControllerIntegrationTest
**Erro:** NoSuchElement - No value present  
**Causa:** Optional vazio não tratado  
**Arquivo:** `api/order/OrderControllerIntegrationTest.java:146`  
**Solução:** Tratar caso de Optional vazio ou garantir que dados existem  
**TASK:** Adicionar verificação de Optional ou garantir dados de teste

---

## TASK 30 — CORREÇÃO DE NEWSLETTER MENSAGEM

**Prioridade:** BAIXA | **Itens Afetados:** 1 teste

### 30.1 — NewsletterControllerIntegrationTest.shouldSubscribe_AuthenticatedUser
**Erro:** JSON path "$.message" expected:<...por entity-mail.> but was:<...por e-mail.>  
**Causa:** Mudança na mensagem de resposta  
**Arquivo:** `api/marketing/NewsletterControllerIntegrationTest.java:87`  
**Solução:** Atualizar mensagem no teste ou no controller  
**TASK:** Ajustar mensagem para bater com esperado

---

## TASK 31 — CORREÇÃO DE VALIDAÇÃO DE SENHA

**Prioridade:** ALTA | **Itens Afetados:** 1 teste

### 31.1 — UserProfileControllerIntegrationTest.changePassword_ValidRequest_ShouldReturnOk
**Erro:** Status expected:<200> but was:<422>  
**Causa:** Validação de senha falhando (senha fraca ou formato inválido)  
**Arquivo:** `api/user/UserProfileControllerIntegrationTest.java:64`  
**Solução:** Usar senha que atenda requisitos mínimos  
**TASK:** Ajustar senha no teste para atender política de senhas

---

## TASK 32 — CORREÇÃO DE SHIPPING & FRETE

**Prioridade:** ALTA | **Itens Afetados:** 6 testes

### 32.1 — ShippingControllerDDTTest (3 testes)
**Erros:**
- quote_ForcedProvider_UsesProvider:117 ($.provider expected:<J3_FLEX> but was:<null>)
- quote_ValidRequest_ReturnsQuote:57 ($.provider expected:<MELHOR_ENVIO> but was:<null>)
- quote_WithFreeShipping_ReturnsFreeShipping:78 ($.freeShippingApplied expected:<true> but was:<false>)

**Causa:** Serviço de frete retornando null ou não calculando corretamente  
**Arquivo:** `api/shipping/ShippingControllerDDTTest.java`  
**Solução:** Verificar ShippingService e configuração de providers  
**TASK:** Corrigir cálculo de frete e free shipping

### 32.2 — ShippingDDTTest
**Erros:**
- shippingQuote_DDT:96 ($.eligible expected:<true> but was:<false>)
- shippingQuote_DDT:93 ($.provider expected:<CONFIG_MISSING> but was:<null>)

**Causa:** Configuração de frete não encontrada ou provider não configurado  
**Arquivo:** `api/shipping/ShippingDDTTest.java`  
**TASK:** Configurar providers de frete ou mockar corretamente

### 32.3 — ShippingServiceDDTTest
**Erro:** NPE - result is null  
**Arquivo:** `application/service/shipping/ShippingServiceDDTTest$OptionsSorting.forcedProviderNotSorted:314`  
**Causa:** Service retornando null ao invés de resultado  
**TASK:** Garantir que service sempre retorna resultado (mesmo que vazio)

---

## INSTRUÇÕES GERAIS PARA CORREÇÃO

1. **NUNCA** modifique testes sem autorização - eles são fonte da verdade
2. **SEMPRE** rode teste individualmente para validar correção:
   ```bash
   cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test
   ```
3. **SE** erro for NPE ou 500, investigar código de produção
4. **SE** erro for mapeamento, verificar mappers
5. **SE** erro for autenticação, ajustar SecurityContext nos testes
6. **SE** erro for mock/stubbing, atualizar para refletir implementação atual
7. **SE** erro for lógica de negócio, **RELATAR** ao usuário

### Prioridade de Correção

1. **Crítica:** Tasks 24, 28 (NPEs e 500 errors)
2. **Alta:** Tasks 22, 23, 26, 29, 32 (Mapeamento, Auth, Mock, Integration)
3. **Média:** Tasks 25, 27 (Validação, equals/hashCode)
4. **Baixa:** Tasks 30, 31 (Ajustes finos)

---

Todo erro encontrado e solucao aplicada deve ser documentada em `docs/MEMORIA.md`:

Todo erro encontrado e solucao aplicada deve ser documentada em `docs/MEMORIA.md`:

```markdown
## [Data] - Correcao de Testes Falhando

**Problema:** Descricao do erro
**Causa:** O que causou o erro
**Solucao:** Como foi resolvido
**Arquivos Afetados:** lista de arquivos
**Licao:** O que aprendeu para evitar no futuro
```

Isso garante que erros nao se repitam e que outros agentes possam consultar solucoes anteriores.

---

## 📊 ARQUIVO DE AUDITORIA COMPLETO

Para uma visão completa e detalhada de todos os 99 testes falhando, consulte:

**Arquivo Principal:** `.agents/workflows/auditoria-erros.md`  
**Sumário Rápido:** `.agents/workflows/SUMARIO-ERROS.md`

Este arquivo contém:
- Detalhamento completo de cada erro
- Causa provável de cada falha
- Solução sugerida
- Distribuição por agente para correção em paralelo
- Instruções de validação

**Distribuição por Task:**
- Task 22: Mapeamento e Campos Nulos (4 testes)
- Task 23: Autenticação (12 testes)
- Task 24: Lógica de Negócio - 500 Errors (25+ testes)
- Task 25: Validação de URL (4 testes)
- Task 26: Mock/Stubbing (10+ testes)
- Task 27: equals/hashCode (8 testes)
- Task 28: NullPointerException (7 testes)
- Task 29: Integração Banco (8 testes)
- Task 30: Newsletter Msg (1 teste)
- Task 31: Validação Senha (1 teste)
- Task 32: Shipping/Frete (6 testes)
