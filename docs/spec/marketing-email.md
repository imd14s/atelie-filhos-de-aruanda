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

Modelos e campanhas têm o campo opcional `preheader` (texto de prévia, máx. 150 caracteres, aceita
variáveis); `null`/vazio = texto automático. No PUT o valor enviado substitui o salvo (enviar `null` apaga).
| GET | `/api/marketing/email-templates/{id}/preview` | (legado) Preview da versão **salva**; substitui só os query params enviados, sem dados simulados |
| GET | `/api/marketing/email-templates/default-html/{type}` | HTML padrão para criação de template |
| POST | `/api/marketing/email-templates/preview-draft` | (legado) Preview de rascunho **sem** substituição de placeholders + signature opcional |

### Prévia fiel e envio de teste (`/api/marketing/email-preview`) - ADMIN/EMPLOYEE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/scenarios/{type}` | Cenários de dados simulados do tipo (`[{id, label}]`) |
| POST | `/render` | Renderiza o template **em edição** (`{automationType, subject, content, signatureId, scenarioId, preheader?}`) com o cenário → `{subject, html, preheader, unfilledPlaceholders, sizeBytes}` |
| POST | `/send-test` | Mesmo corpo; envia **somente para o e-mail do usuário logado** com assunto `[TESTE] …` → `{recipient, subject}`. Bloqueio de 30s por usuário (422) |

O painel usa apenas estes endpoints (`EmailPreviewPanel`); os de prévia legados ficam por compatibilidade.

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
| `EmailRenderPipeline` | **Caminho único** de montagem do e-mail final (substituição, assinatura/logo, descadastro com token, preheader, layout). Usado pelo envio real (`EmailService.sendEmail`) e pela prévia |
| `BrandIdentityService` (company) | Identidade da loja usada no layout, assinatura, rodapé e textos padrão: nome, e-mail de contato, site, logo, WhatsApp e redes de **Configurações › Empresa**, com os padrões atuais quando vazio (ver `company-profile.md`) |
| `EmailSampleScenarioCatalog` | Cenários de dados simulados por tipo de automação (produtos ativos reais nos itens de pedido) |
| `EmailPreviewService` | Prévia fiel e envio de teste ao próprio admin (bloqueio de 30s). Recebe `EmailPreviewDraft`; o controller converte o `EmailPreviewRequest` validado (regra de arquitetura do Marketing) |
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
    <!-- Footer reestruturado (email-footer) — 4 seções com labels e divisores -->
    <!--   1. Brand name (h3 serif) + tagline -->
    <!--   2. Divisor sutil -->
    <!--   3. "PRECISA DE AJUDA?" + email de suporte -->
    <!--   4. "SIGA-NOS" + ícones sociais (Instagram, TikTok, YouTube, ML) -->
    <!--   5. Links legais (Cancelar inscrição • Política de Privacidade • Contato) -->
    <!--   6. Copyright -->
  </body>
</html>
```

**Estrutura visual do footer (reestruturado em 2026-07-27):**
- Padding: `32px 36px`, alinhamento centralizado
- Background: `#0f2a44` (AZUL)
- **Brand name**: Playfair Display 16px, off-white, letter-spacing 0.5px
- **Tagline** "Artesanato com Alma": Lato 11px, off-white opacidade 0.7
- **Divisores**: `1px solid rgba(247,247,244,0.2)`, 60% width, centralizado
- **Labels de seção**: uppercase Lato 10px, opacidade 0.6, letter-spacing 1.2px
- **Ícones sociais**: PNG dourado (`#C9A24D`, 40×40 transparente, exibido 20×20) hospedado na loja em
  `{frontendUrl}/images/email/{instagram,tiktok,youtube}.png` (arquivos em
  `store/public/images/email/`), espaçamento 8px. O "Siga-nos" tem 3 ícones (Instagram, TikTok,
  YouTube), cada um só aparece se o link estiver preenchido em Dados da Empresa; o ícone do
  Mercado Livre foi removido em 2026-12-07 (o campo Marketplace continua no cadastro da empresa). **Proibido** `data:` URI e SVG em `<img>` —
  Gmail, Outlook e Yahoo bloqueiam e exibem imagem quebrada (teste `SOC01`)
- **Links legais**: bullet (`&bull;`) como separador, opacidade 0.7 com underline no hover
- **Copyright**: Lato 10px, opacidade 0.5, ano corrente (`Year.now()`) — teste `LAY01`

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
`OrderDetailPage` da loja: imagem quadrada, nome, cor/tamanho, quantidade e valor,
envoltos em um **card com cabeçalho** (seção "Produtos Adquiridos"). Itens são
listados verticalmente com divisor entre eles.

**Placeholder:** `{{{order_items}}}` — substituído com HTML pré-renderizado dos
itens. Funciona tanto em templates salvos no banco quanto no fallback inline.

**Wrapper do card (gerado por `orderItemsSection()`):**
- Borda externa: `1px solid #e5e7eb`, `border-radius: 6px`
- Cabeçalho: fundo `#f9fafb`, borda inferior `1px solid #e5e7eb`, padding `16px 24px`
- Corpo: fundo branco, padding zero (itens preenchem internamente)
- Margin inferior: 20px

**Visual do item (padrão OrderDetailPage exato):**
- Container de imagem: 64×64px, `border: 1px solid #e5e7eb`, `border-radius: 4px`
- Fundo do container de imagem: `#f9fafb`
- Padding interno do container: `4px` (não `1px` — ajuste para match exato com a loja)
- Imagem: `width: 56px; height: 56px; object-fit: contain; display: block; max-width: 56px; max-height: 56px`
- Nome: Lato 14px, `font-weight: 600`, cor `#333333`, `line-height: 1.3`, `margin-bottom: 4px`
- Detalhes (cor/tamanho): Lato 12px, cor `#888888`, `line-height: 1.3`
- Quantidade: Lato 12px, cor `#888888`, `line-height: 1.3`
- Preço (subtotal): Lato 14px, `font-weight: 700`, cor `#333333`, alinhado à direita
- Divisor entre itens: `1px solid #f0f0f0`
- Layout: lista vertical (stack), não grid
- Padding do item: `24px`

**Ordem do body (IMPORTANTE — UX):**
Todos os 6 templates de pedido (`orderConfirmBody`, `paymentConfirmedBody`, `outForDeliveryBody`, `shippedBody`, `deliveredBody`, `cancelledBody`) seguem a ordem:
```
greeting() + paragraph() + orderFinancialSummary(context) + orderItemsSection() + trackingNote
```
**O resumo financeiro aparece ANTES da lista de produtos** para que o cliente veja o total imediatamente, sem precisar rolar a página quando há muitos itens.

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
| `formatCurrency(BigDecimal)` (público estático) | - | Formata valor no padrão "R$ 99,90" |
| `formatPriceWithoutSymbol(BigDecimal)` (público estático) | - | Formata valor sem símbolo "25,47" |

**Resumo financeiro moderno (`orderFinancialSummary(context)`):**

Substitui o bloco `orderDetailsBox()` em todos os 6 templates de pedido. **Segue o padrão visual do sidebar "Resumo" do `OrderDetailPage` da loja** — fundo branco, borda cinza, header "Resumo do Pedido" em cinza claro.

Visual:
- **Card container**: `bg: #ffffff; border: 1px solid #e5e7eb; border-radius: 6px; margin: 24px 0`
- **Header**: `padding: 16px 24px; bg: #f9fafb; border-bottom: 1px solid #e5e7eb`
  - Label "Resumo do Pedido": Playfair Display, 14px, `color: #0f2a44`, `font-weight: bold`, `letter-spacing: 0.3px`
- **Corpo**: `padding: 16px 24px`
  - **Subtotal**: Lato 14px, `color: #666666`, `padding: 6px 0`
  - **Frete** (apenas se presente): Lato 14px, `color: #666666`, label "Frete (PAC)"
  - **Desconto** (apenas se presente): Lato 14px, `color: #059669`, `font-weight: 600`, prefixo `–`
  - **Total**: Lato 16px, `font-weight: bold`, `color: #333333`, com divisor `border-top: 1px solid #e5e7eb`
- **Pagamento**: parágrafo próprio com `border-top: 1px solid #f0f0f0`, label "Pagamento:" em negrito
- **Transportadora**: parágrafo próprio, label "Transportadora:" em negrito

**Previsão de entrega** (apenas se presente): caixa verde **FORA** do card de resumo, com `bg: #f0fdf4; border: 1px solid #bbf7d0; border-radius: 6px; color: #166534`, emoji 🚀 + label em destaque.

Usa placeholders condicionais: só renderiza frete/desconto/pagamento/transportadora/entrega se o valor existir no context map.

**`order_id` NÃO aparece no resumo** — já está no greeting/paragraph, sem duplicação.

**E-mails atualizados (customer) — ORDEM CORRIGIDA:**
- `ORDER_CONFIRM` — greeting + msg + **resumo financeiro** + **card produtos** + tracking note
- `ORDER_PAYMENT_CONFIRMED` — greeting + msg + **resumo financeiro** + **card produtos**
- `ORDER_OUT_FOR_DELIVERY` — greeting + msg + **resumo financeiro** + **card produtos** + tracking
- `ORDER_SHIPPED` — greeting + msg + **resumo financeiro** + **card produtos** + tracking
- `ORDER_DELIVERED` — greeting + msg + **resumo financeiro** + **card produtos**
- `ORDER_CANCELLED` — greeting + msg + **resumo financeiro** + **card produtos** + motivo
- `PRODUCT_PRICE_DROP` — greeting + **card único com badge** + CTA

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
- `{{{preheader_text}}}` — texto oculto para preview no inbox (campo "Texto de prévia" ou, vazio, extraído do body HTML)

**Por tipo de automação:**

| Tipo | Placeholders adicionais |
|------|------------------------|
| `ORDER_CONFIRM` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{subtotal_amount}}}`, `{{{total_amount}}}`, `{{{shipping_amount}}}`, `{{{shipping_service_detail}}}`, `{{{discount_amount}}}`, `{{{payment_method_label}}}`, `{{{shipping_provider_detail}}}`, `{{{estimated_delivery}}}`, `{{{tracking_url}}}` |
| `ORDER_PAYMENT_CONFIRMED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{subtotal_amount}}}`, `{{{total_amount}}}`, `{{{shipping_amount}}}`, `{{{shipping_service_detail}}}`, `{{{discount_amount}}}`, `{{{payment_method_label}}}`, `{{{shipping_provider_detail}}}`, `{{{estimated_delivery}}}` |
| `ORDER_OUT_FOR_DELIVERY` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{subtotal_amount}}}`, `{{{total_amount}}}`, `{{{shipping_amount}}}`, `{{{shipping_service_detail}}}`, `{{{discount_amount}}}`, `{{{payment_method_label}}}`, `{{{shipping_provider_detail}}}`, `{{{estimated_delivery}}}`, `{{{tracking_url}}}` |
| `ORDER_SHIPPED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{subtotal_amount}}}`, `{{{total_amount}}}`, `{{{shipping_amount}}}`, `{{{shipping_service_detail}}}`, `{{{discount_amount}}}`, `{{{payment_method_label}}}`, `{{{shipping_provider_detail}}}`, `{{{estimated_delivery}}}`, `{{{tracking_url}}}` |
| `ORDER_DELIVERED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{subtotal_amount}}}`, `{{{total_amount}}}`, `{{{shipping_amount}}}`, `{{{shipping_service_detail}}}`, `{{{discount_amount}}}`, `{{{payment_method_label}}}`, `{{{shipping_provider_detail}}}`, `{{{estimated_delivery}}}` |
| `ORDER_CANCELLED` | `{{{order_id}}}`, `{{{order_items}}}`, `{{{subtotal_amount}}}`, `{{{total_amount}}}`, `{{{shipping_amount}}}`, `{{{shipping_service_detail}}}`, `{{{discount_amount}}}`, `{{{payment_method_label}}}`, `{{{shipping_provider_detail}}}`, `{{{reason}}}` |
| `PRODUCT_PRICE_DROP` | `{{{product_name}}}`, `{{{product_url}}}`, `{{{old_price}}}`, `{{{new_price}}}`, `{{{discount_percentage}}}` |
| `STAFF_ORDER_PLACED` | `{{{order_id}}}`, `{{{customer_name}}}`, `{{{total_amount}}}`, `{{{order_items}}}` |
| `STAFF_ORDER_CANCELLED` | `{{{order_id}}}`, `{{{customer_name}}}`, `{{{order_items}}}`, `{{{reason}}}` |

**Novos placeholders de resumo financeiro:**

| Placeholder | Descrição | Formato |
|-------------|-----------|---------|
| `{{{subtotal_amount}}}` | Subtotal dos produtos | "R$ 179,80" |
| `{{{shipping_amount}}}` | Valor do frete (omitido se zero) | "R$ 15,00" |
| `{{{shipping_service_detail}}}` | Nome do serviço entre parênteses | " (PAC)" |
| `{{{discount_amount}}}` | Valor do desconto (omitido se zero) | "R$ 10,00" (renderizado em verde) |
| `{{{payment_method_label}}}` | Método de pagamento amigável | "Cartão de Crédito em 3x" |
| `{{{shipping_provider_detail}}}` | Transportadora + serviço | "Correios — PAC" |
| `{{{estimated_delivery}}}` | Previsão de entrega formatada | "15/08/2026" (renderizado em caixa verde) |

Todos os placeholders de valores são formatados com `EmailTemplateRenderer.formatCurrency()` que produz
padrão brasileiro (R$ com vírgula). Placeholders condicionais (frete, desconto, entrega) aparecem
no HTML apenas quando existem no context map — evitando linhas vazias.

O placeholder `{{{order_items}}}` deve conter HTML pré-renderizado — para clientes
gerado por `EmailTemplateRenderer.buildCustomerItemsHtml()`, para staff por
`EmailTemplateRenderer.buildStaffItemsTable()`. Item sem foto não gera `<img src="">`
(exibe espaço vazio no card) — teste `LAY02`.

**Escape de placeholders (segurança):** no **corpo** do e-mail todo valor de placeholder é
escapado com `EmailTemplateRenderer.escapeHtml()` (`&`, `<`, `>`, `"`) por
`CommunicationService.toBodyValue()` — também usado por `PriceDropNotificationService`.
Exceção: chaves em `CommunicationService.TRUSTED_HTML_KEYS` (hoje só `order_items`), que
contêm HTML gerado pelo próprio sistema. O **assunto** não é escapado (texto puro). Impede que
dados digitados por visitantes (nome, mensagem de contato, comentário, avaliação) injetem links
de phishing ou HTML nos e-mails — testes `ESC01`–`ESC06` em `EmailRenderingSafetyDDTTest`.
Novas chaves com HTML gerado pelo backend **devem** ser adicionadas a `TRUSTED_HTML_KEYS`.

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
1. `EmailService` gera token via `UnsubscribeTokenUtil.generateToken(email, secret)` ao renderizar cada email;
   o parâmetro `email` do link é codificado com `URLEncoder` (e-mails com `+` não quebram o link)
2. Insere nos headers `List-Unsubscribe` e `List-Unsubscribe-Post`
3. Insere `{{{unsubscribe_url}}}` no contexto do template
4. Ao receber requisição de descadastro, valida token com `UnsubscribeTokenUtil.validateToken(token, secret)`
5. Se expirado ou inválido, retorna erro 400

**Secret:** armazenado no `DynamicConfigService` sob a chave `app.email.unsubscribe-secret`. Gerado automaticamente se ausente.

### 11. Preheader (Preview Text)

**Texto escrito pelo admin (2026-12-07):** modelos de automação e campanhas têm o campo opcional
**"Texto de prévia"** (`preheader`, coluna `VARCHAR(200)` em `email_templates`, `email_campaigns` e
`email_queue` — migration `V25__email_preheader.sql`; validação de **150 caracteres** na API e no painel).
- Aceita variáveis (`{{customer_name}}`, `{{{code}}}`) com as mesmas regras do **assunto** (texto puro,
  escapado só no layout). `CommunicationService` substitui e grava o texto final na fila; campanhas e
  avisos de baixa de preço copiam o texto para cada e-mail da fila; `EmailService.sendEmail` repassa
  à montagem (`EmailRenderPipeline.renderFinal(subject, body, preheader, signatureId, recipient)`).
- `normalizeCustomPreheader`: junta espaços/quebras e corta em 150. Em branco → regra automática abaixo.
- Variável sem valor no texto de prévia aparece nas pendências da prévia.

**Regra automática:** `EmailRenderPipeline.extractPreheader(body)` gera o texto: remove tags e entidades HTML,
normaliza espaços e corta em **120 caracteres** (+ `…`). Vazio quando o corpo não tem texto.

O texto final é passado ao 6º parâmetro de `renderLayout(...)`, que injeta o bloco oculto seguido de
90 espaçadores invisíveis (`&zwnj;&nbsp;`), para Gmail/Outlook não emendarem o começo do corpo na prévia.
A prévia do painel exibe esse texto abaixo do assunto ("Como aparece na caixa de entrada") e
atualiza ao vivo enquanto o admin digita no campo (componente `EmailPreheaderField`, abaixo do assunto
nos editores de modelo e de campanha; contador e dica de 40–100 caracteres).

**Testes:** `EmailCustomPreheaderDDTTest` (PRH01–PRH10: texto escrito, vazio, normalização, corte,
variáveis, pendência, escape, espaçadores, compatibilidade), `EmailPreheaderFlowDDTTest` (FLW01–FLW05:
modelo → fila → envio, campanha), `EmailPreheaderIntegrationTest` (PHI01–PHI04: salvar/ler/apagar e
limite na API), `EmailPreheaderField.test.tsx` e `EmailPreviewPanelPreheader.test.tsx` (painel).

### 11.1 Prévia fiel, dados simulados e envio de teste

**Fidelidade:** prévia e envio real usam o mesmo `EmailRenderPipeline` — o HTML exibido é o
HTML entregue (teste `FID01` em `EmailRenderPipelineDDTTest`). A prévia renderiza o conteúdo
**em edição** (não precisa salvar) e mostra o **assunto final**.

**Cenários (`EmailSampleScenarioCatalog`):**

| Cenário | Tipos | Conteúdo |
|---------|-------|----------|
| `default` | todos | Valores realistas para todos os placeholders; pedidos com 2 itens |
| `large_order` | pedidos (`*ORDER*`, `PAYMENT_REJECTED`) | 10 itens, cupom 10%, frete, cartão em 3x |
| `with_tracking` | pedidos | Link de rastreio da transportadora |
| `long_name` | todos | Nome longo com acentos (teste de quebra de layout) |
| `malicious` | todos | `<script>`/link em campos digitados pelo cliente — deve aparecer escapado |

- Itens de pedido usam **produtos ativos reais** (`ProductGateway.findByActiveTrue`) com imagem
  absoluta (`BACKEND_URL` + caminho); catálogo vazio → produtos de exemplo. `order_items` é gerado
  pelos builders reais (`buildCustomerItemsHtml` / `buildStaffItemsTable` para `STAFF_*`).
- Auditoria automática: todo `AutomationType` × cenário renderiza o corpo padrão sem placeholder
  pendente e sem `data:image` (`EmailSampleScenarioCatalogDDTTest`, `AUD`). Novo placeholder em
  `renderBody` exige valor no catálogo.
- `unfilledPlaceholders`: campos sem valor no cenário; o painel avisa ("aparecerão assim para o cliente").
- `sizeBytes`: o painel avisa acima de 102KB (Gmail corta a mensagem).

**Painel (`EmailPreviewPanel`):** prévia ao vivo (debounce 800ms, requisição em segundo plano —
`backgroundRequest: true` não mostra o overlay global), seletor de cenário, largura Computador
(700px) / Celular (375px), altura automática, iframe `sandbox="allow-same-origin"` (sem scripts),
botão "Enviar teste para meu e-mail".

**Envio de teste:** só para o e-mail do usuário autenticado (nunca outro destinatário), assunto
`[TESTE] …`, envio direto (sem fila, sem checagem de duplicata), 1 envio a cada 30s por usuário;
falha no SMTP não consome o bloqueio.

### 11.2 Caixa de e-mails local (dev) — Mailpit

No perfil `dev`, `app.mail.override.host/port` (`application-dev.yml`, padrão `localhost:1025`,
`MAIL_OVERRIDE_HOST=mailpit` dentro do compose) substitui o SMTP do banco: **todo e-mail de dev é
capturado localmente e nunca chega a destinatários reais**. Produção não define a propriedade.

```bash
docker compose -f docker-compose.local.yml up -d mailpit   # sobe só a caixa local
# Interface: http://localhost:8025 — HTML Check (compatibilidade Gmail/Outlook), links, visão celular
```

Fluxo de auditoria: editar template no painel → "Enviar teste para meu e-mail" → abrir o Mailpit.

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
- Envio de teste (`/api/marketing/email-preview/send-test`): ADMIN/EMPLOYEE, destinatário fixo = usuário logado (ignora qualquer destinatário no corpo), bloqueio de 30s
- Prévia em iframe sem `allow-scripts`
- Valores de placeholder escapados no corpo do e-mail (anti HTML injection/phishing); campos da
  assinatura escapados em `EmailSignatureService.generateHtml` (teste `SIG01`)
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
