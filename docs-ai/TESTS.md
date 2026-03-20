# 🧪 Catálogo Microscópico de Testes - Ateliê Filhos de Aruanda

Este documento cataloga exaustivamente todos os testes do projeto, detalhando as regras de negócio, arquivos, métodos e validações individuais.

---

## 📜 Regras de Testes

- **Garantia de Qualidade:** Não fazemos testes manuais; garantimos o funcionamento exclusivamente através de testes de integração e funcionalidade automatizados.
- **Isolamento:** Testes de domínio devem ser puros; testes de integração de infraestrutura devem usar Testcontainers.
- **Data-Driven (DDT):** Utilizar matrizes de dados fortemente tipadas para cobrir múltiplos cenários (Caminhos Felizes, Edge Cases e Falhas).

---

## 🏛️ Backend (API)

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

### Infraestrutura, Segurança e Integrações
- **Regra: Dados sensíveis e integrações externas devem ser protegidos e auditados.**
    - `TokenProviderTest.java` - `generateAndValidateToken`
        - foi testado se o JWT gerado contém os claims de usuário e roles
        - foi testado se tokens expirados são rejeitados pelo sistema
    - `MercadoPagoPaymentDriverTest.java` - `executePixPayment_Success`
        - foi testado se a integração com MP gera o QR Code e o Link de cópia e cola
    - `MercadoPagoPaymentDriverTest.java` - `executeRefund_Success`
        - foi testado se o estorno de um pagamento aprovado é processado via API externa
    - `MercadoPagoCustomerClientTest.java` - `getOrCreateCustomerId`
        - foi testado se o sistema vincula o usuário local a um ID de cliente no Mercado Pago
    - `AdminProviderConfigIntegrationTest.java` - `upsertConfig_ShouldCreateNewVersion`
        - foi testado se atualizações de credenciais (API Keys) geram novas versões no banco
    - `ApiContractTest.java` - `validateProductListContract`
        - foi testado se o JSON de resposta da API mantém as chaves obrigatórias (id, name, price)

---

## 🖥️ Dashboard Admin (Gerenciamento)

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

## 🛒 Frontend (Loja Virtual)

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