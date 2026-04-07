# Especificação: ProductQuestionController

## 1. Objetivo
API REST para gestão de perguntas de produtos. Permite fazer perguntas sobre produtos, listar perguntas do usuário e listar perguntas de um produto específico.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/marketing/
├── ProductQuestionController.java
├── dto/
│   ├── ProductQuestionRequest.java
│   └── ProductQuestionResponse.java
└── mapper/
    └── ProductQuestionMapper.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Segurança:** Spring Security com @PreAuthorize
- **Validation:** Jakarta Validation
- **MapStruct:** Conversão domínio <-> DTO

## 4. Dependências Relacionadas
- `ProductQuestionService` - Lógica de gestão de perguntas

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| GET | `/api/questions` | Listar perguntas do usuário |
| GET | `/api/questions/product/{productId}` | Listar perguntas de um produto |
| POST | `/api/questions` | Fazer nova pergunta |

### Autenticação
- `GET /questions`, `POST`: Requires JWT authentication
- `GET /product/{productId}`: Public endpoint

### GET /api/questions

#### Response (Page<ProductQuestionResponse>)
```json
{
  "content": [
    {
      "id": "uuid-pergunta",
      "productId": "uuid-produto",
      "userId": "uuid-usuario",
      "userName": "João Silva",
      "question": "Qual o tamanho da peça?",
      "answer": "P é 38, M é 40...",
      "createdAt": "2026-04-01T10:00:00",
      "answeredAt": "2026-04-02T14:30:00"
    }
  ]
}
```

### GET /api/questions/product/{productId}

Mesma estrutura, retorna perguntas públicas de um produto

### POST /api/questions

#### Request (ProductQuestionRequest)
```json
{
  "productId": "uuid-produto",
  "question": "Qual o tamanho da peça?"
}
```

#### Response (ProductQuestionResponse)
```json
{
  "id": "uuid-pergunta",
  "productId": "uuid-produto",
  "userId": "uuid-usuario",
  "userName": "João Silva",
  "question": "Qual o tamanho da peça?",
  "answer": null,
  "createdAt": "2026-04-06T15:00:00"
}
```

## 6. Regras de Negócio

| Regra | Descrição |
|-------|-----------|
| **Resposta** | Perguntas podem ser respondidas por admin/vendedor |
| **Status** | PENDING → ANSWERED |
| **Uma pergunta por usuário/produto** | Usuário só pode fazer uma pergunta por produto |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*
