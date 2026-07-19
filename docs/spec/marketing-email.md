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
| Fonte headings | `Playfair Display` |
| Fonte corpo | `Lato` |
| Largura do card | 600px max |

### 8. Templates com Produtos (Order Items)

Os templates de e-mail de pedido agora incluem **cards de produto** com imagem, nome,
cor/tamanho, quantidade e valor, espelhando a seção "Produtos Adquiridos" da página
de detalhes da compra.

**Placeholder novo:** `{{{order_items}}}` — substituído com HTML pré-renderizado dos
itens. Funciona tanto em templates salvos no banco quanto no fallback inline.

**Métodos no `EmailTemplateRenderer`:**

| Método | Público-alvo | Conteúdo |
|--------|-------------|----------|
| `buildCustomerItemsHtml(List<OrderItem>)` | Cliente | Cards visuais com imagem 64x64, nome, cor/size, Qtd preço total |
| `buildStaffItemsTable(List<OrderItem>)` | Staff | Tabela técnica com Produto, SKU, ID, Qtd, Unitário, Subtotal |

**E-mails atualizados (customer):**
- `ORDER_CONFIRM` — greeting + msg + **cards produtos** + resumo pedido
- `ORDER_PAYMENT_CONFIRMED` — greeting + msg + **cards produtos** + resumo pedido
- `ORDER_OUT_FOR_DELIVERY` — greeting + msg + **cards produtos** + tracking
- `ORDER_SHIPPED` — greeting + msg + **cards produtos** + tracking
- `ORDER_DELIVERED` — greeting + msg + **cards produtos**
- `ORDER_CANCELLED` — greeting + msg + **cards produtos** + motivo

**E-mails atualizados (staff):**
- `STAFF_ORDER_PLACED` — info pedido + **tabela técnica items** (SKU, ID, Qtd)
- `STAFF_ORDER_CANCELLED` — info pedido + **tabela técnica items** + motivo

**Nota:** Product ID só é exibido em e-mails de staff. O cliente vê apenas
código de rastreio, nunca IDs internos.

## Frontend Components

### Store (Frontend)

- **NewsletterForm**: Formulário de inscrição
- **FavoritesPage**: Lista de favoritos do usuário
- **ProductQuestions**: Seção de perguntas na página do produto
- **HistoryPage**: Histórico de navegação
- **marketingService**: subscribeNewsletter, unsubscribeNewsletter, validateCoupon, getAvailableCoupons

### Dashboard Admin

- **EmailTemplatesPage**: CRUD de templates
- **EmailSignaturesPage**: CRUD de assinaturas
- **CampaignsPage**: CRUD e disparo de campanhas
- **EmailQueuePage**: Visualização e gestão da fila
- **AbandonedCartConfigPage**: Configuração de carrinho abandonado
- **CouponsPage**: CRUD de cupons promocionais
- **NewsletterSubscribersPage**: Lista de assinantes

### 9. Placeholders por Tipo de Automação

| Tipo | Placeholders disponíveis |
|------|------------------------|
| `ORDER_CONFIRM` | `{{{customer_name}}}`, `{{{order_id}}}`, `{{{order_items}}}`, `{{{total_amount}}}` |
| `ORDER_PAYMENT_CONFIRMED` | `{{{customer_name}}}`, `{{{order_id}}}`, `{{{order_items}}}`, `{{{total_amount}}}` |
| `ORDER_OUT_FOR_DELIVERY` | `{{{customer_name}}}`, `{{{order_id}}}`, `{{{order_items}}}`, `{{{tracking_url}}}` |
| `ORDER_SHIPPED` | `{{{customer_name}}}`, `{{{order_id}}}`, `{{{order_items}}}`, `{{{tracking_url}}}` |
| `ORDER_DELIVERED` | `{{{customer_name}}}`, `{{{order_id}}}`, `{{{order_items}}}` |
| `ORDER_CANCELLED` | `{{{customer_name}}}`, `{{{order_id}}}`, `{{{order_items}}}`, `{{{reason}}}` |
| `STAFF_ORDER_PLACED` | `{{{order_id}}}`, `{{{customer_name}}}`, `{{{total_amount}}}`, `{{{order_items}}}` |
| `STAFF_ORDER_CANCELLED` | `{{{order_id}}}`, `{{{customer_name}}}`, `{{{order_items}}}`, `{{{reason}}}` |

O placeholder `{{{order_items}}}` deve conter HTML pré-renderizado — para clientes
gerado por `EmailTemplateRenderer.buildCustomerItemsHtml()`, para staff por
`EmailTemplateRenderer.buildStaffItemsTable()`.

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
