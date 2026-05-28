# Especificação: AbandonedCartController

## 1. Objetivo
API REST para gestão de configurações de carrinho abandonado. Permite visualizar e atualizar as configurações de recuperação de carrinhos abandonados.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/marketing/
├── AbandonedCartController.java
├── dto/
│   ├── AbandonedCartRequest.java
│   └── AbandonedCartConfigResponse.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Validation:** Jakarta Validation

## 4. Dependências Relacionadas
- `AbandonedCartService` - Lógica de recuperação de carrinhos

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/marketing/abandoned-carts` | Obter configuração atual |
| PUT | `/api/marketing/abandoned-carts` | Atualizar configuração |

### Autenticação
Requires ADMIN or STAFF role via `@PreAuthorize("hasRole('ADMIN') or hasRole('STAFF')")`

### GET /api/marketing/abandoned-carts

#### Response (AbandonedCartConfigResponse)
```json
{
  "enabled": true,
  "hoursAfterAbandonment": 1,
  "emailTemplateId": "uuid-template",
  "reminderSequence": [1, 24, 72]
}
```

### PUT /api/marketing/abandoned-carts

#### Request (AbandonedCartRequest)
```json
{
  "enabled": true
}
```

#### Response (AbandonedCartConfigResponse)
```json
{
  "enabled": true,
  "hoursAfterAbandonment": 1,
  "emailTemplateId": "uuid-template",
  "reminderSequence": [1, 24, 72]
}
```

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Enable** | Ativa/desativa recuperação de carrinhos |
| **Horas após abandono** | Tempo antes de iniciar sequência de e-mails |
| **Sequência de lembretes** | Intervalos em horas para envio de e-mails |
| **Template de e-mail** | ID do template de e-mail a ser utilizado |
| **Motor de Envio** | Arquitetura Zero-Polling (Gatilhos Reativos) |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
