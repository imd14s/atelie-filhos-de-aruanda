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
    
    C->>D: Acessa Dashboard Creator
    D->>B: Autentica e valida permissão
    B->>DB: Verifica se é Creator approved
    B-->>D: Retorna acesso liberado
    
    D->>B: Busca métricas e cupom
    B->>DB: Consulta vendas, comissão, cupons
    B-->>D: Retorna dados do dashboard
    
    C->>S: Envia mensagem (chat)
    S->>B: Registra mensagem
    B->>DB: Salva no histórico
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
  - Produto: R$ 100,00
  - Desconto cupom (5%): R$ 5,00
  - Valor base: R$ 95,00
  - Comissão (10%): R$ 9,50

### 5. Métricas do Dashboard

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
