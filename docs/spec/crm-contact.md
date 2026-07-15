# 📞 CRM & Contact - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **CRM & Contact** gerencia comunicações entre clientes e equipe de atendimento. Inclui formulário de contato público, mensagens administrativas, notificações para equipe staff e SLA de resposta.

### Problemas Resolvidos

- Falta de canal de contato estruturado para clientes
- Mensagens perdidas ou sem organização
- Sem histórico de conversas por cliente
- Dificuldade em gerenciar demandas e prioridades
- Sem notificações internas para novos contatos

### Objetivos

1. Formulário de contato público (sem autenticação)
2. Painel administrativo de mensagens com status tracking
3. Respostas na mesma thread com histórico completo
4. Notificações internas para equipe staff via StaffNotificationService
5. SLA de resposta configurável

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant C as Cliente
    participant B as Backend API
    participant DB as Banco de Dados
    participant A as Admin Dashboard
    participant N as StaffNotification

    Note over C, B: Fluxo 1: Formulário de Contato
    C->>B: POST /api/contact
    B->>DB: Cria Message (PENDING)
    B->>N: Dispara NEW_CONTACT_MESSAGE
    B-->>C: 201 Created

    Note over A, B: Fluxo 2: Admin Visualiza
    A->>B: GET /api/admin/messages
    B-->>A: Lista paginada de mensagens

    Note over A, B: Fluxo 3: Admin Responde
    A->>B: POST /api/admin/messages/{id}/reply
    B->>DB: Adiciona reply na thread
    B->>DB: Atualiza status → IN_PROGRESS
    B-->>A: MessageResponse

    Note over A, B: Fluxo 4: Resolução
    A->>B: PATCH /api/admin/... (atualiza status)
    B->>DB: Status → RESOLVED
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | CustomerMessageService, StaffNotificationService |
| **dashboard (admin)** | Listagem, resposta, gestão de mensagens |
| **store (frontend)** | Formulário de contato público |

## APIs REST

### Contact (`/api/contact`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/contact` | Enviar formulário de contato |

### Admin Messages (`/api/admin/messages`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/messages` | Listar mensagens (com filtros) |
| POST | `/api/admin/messages/{id}/reply` | Responder mensagem |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `CustomerMessageService` | Gestão de mensagens (criação, listagem, resposta) |
| `StaffNotificationService` | Notificações internas para eventos de contato |

## Regras de Negócio

### 1. Formulário de Contato

- Campos: nome, email, assunto, mensagem
- Assuntos disponíveis: `GENERAL`, `ORDER`, `PRODUCT`, `RETURN`, `OTHER`
- Não requer autenticação (público)
- Cria mensagem com status `PENDING`
- Dispara notificação staff via `StaffNotificationService` (evento: `NEW_CONTACT_MESSAGE`)

### 2. Status de Mensagens

| Status | Descrição |
|--------|-----------|
| `PENDING` | Aguardando primeira resposta |
| `IN_PROGRESS` | Em atendimento |
| `RESOLVED` | Resolvido |
| `CLOSED` | Fechado (sem possibilidade de reabertura) |

### 3. Respostas

- Respostas armazenadas na mesma thread (relação parent/child)
- Histórico completo preservado
- Admin pode responder via POST /api/admin/messages/{id}/reply

### 4. Notificações Staff

- Evento `NEW_CONTACT_MESSAGE` disparado ao criar mensagem
- Notificações configuráveis por usuário staff (StaffNotificationConfig)
- Integração com StaffNotificationService

## Request / Response Examples

### POST /api/contact
```json
{
  "name": "João Silva",
  "email": "joao@email.com",
  "subject": "ORDER",
  "message": "Preciso saber o status do meu pedido"
}
```

### POST /api/admin/messages/{id}/reply
```json
{
  "message": "Seu pedido foi enviado ontem. Segue código de rastreio..."
}
```

## Frontend Components

### Store (Frontend)

- **ContactPage**: Formulário de contato público
- **contactService**: send(data)

### Dashboard Admin

- **MessagesPage**: Lista de mensagens com filtros (status, assunto, data)
- **MessageDetailPage**: Visualização da thread, resposta, atualização de status

## Security Considerations

- POST /api/contact é público (rate limited)
- GET /api/admin/messages exige role ADMIN
- StaffNotificationService respeita configurações individuais de notificação
- Respostas vinculadas à thread original (proteção contra injeção)

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `CONTACT_EMAIL` | Email para onde vão as mensagens | Sim |
| `CRM_SLA_HOURS` | SLA de resposta (horas) | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 📞 CRM & Contact
- **Arquivo:** `docs/spec/crm-contact.md`
- **Domínio:** CRM
- **Descrição:** Formulário de contato, mensagens administrativas, respostas e notificações staff
```
