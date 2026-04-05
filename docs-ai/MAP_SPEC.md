# 📋 MAPA DE ESPECIFICAÇÃO DE TESTES - Ateliê Filhos de Aruanda

## 📖 Introdução

Este documento define a estratégia de testes completa para o sistema E-commerce Ateliê Filhos de Aruanda.
Utiliza o padrão DDT (Data-Driven Testing) com análise de fronteiras, vetores de ataque e matrizes de resiliência.

> ⚠️ **FLUXO TDD - Testes Primeiro**
> Os testes são escritos ANTES da implementação. Os testes IRÃO FALHAR até que a lógica seja implementada:
> 1. Escrever teste conforme especificação → 2. Executar → FALHA (lógica não existe) → 3. Implementar → 4. Executar → PASS → 5. Refatorar

> ⚠️ **REGRA FUNDAMENTAL**: Os testes DDT são a **FONTE DA VERDADE**. Quando um teste falha, a implementação deve ser corrigida para atender ao teste, não o contrário. O MAP_SPEC.md especifica o comportamento esperado do sistema.

### Legenda de Categorias

| Prefixo | Significado | Descrição |
|---------|-------------|-----------|
| [CF] | Caminho Feliz | Teste de sucesso padrão |
| [BC] | Boundary Case | Limites e fronteiras |
| [FE] | Falha de Domínio | Erros de regras de negócio |
| [FI] | Falha de Infraestrutura | Timeout, serviços externos |
| [SI] | Segurança - Injeção | SQL, XSS, Script Injection |
| [SA] | Segurança - Access Control | Broken Auth, IDOR |
| [SD] | Segurança - Data Exposure | Vazamento de dados sensíveis |

### Níveis de Segurança

| Level | Descrição | Impacto |
|-------|-----------|---------|
| CRITICAL | Vulnerabilidade de segurança direta | Exposição de dados, perda المالية |
| HIGH | Falha de autenticação/autorização | Acesso não autorizado |
| MEDIUM | Edge case funcional | Comportamento inesperado |
| LOW | Melhoria de UX | Não bloqueante |

### Estrutura de Cada Teste

```markdown
## <Serviço/Recurso>

### 🕵️ Análise de Fronteiras, Mutações e Ameaças
<descrição da análise DDT>

### 🗺️ Mapa de Cenários
- [CF] <descrição>
- [BC] <descrição>
- [FE] <descrição>
- [SI] <descrição>
- [SA] <descrição>

### 📦 Matriz de Dados (DDT)
| Caso | Entrada | Saída Esperada | Tipo | Security |
|------|---------|----------------|------|----------|

### 🛡️ Verificações de Segurança
<invariantes de segurança>
```

---

## 1. AUTENTICAÇÃO E AUTORIZAÇÃO

### 1.1 AuthService / AuthController

**Camada:** Application Service + API
**Descrição:** Sistema de autenticação JWT e login social

#### 🕵️ Análise de Fronteiras
- Limites: email válido/inválido, senha mínima 6 caracteres, token expirado em 24h
- Mutação: token jwt pode ser manipulado, CSRF em logout
- Ameaças: brute force, credential stuffing, token reuse

#### 🗺️ Mapa de Cenários
- [CF] Login admin com credenciais válidas retorna JWT
- [CF] Login cliente com Google OAuth retorna JWT
- [CF] Login com token refresh válido gera novo access token
- [BC] Login com senha no limite mínimo (6 caracteres) funciona
- [BC] Email sem @ ou domínio inválido deve falhar
- [FE] Login com senha incorreta retorna 401
- [FE] Login com email inexistente retorna 401
- [FE] Usuário inativo não consegue fazer login
- [SI] SQL Injection no campo email
- [SI] XSS no campo senha
- [SA] Cliente tenta acessar rota de admin (403)
- [SA] Admin tenta acessar storefront (403)
- [SD] Senha não deve aparecer em logs de erro
- [FI] Timeout de banco durante autenticação

#### 📦 Matriz de Dados DDT

| ID | Email | Senha | expectedResult | expectedErrorType | securityLevel |
|----|-------|-------|----------------|-------------------|---------------|
| T01 | admin@atelie.com | Admin@123 | 200 + JWT | - | LOW |
| T02 | cliente@email.com | senha123 | 200 + JWT | - | LOW |
| T03 | admin@atelie.com | wrongpass | 401 | INVALID_CREDENTIALS | MEDIUM |
| T04 | notexist@email.com | qualquer | 401 | USER_NOT_FOUND | MEDIUM |
| T05 | admin@atelie.com | "" | 400 | INVALID_INPUT | HIGH |
| T06 | <script>alert(1)</script>@test.com | test123 | 400 | INPUT_SANITIZATION | CRITICAL |
| T07 | qualquer | null | 400 | NULL_INPUT | HIGH |
| T08 | 123 | 123 | 400 | INVALID_FORMAT | MEDIUM |

#### 🛡️ Verificações de Segurança
- Rate limiting: máximo 5 tentativas por minuto
- Password hashing: BCrypt com cost factor 12
- Token JWT: expiração 24h, algoritmo RS256
- Lockout: conta bloqueada após 5 tentativas falhas

---

### 1.2 RoleRulesIntegrationTest

**Camada:** API Integration
**Descrição:** Validação de regras de acesso por papel

#### 🕵️ Análise de Fronteiras
- Limites: diferença entre roles (ADMIN, EMPLOYEE, CUSTOMER)
- Mutação: escalação de privilégios via header manipulation

#### 🗺️ Mapa de Cenários
- [CF] ADMIN acessa dashboard /api/admin/** → 200
- [CF] EMPLOYEE acessa /api/admin/products → 200
- [CF] CUSTOMER acessa /api/storefront/products → 200
- [SA] CUSTOMER tenta /api/admin/users → 403
- [SA] EMPLOYEE tenta DELETE /api/admin/users → 403
- [SA] Token manipulado para ADMIN偽装 → 401
- [FI] DB indisponível retorna 503 com retry header

---

## 2. CATÁLOGO DE PRODUTOS

### 2.1 ProductService / ProductController

**Camada:** Application Service + API
**Descrição:** CRUD de produtos e variantes com upload de mídia

#### 🕵️ Análise de Fronteiras
- Limites: preço > 0, peso > 0, estoque >= 0, SKU único
- Mutação: race condition em estoque, duplicação de SKU
- Ameaças: integer overflow em preço, path traversal em upload

#### 🗺️ Mapa de Cenários

**Criação de Produto:**
- [CF] Produto criado com todas as informações + imagens → 201
- [CF] Produto com 3 variantes, cada uma com preço diferente → 201
- [BC] Produto com preço 0.01 (mínimo) → 201
- [BC] Produto com peso 0.001g (mínimo) → 201
- [FE] Produto sem título → 400
- [FE] Produto sem categoria → 400
- [FE] Produto sem imagens → 400
- [FE] SKU duplicado → 409
- [SI] XSS no título do produto
- [SI] Path traversal em upload de imagem (../../../etc/passwd)
- [SA] Usuário não logado tenta criar → 401

**Edição de Produto:**
- [CF] Editar produto e mover variante para outro pai → 200
- [CF] Adicionar nova foto a variante existente → 200
- [CF] Trocar foto de capa para non-capa → 200
- [FE] Variante sem fotos após edição → 400

**Exclusão:**
- [CF] Variante deletada com sucesso → 204
- [CF] Produto deletado cascade remove variantes → 204
- [SA] Usuário tenta deletar produto de outro → 403
- [FI] Tentativa de delete com FK ativa → 409

**Busca:**
- [CF] Buscar por ID existente → 200 + produto
- [CF] Buscar por título parcial → 200 + lista
- [BC] Título com 1 caractere retorna resultados
- [FE] ID inexistente → 404
- [FE] Título inexistente → 200 + lista vazia

#### 📦 Matriz de Dados DDT - Criação

| ID | título | preco | peso | imagens | expectedResult | expectedErrorType | securityLevel |
|----|---------|-------|------|---------|----------------|-------------------|---------------|
| P01 | "Bolsas Artesanais" | 150.00 | 500 | [img1.jpg] | 201 | - | LOW |
| P02 | "Bolsas" | 0.01 | 0.001 | [img1.jpg] | 201 | - | LOW |
| P03 | "" | 100.00 | 500 | [img1.jpg] | 400 | MISSING_TITLE | HIGH |
| P04 | "Teste" | -10 | 500 | [img1.jpg] | 400 | INVALID_PRICE | CRITICAL |
| P05 | "Teste" | 100.00 | -1 | [img1.jpg] | 400 | INVALID_WEIGHT | CRITICAL |
| P06 | "<script>alert(1)</script>" | 100 | 500 | [img.jpg] | 400 | XSS_DETECTED | CRITICAL |
| P07 | "Teste" | 100.00 | 500 | [] | 400 | NO_IMAGES | MEDIUM |

#### 🛡️ Verificações de Segurança
- Upload: whitelist de extensões (jpg, png, webp), max 10MB
- Sanitization: HTML encode em títulos
- SKU: geração automática se vazio, validação uniqueness
- Estoque: operações atômicas com optimistic locking

---

### 2.2 CategoryController

**Camada:** API
**Descrição:** Gerenciamento de categorias de produtos

#### 🗺️ Mapa de Cenários
- [CF] Criar categoria com nome, descrição, ordem → 201
- [CF] Editar categoria alterando nome → 200
- [CF] Deletar categoria sem produtos → 204
- [FE] Categoria com produtos vinculados → 409
- [BC] Categoria com ordem 0 (primeira) → 200
- [SI] Injeção no nome da categoria

---

### 2.3 ProductVariantDDTTest

**Camada:** Application Service
**Descrição:** Testes específicos de variantes

#### 🗺️ Mapa de Cenários
- [BC] Variante com estoque 0 mostra "esgotado"
- [BC] Estoque máximo é Integer.MAX_VALUE
- [FE] Preço negativo não permitido
- [FE] SKU em branco gera automático
- [SI] SKU com caracteres especiais

---

## 3. CARRINHO E CHECKOUT

### 3.1 CartService / CartController

**Camada:** Application Service + API
**Descrição:** Gerenciamento de carrinho de compras

#### 🕵️ Análise de Fronteiras
- Limites: quantidade máxima por item (99), máximo de itens (50)
- Mutação: additem race condition, session hijacking

#### 🗺️ Mapa de Cenários
- [CF] Adicionar item ao carrinho → 200
- [CF] Atualizar quantidade de item → 200
- [CF] Remover item do carrinho → 200
- [CF] Limpar carrinho completamente → 200
- [BC] Quantidade 99 (máximo) → 200
- [BC] Carrinho com 50 itens (máximo) → 200
- [FE] Produto não existe → 404
- [FE] Estoque insuficiente → 400
- [SA] Carrinho de outro usuário → 403
- [FI] Sincronização falha com timeout → retry

#### 📦 Matriz de Dados DDT

| ID | productId | variantId | qty | expectedResult | expectedErrorType |
|----|-----------|-----------|-----|----------------|-------------------|
| C01 | uuid-1 | var-1 | 2 | 200 | - |
| C02 | uuid-1 | var-1 | 99 | 200 | - |
| C03 | uuid-1 | var-1 | 100 | 400 | MAX_QUANTITY |
| C04 | invalid-uuid | null | 1 | 404 | NOT_FOUND |
| C05 | uuid-1 | var-1 | 0 | 400 | INVALID_QUANTITY |

---

### 3.2 CheckoutService / CheckoutController

**Camada:** Application Service + API
**Descrição:** Processo de finalização de compra

#### 🕵️ Análise de Fronteiras
- Limites: valor mínimo R$ 0.01, valor máximo R$ 999.999,99
- Mutação: double spending, price manipulation, race condition
- Ameaças: integer overflow em centavos, negative price

#### 🗺️ Mapa de Cenários
- [CF] Checkout PIX com dados válidos → 201 + orderId
- [CF] Checkout cartão com parcelas → 201 + orderId
- [CF] Checkout com cupom de desconto válido → 201 com discount
- [BC] Valor R$ 0.01 (mínimo) → 201
- [BC] Valor R$ 999.999,99 (máximo) → 201
- [FE] Carrinho vazio → 400
- [FE] Estoque insuficiente durante checkout → 409
- [FE] Cupom expirado → 400
- [FE] Cupom já utilizado max vezes → 400
- [SI] Manipulation de preço no payload → 400
- [SI] Negative amount injection → 400
- [SA] Usuário não autenticado → 401
- [SA] Tentativa de checkout com cartão de outro → 403
- [FI] Payment provider timeout → 503 retry
- [FI] Banco offline → 503 fallback

#### 📦 Matriz de Dados DDT

| ID | paymentMethod | amount | items | expectedResult | expectedErrorType | securityLevel |
|----|---------------|--------|-------|----------------|-------------------|---------------|
| CH01 | "pix" | 100.00 | [item1] | 201 | - | LOW |
| CH02 | "credit_card" | 250.00 | [item1] | 201 | - | LOW |
| CH03 | "pix" | -50.00 | [item1] | 400 | NEGATIVE_AMOUNT | CRITICAL |
| CH04 | "pix" | 0.00 | [item1] | 400 | INVALID_AMOUNT | HIGH |
| CH05 | "invalid" | 100.00 | [item1] | 400 | INVALID_METHOD | MEDIUM |
| CH06 | "pix" | 100.00 | [] | 400 | EMPTY_CART | MEDIUM |

#### 🛡️ Verificações de Segurança
- Preço: validado contra base de dados, não do payload
- Anti-replay: idempotency key no checkout
- Rate limiting: 10 checkouts/minuto por usuário

---

### 3.3 CheckoutSecurityDDTTest

**Camada:** API Security
**Descrição:** Testes específicos de segurança no checkout

#### 🕵️ Análise de Vetores de Ataque
- SQL Injection: payload no customerName, customerEmail
- XSS: injeção de script no endereço
- IDOR: tentar modificar order de outro usuário
- Broken Auth: usar token expirado
- Data Exposure: dados do cartão no response

#### 🗺️ Mapa de Cenários
- [SI] "'; DROP TABLE orders; --" no nome → 400
- [SI] "<img src=x onerror=alert(1)>" no email → 400
- [SI] "../etc/passwd" no endereço → 400
- [SA] GET /orders/{id-outro-usuário} → 403
- [SA] PUT /orders/{id-outro-usuário}/cancel → 403
- [SD] Credit card no response? → NÃO retorna
- [SD] Full address no log? → sanitizado

---

## 4. PEDIDOS E ENTREGAS

### 4.1 OrderService / OrderController

**Camada:** Application Service + API
**Descrição:** Gestão de pedidos e status

#### 🕵️ Análise de Fronteiras
- Limites: status workflow (PENDING → PAID → SHIPPED → DELIVERED)
- Mutação: race condition em status, double refund

#### 🗺️ Mapa de Cenários
- [CF] Criar pedido com itens válidos → 201
- [CF] Atualizar status PENDING → PAID → 200
- [CF] Cancelar pedido PENDING → 200 + refund
- [BC] Pedido no limite máximo de itens (100) → 201
- [FE] Cancelar pedido já enviado → 400
- [FE] Cancelar pedido já entregue → 400
- [FE] Tentativa de pagamento em pedido já pago → 400
- [SA] Alterar pedido de outro usuário → 403
- [FI] Webhook de entrega falha → retry 3x
- [FI] Serviço de shipping indisponível → fallback

#### 📦 Matriz de Dados DDT

| ID | fromStatus | toStatus | expectedResult | expectedErrorType |
|----|------------|----------|----------------|-------------------|
| O01 | PENDING | PAID | 200 | - |
| O02 | PAID | SHIPPED | 200 | - |
| O03 | SHIPPED | DELIVERED | 200 | - |
| O04 | PENDING | CANCELLED | 200 | - |
| O05 | SHIPPED | CANCELLED | 400 | ALREADY_SHIPPED |
| O06 | DELIVERED | CANCELLED | 400 | ALREADY_DELIVERED |

---

### 4.2 ShippingService

**Camada:** Application Service
**Descrição:** Integração com fornecedores de envio

#### 🗺️ Mapa de Cenários
- [CF] Cotar envio com dados válidos → 200 + quotes
- [BC] CEP com 8 dígitos (formato válido) → 200
- [BC] CEP com 5 dígitos (formato antigo) → 200
- [FE] CEP inexistente → 404
- [FE] CEP fora da área de entrega → 200 + sem opções
- [FI] Melhor Envio API timeout → retry
- [FI] J3Flex offline → fallback para manual

---

## 5. PAGAMENTOS

### 5.1 PaymentService / PaymentController

**Camada:** Application Service + API
**Descrição:** Processamento de pagamentos via Mercado Pago

#### 🕵️ Análise de Fronteiras
- Limites: valor R$ 0.01 - R$ 999.999,99, timeout 30s
- Mutação: double charge, refund parcial

#### 🗺️ Mapa de Cenários
- [CF] Pagamento PIX criado → 201 + qrcode
- [CF] Pagamento cartão aprovado → 201 + status
- [CF] Estorno total de transação → 200
- [CF] Estorno parcial → 200 (se suportado)
- [BC] Valor mínimo R$ 0.01 → 201
- [BC] Valor máximo R$ 999.999,99 → 201
- [FE] Cartão recusado → 400 + código
- [FE] Falha de comunicação → 503
- [FI] MercadoPago API timeout → retry
- [FI] Banco emissor offline → fallback

#### 📦 Matriz de Dados DDT

| ID | method | amount | expectedStatus | expectedErrorType | security |
|----|--------|--------|----------------|-------------------|----------|
| PM01 | "pix" | 50.00 | PENDING | - | LOW |
| PM02 | "credit_card" | 100.00 | APPROVED | - | LOW |
| PM03 | "credit_card" | 100.00 | DECLINED | CARD_DECLINED | MEDIUM |
| PM04 | "pix" | -10.00 | 400 | NEGATIVE_AMOUNT | CRITICAL |

---

## 6. ASSINATURAS

### 6.1 UserSubscriptionService

**Camada:** Application Service
**Descrição:** Gerenciamento de assinaturas recorrentes

#### 🗺️ Mapa de Cenários
- [CF] Criar assinatura com plano válido → 201
- [CF] Criar assinatura com produtos específicos → 201
- [CF] Cancelar assinatura ativa → 200
- [CF] Pausar assinatura → 200
- [CF] Retomar assinatura pausada → 200
- [BC] Renovação no dia do vencimento → 200
- [FE] Plano não existe → 404
- [FE] Usuário já tem assinatura ativa → 409
- [FE] Cartão de crédito expirou → 400
- [FI] Payment gateway falha → retry + notificação

#### 📦 Matriz de Dados DDT

| ID | userId | planId | expectedResult | expectedErrorType |
|----|--------|--------|----------------|-------------------|
| AS01 | user-1 | plan-premium | 201 | - |
| AS02 | user-1 | plan-inexistente | 404 | PLAN_NOT_FOUND |
| AS03 | user-1-ativa | plan-outro | 409 | ALREADY_SUBSCRIBED |

---

### 6.2 SubscriptionPlanServiceTest

**Camada:** Application Service
**Descrição:** CRUD de planos de assinatura

#### 🗺️ Mapa de Cenários
- [CF] Admin cria plano com todos os campos → 201
- [CF] Admin edita preço do plano → 200
- [CF] Admin desativa plano → 200
- [FE] Admin cria plano sem preço → 400
- [FE] Admin cria plano com período inválido → 400
- [SA] Cliente tenta criar plano → 403
- [SA] Admin tenta editar plano de outro admin → 403

---

## 7. MARKETING E COMUNICAÇÃO

### 7.1 CommunicationService / EmailService

**Camada:** Application Service
**Descrição:** Envio de emails transacionais e automações

#### 🕵️ Análise de Fronteiras
- Limites: retry 3x, timeout 10s, queue max 1000

#### 🗺️ Mapa de Cenários
- [CF] Envio de email de verificação → 200
- [CF] Envio de email de pedido confirmado → 200
- [CF] Envio de email de cancelamento → 200
- [CF] Envio de email de reset senha → 200
- [FE] Email inválido → 400
- [FI] Servidor SMTP indisponível → retry + fallback

#### 📦 Matriz de Dados DDT

| ID | automationType | recipient | expectedResult | security |
|----|---------------|------------|----------------|----------|
| E01 | USER_VERIFY | user@test.com | 200 | LOW |
| E02 | ORDER_CONFIRM | user@test.com | 200 | LOW |
| E03 | PASSWORD_RESET | user@test.com | 200 | LOW |
| E04 | USER_VERIFY | <script>@test.com | 400 | CRITICAL |

---

### 7.2 CouponService / CouponController

**Camada:** Application Service + API
**Descrição:** Sistema de cupons de desconto

#### 🕵️ Análise de Fronteiras
- Limites: uso máximo, valor mínimo, validade

#### 🗺️ Mapa de Cenários
- [CF] Criar cupom público → 201
- [CF] Criar cupom privado → 201
- [CF] Criar cupom com valor mínimo → 201
- [CF] Criar cupom com uso máximo → 201
- [CF] Criar cupom específico por produto → 201
- [CF] Criar cupom vinculado a assinatura → 201
- [CF] Aplicar cupom válido → 200 + discount
- [FE] Cupom expirado → 400
- [FE] Cupom limite atingido → 400
- [FE] Cupom não disponível para usuário → 403
- [FE] Valor mínimo não atingido → 400
- [SA] Cliente tenta criar cupom → 403

#### 📦 Matriz de Dados DDT

| ID | code | tipo | usoMax | valMin | expectedResult | expectedErrorType |
|----|------|------|--------|--------|----------------|-------------------|
| CP01 | "DESC10" | PERCENT | 100 | 50.00 | 200 | - |
| CP02 | "DESC50" | FIXED | 1 | 100.00 | 200 | - |
| CP03 | "EXPIRED" | PERCENT | 100 | 0 | 400 | EXPIRED |
| CP04 | "MAXUSE" | PERCENT | 0 | 0 | 400 | MAX_USAGE |

---

### 7.3 NewsletterService

**Camada:** Application Service
**Descrição:** Gerenciamento de newsletter

#### 🗺️ Mapa de Cenários
- [CF] Usuário assina newsletter → 201
- [CF] Admin envia campanha → 200
- [CF] Usuário desinscreve → 200
- [FE] Email já cadastrado → 409
- [FE] Email inválido → 400

---

## 8. BLOG E CONTEÚDO

### 8.1 BlogService

**Camada:** Application Service
**Descrição:** Gerenciamento de posts e comentários

#### 🕵️ Análise de Fronteiras
- Limites: comentário máximo 2000 chars

#### 🗺️ Mapa de Cenários
- [CF] Criar post completo → 201
- [CF] Criar comentário → 201
- [CF] Responder comentário → 201
- [BC] Comentário com 2000 chars → 201
- [BC] Comentário com 1 char → 201
- [FE] Post não existe → 404
- [FE] Comentário > 2000 chars → 400
- [SA] Usuário deleta comentário de outro → 403

---

### 8.2 BlogCategoryFlowDDTTest

**Camada:** Application Service
**Descrição:** Fluxo de categorias do blog

#### 🗺️ Mapa de Cenários
- [CF] Criar categoria pai → 201
- [CF] Criar subcategoria → 201
- [BC] Categoria com 5 níveis de profundidade → 201
- [FE] Categoria cíclica (pai → filho → pai) → 400

---

## 9. AVALIAÇÕES E REVIEWS

### 9.1 ReviewService

**Camada:** Application Service
**Descrição:** Sistema de avaliações de produtos

#### 🗺️ Mapa de Cenários
- [CF] Criar avaliação com foto → 201
- [CF] Criar avaliação com vídeo → 201
- [CF] Criar avaliação 1-5 estrelas → 201
- [BC] Avaliação com nota 1 (mínimo) → 201
- [BC] Avaliação com nota 5 (máximo) → 201
- [FE] Avaliação duplicada → 409
- [FE] Usuário não comprou → 403
- [FE] Produto não existe → 404
- [SI] XSS no comentário → sanitizado
- [FI] Upload de mídia falha → retry

---

## 10. INVENTÁRIO

### 10.1 InventoryService

**Camada:** Application Service
**Descrição:** Controle de estoque

#### 🕵️ Análise de Fronteiras
- Limites: estoque mínimo 0, máximo Integer.MAX_VALUE

#### 🗺️ Mapa de Cenários
- [CF] Adicionar movimento de entrada → 200
- [CF] Adicionar movimento de saída → 200
- [CF] Baixa por venda → 200
- [BC] Estoque em 0 → "esgotado"
- [BC] Estoque negativo não permitido → 400
- [FE] Produto não existe → 404
- [FE] Saída maior que disponível → 400

---

### 10.2 ProductInventoryDDTTest

**Camada:** Application Service
**Descrição:** Testes DDT de inventário

#### 📦 Matriz de Dados DDT

| ID | operacao | qty | estoqueAtual | expectedResult | expectedErrorType |
|----|----------|-----|--------------|----------------|-------------------|
| INV01 | INPUT | 10 | 0 | 10 | - |
| INV02 | OUTPUT | 5 | 10 | 5 | - |
| INV03 | OUTPUT | 15 | 10 | 400 | INSUFFICIENT_STOCK |
| INV04 | INPUT | -5 | 10 | 400 | NEGATIVE_INPUT |

---

## 11. CONFIGURAÇÕES E ADMINISTRAÇÃO

### 11.1 AiConfigService / AiContentService

**Camada:** Application Service
**Descrição:** Integração com IA (Gemini)

#### 🗺️ Mapa de Cenários
- [CF] Gerar descrição IA → 200 + texto
- [CF] Gerar tags automáticas → 200 + tags
- [CF] Moderar review → 200 + aprovação
- [BC] Imagem com tamanho máximo 5MB → 200
- [FE] API key inválida → 401
- [FI] Gemini API timeout → fallback

---

### 11.2 DynamicConfigService

**Camada:** Application Service
**Descrição:** Configurações dinâmicas

#### 🗺️ Mapa de Cenários
- [CF] Ler configuração existente → 200
- [CF] Criar nova configuração → 201
- [BC] Chave com caracteres especiais → 200
- [FE] Chave duplicada → 409

---

### 11.3 AdminSecurityDDTTest

**Camada:** API Security
**Descrição:** Testes de segurança administrativos

#### 🕵️ Análise de Vetores de Ataque
- CSRF: proteção em endpoints admin
- IDOR: acesso a dados de outros tenants
- Privilege Escalation:EMPLOYEE tenta ADMIN

#### 🗺️ Mapa de Cenários
- [SA] EMPLOYEE acessa DELETE /admin/users → 403
- [SA] Usuário comum acessa /admin/** → 403
- [SA] Token_admin伪造 → 401
- [SI] XSS em campo admin → sanitizado
- [FI] DB indisponível → 503

---

## 12. ANALYTICS

### 12.1 AnalyticsService

**Camada:** Application Service
**Descrição:** Relatórios e métricas

#### 🗺️ Mapa de Cenários
- [CF] Relatório de vendas por período → 200
- [CF] Métricas de conversão → 200
- [BC] Período de 1 dia → 200
- [BC] Período de 1 ano → 200
- [FE] Data final < Data inicial → 400

---

## 13. INTEGRAÇÕES EXTERNAS

### 13.1 WebhookIntegrationTest

**Camada:** Infrastructure
**Descrição:** Recebimento de webhooks

#### 🕵️ Análise de Vetores de Ataque
- Replay attack: validação de nonce
- Signature forgery: HMAC validation

#### 🗺️ Mapa de Cenários
- [CF] Webhook payment confirmed → atualiza pedido
- [CF] Webhook shipping updated → atualiza status
- [SI] Webhook sem assinatura → 401
- [SI] Assinatura inválida → 401
- [FI] Processamento falha → ack negativo

---

## 14. ARQUITETURA

### 14.1 CleanArchitectureTest

**Camada:** Architecture
**Descrição:** Validação de Clean Architecture

#### 🗺️ Mapa de Cenários
- [CF] API não depende de Infrastructure → OK
- [CF] Application não depende de API → OK
- [CF] Domain não tem dependências externas → OK
- [FE] Dependency violations → FALHA

---

## 📊 Resumo de Cobertura

| Módulo | Total Testes | DDT | Segurança | Infraestrutura |
|--------|-------------|-----|-----------|-----------------|
| Autenticação | 15 | ✅ | ✅ | ✅ |
| Produtos | 20 | ✅ | ✅ | ✅ |
| Checkout | 18 | ✅ | ✅ | ✅ |
| Pedidos | 12 | ✅ | ✅ | ✅ |
| Pagamentos | 10 | ✅ | ✅ | ✅ |
| Assinaturas | 8 | ✅ | - | ✅ |
| Marketing | 12 | ✅ | - | ✅ |
| Blog | 6 | ✅ | - | - |
| Reviews | 7 | ✅ | ✅ | ✅ |
| Inventário | 8 | ✅ | - | ✅ |
| Admin | 10 | ✅ | ✅ | ✅ |
| Analytics | 5 | ✅ | - | - |
| Webhooks | 6 | ✅ | ✅ | ✅ |
| Arquitetura | 1 | - | - | - |

---

*Este documento será atualizado conforme a evolução dos testes. Última atualização: 2026-04-04*