# Especificação: EmailCampaignController

## 1. Objetivo
API REST para gestão de campanhas de e-mail marketing. Permite criar, listar, atualizar, iniciar, cancelar e deletar campanhas de e-mail.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/marketing/
├── EmailCampaignController.java
├── dto/
│   ├── EmailCampaignRequest.java
│   ├── EmailCampaignResponse.java
│   └── CampaignStatusUpdateRequest.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Validation:** Jakarta Validation

## 4. Dependências Relacionadas
- `EmailCampaignService` - Lógica de gestão de campanhas

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/marketing/campaigns` | Criar nova campanha |
| GET | `/api/marketing/campaigns` | Listar todas as campanhas |
| GET | `/api/marketing/campaigns/{id}` | Buscar campanha por ID |
| PATCH | `/api/marketing/campaigns/{id}/status` | Iniciar/cancelar campanha |
| PUT | `/api/marketing/campaigns/{id}` | Atualizar campanha |
| DELETE | `/api/marketing/campaigns/{id}` | Deletar campanha |

### Autenticação
Requires ADMIN or EMPLOYEE role via `@PreAuthorize("hasRole('ADMIN') or hasRole('EMPLOYEE')")`

### POST /api/marketing/campaigns

#### Request (EmailCampaignRequest)
```json
{
  "name": "Promoção Páscoa",
  "subject": "50% de desconto em peças selecionadas!",
  "content": "<h1>Oferta especial...</h1>",
  "targetSegment": "ALL",
  "scheduledAt": "2026-04-15T10:00:00",
  "templateId": "uuid-template"
}
```

#### Response (EmailCampaignResponse)
```json
{
  "id": "uuid-campanha",
  "name": "Promoção Páscoa",
  "subject": "50% de desconto em peças selecionadas!",
  "status": "DRAFT",
  "targetSegment": "ALL",
  "scheduledAt": "2026-04-15T10:00:00",
  "templateId": "uuid-template",
  "createdAt": "2026-04-06T10:00:00",
  "sentAt": null
}
```

### GET /api/marketing/campaigns

#### Response (Page<EmailCampaignResponse>)
```json
{
  "content": [
    {
      "id": "uuid-campanha",
      "name": "Promoção Páscoa",
      "subject": "...",
      "status": "SENT",
      "targetSegment": "ALL",
      "createdAt": "2026-04-06T10:00:00",
      "sentAt": "2026-04-15T10:00:00"
    }
  ]
}
```

### PATCH /api/marketing/campaigns/{id}/status

#### Request (CampaignStatusUpdateRequest)
```json
{
  "action": "EMPLOYEE"
}
```

#### Actions
| Ação | Descrição |
|------|-----------|
| EMPLOYEE | Inicia o envio da campanha |
| CANCEL | Cancela a campanha (se ainda não enviada) |

### DELETE /api/marketing/campaigns/{id}

#### Response
- **204 No Content:** Campanha deletada

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Status** | DRAFT → SCHEDULED → SENDING → SENT ou CANCELLED |
| **Segmentos** | ALL, NEW_CUSTOMERS, INACTIVE, SPECIFIC_LIST |
| **Agendamento** | Campanhas podem ser agendadas para data futura |
| **Template** | ID do template de e-mail a ser utilizado |
| **Motor de Envio** | Arquitetura Zero-Polling (Envio Assíncrono via TaskScheduler) |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
