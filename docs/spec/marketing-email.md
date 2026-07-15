# 📧 Marketing & Email - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Marketing & Email** abrange todas as funcionalidades de comunicação com clientes: newsletter, campanhas de e-mail, automações (carrinho abandonado), favoritos, perguntas de produtos e métricas de marketing. Implementa arquitetura de comunicação assíncrona com fila de e-mails e retries automáticos.

### Problemas Resolvidos

- Comunicação manual com clientes
- E-mails não delivery por falta de retries
- Sem automação de carrinho abandonado
- Dificuldade em medir campanhas

### Objetivos

1. Gerenciar assinantes de newsletter
2. Criar e enviar campanhas de e-mail
3. Automatizar recuperação de carrinhos abandonados
4. Permitir perguntas e respostas sobre produtos
5. Registrar visualizações para métricas

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant F as Frontend
    participant B as Backend
    participant E as Servidor SMTP/API
    participant DB as Banco de Dados

    Note over F, B: Fluxo 1: Newsletter
    F->>B: POST /api/newsletter/subscriptions
    B->>DB: Cria assinante
    B->>E: Envia email de boas-vindas (async)
    B-->>F: Confirmação

    Note over B, B: Fluxo 2: Fila de Email
    B->>B: EmailCreatedEvent disparado
    B->>B: EmailEventListener processa
    B->>E: Envia email
    B->>DB: Atualiza status (SENT/FAILED)
    
    alt Falha no envio
        B->>B: Agenda retry (TaskScheduler)
        B->>B: Tenta novamente após delay
    end

    Note over F, B: Fluxo 3: Carrinho Abandonado
    F->>B: PUT /api/cart (abandona)
    B->>DB: Registra abandoned cart
    
    Note over B, E: Fluxo 4: Automação
    B->>B: AbandonedCartScheduler verifica
    B->>E: Envia email recuperação
```

## APIs REST

### Newsletter (`/api/newsletter`) - RBAC: AUTHENTICATED (subscribe), ADMIN (manage)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/newsletter/subscriptions` | Inscrever na newsletter |
| POST | `/api/newsletter/verifications` | Verificar token |
| POST | `/api/newsletter/unsubscriptions` | Cancelar assinatura |
| GET | `/api/newsletter/subscribers` | Listar assinantes (ADMIN) |
| DELETE | `/api/newsletter/subscribers/{id}` | Remover assinante (ADMIN) |

### Email Campaigns (`/api/marketing/campaigns`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/campaigns` | Listar campanhas |
| POST | `/api/marketing/campaigns` | Criar campanha |
| POST | `/api/marketing/campaigns/{id}/send` | Disparar campanha |
| DELETE | `/api/marketing/campaigns/{id}` | Remover campanha |

### Abandoned Cart (`/api/marketing/abandoned-cart`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/abandoned-cart/config` | Ver config |
| PUT | `/api/marketing/abandoned-cart/config` | Atualizar config |
| POST | `/api/marketing/abandoned-cart/recover` | Disparar recovery manual |

### Product Favorites (`/api/marketing/favorites`) - RBAC: CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/favorites` | Listar favoritos |
| POST | `/api/marketing/favorites` | Adicionar favorito |
| DELETE | `/api/marketing/favorites/{id}` | Remover favorito |

### Product Questions (`/api/marketing/questions`) - RBAC: CUSTOMER (ask), ADMIN (answer)

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/questions?productId={id}` | Listar perguntas |
| POST | `/api/marketing/questions` | Fazer pergunta |
| POST | `/api/marketing/questions/{id}/answer` | Responder (ADMIN) |

### Product View History (`/api/marketing/view-history`) - RBAC: CUSTOMER

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/view-history` | Histórico de visualizações |
| POST | `/api/marketing/view-history` | Registrar visualização |

### Marketing Metrics (`/api/marketing/metrics`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/metrics` | Métricas de marketing |

### Email Queue (`/api/marketing/email-queue`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/marketing/email-queue` | Listar fila |
| POST | `/api/marketing/email-queue/retry` | Retry manual |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `NewsletterService` | Gestão de assinantes |
| `EmailCampaignService` | Criação e envio de campanhas |
| `AbandonedCartService` | Recuperação de carrinhos |
| `AbandonedCartScheduler` | Job agendado de verificação |
| `EmailQueueService` | Gestão da fila de emails |
| `EmailEventListener` | Processamento de eventos |
| `EmailQueueJob` | Startup sweep de emails pendentes |
| `EmailTemplateService` | Gestão de templates |
| `EmailConfigService` | Configuração SMTP/API |
| `EmailSignatureService` | Gestão de assinaturas |
| `EmailTemplateRenderer` | Geração de HTML do card com identidade visual (utilitário estático) |
| `BrandPalette` | Constantes de cores/fontes da marca |
| `MarketingMetricsService` | Métricas de marketing |
| `ProductFavoriteService` | Gestão de favoritos |
| `ProductQuestionService` | Gestão de perguntas |
| `ProductViewHistoryService` | Histórico de visualizações |

## Regras de Negócio

### 1. Fluxo de Newsletter

- Usuário pode assinar com email
- Token de verificação enviado por email
- Cancelamento via token (unsubscribe link)
- Soft delete (assinado = false)

### 2. Fila de Emails

- Arquitetura Zero-Polling (Push-based)
- Eventos disparam emails diretamente
- Falhas agendam retries via TaskScheduler
- Startup sweep recupera emails pendentes

### 3. Abandoned Cart

- Carrinho considerado abandonado após X horas (configurável)
- Email de recuperação enviado automaticamente
- Suporta múltiplas tentativas com intervals diferentes

### 4. Campanhas

- Suporta segmentação por público
- Templates HTML com variáveis
- Agendamento de envio
- Métricas de delivery (enviado, aberto, clicado)

### 5. Favoritos

- Limite de favoritos por usuário
- Notificação de preço (quando habilitada)
- Alerta de降价 (quando habilitada)

## Card Layout e Identidade Visual

Todos os e-mails transacionais utilizam um **card HTML centralizado** com a identidade visual da marca:

| Elemento | Valor | Fonte |
|----------|-------|-------|
| Fundo externo | `#F7F7F4` | `--branco-off-white` (store/src/index.css) |
| Header / Footer | `#0f2A44` | `--azul-profundo` |
| Acento / CTAs | `#C9A24D` | `--dourado-suave` |
| Fonte headings | `Playfair Display` | Google Fonts |
| Fonte corpo | `Lato` | Google Fonts |
| Largura do card | 600px max | Responsivo com fallback |

### Títulos dos E-mails

Os subjects foram atualizados para tom original e acolhedora. Os principais:

| Tipo | Subject |
|------|---------|
| `ORDER_CONFIRM` | "Recebemos seu pedido #{{{order_id}}}" |
| `ORDER_PAYMENT_CONFIRMED` | "Pagamento aprovado! Pedido #{{{order_id}}}" |
| `ORDER_OUT_FOR_DELIVERY` | "Seu pedido #{{{order_id}}} está a caminho!" |
| `ORDER_SHIPPED` | "Pedido #{{{order_id}}} foi enviado!" |
| `ORDER_DELIVERED` | "Sua encomenda #{{{order_id}}} chegou!" |
| `ORDER_CANCELLED` | "Pedido #{{{order_id}}} cancelado" |
| `PAYMENT_REJECTED` | "Pagamento não aprovado - Pedido #{{{order_id}}}" |
| `USER_VERIFY` | "Bem-vindo ao nosso Ateliê!" |
| `PASSWORD_RESET` | "Redefinição de senha solicitada" |

### Estrutura do Card

```
┌─ Fundo #F7F7F4 ──────────────────────────┐
│  ┌─ Card #ffffff (600px max) ──────────┐  │
│  │  ┌─ Header #0f2A44 ──────────────┐  │  │
│  │  │  [logo]  Ateliê Filhos de     │  │  │
│  │  │          Aruanda (título em    │  │  │
│  │  │          #C9A24D)              │  │  │
│  │  └────────────────────────────────┘  │  │
│  │  ┌─ Body #ffffff ────────────────┐  │  │
│  │  │  ● Saudação em Playfair       │  │  │
│  │  │  ● Parágrafo em Lato          │  │  │
│  │  │  ● Caixa de detalhes (#F7F7F4 │  │  │
│  │  │    + borda #C9A24D)           │  │  │
│  │  │  ● CTA dourado (se aplicável) │  │  │
│  │  └────────────────────────────────┘  │  │
│  │  ┌─ Signature (opcional) ────────┐  │  │
│  │  │  (logo + dados do remetente)  │  │  │
│  │  └────────────────────────────────┘  │  │
│  │  ┌─ Footer #0f2A44 ─────────────┐  │  │
│  │  │  Cancelar inscrição |        │  │  │
│  │  │  Política de Privacidade      │  │  │
│  │  └────────────────────────────────┘  │  │
│  └──────────────────────────────────────┘  │
└────────────────────────────────────────────┘
```

### Implementação

- `EmailTemplateRenderer.java` — classe estática pura que gera o HTML completo.
  - `renderLayout(body, logoUrl, frontendUrl, unsubscribeUrl, signatureHtml)` → card completo.
  - `renderBody(type, context)` → corpo específico por `AutomationType` com placeholders `{{{...}}}`.
- `BrandPalette.java` — constantes de cores e fontes centralizadas.
- `CommunicationService.getDefaultTemplate(type, context)` — delega o conteúdo ao `renderBody()` e define os subjects.
- `EmailService.sendEmail()` — envelopa conteúdo + assinatura no `renderLayout()`.

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `SMTP_HOST` | Servidor SMTP | Sim |
| `SMTP_PORT` | Porta SMTP | Sim |
| `SMTP_USERNAME` | Usuário SMTP | Sim |
| `SMTP_PASSWORD` | Senha SMTP | Sim |
| `ABANDONED_CART_HOURS` | Horas para considerar abandono | Não |
| `EMAIL_RETRY_ATTEMPTS` | Tentativas de retry | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Inscrever na newsletter
- [CF] Cancelar inscrição
- [CF] Criar e enviar campanha
- [CF] Adicionar favorito
- [CF] Fazer pergunta sobre produto

### Cenários de Falha
- [FE] Email duplicado
- [FE] Template não encontrado
- [FI] Servidor SMTP indisponível

---

## Bloco para MASTER_INDEX.md

```markdown
### 📧 Marketing & Email
- **Arquivo:** `docs/spec/marketing-email.md`
- **Domínio:** Marketing
- **Descrição:** Newsletter, campanhas, automações, favoritos, perguntas e métricas de marketing
```
