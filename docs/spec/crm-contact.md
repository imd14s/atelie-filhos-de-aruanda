# 📞 CRM & Contact - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **CRM & Contact** é responsável pela gestão de comunicações entre clientes e a equipe de atendimento. Inclui formulários de contato, mensagens internas e notificações para a equipe.

### Problemas Resolvidos

- Falta de canal de contato estruturado
- Mensagens perdidas ou desorganizadas
- Sem histórico de conversas
- Dificuldade em gerenciar demandas

### Objetivos

1. Formulário de contato público
2. Mensagens entre cliente e suporte
3. Notificações internas para equipe
4. Histórico de comunicações

## APIs REST

### Contact (`/api/contact`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/contact` | Enviar formulário de contato |

### CRM Messages (`/api/crm/messages`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/crm/messages` | Listar mensagens |
| GET | `/api/crm/messages/{id}` | Detalhes da mensagem |
| POST | `/api/crm/messages/{id}/reply` | Responder mensagem |
| PATCH | `/api/crm/messages/{id}/status` | Atualizar status |

### Dashboard Messages (`/api/crm/dashboard/messages`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/crm/dashboard/messages` | Mensagens para dashboard |
| GET | `/api/crm/dashboard/messages/stats` | Estatísticas |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `CustomerMessageService` | Gestão de mensagens |
| `StaffNotificationService` | Notificações internas |

## Regras de Negócio

### 1. Formulário de Contato

- Campos: nome, email, assunto, mensagem
- Assunto opções: GENERAL, ORDER, PRODUCT, RETURN, OTHER
- Não requer autenticação (público)
- Resposta por email

### 2. Status de Mensagens

| Status | Descrição |
|--------|-----------|
| PENDING | Aguardando resposta |
| IN_PROGRESS | Em atendimento |
| RESOLVED | Resolvido |
| CLOSED | Fechado |

### 3. Notificações

- Admin recebe notificação de nova mensagem
- Notificações por email ou push (configurável)
- SLA de resposta configurável

### 4. Respostas

- Respostas armazenadas na mesma thread
- Histórico completo preservado
- Email de notificação para cliente

## Request/Response Examples

### POST /api/contact
```json
{
  "name": "João Silva",
  "email": "joao@email.com",
  "subject": "ORDER",
  "message": "Preciso saber o status do meu pedido"
}
```

### POST /api/crm/messages/{id}/reply
```json
{
  "message": "Seu pedido foi enviado ontem..."
}
```

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `CONTACT_EMAIL` | Email para onde vão as mensagens | Sim |
| `CRM_SLA_HOURS` | SLA de resposta (horas) | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Enviar formulário de contato
- [CF] Responder mensagem
- [CF] Atualizar status

### Cenários de Falha
- [FE] Campos obrigatórios faltando
- [FE] Email inválido

---

## Bloco para MASTER_INDEX.md

```markdown
### 📞 CRM & Contact
- **Arquivo:** `docs/spec/crm-contact.md`
- **Domínio:** CRM
- **Descrição:** Formulário de contato, mensagens e suporte ao cliente
```
