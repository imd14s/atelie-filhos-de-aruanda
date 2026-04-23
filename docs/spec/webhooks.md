# 🔗 Webhooks - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Webhooks** é responsável por receber e processar notificações assíncronas do Mercado Pago (pagamentos e assinaturas). Implementa validação de segurança via HMAC para garantir que apenas notificações legítimas sejam processadas (Zero Trust).

### Problemas Resolvidos

- Polling ineficiente para verificar status de pagamentos
- 无法 detectar falhas de pagamento em tempo real
- Vulnerabilidade a ataques de spoofing de webhook
- Falta de rastreabilidade de notificações

### Objetivos

1. Processar notificações de pagamento em tempo real
2. Processar notificações de assinatura (criação, atualização, cancelamento)
3. Validar assinatura HMAC de todas as notificações
4. Atualizar status de pedidos e assinaturas automaticamente
5. Emitir notas fiscais automaticamente após pagamento aprovado

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant MP as Mercado Pago
    participant B as Backend API
    participant O as OrderService
    participant S as SubscriptionService
    participant DB as Banco de Dados

    Note over MP, B: Fluxo: Payment Webhook
    MP->>B: POST /api/webhooks/mercadopago
    B->>B: Valida X-Signature (HMAC)
    B->>B: Se inválida → 403 Forbidden
    
    B->>MP: GET /api/payments/{id}
    MP-->>B: Payment Details
    
    alt Payment Approved
        B->>O: processPaymentNotification()
        O->>DB: Order → PAID
        O->>DB: Decrementa estoque
        O->>DB: Emite NF
        O->>DB: Registra Comissão (se affiliate)
    else Payment Rejected
        B->>O: processPaymentNotification()
        O->>DB: Order → REJECTED
    end
    
    B-->>MP: 200 OK

    Note over MP, B: Fluxo: Subscription Webhook
    MP->>B: POST /api/webhooks/mercado-pago/subscription
    B->>B: Valida X-Signature (HMAC)
    
    alt subscription.created
        B->>S: Vincula MP Subscription ID
    else subscription.updated
        B->>S: Atualiza status
    else subscription.cancelled
        B->>S: Cancela assinatura
    end
    
    B-->>MP: 200 OK
```

## APIs REST

### Payment Webhook (`/api/webhooks/mercadopago`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/webhooks/mercadopago` | Receber notificação de pagamento |

### Subscription Webhook (`/api/webhooks/mercado-pago/subscription`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/webhooks/mercado-pago/subscription` | Receber notificação de assinatura |

## Headers Required

| Header | Obrigatório | Descrição |
|--------|--------------|-----------|
| `x-signature` | Sim | HMAC SHA256 da payload |
| `x-request-id` | Sim | ID da requisição MP |

## Topics Suportados

### Payment Topics
| Topic | Ação |
|-------|------|
| `payment.created` | Novo pagamento |
| `payment.updated` | Status alterado |

### Subscription Topics
| Topic | Ação |
|-------|------|
| `subscription.created` | Assinatura criada |
| `subscription_preapproval.created` | Pré-aprovação criada |
| `subscription.updated` | Assinatura atualizada |
| `subscription_preapproval.updated` | Pré-aprovação atualizada |
| `subscription.cancelled` | Assinatura cancelada |
| `payment` | Pagamento de assinatura |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `MercadoPagoSecurityService` | Validação HMAC de assinaturas |
| `OrderService` | Processa notificação de pagamento |
| `SubscriptionRenewalService` | Processa notificação de assinatura |
| `InvoiceService` | Emite NF automaticamente |

## Regras de Negócio

### 1. Validação de Segurança (Zero Trust)

- Todas as requisições devem conter `x-signature` e `x-request-id`
- HMAC calculado com segredo configurado em variável de ambiente
- Assinatura inválida = 403 Forbidden (sem processamento)

### 1.1 Proteção Anti-Replay Attack

O sistema implementa proteção contra ataques de replay através da validação do timestamp na assinatura:

| Regra | Valor | Descrição |
|-------|-------|-----------|
| `ts` (timestamp) | Unix timestamp em segundos | Extraído do header `x-signature` |
| Janela de validade | 5 minutos (300 segundos) | Rejeita webhooks muito antigos |
| Erro de sincronismo | > 5 minutos | Rejeita como replay ou clock desalinhado |

**Implementação** (`MercadoPagoSecurityService`):
```java
// Anti-Replay Attack: Validate timestamp is not older than 5 minutes
if (isValid) {
    long tsLong = Long.parseLong(timestamp);
    long currentTime = System.currentTimeMillis() / 1000;
    if (Math.abs(currentTime - tsLong) > 300) { // 5 minutes window
        log.warn("[SECURITY] Replay attack detected or clock out of sync.");
        return false;
    }
}
```

**Cenários de segurança**:
- ✅ Timestamp válido dentro da janela de 5 minutos → Processa webhook
- ❌ Timestamp > 5 minutos no passado → Rejeita (possível replay)
- ❌ Timestamp > 5 minutos no futuro → Rejeita (possível manipulação)
- ❌ Timestamp malformado → Rejeita com erro de parsing

### 2. Idempotência

- Webhooks podem ser reenviados em caso de falha
- Processar apenas se status mudou (evitar duplicação)
- Logging de todos os webhooks recebidos

### 3. Fluxo de Payment

1. Validar assinatura
2. Buscar dados do pagamento na API MP
3. Se `status_detail = accredited` → Order = PAID
4. Se `status_detail = rejected` → Order = REJECTED
5. Se `status_detail = refunded` → Order = REFUNDED

### 4. Fluxo de Subscription

1. Validar assinatura
2. Mapear topic para ação
3. Atualizar subscription no banco
4. Disparar eventos se necessário

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MERCADO_PAGO_WEBHOOK_SECRET` | Secret para validar HMAC | Sim |
| `MERCADO_PAGO_ACCESS_TOKEN` | Token para API MP | Sim |

## Testes DDT

### Cenários de Sucesso
- [CF] Webhook com assinatura válida → 200 OK
- [CF] Payment approved → Order atualizada para PAID
- [CF] Subscription created → MP ID vinculado

### Cenários de Falha
- [SA] Webhook sem assinatura → 403 Forbidden
- [SA] Webhook com assinatura inválida → 403 Forbidden
- [SA] Webhook com request-id de outro ambiente → 403 Forbidden
- [SA] Webhook com timestamp expirado (> 5 minutos) → 403 Forbidden (Anti-Replay)
- [SA] Webhook com timestamp no futuro (> 5 minutos) → 403 Forbidden (Anti-Replay)

---

## Bloco para MASTER_INDEX.md

```markdown
### 🔗 Webhooks
- **Arquivo:** `docs/spec/webhooks.md`
- **Domínio:** Infrastructure / Payment
- **Descrição:** Processamento de webhooks Mercado Pago (pagamentos e assinaturas) com validação HMAC
```
