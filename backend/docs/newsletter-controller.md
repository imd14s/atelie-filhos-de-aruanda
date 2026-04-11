# Especificação: NewsletterController

## 1. Objetivo
API REST para gestão de assinantes de newsletter (e-mail marketing). Permite, verificação, cancelamento e gestão de assinantes.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/marketing/
├── NewsletterController.java
├── dto/
│   ├── NewsletterMessageResponse.java
│   ├── NewsletterTokenRequest.java
│   └── NewsletterSubscriberResponse.java
└── mapper/
    └── NewsletterMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `NewsletterService` - Lógica de gestão de assinantes

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/newsletter/subscriptions` | Assinar newsletter (usuário autenticado) |
| POST | `/api/newsletter/verifications` | Verificar token de inscrição |
| POST | `/api/newsletter/unsubscriptions` | Cancelar assinatura via token |
| GET | `/api/newsletter/subscribers` | Listar todos os assinantes (admin) |
| DELETE | `/api/newsletter/subscribers/{id}` | Remover assinante (admin) |

### Autenticação
- `subscriptions`: Requires JWT authentication
- `verifications`, `unsubscriptions`: Public endpoints
- `subscribers`, `delete`: Requires ADMIN role

### POST /api/newsletter/subscriptions

#### Request
Requires authenticated user (no body needed)

#### Response (NewsletterMessageResponse)
```json
{
  "message": "Assinatura realizada com sucesso! Você receberá nossas novidades por e-mail.",
  "email": "usuario@exemplo.com"
}
```

### POST /api/newsletter/verifications

#### Request (NewsletterTokenRequest)
```json
{
  "token": "abc123def456"
}
```

#### Response (NewsletterMessageResponse)
```json
{
  "message": "E-mail verificado com sucesso!"
}
```

### POST /api/newsletter/unsubscriptions

#### Request (NewsletterTokenRequest)
```json
{
  "token": "abc123def456"
}
```

#### Response (NewsletterMessageResponse)
```json
{
  "message": "Assinatura cancelada com sucesso."
}
```

### GET /api/newsletter/subscribers

#### Response (Page<NewsletterSubscriberResponse>)
```json
{
  "content": [
    {
      "id": "uuid-subscriber",
      "email": "email@exemplo.com",
      "subscribedAt": "2026-01-15T10:30:00",
      "verified": true,
      "unsubscribedAt": null
    }
  ]
}
```

### DELETE /api/newsletter/subscribers/{id}

#### Response
- **204 No Content:** Assinante removido

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Verificação** | Usuário precisa confirmar e-mail via token antes de receber campanhas |
| **Opt-in** | Assinatura apenas para usuários autenticados |
| **Opt-out** | Cancelamento via token sem necessidade de autenticação |
| **Soft delete** | Cancelamento marca data de unsubscribe sem excluir registro |
| **Motor de Envio** | Arquitetura Zero-Polling (Envio Instantâneo via Eventos) |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
