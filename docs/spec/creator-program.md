# 🎯 Creator Program - Visão Global

## Visão Geral e Objetivo de Negócio

O **Creator Program** é um sistema de afiliados que permite customers se tornarem criadores de conteúdo, recebendo cupons únicos para indicar produtos e receber comissão sobre vendas realizadas através de seus cupons.

### Problemas Resolvidos

- Baixo engajamento orgânico nas vendas
- Falta de programa estruturado de indicação
- Dificuldade em rastrear origem de vendas
- Necessidade de validação manual de cupons

### Objetivos

1. Permitir que um Customer seja promovido a Creator (relação 1:1)
2. Gerar cupom único por criador com código personalizado
3. Rastrear todas as vendas originadas do cupom do criador
4. Calcular comissão devida (apenas sobre valor do produto, sem frete)
5. Liberar pagamento a cada 15 dias com waiting period de 7 dias pós-entrega
6. Dashboard exclusivo para criadores acompanharem métricas
7. Canal direto de comunicação com suporte

## Arquitetura e Fluxo de Integração

```mermaid
sequenceDiagram
    participant C as Customer
    participant A as Admin (Dashboard)
    participant B as Backend API
    participant D as Creator Dashboard
    participant DB as Banco de Dados
    participant S as Suporte

    C->>A: Solicita virar criador
    A->>B: Envia solicitação (API Admin)
    B->>DB: Cria registro Creator (status: pending)
    B-->>A: Retorna confirmação
    
    A->>B: Analisa dados do Creator
    B->>DB: Busca dados completos do Creator
    B-->>A: Retorna dados + métricas
    
    A->>B: Aprova Creator + Configura Cupom
    B->>DB: Atualiza status para approved
    B->>DB: Cria Coupon (code: CREATOR_{UUID})
    B->>DB: Define comissão e desconto (max 5%)
    B-->>A: Confirma ativação

    Note over A, B: Novo Fluxo: Cadastro Administrativo
    A->>B: Cria Usuário + Criador (Dados bancários inclusos)
    B->>DB: Salva User + Creator (APPROVED)
    B-->>A: Retorna Dados Completos
```

## Projetos Envolvidos no Monorepo

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | Entidades Creator, Cupom, Comissão; APIs de gestão; Cálculo de métricas; Regras de pagamento |
| **dashboard-admin** | Gestão de criadores (aprovar/rejeitar); Configuração de cupons e comissões; Listagem de criadores ativos |
| **frontend (loja)** | Dashboard do criador; Visualização de métricas; Chat com suporte; Meus cupons |

## Dependências Externas Compartilhadas

| Recurso | Descrição |
|---------|-----------|
| **PostgreSQL** | Armazenamento de creators, coupons, commissions |
| **Sistema de Criptografia** | Dados sensíveis do creator (já existente no projeto) |
| **Mercado Pago** | Futuro: liberação de pagamentos quinzenais |
| **WebSocket/Socket.io** | Chat em tempo real com suporte |

## Regras de Negócio Críticas

### 1. Relacionamento Customer ↔ Creator

- **1:1** - Um Customer pode ser no máximo um Creator
- Todo Creator é obrigatoriamente um Customer existente
- Apenas Admin pode promover Customer para Creator

### 2. Ciclo de Vida do Creator

```
pending → approved / rejected / suspended
```

- `pending`: Aguardando análise do admin
- `approved`: Aprovado, pode usar cupom e receber comissão
- `rejected`: Reprovado, volta a ser customer normal
- `suspended`: Suspenso temporariamente, não recebe novos pedidos mas mantém histórico

### 3. Cupom do Criador

- Código único: `CREATOR_{CODIGO}` (ex: `CRIADOR123`)
- Desconto configurado pelo Admin (máximo 5%)
- Válido para todos produtos (configurável)
- Uso ilimitado (enquanto creator estiver approved)
- Não acumulativo com outros cupons promocionais

### 4. Comissão e Pagamento

- **Base de cálculo**: Apenas valor do produto (não inclui frete)
- **Valor base**: Após aplicação do desconto do cupom
- **Período de apuração**: 15 dias (quinzenal)
- **Waiting period**: 7 dias após entrega (política de devolução)
- **Exemplo**:
  - Comissão (10%): R$ 9,50

### 5. Dados Bancários e Pagamento
- **Campos obrigatórios**:
    - Código do Banco (ex: "001")
    - Agência e Conta (com dígito)
    - Tipo de Conta (Corrente/Poupança)
    - Chave PIX
- **Frequência**: Pagamento quinzenal conforme métricas aprovadas.

### 6. Métricas do Dashboard

- Total de vendas realizadas via cupom
- Valor total de comissão acumulada
- Comissão liberada (após 7 dias)
- Comissão pendente (aguardando waiting period)
- Quantidade de pedidos únicos
- Ticket médio dos pedidos

## Segurança e Auditoria

- Apenas role `ADMIN` pode criar/alterar/remover creators
- Logs de auditoria para todas aprovações/reprovações
- Criptografia de dados sensíveis (CPF, dados bancários)
- Rate limit no chat com suporte
- Validação de identidade do creator antes de liberar dashboard

## Pontos de Atenção Identificados

| Risco | Mitigação |
|-------|-----------|
| Fraude em cupons (auto-compra) | Bloquear uso do próprio cupom pelo creator |
| Chargeback após pagamento | Waiting period de 7 dias + política clara |
| Acúmulo de comissão indevida | Validação de elegibilidade por pedido |
| Vazamento de dados de creators | Criptografia em repouso (já existente) |
| Sobrecarga no banco (métricas) | Cache de métricas (ex: Redis, 5min) |

## Domínios do Backend Envolvidos

- **Domain**: `com.atelie.ecommerce.domain.creator`
- **Application**: `com.atelie.ecommerce.application.service.creator`
- **API**: `com.atelie.ecommerce.api.creator`, `com.atelie.ecommerce.api.admin`
- **Infrastructure**: `com.atelie.ecommerce.infrastructure.persistence.creator`

---

## APIs REST (Technical Details)

### Estrutura de Pacotes

```
backend/src/main/java/com/atelie/ecommerce/
├── api/affiliate/
│   ├── AdminAffiliateController.java      # APIs administrativas (/api/admin/affiliates)
│   ├── AffiliateController.java          # APIs do creator (/api/affiliate)
│   └── AffiliatePublicController.java    # APIs públicas (/api/affiliate)
├── application/service/affiliate/
│   ├── AffiliateService.java
│   ├── AffiliateCommissionService.java
│   ├── AffiliateCouponService.java
│   └── AffiliateMetricsService.java
└── application/dto/affiliate/
    ├── AffiliateDTO.java
    ├── AffiliateRequest.java
    ├── AffiliateApprovalRequest.java
    ├── AffiliateMetricsDTO.java
    └── AffiliateCommissionDTO.java
```

### Endpoints

#### Admin Affiliate (`/api/admin/affiliates`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/affiliates` | Listar criadores com paginação e filtro |
| GET | `/api/admin/affiliates/{id}` | Buscar criador por ID |
| POST | `/api/admin/affiliates` | Criar usuário + criador simultaneamente |
| PATCH | `/api/admin/affiliates/{id}` | Atualizar dados do criador |
| POST | `/api/admin/affiliates/{id}/approve` | Aprovar criador e configurar cupom |
| POST | `/api/admin/affiliates/{id}/reject` | Rejeitar solicitação |
| POST | `/api/admin/affiliates/{id}/suspend` | Suspender criador |
| POST | `/api/admin/affiliates/{id}/reinstate` | Reativar criador suspenso |
| PATCH | `/api/admin/affiliates/{id}/commission` | Atualizar taxa de comissão |
| PATCH | `/api/admin/affiliates/{id}/coupon` | Atualizar desconto do cupom |
| GET | `/api/admin/affiliates/{id}/commissions` | Extrato de comissões |
| GET | `/api/admin/affiliates/{id}/metrics` | Métricas consolidadas |

#### Affiliate Dashboard (`/api/affiliate`) - RBAC: AFFILIATE

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/affiliate/profile` | Perfil do criador logado |
| GET | `/api/affiliate/metrics` | Métricas do dashboard |
| GET | `/api/affiliate/commissions` | Extrato de comissões |
| GET | `/api/affiliate/coupon` | Detalhes do cupom ativo |
| POST | `/api/affiliate/support/message` | Enviar mensagem ao suporte |

#### Affiliate Public (`/api/affiliate`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/affiliate/apply` | Solicitar adesão ao programa |
| GET | `/api/affiliate/{code}/validate` | Validar cupom de criador |

### DTOs

#### AffiliateDTO
```json
{
  "id": "uuid",
  "userId": "uuid",
  "name": "João Silva",
  "email": "joao@email.com",
  "code": "CRIADOR123",
  "commissionRate": 10.00,
  "status": "APPROVED",
  "createdAt": "2026-01-01T00:00:00Z",
  "updatedAt": "2026-01-15T00:00:00Z",
  "approvedAt": "2026-01-15T00:00:00Z"
}
```

#### AffiliateMetricsDTO
```json
{
  "totalSales": 10000.00,
  "totalCommissions": 1000.00,
  "pendingCommissions": 200.00,
  "availableCommissions": 800.00,
  "paidCommissions": 0.00,
  "totalOrders": 50,
  "totalCouponsUsed": 50,
  "conversionRate": 5.5
}
```

---

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `JWT_SECRET` | Secret para assinatura JWT | Sim |
| `AFFILIATE_COMMISSION_DEFAULT` | Taxa padrão de comissão (%) | Não |
| `AFFILIATE_COUPON_MAX_DISCOUNT` | Desconto máximo do cupom (%) | Não |

---

## Fluxo de Integração (Atualizado)

```mermaid
sequenceDiagram
    participant F as Frontend (Loja)
    participant D as Dashboard Admin
    participant B as Backend API
    participant MP as Mercado Pago
    participant DB as Banco de Dados

    Note over F, B: Fluxo 1: Solicitação
    F->>B: POST /api/affiliate/apply
    B->>DB: Cria Affiliate (status: PENDING)
    B-->>F: AffiliateDTO (PENDING)

    Note over D, B: Fluxo 2: Aprovação Admin
    D->>B: POST /api/admin/affiliates/{id}/approve
    B->>DB: Atualiza status → APPROVED
    B->>DB: Cria Coupon (code: CREATOR_{id})
    B-->>D: AffiliateDTO (APPROVED)

    Note over F, B: Fluxo 3: Checkout com Cupom
    F->>B: POST /api/checkout (couponCode: CRIADOR123)
    B->>DB: Valida cupom + busca Affiliate
    B->>DB: Registra Comissão (PENDING)
    B->>DB: Cria Order
    B-->>F: CheckoutResponse + Payment Link

    Note over B, MP: Fluxo 4: Pagamento
    MP-->>B: Webhook payment.approved
    B->>DB: Atualiza Order → PAID
    B->>DB: Atualiza Comissão → APPROVED

    Note over D, B: Fluxo 5: Liberação Comissão
    D->>B: GET /api/admin/affiliates/{id}/commissions
    B->>DB: Calcula disponíveis (7 dias pós-entrega)
    B-->>D: AffiliateCommissionStatementDTO
```

---

## Testes DDT

### AdminAffiliateController
- ✅ Listar criadores com filtros
- ✅ Buscar por ID (404 quando não encontrado)
- ✅ Criar criador válido
- ✅ Aprovar/rejeitar/suspender/reactivar
- ✅ Atualizar comissão e cupom
- ✅ SQL Injection prevention
- ✅ Enumeração de IDs prevention

### AffiliateController
- ✅ Acesso a profile com status APPROVED
- ✅ Acesso negado com status PENDING
- ✅ Métricas do dashboard
- ✅ Extrato de comissões

---

## Bloco para MASTER_INDEX.md

```markdown
### 🎯 Creator Program (Criadores de Conteúdo)
- **Arquivo:** `docs/spec/creator-program.md`
- **Domínio:** Affiliate / Marketing
- **Descrição:** Programa de afiliados com gestão de criadores, cupons únicos e comissões
```
