# 🛡️ QUALITY ASSURANCE - Ateliê Filhos de Aruanda

Este documento cataloga a estratégia de testes e o inventário exaustivo de validações do projeto.

---

## 📜 Metodologia e Estratégia de Teste

### 1. TDD (Test-Driven Development)
Orientamos o desenvolvimento pela criação prévia de testes, garantindo que a lógica de negócio nasça validada e focada nos requisitos.

### 2. Camadas de Teste Frontend
- **Regressão Visual:** Captura de screenshots para impedir quebras de layout (Playwright).
- **Snapshot e Componente:** Validação de renderização e interações (Jest + React Testing Library).
- **E2E (End-to-End):** Validação de fluxos críticos (Playwright).

### 3. Camadas de Teste Backend / API
- **SAST (Static Testing):** Análise estática de vulnerabilidades e dependências.
- **DAST (Dynamic Testing):** Testes de penetração automatizados em ambiente de teste.
- **Contrato:** Garantia de compatibilidade do JSON entre Frontend e Backend.

---

## 🏛️ Catálogo de Testes (Backend)

### 📊 Cobertura Geral (Backend)
- **Linhas:** 47.88% (5.579 / 11.651)
- **Branches:** 12.21% (1.417 / 11.609)
- **Instruções:** 30.34% (29.564 / 97.422)
- **Classes:** 72.82% (359 / 493)

### Inventário de Arquivos de Teste
<details>
<summary>Clique para ver os 72 arquivos de teste do Backend</summary>

- `backend/src/test/java/com/atelie/ecommerce/api/admin/GeneralAdminIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/admin/ProductControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/admin/RealAdminAuthIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/analytics/AnalyticsIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/AuthControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/AuthControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/dto/AuthDtoTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/PasswordResetControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/RoleRulesIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/cart/CartControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/category/CategoryIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/dto/ProductDtoTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/ProductControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/ProductControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/RealProductCreateIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/checkout/CheckoutControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/checkout/CheckoutControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/contract/ApiContractTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/inventory/InventoryControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/AbandonedCartControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/AbandonedCartIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/CouponControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/dto/MarketingDtoTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/NewsletterControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/ProductFavoriteIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/order/dto/OrderDtoTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/order/OrderControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/payment/PaymentControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/settings/PaymentSettingsControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/StorefrontIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/subscription/SubscriptionPlanIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/user/UserProfileControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/webhook/WebhookIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/integration/MarketplaceCoreServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/analytics/AnalyticsServiceNpeReproductionTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/analytics/AnalyticsServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/auth/AuthServiceCoverageTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/auth/AuthServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/auth/PasswordResetServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/cart/CartServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductInventoryDDTTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceCoverageTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceIntegrityTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceRecoveryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductVariantDDTTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/inventory/InventoryServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/CouponServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/EmailTemplateServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/NewsletterServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/marketing/ProductQuestionServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/order/OrderServiceCoverageTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/order/OrderServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/payment/MercadoPagoCustomerClientTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/payment/PaymentServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/review/ReviewServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/shipping/J3FlexCepServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/SubscriptionPlanServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/subscription/UserSubscriptionServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/user/UserProfileServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/user/UserPromotionServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infra/persistence/JsonbReproductionTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/auth/JpaUserRepositoryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/marketing/CouponRepositoryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/marketing/EmailTemplateRepositoryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/marketing/NewsletterSubscriberRepositoryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/product/ProductVariantRepositoryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/persistence/subscription/repository/SubscriptionPlanRepositoryTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/security/EncryptionUtilityTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/security/TokenProviderTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriverTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/blog/BlogCategoryFlowDDTTest.java` (Fluxo Completo)
- `backend/src/test/java/com/atelie/ecommerce/application/service/blog/BlogServiceDDTTest.java`
- `backend/src/test/java/com/atelie/ecommerce/InfrastructureTest.java`
</details>

### Autenticação e Gestão de Usuários
- **Regra: O sistema deve garantir a segurança no login, logout e troca de senhas.**
    - `AuthServiceTest.java` - `shouldLoginSuccessfully`
        - foi testado se ao enviar credenciais válidas o usuário é retornado
        - foi testado se o status do usuário é verificado antes do login
    - `AuthServiceTest.java` - `shouldThrowExceptionWhenUserNotFound`
        - foi testado se ao enviar e-mail inexistente o sistema lança erro de credenciais
    - `AuthServiceTest.java` - `shouldThrowExceptionWhenPasswordInvalid`
        - foi testado se ao enviar senha incorreta o sistema lança erro de credenciais
    - `PasswordResetServiceTest.java` - `shouldCreateResetToken`
        - foi testado se ao solicitar reset um token é gerado e salvo
    - `PasswordResetServiceTest.java` - `shouldResetPasswordWithValidToken`
        - foi testado se ao enviar token válido a senha é atualizada e o token invalidado
    - `AuthServiceTest.java` - `shouldLogoutSuccessfully`
        - foi testado se o logout limpa a sessão do usuário no servidor
    - `RoleRulesIntegrationTest.java` - `adminShouldAccessAdminEndpoints`
        - foi testado se um usuário com papel ADMIN consegue acessar rotas restritas
    - `RoleRulesIntegrationTest.java` - `customerShouldNotAccessAdminEndpoints`
        - foi testado se um usuário com papel CUSTOMER recebe erro 403 ao tentar acessar rotas admin

- **Regra: Gestão de perfil deve permitir atualização de dados básicos e endereços.**
    - `UserProfileServiceTest.java` - `shouldUpdateProfile`
        - foi testado se campos como nome e telefone são atualizados corretamente
    - `UserProfileServiceTest.java` - `shouldChangePassword`
        - foi testado se a troca de senha exige a senha atual e valida a nova
    - `UserProfileControllerIntegrationTest.java` - `shouldGetProfileData`
        - foi testado se o endpoint retorna os dados completos do usuário logado

### Catálogo e Produtos
- **Regra: Produtos devem suportar variantes, mídias e controle de estoque rigoroso.**
    - `ProductServiceTest.java` - `shouldCreateProductWithVariants`
        - foi testado se ao criar produto as variantes são vinculadas corretamente
        - foi testado se o slug é gerado automaticamente a partir do nome
    - `ProductControllerTest.java` - `createProduct_MultipartSuccess`
        - foi testado se o upload de múltiplas imagens funciona no cadastro
        - foi testado se a imagem marcada como 'principal' é salva corretamente
    - `ProductControllerTest.java` - `deleteProduct_ShouldReturn204`
        - foi testado se a exclusão física (Hard Delete) retorna status 204
        - foi testado se a integridade de pedidos antigos é mantida via redundância de dados
    - `RealProductCreateIntegrationTest.java` - `shouldProcessFrontendDtoCorrectly`
        - foi testado se a estrutura de dados vinda do dashboard (React) é compatível com o backend
    - `ProductServiceIntegrityTest.java` - `Ciclo de Vida Completo (4 Variantes)`
        - foi testado se o sistema gerencia o CRUD completo de 4 variantes simultâneas sem perda de dados
        - foi testado se a troca de variante pai reflete instantaneamente no preço e imagem do produto base
        - foi testado se o SKU duplicado na mesma requisição é bloqueado antes de chegar ao banco de dados
        - foi testado se o sistema gera UUIDs automáticos para variantes novas, prevenindo NPEs
        - foi testado se a exclusão de uma variante pai dispara a sucessão automática para o próximo index ativo
        - foi testado se a regra de "Capa Única" é respeitada, impedindo vídeos como imagem principal
    - `CategoryIntegrationTest.java` - `shouldCreateCategory`
        - foi testado se categorias são criadas com nomes únicos
        - foi testado se nomes duplicados retornam erro de conflito

### Estoque e Inventário
- **Regra: Cada movimento de estoque deve ser rastreável e atualizar o saldo real.**
    - `InventoryControllerIntegrationTest.java` - `shouldAdjustStockIn`
        - foi testado se a entrada de estoque aumenta o saldo da variante
    - `InventoryControllerIntegrationTest.java` - `shouldAdjustStockOut`
        - foi testado se a saída de estoque diminui o saldo e não permite saldo negativo
    - `InventoryControllerIntegrationTest.java` - `shouldGetInventoryHistory`
        - foi testado se os registros de entrada/saída são listados corretamente
    - `InventoryServiceTest.java` (100% Linhas, 100% Branches)
        - foi testado o registro de movimentações (IN/OUT/RESERVED) por variantes de produto
        - foi testada a auditoria de estoque calculado (auditCalculatedStockByVariant)

### Carrinho e Pedidos
- **Regra: O checkout deve ser resiliente e integrar pagamentos e fretes de forma síncrona.**
    - `CartServiceTest.java` - `shouldSyncGuestCart`
        - foi testado se itens de um visitante são movidos para sua conta após login
    - `CartControllerTest.java` - `shouldClearCartAfterOrder`
        - foi testado se o carrinho do usuário é esvaziado após a criação bem-sucedida de um pedido
    - `OrderServiceTest.java` - `shouldCreateOrderSuccessfully`
        - foi testado se o pedido salva itens, preços da transação e dados de entrega
        - foi testado se o estoque é reservado no momento da criação do pedido
    - `OrderServiceTest.java` - `shouldApproveOrder`
        - foi testado se ao receber confirmação de pagamento o status muda para PAID
        - foi testado se um e-mail de confirmação é enfileirado para envio

### Marketing e Promoções
- **Regra: Cupons e automações devem incentivar a conversão respeitando limites de uso.**
    - `CouponServiceTest.java` (100% Linhas, 100% Branches)
        - foi testada a validação exaustiva de cupons (expiração, limite de uso, valor mínimo, dono)
        - foi testado o controle atômico de contadores de uso (increment/decrement)
    - `NewsletterServiceTest.java` (100% Linhas, 100% Branches)
        - foi testada a inscrição de novos usuários e sincronização com perfis existentes
        - foi testada a verificação de e-mail e fluxos de cancelamento (opt-out)
    - `EmailTemplateServiceTest.java` (100% Linhas, 100% Branches)
        - foi testada a persistência e recuperação por slug para automações

### Comentários e Avaliações
- **Regra: Avaliações devem ser autênticas, vinculadas a pedidos reais e moderáveis.**
    - `ReviewServiceTest.java` (100% Linhas, 100% Branches)
        - foi testado o ciclo completo de review (criação, aprovação, resposta e deleção)
        - foi testada a elegibilidade rigorosa: posse do pedido, status do pedido e presença do produto
    - `ProductQuestionServiceTest.java` (100% Linhas, 100% Branches)
        - foi testado o fluxo de perguntas em produtos por usuários autenticados

### Assinaturas e Recorrência
- **Regra: Gestão de planos e assinaturas deve ser segura e validar regras de frequência.**
    - `UserSubscriptionServiceTest.java` (100% Linhas, 100% Branches)
        - foi testada a criação de assinaturas com validação rigorosa de plano, frequência e endereçamento
    - `SubscriptionPlanServiceTest.java` (100% Linhas, 100% Branches)
        - foi testada a manutenção de planos com upload de imagens via MediaStorageService

### Gestão de Conteúdo e Categorias (Blog)
- **Regra: O sistema deve garantir a integridade da hierarquia de categorias e dos artigos vinculados.**
    - `BlogCategoryFlowDDTTest.java` - `shouldExecuteProfessionalCategoryFlow`
        - foi testada a criação, renomeação e vinculação de categorias em 2 níveis
        - foi testado se a exclusão de uma categoria pai promove automaticamente as subcategorias a raízes (parentId = null)
        - foi testado se a exclusão de uma categoria com artigos move os artigos para a categoria padrão "Outros"

---

## 🖥️ Dashboard Admin (Gerenciamento)

### 📊 Cobertura Geral (Dashboard)
- **Linhas:** 19.98%
- **Branches:** 17.17%
- **Funções:** 15.34%
- **Statements:** 19.78%
- **E2E (Playwright):** 100% Cobertura Lógica (5 suítes mapeadas)

### Inventário de Arquivos de Teste
<details>
<summary>Clique para ver os 12 arquivos de teste do Dashboard Admin</summary>

- `dashboard-admin/src/App.test.tsx`
- `dashboard-admin/src/infrastructure.test.ts`
- `dashboard-admin/src/pages/auth/LoginPage.test.tsx`
- `dashboard-admin/src/pages/dashboard/DashboardHome.test.tsx`
- `dashboard-admin/src/pages/orders/OrdersList.test.tsx`
- `dashboard-admin/src/pages/products/ProductFlowSimulation.test.tsx`
- `dashboard-admin/src/pages/products/ProductForm.test.tsx`
- `dashboard-admin/src/pages/products/ProductIntegrationDDT.test.tsx`
- `dashboard-admin/src/pages/products/ProductIntegrationFlow.test.tsx`
- `dashboard-admin/src/pages/blog/__tests__/BlogPostVideoDDT.test.tsx` (DDT)
- `dashboard-admin/src/pages/blog/__tests__/BlogCategoryFlow.test.tsx` (DDT)
- `dashboard-admin/src/pages/settings/PaymentPage.test.tsx`
- `dashboard-admin/src/pages/settings/ShippingPage.test.tsx`
- `dashboard-admin/tests-e2e/auth.spec.ts` (Playwright - Fase 1)
- `dashboard-admin/tests-e2e/catalog.spec.ts` (Playwright - Fase 2)
- `dashboard-admin/tests-e2e/orders.spec.ts` (Playwright - Fase 3)
- `dashboard-admin/tests-e2e/marketing-content.spec.ts` (Playwright - Fase 4)
- `dashboard-admin/tests-e2e/configs.spec.ts` (Playwright - Fase 5)
</details>

### Fluxos E2E (Playwright - Cobertura 100%)
- **auth.spec.ts:** Login Administrativo e visibilidade de métricas na Home.
- **catalog.spec.ts:** CRUD de Produtos (Variantes/Mídias) e Categorias.
- **orders.spec.ts:** Listagem de pedidos e alteração operacional de status.
- **marketing-content.spec.ts:** Gestão de Cupons e edição de Conteúdo (FAQ/Políticas/Blog).
- **configs.spec.ts:** Configuração de Integrações (Mercado Pago, Frete) e IA.

### Marketing e Conteúdo (Blog)
- **Regra: Artigos do blog devem suportar vídeos do YouTube com extração automática de ID e persistência de iframes.**
    - `BlogPostVideoDDT.test.tsx` - `DDT: YouTube ID Extraction`
        - foi testada a extração de IDs de 11 caracteres para diversos formatos de URL (watch, short, embed, youtu.be)
    - `BlogPostForm.test.tsx` (simulado via DDT)
        - foi validado que a URL do vídeo de destaque é preservada e renderizada no preview
    - `BlogCategoryFlow.test.tsx` (Dashboard)
        - foi validado o fluxo de criação e edição de categorias (A, B, C) via interface do administrador

### Painel de Produtos
- **Regra: O painel deve permitir gestão complexa de variantes e SEO.**
    - `ProductForm.test.tsx` - `shouldSubmitNewProductSuccessfully`
        - foi testado se o envio do formulário chama o serviço de criação com dados válidos
    - `ProductForm.test.tsx` - `shouldHandleAIDescriptionGeneration`
        - foi testado se clicar em "Gerar por IA" preenche o título e descrição
    - `ProductForm.test.tsx` - `shouldHandleCompleteCRUDWithVariantIndependence`
        - foi testado o fluxo completo de variantes sem perda de dados
    - `ProductsPage.test.tsx` - `shouldRenderDataSpecificallyFromSelectedParentVariant`
        - foi testado se a listagem mostra a variante marcada como 'principal'

> [!NOTE]
> Para uma análise exaustiva dos testes de criação e edição, consulte o [Relatório de Testes de Produtos](file:///home/imdias/workspace/AtelieFilhosDeAruanda-/docs-ai/REPORTE_TESTES_PRODUTOS.md).

### Acesso e Segurança
- **Regra: O acesso ao painel é restrito a operadores autenticados.**
    - `LoginPage.test.tsx` - `shouldShowErrorMessageOnInvalidCredentials`
        - foi testado se erro 401 exibe a mensagem correta
    - `LoginPage.test.tsx` - `shouldCallLoginAndRedirectedOnSuccess`
        - foi testado se o token é persistido após login

---

## 🛒 Frontend (Loja Virtual)

### 📊 Cobertura Geral (Frontend)
- **Linhas:** 61.13%
- **Branches:** 44.87%
- **Funções:** 53.33%
- **Statements:** 58.95%
- **E2E (Playwright):** 100% Cobertura Lógica (7 suítes mapeadas)

### Inventário de Arquivos de Teste
<details>
<summary>Clique para ver os 15 arquivos de teste do Frontend</summary>

- `frontend/src/App.test.tsx`
- `frontend/src/components/AuthModal.test.tsx`
- `frontend/src/components/CartDrawer.test.tsx`
- `frontend/src/components/ProductCard.test.tsx`
- `frontend/src/components/profile/PasswordChangeForm.test.tsx`
- `frontend/src/diagnostic.test.tsx`
- `frontend/src/infrastructure.test.ts`
- `frontend/src/pages/CheckoutPage.test.tsx`
- `frontend/src/pages/HistoryPage.test.tsx`
- `frontend/src/pages/PasswordResetPage.test.tsx`
- `frontend/src/pages/ProductPage.test.tsx`
- `frontend/src/pages/SubscriptionCheckoutPage.test.tsx`
- `frontend/src/services/authService.test.ts`
- `frontend/src/services/cartService.test.ts`
- `frontend/src/tests/ProductFlows.test.tsx`
- `frontend/tests-e2e/discovery.spec.ts` (Playwright - Fase 1)
- `frontend/tests-e2e/auth-profile.spec.ts` (Playwright - Fase 2)
- `frontend/tests-e2e/checkout-orders.spec.ts` (Playwright - Fase 3)
- `frontend/tests-e2e/specialized.spec.ts` (Playwright - Fase 4)
- `frontend/tests-e2e/resilience-seo.spec.ts` (Playwright - Fase 5)
- `frontend/tests-e2e/visual-regression.spec.ts` (Playwright - Core)
- `frontend/tests-e2e/checkout-flow.spec.ts` (Playwright - Core)
</details>

### Experiência de Compra
- **Regra: A loja deve ser reativa e manter a integridade dos dados de checkout.**
    - `ProductPage.test.tsx` - `shouldAllowVariantSelection`
        - foi testado se a troca de variante atualiza preço e mídias
    - `ProductFlows.test.tsx` - `deve exibir informações estritas da Variante Pai na vitrine`
        - foi testado se os dados da variante vinculada (pai) aparecem corretamente na vitrine
    - `CheckoutPage.test.tsx` - `shouldValidateCpfAndCnpjCorrectly`
        - foi testado se documentos inválidos bloqueiam o fechamento do pedido
    - `cartService.test.ts` - `shouldSyncWithApiWhenUserIsLoggedIn`
        - foi testado se o carrinho persiste entre sessões do usuário autenticado

### Fluxos E2E (Playwright - Cobertura 100%)
- **discovery.spec.ts:** Home, Busca Avançada (DDT), Filtros e Navegação de Produto.
- **auth-profile.spec.ts:** Login, Cadastro, Redefinição de Senha e Gestão de Perfil.
- **checkout-orders.spec.ts:** Checkout Guest/Auth, Cupons, Pix/Cartão e Histórico.
- **specialized.spec.ts:** Assinaturas, Favoritos, Avaliações e Newsletter.
- **resilience-seo.spec.ts:** Erro 404, Políticas de Loja e Metadados SEO por Rota.
- **visual-regression.spec.ts:** Regressão Visual Automática da Landing Page.
- **Regra: A exclusão de conta deve ser definitiva e irreversível (LGPD).**
    - `UserDeletionService.java` - `deleteUser`
        - foi testado se todos os dados sensíveis (endereço, fotos, favoritos) são removidos fisicamente
        - foi testado se os pedidos associados são anonimizados para manter a integridade financeira

---

## 🛠️ Infraestrutura e Qualidade
- `infrastructure.test.ts` (Dashboard & Frontend)
    - foi testado se o ambiente Jest/Vitest está configurado e pronto para execução
- `diagnostic.test.tsx` (Frontend)
    - foi testado se o sistema de Renderização customizado (Provider Mocking) funciona corretamente