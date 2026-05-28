# Especificação: Shipping Controller

## 1. Objetivo
API REST para cálculo de fretes e cotação de entregas. Fornece opções de envio com preços e prazos para diferentes transportadoras.

## 2. Localização no Projeto
```
backend/src/main/java/com/atelie/ecommerce/api/shipping/
├── controller/
│   └── ShippingController.java
└── dto/
    ├── ShippingQuoteRequest.java
    └── ShippingQuoteResponse.java
```

## 3. Tecnologias e Plugins
- **Framework:** Spring Boot 3.x
- **Validação:** Jakarta Validation
- **Logging:** SLF4J
- **Integração:** Melhor Envio, J3Flex (frete)

## 4. Dependências Relacionadas
- `ShippingService` - Orchestrator de cotação de frete

## 5. Contrato de Interface (API)

### Endpoints

| Método | Rota | Descrição |
|--------|------|-----------|
| POST | `/api/shipping/quotes` | Calcular cotação de frete |

### POST /api/shipping/quotes

**Autenticação:** Livre (público)

#### Request (ShippingQuoteRequest)
```json
{
  "cep": "01234567",
  "subtotal": 150.00,
  "provider": "melhor_envio",
  "items": [
    {
      "variantId": "uuid-variante",
      "quantity": 2,
      "weight": 0.5,
      "width": 20,
      "height": 15,
      "depth": 10
    }
  ]
}
```

#### Campo a Campo

| Campo | Tipo | Obrigatório | Descrição |
|-------|------|-------------|-----------|
| cep | String | Sim | CEP de destino (8 dígitos) |
| subtotal | BigDecimal | Sim | Valor total dos itens |
| provider | String | Não | Forçar provider específico (melhor_envio, j3flex) |
| items | List | Sim | Lista de itens para cálculo de cubagem |

#### Response (ShippingQuoteResponse)
```json
{
  "provider": "melhor_envio",
  "eligible": true,
  "freeShippingApplied": false,
  "shippingCost": 15.90,
  "freeShippingThreshold": 199.90,
  "options": [
    {
      "id": "service-id",
      "name": "Normal",
      "price": 15.90,
      "currency": "BRL",
      "deliveryTime": "3-5 dias úteis",
      "deliveryRange": "5-7",
      "company": "Correios"
    }
  ]
}
```

#### Responses
| Status | Descrição |
|--------|------------|
| 200 OK | Cotação calculada com sucesso |
| 400 Bad Request | CEP inválido |
| 422 Unprocessable Entity | Erro de validação |

## 6. Regras de Negócio

1. **Frete Grátis:** Aplicado automaticamente quando subtotal >= R$ 199,90
2. **Cubagem:** Cálculo automático baseado em dimensões e peso dos itens
3. **Timeout:** Provider alternativos consultados em caso de timeout
4. **Fallback:** Retorna opções vazias em caso de falha total

## 7. Providers Suportados

- **Melhor Envio:** Principal provider, cotação em tempo real
- **J3Flex:** Provider alternativo para fallback

## 8. Testes e Garantia de Qualidade

### Cenários de Sucesso
- [CF] Cotação com CEP válido
- [CF] Cotação comfrete grátis aplicado
- [CF] Cotação com múltiplas opções

### Cenários de Falha
- [FE] CEP inválido ou não encontrado
- [FI] Timeout do provider
- [FI] Provider fora do ar

## 9. Variáveis de Ambiente

| Variável | Descrição |
|----------|-----------|
| MELHOR_ENVIO_API_KEY | API Key Melhor Envio |
| J3FLEX_API_KEY | API Key J3Flex |
| FRETE_GRATIS_THRESHOLD | Valor para frete grátis (padrão: 199.90) |

---

*Última atualização: 06/04/2026*
*Documento gerado conforme skill docs.md*