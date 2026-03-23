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

---

## 🏛️ Catálogo de Testes (Backend)

### 📊 Cobertura Geral (Backend)
- **Linhas:** 44% (5.113 / 11.531)
- **Branches:** 10% (1.220 / 11.575)
- **Instruções:** 27% (26.528 / 97.307)
- **Classes:** 68% (336 / 493)

### Inventário de Arquivos de Teste
<details>
<summary>Clique para ver os 55 arquivos de teste do Backend</summary>

- `backend/src/test/java/com/atelie/ecommerce/api/admin/ProductControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/auth/AuthControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/cart/CartControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/category/CategoryIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/ProductControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/RealProductCreateIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/checkout/CheckoutControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/contract/ApiContractTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/coupon/CouponControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/inventory/InventoryControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/AbandonedCartControllerTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/marketing/NewsletterControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/profile/UserProfileControllerIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/api/security/RoleRulesIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/auth/AuthServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/auth/PasswordResetServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/cart/CartServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceIntegrityTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/order/OrderServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/application/service/profile/UserProfileServiceTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/config/AdminProviderConfigIntegrationTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/security/TokenProviderTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriverTest.java`
- `backend/src/test/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoCustomerClientTest.java`
... (e outros 30 arquivos mapeados)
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
    - `ProductControllerTest.java` - `deleteProduct_SoftDelete`
        - foi testado se ao "excluir" um produto ele apenas é marcado como inativo (soft delete)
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
    - `CouponControllerTest.java` - `create_ShouldCreateCoupon`
        - foi testado se cupons fixos e percentuais são criados corretamente
    - `AbandonedCartControllerTest.java` - `shouldUpdateSettings`
        - foi testado se as configurações de tempo para disparo de lembrete são salvas
    - `NewsletterControllerIntegrationTest.java` - `shouldSubscribe_AuthenticatedUser`
        - foi testado se o usuário autenticado assina a newsletter com um clique
        - foi testado se o e-mail de boas-vindas é gerado via automação

### Comentários e Avaliações
- **Regra: Avaliações devem ser autênticas, vinculadas a pedidos reais e moderáveis.**
    - `ReviewServiceTest.java` (100% Linhas, 92% Branches) [Fase 1 DDT Concluída]
        - foi testado o ciclo completo de review (criação, aprovação, resposta e deleção)
        - foi testada a elegibilidade rigorosa: posse do pedido, status do pedido e presença do produto
        - foi testado o suporte a variantes (SKU) e mídias anexas em reviews
        - foi testado o limite de 300 caracteres com truncamento automático
    - `ProductQuestionServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testado o fluxo de perguntas em produtos por usuários autenticados
        - foi testada a resiliência do mapeamento para perguntas sem vínculo de produto/usuário (orphaned)
        - foi testado o tratamento de erros para produto ou usuário inexistente

### Assinaturas e Recorrência
- **Regra: Gestão de planos e assinaturas deve ser segura e validar regras de frequência.**
    - `UserSubscriptionServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testada a criação de assinaturas com validação rigorosa de plano, frequência e endereçamento
        - foi testado o cálculo de próxima cobrança para diferentes frequências (semanal x mensal)
    - `SubscriptionPlanServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testada a manutenção de planos com upload de imagens via MediaStorageService
        - foi testada a inicialização reativa de coleções (frequencyRules/products) e filtragem de itens inválidos
        - foi testada a integridade de relacionamentos bidirecionais e IDs compostos

### Marketing e Promoções
- **Regra: Cupons e Comunicações devem validar restrições de uso e propriedade.**
    - `CouponServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testada a validação exaustiva de cupons (expiração, limite de uso, valor mínimo, dono)
        - foi testada a restrição de produtos permitidos no carrinho (incluindo IDs inválidos)
        - foi testado o controle atômico de contadores de uso (increment/decrement)
    - `NewsletterServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testada a inscrição de novos usuários e sincronização com perfis existentes
        - foi testada a verificação de e-mail e fluxos de cancelamento (opt-out)
        - foi testada a resiliência em falhas de disparo de e-mails automáticos via CommunicationService
    - `EmailTemplateServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testada a persistência e recuperação por slug para automações
        - foi testado o mapeamento integral entre modelo de domínio e entidade de infraestrutura
- **Regra: Movimentações de estoque devem ser rastreáveis e auditáveis.**
    - `InventoryServiceTest.java` (100% Linhas, 100% Branches) [Fase 1 DDT Concluída]
        - foi testado o registro de movimentações (IN/OUT/RESERVED) por variantes de produto
        - foi testada a auditoria de estoque calculado (auditCalculatedStockByVariant)
        - foi testada a resiliência do sistema de metadados flexíveis (trySet) via reflexão
        - foi testada a integridade de dados: variantes inexistentes ou quantidades negativas lançam exceção

### Infraestrutura, Segurança e Integrações
- **Regra: Dados sensíveis e integrações externas devem ser protegidos e auditados.**
    - `TokenProviderTest.java` - `generateAndValidateToken`
        - foi testado se o JWT gerado contém os claims de usuário e roles
        - foi testado se tokens expirados são rejeitados pelo sistema
    - `MercadoPagoPaymentDriverTest.java` - `executePixPayment_Success`
        - foi testado se a integração com MP gera o QR Code e o Link de cópia e cola
    - `MercadoPagoPaymentDriverTest.java` - `executeRefund_Success`
        - foi testado se o estorno de um pagamento aprovado é processado via API externa
    - `MarketplaceCoreServiceTest.java` - `testGetAuthorizationUrl_ValidIntegration`
        - foi testado o fluxo de autorização de Marketplaces (Mercado Livre/TikTok)
    - `MarketplaceCoreServiceTest.java` - `testHandleCallback_ValidCode`
        - foi testado se o callback de ativação processa o token de acesso corretamente
    - `AdminProviderConfigIntegrationTest.java` - `upsertConfig_ShouldCreateNewVersion`
        - foi testado se atualizações de credenciais (API Keys) geram novas versões no banco
    - `ApiContractTest.java` - `validateProductListContract`
        - foi testado se o JSON de resposta da API mantém as chaves obrigatórias (id, name, price)

### 🗄️ Persistência e Integridade (DDT Fase 2)
- **Regra: A camada de dados deve garantir a integridade via constraints e validações de unicidade.**
    - `CouponRepositoryTest.java` (100% Linhas)
        - foi testada a unicidade do código do cupom e campos obrigatórios (tipo, valor)
    - `NewsletterSubscriberRepositoryTest.java` (100% Linhas)
        - foi testada a unicidade do e-mail e valores padrão de inscrição
    - `EmailTemplateRepositoryTest.java` (100% Linhas)
        - foi testada a unicidade do slug e a recuperação por tipo de automação ativa
    - `ProductVariantRepositoryTest.java` (100% Linhas)
        - foi testada a unicidade do SKU e a obrigatoriedade do vínculo com produto
        - foi testada a segurança em operações atômicas de incremento/decremento de estoque
    - `SubscriptionPlanRepositoryTest.java` (100% Linhas)
        - foi testada a integridade de nomes e tipos de planos
        - foi testada a filtragem correta de planos ativos para o checkout
    - `JpaUserRepositoryTest.java` (100% Linhas)
        - foi testada a unicidade do e-mail e obrigatoriedade de senha/papel
        - foi testada a contagem correta de usuários por papel e status de verificação

### 📡 Contratos de API (DDT Fase 3)
- **Regra: A comunicação entre Frontend e Backend deve ser imune a quebras de contrato (JSON).**
    - `ProductDtoTest.java` (100% Cobertura de Mapeamento)
        - foi testado o mapeamento de campos customizados como `title` (name), `stock` (stockQuantity) e `category` (categoryId)
    - `OrderDtoTest.java` (100% Cobertura de Mapeamento)
        - foi testado o contrato de criação de pedidos e a resposta detalhada com status e itens
    - `MarketingDtoTest.java` (100% Cobertura de Mapeamento)
        - foi testado o contrato de validação de cupons e a exposição do modelo de domínio `Coupon`
    - `AuthDtoTest.java` (100% Cobertura de Mapeamento)
        - foi testado o contrato de login e registro de usuários, garantindo a integridade dos dados de autenticação

---

---

## 🖥️ Dashboard Admin (Gerenciamento)

### 📊 Cobertura Geral (Dashboard)
- **Linhas:** 20.23% (664 / 3.281)
- **Branches:** 17.83% (429 / 2.405)
- **Funções:** 15.36% (163 / 1.061)
- **Statements:** 20.06% (718 / 3.578)

### Inventário de Arquivos de Teste
- `dashboard-admin/src/App.test.tsx`
- `dashboard-admin/src/components/ui/button.test.tsx`
- `dashboard-admin/src/pages/auth/LoginPage.test.tsx`
- `dashboard-admin/src/pages/orders/OrdersList.test.tsx`
- `dashboard-admin/src/pages/orders/OrderDetail.test.tsx`
- `dashboard-admin/src/pages/products/ProductsPage.test.tsx`
- `dashboard-admin/src/pages/products/ProductForm.test.tsx`
- `dashboard-admin/src/pages/settings/PaymentPage.test.tsx`
- `dashboard-admin/src/pages/settings/ShippingPage.test.tsx`
- `dashboard-admin/src/infrastructure.test.ts`

### Painel de Produtos
- **Regra: O painel deve permitir gestão complexa de variantes e SEO.**
    - `ProductForm.test.tsx` - `shouldSubmitNewProductSuccessfully`
        - foi testado se o envio do formulário chama o serviço de criação com dados válidos, incluindo injeção de título/descrição na raiz
    - `ProductForm.test.tsx` - `shouldHandleAIDescriptionGeneration`
        - foi testado se clicar em "Gerar por IA" preenche o título e descrição a partir de uma imagem
    - `ProductForm.test.tsx` - `shouldUpdateExistingProductSuccessfully`
        - foi testado se o carregamento de um produto existente permite atualizar variantes com sucesso
    - `ProductForm.test.tsx` - `shouldHandleCompleteCRUDWithVariantIndependence`
        - foi testado o fluxo completo: criar variantes, excluir, editar títulos e definir nova variante pai sem perda de dados ou herança indesejada
    - `ProductsPage.test.tsx` - `shouldRenderDataSpecificallyFromSelectedParentVariant`
        - foi testado se a listagem mostra a imagem e título da variante marcada como 'principal'
    - `ProductsPage.test.tsx` - `shouldShowErrorStateWhenParentVariantIdNotFound`
        - foi testado se um ícone de alerta é exibido caso o produto tenha dados de integridade corrompidos

### Pedidos e Configurações
- **Regra: Ações críticas como cancelamentos e troca de chaves de API devem ser confirmadas.**
    - `OrdersList.test.tsx` - `shouldOpenCancelModalAndCancelOrder`
        - foi testado se o modal de justificativa aparece ao clicar em cancelar
        - foi testado se o status do pedido na lista muda para CANCELED após confirmação
    - `PaymentPage.test.tsx` - `shouldOpenMercadoPagoFormAndSaveConfig`
        - foi testado se o formulário específico do Mercado Pago valida credenciais antes de salvar
    - `ShippingPage.test.tsx` - `shouldToggleProviderStatus`
        - foi testado se o switch de "Ativo/Inativo" atualiza o estado do provedor no backend imediatamente

### Acesso e Segurança
- **Regra: O acesso ao painel é restrito a operadores autenticados.**
    - `LoginPage.test.tsx` - `shouldShowErrorMessageOnInvalidCredentials`
        - foi testado se erro 401 exibe a mensagem "Credenciais inválidas"
    - `LoginPage.test.tsx` - `shouldCallLoginAndRedirectedOnSuccess`
        - foi testado se o token recebido é persistido e o usuário enviado para a Home

---

---

## 🛒 Frontend (Loja Virtual)

### 📊 Cobertura Geral (Frontend)
- **Linhas:** 66.58% (1.036 / 1.556)
- **Branches:** 53.23% (699 / 1.313)
- **Funções:** 58.28% (204 / 350)
- **Statements:** 64.35% (1.114 / 1.731)

### Inventário de Arquivos de Teste
#### Unitários e Componentes (Jest/Vitest)
- `frontend/src/App.test.tsx`
- `frontend/src/diagnostic.test.tsx`
- `frontend/src/infrastructure.test.ts`
- `frontend/src/components/profile/ProfileSettings.test.tsx`
- `frontend/src/components/ui/button.test.tsx`
- `frontend/src/components/ProfileDropdown.test.tsx`
- `frontend/src/components/CartDrawer.test.tsx`
- `frontend/src/components/ProductCard.test.tsx`
- `frontend/src/pages/ProductPage.test.tsx`
- `frontend/src/pages/CheckoutPage.test.tsx`
- `frontend/src/pages/SubscriptionCheckoutPage.test.tsx`
- `frontend/src/services/cartService.test.ts`

#### E2E (Playwright)
- `frontend/tests-e2e/checkout.spec.ts`
- `frontend/tests-e2e/login.spec.ts`

### Experiência de Compra (Carrinho e Produto)
- **Regra: A loja deve ser rápida, reativa e manter o carrinho consistente entre dispositivos.**
    - `ProductPage.test.tsx` - `shouldAllowVariantSelection`
        - foi testado se a troca de cor/tamanho atualiza o preço e fotos na tela
    - `ProductCard.test.tsx` - `shouldHandleAddToCartState`
        - foi testado se o botão muda para "Adicionado" e abre o Drawer lateral
    - `CartDrawer.test.tsx` - `shouldCalculateShippingWhenCepProvided`
        - foi testado se a inserção do CEP dispara o cálculo de frete e exibe opções
    - `CartDrawer.test.tsx` - `shouldDisplayCorrectTotalIncludingShipping`
        - foi testado se o valor final soma (Subtotal + Frete Selecionado)
    - `cartService.test.ts` - `shouldSyncWithApiWhenUserIsLoggedIn`
        - foi testado se o carrinho é salvo no LocalStorage para redundância e sincronizado com o Banco

### Checkout e Pagamentos
- **Regra: O pagamento deve suportar múltiplos métodos com validação rigorosa de documentos.**
    - `CheckoutPage.test.tsx` - `shouldProcessManualCheckoutSuccessfully`
        - foi testado se o preenchimento de endereço e dados do cartão cria o pedido
    - `CheckoutPage.test.tsx` - `shouldValidateCpfAndCnpjCorrectly`
        - foi testado se números de documento inválidos bloqueiam o fechamento do pedido
    - `CheckoutPage.test.tsx` - `shouldHandleCouponApplicationSuccessAndError`
        - foi testado se cupons inválidos mostram mensagem de erro sem atualizar o total
    - `SubscriptionCheckoutPage.test.tsx` - `shouldCompleteSubscriptionProcessWithCustomKit`
        - foi testado se a escolha de frequência (Mensal/Quinzenal) aplica descontos específicos

---

## 🛠️ Infraestrutura e Qualidade
- `infrastructure.test.ts` (Dashboard & Frontend)
    - foi testado se o ambiente Jest/Vitest está configurado e pronto para execução
- `diagnostic.test.tsx` (Frontend)
    - foi testado se o sistema de Renderização customizado (Provider Mocking) funciona corretamente