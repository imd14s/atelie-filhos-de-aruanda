# 📧 Marketing & Email - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Marketing & Email** abrange todas as funcionalidades de comunicação com clientes: newsletter, campanhas de email, automação de carrinho abandonado, templates e assinaturas de email, cupons promocionais, favoritos e histórico de navegação. Implementa arquitetura assíncrona com fila de emails e retries automáticos.

### Problemas Resolvidos

- Comunicação manual e sem escala com clientes
- Sem automação de recuperação de carrinhos abandonados
- Dificuldade em criar e gerenciar campanhas de email
- Templates de email não padronizados
- Sem métricas de marketing consolidadas
- Gestão descentralizada de cupons

### Objetivos

1. Gerenciar templates e assinaturas de email
2. Criar e enviar campanhas de email com agendamento
3. Recuperar carrinhos abandonados automaticamente
4. Gerenciar newsletter com verificação dupla (double opt-in)
5. CRUD de cupons promocionais
6. Gestão de favoritos e histórico de navegação
7. Métricas de marketing

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant D as Dashboard Admin
    participant B as Backend API
    participant EQ as Email Queue
    participant SM as SMTP / Email Service
    participant DB as Banco de Dados

    Note over S, B: Fluxo 1: Newsletter
    S->>B: POST /api/newsletter/subscriptions
    B->>DB: Cria assinante (unverified)
    B->>EQ: Email de verificação
    S->>B: POST /api/newsletter/verifications
    B->>DB: Marca como verified

    Note over D, B: Fluxo 2: Campanhas
    D->>B: POST /api/marketing/campaigns
    B->>DB: Salva campanha
    D->>B: PATCH /api/marketing/campaigns/{id} (START)
    B->>EQ: Enfileira emails da campanha

    Note over EQ, SM: Fluxo 3: Envio
    EQ->>SM: Envia email
    SM-->>EQ: Sucesso/Falha
    EQ->>DB: Atualiza status (SENT/FAILED)

    Note over S, B: Fluxo 4: Carrinho Abandonado
    S->>B: POST /api/cart (abandona)
    B->>B: AbandonedCartScheduler verifica
    B->>EQ: Email de recuperação

    Note over D, B: Fluxo 5: Cupons
    D->>B: POST /api/admin/marketing/coupons
    B->>DB: Cria cupom promocional
    S->>B: POST /api/catalog/coupons/validations
    B-->>S: Cupom válido/inválido
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | EmailTemplateService, EmailCampaignService, AbandonedCartService, NewsletterService, CouponService, FavoritesService |
| **store (frontend)** | Newsletter form, favoritos, validação de cupom |
| **dashboard (admin)** | Campanhas, templates, assinaturas, cupons, configurações |

## APIs REST

### Email Templates (`/api/marketing/email-templates`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/email-templates` | Listar templates |
| POST | `/api/marketing/email-templates` | Criar template |
| PUT | `/api/marketing/email-templates/{id}` | Atualizar template |
| DELETE | `/api/marketing/email-templates/{id}` | Remover template |
| GET | `/api/marketing/email-templates/{id}/preview` | Preview completo com layout visual |
| GET | `/api/marketing/email-templates/default-html/{type}` | HTML padrão para criação de template |

### Email Signatures (`/api/marketing/signatures`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/signatures` | Listar assinaturas |
| POST | `/api/marketing/signatures` | Criar assinatura |
| PUT | `/api/marketing/signatures/{id}` | Atualizar assinatura |
| DELETE | `/api/marketing/signatures/{id}` | Remover assinatura |

### Email Campaigns (`/api/marketing/campaigns`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/campaigns` | Listar campanhas |
| POST | `/api/marketing/campaigns` | Criar campanha |
| PATCH | `/api/marketing/campaigns/{id}` | Atualizar campanha (START/CANCEL) |
| PUT | `/api/marketing/campaigns/{id}` | Atualizar dados da campanha |
| DELETE | `/api/marketing/campaigns/{id}` | Remover campanha |

### Email Queue (`/api/marketing/email-queue`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/email-queue` | Listar fila de emails |
| POST | `/api/marketing/email-queue` | Adicionar email à fila |
| DELETE | `/api/marketing/email-queue/{id}` | Remover email da fila |

### Email Settings (`/api/marketing/email-settings`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/email-settings` | Ver configurações de email |
| POST | `/api/marketing/email-settings` | Salvar configurações |

### Abandoned Carts (`/api/marketing/abandoned-carts`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/abandoned-carts` | Listar carrinhos abandonados |
| PUT | `/api/marketing/abandoned-carts` | Atualizar configuração |

### Newsletter Subscriptions (`/api/newsletter/subscriptions`)

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/newsletter/subscriptions` | Inscrever na newsletter | Authenticated |
| DELETE | `/api/newsletter/subscriptions` | Cancelar inscrição (auth) | Authenticated |
| GET | `/api/newsletter/subscriptions/status` | Status da inscrição | Authenticated |

### Newsletter Management

| Método | Endpoint | Descrição | Acesso |
|--------|----------|-----------|--------|
| POST | `/api/newsletter/verifications` | Verificar token de confirmação | Público |
| POST | `/api/newsletter/unsubscriptions` | Cancelar inscrição (token) | Público |
| GET | `/api/newsletter/subscribers` | Listar assinantes | ADMIN |
| DELETE | `/api/newsletter/subscribers/{entityId}` | Remover assinante | ADMIN |

### Marketing Coupons (`/api/admin/marketing/coupons`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/marketing/coupons` | Listar cupons |
| POST | `/api/admin/marketing/coupons` | Criar cupom |
| PUT | `/api/admin/marketing/coupons/{id}` | Atualizar cupom |
| PATCH | `/api/admin/marketing/coupons/{id}` | Atualizar parcial |
| DELETE | `/api/admin/marketing/coupons/{id}` | Remover cupom |

### Favorites (`/api/favorites`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/favorites` | Listar favoritos do usuário |
| POST | `/api/favorites` | Adicionar favorito |
| DELETE | `/api/favorites/{productId}` | Remover favorito |
| GET | `/api/favorites/ranking` | Ranking de produtos favoritados (público) |

### Product Questions (`/api/questions`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/questions` | Listar perguntas do usuário |
| POST | `/api/questions` | Fazer pergunta |
| GET | `/api/questions/product/{productId}` | Listar perguntas de um produto (público) |

### History (`/api/history`) - Authenticated

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/history/my` | Histórico do usuário |
| POST | `/api/history` | Registrar visualização |
| DELETE | `/api/history/my` | Limpar histórico |

### Marketing Metrics (`/api/marketing/metrics`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/metrics` | Métricas de marketing |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `EmailTemplateService` | CRUD de templates de email |
| `EmailSignatureService` | CRUD de assinaturas de email |
| `EmailCampaignService` | Criação e envio de campanhas |
| `EmailQueueService` | Gestão da fila de emails |
| `EmailConfigService` | Configuração SMTP/API |
| `EmailTemplateRenderer` | Geração de HTML do card com identidade visual |
| `NewsletterService` | Gestão de assinantes |
| `AbandonedCartService` | Configuração e recuperação de carrinhos |
| `AbandonedCartScheduler` | Job agendado de verificação |
| `MarketingCouponService` | CRUD de cupons promocionais |
| `ProductFavoriteService` | Gestão de favoritos |
| `ProductQuestionService` | Gestão de perguntas |
| `ProductViewHistoryService` | Histórico de visualizações |
| `MarketingMetricsService` | Métricas de marketing |

## Regras de Negócio

### 1. Newsletter

- Assinatura requer autenticação
- Token de verificação enviado por email (double opt-in)
- Cancelamento via link com token ou via API autenticada
- Soft delete (subscribed = false)

### 2. Fila de Emails

- Arquitetura push-based (eventos disparam emails)
- Falhas agendam retries via TaskScheduler
- Startup sweep recupera emails pendentes
- Status: PENDING, SENT, FAILED

### 3. Carrinho Abandonado

- Carrinho considerado abandonado após X horas (configurável)
- Email de recuperação enviado automaticamente
- Suporta múltiplos disparos com intervalos diferentes

### 4. Campanhas

- Status: DRAFT, SCHEDULED, SENDING, SENT, CANCELLED
- Templates HTML com variáveis de contexto
- Agendamento de envio
- Métricas de delivery

### 5. Cupons Promocionais

- Tipos: PERCENTAGE, FIXED_AMOUNT
- Validade configurável (data início/fim)
- Limite de uso (maxUses)
- Valor mínimo de pedido (minOrderValue)

### 6. Favoritos

- Lista pessoal por usuário
- Ranking público de produtos mais favoritados

### 7. Identidade Visual dos Emails

| Elemento | Valor |
|----------|-------|
| Fundo externo | `#F7F7F4` |
| Header/Footer | `#0f2A44` |
| Acento/CTAs | `#C9A24D` |
| Fonte headings | `DM Serif Display` |
| Fonte corpo | `Inter` |
| Largura do card | 600px max |

#### Estrutura do Layout

O HTML gerado por `EmailTemplateRenderer.renderLayout()` segue esta estrutura:

```
<html>
  <head>
    <meta charset="utf-8">
    <meta name="viewport" content="width=device-width, initial-scale=1">
    <meta name="x-apple-disable-message-reformatting">
    <!-- Google Fonts: Inter + DM Serif Display -->
    <style> /* EMAIL_STYLE_BLOCK */ </style>
  </head>
  <body>
    <!-- Preheader oculto (texto de preview no inbox) -->
    <!-- Logo + Header (email-logo) -->
    <!-- Corpo do email (email-body) — conteúdo injetado -->
    <!-- Suporte + Footer (email-footer) -->
  </body>
</html>
```

**Classes CSS disponíveis no `EMAIL_STYLE_BLOCK`:**

| Classe | Propósito |
|--------|-----------|
| `.email-container` | Wrapper centralizado (600px max, fundo branco) |
| `.email-heading` | Títulos principais (DM Serif Display, `#0f2A44`) |
| `.email-logo` | Header com logo + bg `#0f2A44` |
| `.email-body` | Área de conteúdo com padding 24px |
| `.email-footer` | Footer com fundo `#0f2A44`, texto branco |
| `.email-button` | CTAs com bg `#C9A24D`, hover escuro |
| `.discount-badge` | Badge de desconto (bg `#E74C3C`, branco, negrito) |
| `.old-price` | Preço tachado (cinza, line-through) |
| `.tracking-note` | Nota de rastreio (itálico, cinza, margem 16px) |
| `.warning-box` | Caixa de aviso sem emoji (borda amarela, bg suave) |

O layout é responsivo com `@media (max-width: 600px)` — padding reduzido, fonte adaptada, botões full-width em mobile. Google Fonts (Inter, DM Serif Display) carregadas via `@import` no bloco de estilo.

### 8. Templates com Produtos (Order Items)

Os templates de e-mail de pedido incluem **cards de produto** no formato do
`OrderDetailPage` da loja: imagem quadrada, nome, cor/tamanho, quantidade e valor.
Itens são listados verticalmente com divisor entre eles.

**Placeholder:** `{{{order_items}}}` — substituído com HTML pré-renderizado dos
itens. Funciona tanto em templates salvos no banco quanto no fallback inline.

**Visual do card (padrão OrderDetailPage):**
- Container de imagem: 64×64px, `border: 1px solid #eeeeee`, `border-radius: 4px`, `padding: 4px`
- Imagem: `max-width: 56px; max-height: 56px; display: block; object-fit: contain`
- Nome: Lato 14px, `font-weight: 600`, cor `#333333`
- Detalhes (cor/tamanho): Lato 12px, cor `#888888`, separador ` / `
- Quantidade: Lato 12px, cor `#888888`
- Preço (subtotal): Lato 14px, `font-weight: 700`, cor `#333333`, alinhado à direita
- Divisor entre itens: `1px solid #f0f0f0`
- Layout: lista vertical (stack), não grid
- Padding do item: `16px 20px`

**Card de único produto (PRICE_DROP):**
- Badge `– XX% OFF` topo-esquerda (bg `#E74C3C`, branco, negrito 12px, pill `border-radius: 4px`)
- Imagem 80×80px (container 80×80, padding 4px, border-radius 4px)
- Nome do produto abaixo do badge
- Preço antigo tachado (`#888888`, `text-decoration: line-through`)
- Preço novo em destaque (dourado `#C9A24D`, 18px, bold)
- CTA "Aproveite Agora" abaixo do card

**Card minimalista (staff — reviews, etc.):**
- Imagem 48×48px quadrada com border `#eeeeee`
- Nome em bold 14px
- SKU em `font-family: monospace`, 11px, `#888888`

**Métodos no `EmailTemplateRenderer`:**

| Método | Público-alvo | Conteúdo |
|--------|-------------|----------|
| `buildCustomerItemsHtml(List<OrderItem>)` | Cliente | Lista vertical de itens com imagem 64×64, nome, cor/size, Qtd, subtotal |
| `buildStaffItemsTable(List<OrderItem>)` | Staff | Tabela técnica com Produto, SKU, ID, Qtd, Unitário, Subtotal |
| `buildPriceDropCard()` (privado) | Cliente | Card de único produto com badge de desconto, imagem 80×80, preços |
| `buildStaffProductCard()` (privado) | Staff | Card minimalista com imagem 48×48, nome e SKU inline |

**E-mails atualizados (customer):**
- `ORDER_CONFIRM` — greeting + msg + **lista produtos** + resumo pedido
- `ORDER_PAYMENT_CONFIRMED` — greeting + msg + **lista produtos** + resumo pedido
- `ORDER_OUT_FOR_DELIVERY` — greeting + msg + **lista produtos** + tracking
- `ORDER_SHIPPED` — greeting + msg + **lista produtos** + tracking
- `ORDER_DELIVERED` — greeting + msg + **lista produtos**
- `ORDER_CANCELLED` — greeting + msg + **lista produtos** + motivo
- `PRODUCT_PRICE_DROP` — greeting + **card único com badge** + CTA (NOVO)

**E-mails atualizados (staff):**
- `STAFF_ORDER_PLACED` — info pedido + **tabela técnica items** (SKU, ID, Qtd)
- `STAFF_ORDER_CANCELLED` — info pedido + **tabela técnica items** + motivo
- `STAFF_PRODUCT_REVIEW` — info + **card minimalista** (imagem + SKU) + rating/comentário (NOVO)

**Nota:** Product ID só é exibido em e-mails de staff (tabela técnica). O cliente vê apenas
código de rastreio, nunca IDs internos.

## Frontend Components

### Store (Frontend)

- **NewsletterForm**: Formulário de inscrição
- **FavoritesPage**: Lista de favoritos do usuário
- **ProductQuestions**: Seção de perguntas na página do produto
- **HistoryPage**: Histórico de navegação
- **marketingService**: subscribeNewsletter, unsubscribeNewsletter, validateCoupon, getAvailableCoupons

### Dashboard Admin

- **EmailMarketingHub** (`/marketing/email`): Página principal com abas:
  - **Templates**: CRUD de templates + preview visual com brand card
  - **Assinaturas**: CRUD de assinaturas (nome, logo, contato)
  - **Campanhas**: Criação e disparo de campanhas
  - **Automações**: Associação de triggers de automação a templates
- **EmailQueuePage**: Visualização e gestão da fila
- **AbandonedCartPage**: Configuração de carrinho abandonado
- **CouponsPage**: CRUD de cupons promocionais
- **SubscribersPage**: Lista de assinantes da newsletter

> **Nota:** `EmailTemplatesPage.tsx` foi removida (era código órfão). A página ativa de templates é o `EmailMarketingHub.tsx` sob a rota `/marketing/email`.

### 9. Placeholders por Tipo de Automação

**Placeholders globais** (disponíveis em TODOS os tipos):
- `{{{customer_name}}}` — nome do cliente
- `{{{unsubscribe_url}}}` — link de descadastro com token HMAC
- `{{{preheader_text}}}` — texto oculto para preview no inbox (extraído automaticamente do body HTML)

**Por tipo de automação:**

| Tipo | Placeholders adicionais |
|------|------------------------|
| `ORDER_CONFIRM` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{total_amount}}}`, `{{{tracking_url}}}` (via `hasTracking`) |
| `ORDER_PAYMENT_CONFIRMED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{total_amount}}}` |
| `ORDER_OUT_FOR_DELIVERY` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{tracking_url}}}` |
| `ORDER_SHIPPED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{tracking_url}}}` |
| `ORDER_DELIVERED` | `{{{order_id}}}`, `{{{order_items}}}` |
| `ORDER_CANCELLED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{reason}}}` |
| `PRODUCT_PRICE_DROP` | `{{{product_name}}}`, `{{{product_url}}}`, `{{{old_price}}}`, `{{{new_price}}}`, `{{{discount_percentage}}}` |
| `STAFF_ORDER_PLACED` | `{{{order_id}}}`, `{{{customer_name}}}`, `{{{total_amount}}}`, `{{{order_items}}}` |
| `STAFF_ORDER_CANCELLED` | `{{{order_id}}}`, `{{{customer_name}}}`, `{{{order_items}}}`, `{{{reason}}}` |

O placeholder `{{{order_items}}}` deve conter HTML pré-renderizado — para clientes
gerado por `EmailTemplateRenderer.buildCustomerItemsHtml()`, para staff por
`EmailTemplateRenderer.buildStaffItemsTable()`.

### 10. Sistema de Unsubscribe

O sistema implementa descadastro via **HMAC-SHA256** com validade de 365 dias:

| Componente | Detalhe |
|------------|---------|
| **Algoritmo** | HMAC-SHA256 |
| **Payload do token** | `customerEmail + "::" + expirationTimestamp` |
| **Validade** | 365 dias a partir da geração |
| **Comparação** | Constant-time (`constantTimeEquals`) para evitar timing attack |
| **Header List-Unsubscribe** | `<{unsubscribe_url}>` |
| **Header List-Unsubscribe-Post** | `List-Unsubscribe=One-Click` |

**Fluxo de descadastro:**
1. `EmailService` gera token via `UnsubscribeTokenUtil.generateToken(email, secret)` ao renderizar cada email
2. Insere nos headers `List-Unsubscribe` e `List-Unsubscribe-Post`
3. Insere `{{{unsubscribe_url}}}` no contexto do template
4. Ao receber requisição de descadastro, valida token com `UnsubscribeTokenUtil.validateToken(token, secret)`
5. Se expirado ou inválido, retorna erro 400

**Secret:** armazenado no `DynamicConfigService` sob a chave `app.email.unsubscribe-secret`. Gerado automaticamente se ausente.

### 11. Preheader (Preview Text)

**Regra:** O `renderLayout()` extrai o `preheaderText` do primeiro parâmetro (body HTML) automaticamente:
1. Se o body contiver um `<span id="preheader"`, usa o texto dele (limitado a 140 chars, sem tags HTML)
2. Caso contrário, usa o texto puro do body (limitado a 140 chars)
3. Se vazio, usa fallback vazio string

Implementado como overload `renderLayout(body, bgColor, signature, dynamicConfig, preheaderText)` — o 6º parâmetro `preheaderText` injeta o hidden span duplicado com `mso-hide: all; display: none;`.

### 12. Footer com Suporte

Todo email renderizado por `renderLayout()` inclui automaticamente a seção de suporte:

```
Email não encontrou o que procurava?
Entre em contato conosco → contato@ateliefilhosdearuanda.com.br

Ateliê Filhos de Aruanda — Todos os direitos reservados.
```

Implementado por `buildSupportSection()` no `EmailTemplateRenderer`. Sempre visível, sem condicionais.

### 13. Price Drop Template

O template `PRODUCT_PRICE_DROP` (`priceDropBody`) exibe:
- Nome do produto + badge `{{{discount_percentage}}}% OFF` (fundo vermelho `#E74C3C`, branco, negrito)
- Preço antigo tachado (`{{{old_price}}}` com classe `.old-price`)
- Preço novo destacado (`{{{new_price}}}` com classe `.new-price`, cor `#27AE60`)
- Botão "Ver Produto" com link `{{{product_url}}}`

## Security Considerations

- Endpoints de administração de marketing protegidos por role ADMIN/EMPLOYEE
- Newsletter unsubscribe público via token (proteção contra remoção em massa)
- Email settings GET é público (para configuração do frontend), POST é autenticado
- Rate limiting em endpoints de newsletter e contato

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `SMTP_HOST` | Servidor SMTP | Sim |
| `SMTP_PORT` | Porta SMTP | Sim |
| `SMTP_USERNAME` | Usuário SMTP | Sim |
| `SMTP_PASSWORD` | Senha SMTP | Sim |
| `ABANDONED_CART_HOURS` | Horas para considerar abandono | Não |
| `EMAIL_RETRY_ATTEMPTS` | Tentativas de retry | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📧 Marketing & Email
- **Arquivo:** `docs/spec/marketing-email.md`
- **Domínio:** Marketing
- **Descrição:** Newsletter, campanhas de email, templates, assinaturas, carrinho abandonado, cupons, favoritos e métricas
```
