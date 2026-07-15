# 🔗 Webhooks - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Webhooks** processa notificações assíncronas do Mercado Pago para eventos de pagamento e assinatura. Implementa validação de segurança via HMAC (X-Signature) com proteção anti-replay, garantindo que apenas notificações legítimas sejam processadas (Zero Trust).

### Problemas Resolvidos

- Polling ineficiente para verificar status de pagamentos
- Incapacidade de detectar mudanças de status em tempo real
- Vulnerabilidade a ataques de spoofing de webhook
- Falta de rastreabilidade de notificações recebidas
- Duplicação de processamento por falta de idempotência

### Objetivos

1. Processar notificações de pagamento em tempo real
2. Processar notificações de assinatura (created, updated, payment)
3. Validar assinatura HMAC de todas as notificações (anti-spoofing)
4. Proteção anti-replay (timestamp window de 5 minutos)
5. Idempotência (evitar processamento duplicado)
6. Atualizar status de pedidos e assinaturas automaticamente
7. Emitir notas fiscais automaticamente após pagamento aprovado

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant MP as Mercado Pago
    participant B as Backend API
    participant MS as MercadoPagoSecurityService
    participant O as OrderService
    participant S as SubscriptionService
    participant DB as Banco de Dados

    Note over MP, B: Webhook de Pagamento
    MP->>B: POST /api/webhooks/mercadopago
    B->>MS: Valida X-Signature (HMAC + timestamp)

    alt Assinatura Invalida
        MS-->>B: false
        B-->>MP: 403 Forbidden
    else Timestamp Expirado (>5min)
        MS-->>B: false (replay detectado)
        B-->>MP: 403 Forbidden
    else Assinatura Valida
        MS-->>B: true

        B->>MP: GET /v1/payments/{id}
        MP-->>B: Payment Details

        alt payment.approved
            B->>O: processPaymentApproved()
            O->>DB: Order => PAID
            O->>DB: Decrementa estoque
            O->>DB: Emite NF
        else payment.rejected
            B->>O: processPaymentRejected()
            O->>DB: Order => REJECTED
        else payment.refunded
            B->>O: processPaymentRefunded()
            O->>DB: Order => REFUNDED
        end

        B-->>MP: 200 OK
    end

    Note over MP, B: Webhook de Assinatura
    MP->>B: POST /api/webhooks/mercadopago
    B->>MS: Valida HMAC

    alt subscription.created
        B->>S: Vincula MP Subscription ID
    else subscription.updated
        B->>S: Atualiza status
    else subscription.payment
        B->>S: Processa pagamento de ciclo
    end

    B-->>MP: 200 OK
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | MercadoPagoSecurityService, OrderService, SubscriptionRenewalService, InvoiceService |

## APIs REST

### Mercado Pago Webhook (`/api/webhooks/mercadopago`) - Publico (HMAC validado)

| Metodo | Endpoint | Descricao |
|--------|----------|-----------|
| POST | `/api/webhooks/mercadopago` | Receber notificacoes de pagamento e assinatura |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `MercadoPagoSecurityService` | Validacao HMAC de assinaturas + anti-replay |
| `OrderService` | Processa notificacao de pagamento (PAID/REJECTED/REFUNDED) |
| `SubscriptionRenewalService` | Processa notificacoes de assinatura |
| `InvoiceService` | Emite NF automaticamente apos payment.approved |

## Regras de Negocio

### 1. Validacao de Seguranca (Zero Trust)

- Todas as requisicoes devem conter header `x-signature`
- HMAC-SHA256 calculado com segredo configurado em `MERCADO_PAGO_WEBHOOK_SECRET`
- Assinatura invalida -> 403 Forbidden (sem processamento)

### 2. Protecao Anti-Replay Attack

| Regra | Valor |
|-------|-------|
| `ts` (timestamp) | Unix timestamp em segundos, extraido do header `x-signature` |
| Janela de validade | 5 minutos (300 segundos) |
| Timestamp muito antigo (>5min) | Rejeita como replay |
| Timestamp no futuro (>5min) | Rejeita como manipulacao |
| Timestamp malformado | Rejeita com erro de parsing |

**Implementacao:**
```java
if (isValid) {
    long tsLong = Long.parseLong(timestamp);
    long currentTime = System.currentTimeMillis() / 1000;
    if (Math.abs(currentTime - tsLong) > 300) {
        // Replay attack detected or clock out of sync
        return false;
    }
}
```

**Cenarios de seguranca:**
- Timestamp valido dentro da janela de 5 minutos -> Processa webhook
- Timestamp > 5 minutos no passado -> Rejeita (possivel replay)
- Timestamp > 5 minutos no futuro -> Rejeita (possivel manipulacao)
- Timestamp malformado -> Rejeita com erro de parsing

### 3. Idempotencia

- Webhooks podem ser reenviados em caso de falha
- Processar apenas se status do recurso mudou
- Logging de todos os webhooks recebidos (data, action, recurso)

### 4. Webhook Events

#### Payment Topics
| Evento | Acao |
|--------|------|
| `payment.created` | Novo pagamento criado |
| `payment.updated` | Status do pagamento alterado |

#### Subscription Topics
| Evento | Acao |
|--------|------|
| `subscription.created` | Assinatura criada no MP |
| `subscription.updated` | Assinatura atualizada |
| `subscription.payment` | Pagamento de ciclo de assinatura |

### 5. Fluxo de Payment

1. Validar assinatura HMAC + timestamp
2. Buscar dados completos do pagamento na API MP (GET /v1/payments/{id})
3. Mapear `status_detail` para acao:
   - `accredited` -> Order = PAID
   - `rejected` -> Order = REJECTED
   - `refunded` -> Order = REFUNDED
4. Disparar efeitos colaterais (estoque, NF, comissao)

### 6. Fluxo de Subscription

1. Validar assinatura HMAC
2. Identificar `topic` e `action`
3. Atualizar subscription no banco conforme evento
4. Para `subscription.payment`, processar renewal

## Security Considerations

- Todo webhook validado por HMAC-SHA256
- Anti-replay com timestamp window de 5 minutos
- Requisicoes invalidas recebem 403 (nunca 404, para nao revelar existencia)
- Logging de todas as tentativas (validas e invalidas) para auditoria
- Rate limiting no endpoint de webhook

## Environment Variables

| Variavel | Descricao | Obrigatorio |
|----------|-----------|-------------|
| `MERCADO_PAGO_WEBHOOK_SECRET` | Secret para validar HMAC | Sim |
| `MERCADO_PAGO_ACCESS_TOKEN` | Token para API MP | Sim |

---

## Bloco para MASTER_INDEX.md

```markdown
### Webhooks
- **Arquivo:** `docs/spec/webhooks.md`
- **Dominio:** Infrastructure / Payment
- **Descricao:** Processamento de webhooks Mercado Pago (pagamentos e assinaturas) com validacao HMAC e anti-replay
```
