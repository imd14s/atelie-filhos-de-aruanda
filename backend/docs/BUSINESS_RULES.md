# Regras de Negócio do Projeto Backend

Este documento descreve todas as regras de negócio implementadas no sistema backend do Ateliê Filhos de Aruanda.

---

## 1. Autenticação e Autorização

### 1.1 Criação de Contas
- **Criação de usuários CUSTOMER:**
  - Qualquer pessoa pode se registrar livremente como cliente
  - Email deve ser único no sistema
  - Senha mínima de 6 caracteres
  - Email deve ser verificado antes do primeiro login

- **Criação de usuários EMPLOYEE:**
  - Apenas usuários com role ADMIN podem criar funcionários
  - Tentativa de criação por não-admin deve retornar AccessDeniedException

- **Criação de usuários ADMIN:**
  - Apenas ADMIN existente pode criar outro admin
  - Raramente usado - primeiro admin criado manualmente no banco

### 1.2 Login e Autenticação
- **Login tradicional:**
  - Email e senha são obrigatórios
  - Retorna JWT token em caso de sucesso
  - Email deve estar verificado
  - Conta deve estar ativa

- **Login com Google OAuth:**
  - Suportado via Google ID Token
  - Criação automática de usuário se não existir
  - Vinculação de googleId ao usuário existente

- **Validação de acesso por aplicação:**
  - Usuários com role ADMIN podem acessar apenas dashboard
  - Usuários com role CUSTOMER podem acessar apenas store
  - Tentativa de acesso (admin na store, customer no dashboard) retorna 403

### 1.3 Segurança de Tokens
- Token JWT com expiração configurável (padrão 24h)
- Validação de assinatura HMAC
- Não há validação explícita de token reuse no código atual
- Não há blacklist de tokens revoked

### 1.4 Rate Limiting
- Implementado no nível do Controller (não no service)
- Limita tentativas de login para prevenir brute force
- Tempo de bloqueio após múltiplas tentativas falhas

---

## 2. Catálogo de Produtos

### 2.1 Criação de Produto
- **Quem pode criar:**
  - Apenas usuários com role ADMIN podem criar produtos
  - Usuários CUSTOMER e EMPLOYEE não têm permissão

- **Dados obrigatórios:**
  - Nome do produto (obrigatório)
  - SKU deve ser único no sistema
  - Preço deve ser maior que zero
  - Peso deve ser maior que zero

### 2.2 Variantes de Produto
- Cada produto pode ter múltiplas variantes (SKUs)
- **Campos da variante:**
  - SKU (obrigatório, único)
  - Nome da variante
  - Descrição
  - Preço (obrigatório, > 0)
  - Preço original (opcional, para mostrar desconto)
  - Estoque (mínimo 0)
  - Dimensões: peso, altura, largura, comprimento
  - Cor e tamanho (opcionais)
  - Status ativo/inativo

### 2.3 Imagens e Mídia
- **Capa única por variante:**
  - Apenas uma imagem pode ser marked como isCover=true por variante
  - Sistema garante atomicidade via flush manual
  - Múltiplas tentativas de definir capa geram erro de conflito

- **Tipos de mídia suportados:**
  - Imagem (IMAGE)
  - Vídeo (VIDEO)

### 2.4 Controle de Estoque
- Estoque mínimo é 0 (não permite negativo)
- Cada movimentação registra tipo: IN, OUT, ADJUST
- Histórico de movimentações mantém rastreabilidade
- **Race condition:**
  - Não há lock pessimista no decremento de estoque
  - Múltiplas requisições simultâneas podem causar inconsistência

### 2.5 Categorias
- Nome da categoria deve ser único
- Slug deve ser único (URL amigável)
- Categoria pode estar ativa ou inativa
- ⚠️ **IMPLEMENTADO:** Profundidade máxima de **2 níveis** (não 5 como inicialmente documentado)

### 2.6 GTIN/EAN
- Validação de código GTIN/EAN válido
- Geração automática de GTIN quando não fornecido
- Código deve conter apenas dígitos válidos

---

## 3. Carrinho e Checkout

### 3.1 Carrinho
- **Limites:**
  - Máximo 99 itens por SKU
  - Máximo 50 itens totais no carrinho
  - Quantidade mínima por item: 1
  - Quantidade máxima por item: 99

### 3.2 Checkout
- **Validações de segurança:**
  - Preço nunca pode ser negativo
  - Frete não pode ser negativo
  - Validar manipulação de preço no payload

- **Dados do cliente obrigatórios:**
  - Nome do cliente
  - Email válido
  - Endereço de entrega completo

- **Métodos de pagamento suportados:**
  - PIX
  - Cartão de crédito
  - Cartão de débito

### 3.3 Pedidos (Orders)
- **Status do pedido:**
  - Processando, Pago, Enviado, Entregue, Cancelado, etc.

- **Dados salvos no pedido:**
  - Dados do cliente no momento da compra (nome, email, telefone, documento)
  - Preço fixado no momento da compra (unit_price, total_price)
  - Dados do produto (nome, SKU, imagem URL)

---

## 4. Cupons e Descontos

### 4.1 Criação de Cupom
- **Código:**
  - Deve ser único no sistema
  - Não há restrição de formato (letras, números, símbolos)

- **Tipos de desconto:**
  - PERCENTAGE (porcentagem)
  - FIXED (valor fixo)

- **Limites:**
  - ⚠️ **NÃO IMPLEMENTADO:** Desconto máximo de 50%
  - Valor mínimo de compra pode ser definido
  - Limite total de usos pode ser definido
  - Limite de usos por usuário pode ser definido

### 4.2 Validação de Cupom
- **Verificações realizadas:**
  - Cupom existe
  - Cupom está ativo
  - Não está expirado (endDate)
  - Não atingiu limite total de usos
  - Usuário não atingiu limite pessoal de usos
  - Valor mínimo de compra atingido
  - Produtos no carrinho são elegíveis (se aplicável)
  - Requer assinatura ativa (se aplicável)

### 4.3 Cupons de Afiliados
- Criados automaticamente quando um creator é aprovado
- Código segue padrão: AFFILIATE_{CODIGO_CREATOR}
- Desconto máximo de 5%
- **Validação anti auto-compra:**
  - NÃO IMPLEMENTADA - creator pode usar próprio cupom

---

## 5. Assinaturas (Subscriptions)

### 5.1 Planos de Assinatura
- **Frequências suportadas:**
  - WEEKLY (semanal)
  - BIWEEKLY (quinzenal)
  - MONTHLY (mensal)

- **Status da assinatura:**
  - ACTIVE
  - PAUSED
  - CANCELLED
  - EXPIRED

### 5.2 Criação de Assinatura
- **Dados necessários:**
  - Plano selecionado
  - Frequência válida para o plano
  - Endereço de entrega
  - Token do cartão de crédito

- **Validações:**
  - Usuário deve existir
  - Plano deve existir
  - Frequência deve ser válida para o plano

### 5.3 Renovação Automática
- **Processo:**
  - Scheduled job executa diariamente
  - Busca assinaturas ativas com nextBillingAt nos próximos dias
  - Cobra automaticamente via Mercado Pago
  - Atualiza nextBillingAt conforme frequência

- **Tratamento de falhas:**
  - Payment failed: status muda para FAILED
  - Assinatura permanece ACTIVE (não suspende automaticamente)

- **Status do Mercado Pago não tratados:**
  - pending, in_process, cancelled, paused, waiting_payment, authorized, expired

### 5.4 Cancelamento
- **Cancelamento ao fim do período:**
  - Marca flag cancelAtPeriodEnd
  - Assinatura continua ativa até fim do período

- **Cancelamento imediato:**
  - Cancela no Mercado Pago
  - Status muda para CANCELLED
  - Data de cancelamento registrada

---

## 6. Afiliados e Criadores

### 6.1 Status do Afiliado
- **PENDING:** Aguardando aprovação
- **APPROVED:** Aprovado e ativo
- **SUSPENDED:** Suspenso temporariamente

### 6.2 Criação de Cupom
- Apenas afiliados com status APPROVED podem ter cupom
- Apenas um cupom por afiliado
- Desconto deve estar entre 0% e 5%

### 6.3 Comissões
- **Taxa máxima:** 5%
- **Período de espera:** 7 dias após entrega
- **Liberação:** Quinzenal (manual pelo admin)
- **Status de comissão:**
  - Aguardando período de pagamento
  - Aguardando pagamento
  - Paga

### 6.4 Regras de Segurança
- **Validação anti auto-compra:**
  - NÃO IMPLEMENTADA
  - Creator pode usar próprio cupom de desconto

---

## 7. Blog e Conteúdo

### 7.1 Posts
- **Campos obrigatórios:**
  - Título
  - Conteúdo
  - Slug (URL amigável único)

- **Campos opcionais:**
  - Imagem de capa
  - Vídeo em destaque (YouTube/Vimeo)
  - Categoria
  - Produtos relacionados

### 7.2 Categorias do Blog
- Hierarquia de categorias (parent_id)
- Profundidade máxima de 5 níveis
- Nome único
- Slug único

### 7.3 Comentários
- **Status:**
  - PENDING: Aguardando moderação
  - APPROVED: Aprovado e visível
  - REJECTED: Rejeitado

- **Moderação:**
  - Admin pode aprovar ou rejeitar
  - Admin pode responder comentários
  - Resposta oficial fica registrada com repliedAt

- **Validações:**
  - Conteúdo obrigatório
  - Comprimento máximo: 1000 caracteres

---

## 8. Marketing e Comunicação

### 8.1 Newsletter
- Inscrição voluntária
- Email único
- Pode ser habilitado durante cadastro

### 8.2 Carrinho Abandonado
- Configuração de delay (horas) para considerar abandonado
- Automação de email de recuperação

### 8.3 Campanhas de Email
- Segmentação por audiência
- Status: PENDING, SENT, FAILED

---

## 9. Avaliações e Perguntas

### 9.1 Reviews (Avaliações)
- **Campos:**
  - Rating (1-5 estrelas)
  - Comentário (opcional, máximo 300 caracteres)

- **Moderação:**
  - Status: PENDING, APPROVED, REJECTED
  - Apenas avaliações aprovadas são exibidas

### 9.2 Perguntas sobre Produtos
- Usuários podem fazer perguntas
- Admin pode responder
- Resposta fica pública

---

## 10. Segurança e Proteção

### 10.1 Validações de Entrada
- **SQL Injection:** Validado via Hibernate/Spring
- **XSS:** Sanitização de HTML em campos de texto
- **Path Traversal:** Validado em uploads de arquivo
- **HTML Injection:** Remoção de tags perigosas

### 10.2 Controle de Acesso (RBAC)
- **ADMIN:**
  - Acesso completo ao dashboard
  - Pode gerenciar produtos, pedidos, usuários
  - Pode aprovar afiliados

- **EMPLOYEE:**
  - Acesso ao dashboard (limitado)
  - Não pode criar outros funcionários
  - Não pode aprovar afiliados

- **CUSTOMER:**
  - Acesso à store
  - Visualizar produtos, fazer pedidos
  - Não pode acessar dashboard

### 10.3 Webhooks do Mercado Pago
- **Validação de assinatura:**
  - HMAC-SHA256
  - Headers: x-signature, x-request-id

- **Endpoints protegidos:**
  - ✅ /api/webhooks/mercado-pago/subscription
  - ✅ /api/webhooks/mercadopago (payment) - implementado em WebhookController

---

## 11. Infraestrutura e Configurações

### 11.1 Configurações do Sistema
- Chaves de configuração (system_config)
- Versão para controle de cache
- Configurações JSON para dados complexos

### 11.2 Provedores de Pagamento
- Suporte a múltiplos provedores
- Configuração por ambiente (TEST/PROD)
- Credenciais armazenadas com segurança

### 11.3 Provedores de Frete
- Melhor Envio
- Correios
- J3Flex (CEP)

---

## 12. Regras Não Implementadas (Gaps Identificados)

### 12.1 Segurança
- ✅ **Brute Force:** Implementado rate limiting no AuthService (5 tentativas, bloqueia por 15 min)
- ✅ **Credential Stuffing:** Implementado validação contra senhas comprometidas
- ✅ **Race Condition em Estoque:** Implementado lock pessimista em JpaInventoryRepository

### 12.2 Cupons
- ✅ **Desconto máx 50%:** Implementado validação no CouponService.create()

### 12.3 Afiliados
- ✅ **Auto-compra:** Implementado validação no CouponService.validate()

### 12.4 Assinaturas
- ✅ **Status tratados:** Implementado processPaymentStatus() com handling para pending, in_process, authorized, paused, cancelled, expired, waiting_payment

### 12.5 Blog
- ✅ **Notificações:** Implementado envio de email quando comentário é moderado
- ⚠️ **Audit Log:** Pendente implementação

---

## Histórico de Versão

| Versão | Data | Descrição |
|--------|------|-----------|
| 1.0 | 2026-04-16 | Versão inicial baseada na auditoria de testes |

---

*Documento gerado automaticamente a partir da auditoria de testes DDT.*