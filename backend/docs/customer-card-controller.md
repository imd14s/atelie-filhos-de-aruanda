# Especificação: Customer Card Controller

## 1. Objetivo
API REST para gestão de cartões de crédito salvos dos clientes via Mercado Pago. Permite listar, salvar e excluir cartões para facilitar futuras compras.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/payment/
├── CustomerCardController.java
└── dto/
    ├── CardResponse.java
    └── SaveCardRequest.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Validação:** Jakarta Validation
- **Segurança:** Spring Security com @PreAuthorize
- **Integração:** Mercado Pago (gestão de cartões)

## 4. Dependências Relacionadas
- `MercadoPagoCustomerClient` - Cliente HTTP do Mercado Pago
- `UserService` - Gestão de usuários

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/customer/cards` | Listar cartões salvos |
| POST | `/api/customer/cards` | Salvar novo cartão |
| DELETE | `/api/customer/cards/{cardId}` | Excluir cartão |

### Autenticação e Autorização

**Role:** CUSTOMER (anteriormente USER - corrigido em 06/04/2026)

| Endpoint | Autenticação | Roles |
|----------|--------------|-------|
| GET /cards | Obrigatória | CUSTOMER, ADMIN, EMPLOYEE |
| POST /cards | Obrigatória | CUSTOMER |
| DELETE /cards/{cardId} | Obrigatória | CUSTOMER |

### GET /api/customer/cards

#### Response (List<CardResponse>)
```json
[
  {
    "id": "card-id-123",
    "lastFourDigits": "1234",
    "cardType": "credit_card",
    "expirationMonth": 12,
    "expirationYear": 2027,
    "cardholderName": "JOAO SILVA",
    "issuer": "Visa",
    "error": false,
    "message": null
  }
]
```

### POST /api/customer/cards

#### Request (SaveCardRequest)
```json
{
  "token": "token-gerado-pelo-mp-js-sdk"
}
```

#### Responses
| Status | Descrição |
|--------|------------|
| 200 OK | Cartão salvo com sucesso |
| 422 Unprocessable Entity | Erro ao salvar cartão |
| 401 Unauthorized | Token inválido |

### DELETE /api/customer/cards/{cardId}

#### Response
- **204 No Content:** Cartão removido com sucesso

## 6. Regras de Negócio

1. **Tokenização:** Cartões são tokenizados via SDK JS do Mercado Pago (frontend)
2. **Customer ID:** Criado automaticamente no Mercado Pago se não existir
3. **Limite:** Máximo de 10 cartões por cliente

## 7. Fluxo de Salvar Cartão

1. Frontend captura dados do cartão via MercadoPago.js SDK
2. SDK retorna token (não expõe dados do cartão ao backend)
3. Backend envia token ao Mercado Pago para associação ao customer
4. Mercado Pago retorna card ID para armazenamento

## 8. Testes e Garantia de Qualidade

### Cenários de Sucesso
- [CF] Listar cartões (com e sem cartões salvos)
- [CF] Salvar cartão com token válido
- [CF] Excluir cartão existente

### Cenários de Falha
- [FE] Token inválido ou expirado
- [FE] Limite de cartões excedido
- [SA] Usuário tenta acessar cartões de outro

## 9. Variáveis de Ambiente

| Variável | Descrição |
|----------|-----------|
| MERCADO_PAGO_ACCESS_TOKEN | Token de acesso Mercado Pago |
| MERCADO_PAGO_CUSTOMER_ID | ID base do cliente (opcional) |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*