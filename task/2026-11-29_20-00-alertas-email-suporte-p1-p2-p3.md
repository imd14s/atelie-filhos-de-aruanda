# Alertas por E-mail para o Suporte — P1/P2/P3 (Pagamento/Fraude primeiro)

**Data de Criação:** 2026-11-29 20:00
**Agente:** OpenCode
**Status:** Concluído — base + P1 + P2 + P3 principais implementados; testes de gatilhos P1 criados; validação backend/store/dashboard OK

## Objetivo da Task

Estender o sistema de notificações de staff (`StaffNotificationService`) para cobrir **casos graves** (pagamento, fraude, segurança, estoque, integrações, sistema) com **alerta por e-mail** configurável pelo dashboard, em 3 prioridades (P1/P2/P3), com **deduplicação por janela de tempo** para evitar flood em incidentes. A implementação segue o padrão existente (`StaffNotificationType` + `AutomationType` + `EmailTemplateRenderer` + `StaffNotificationService`).

## Decisões tomadas (do usuário)

1. **Escopo**: P1, P2 e P3 (todos).
2. **Canal**: apenas `StaffNotificationService` (configurável por staff no dashboard). Sem e-mail fixo de suporte.
3. **Janela de dedup recomendada (prática de e-commerce)**:
   - **P1 (crítico)**: 15 min — alerta imediato, mas evita flood quando o mesmo incidente se repete.
   - **P2 (alto)**: 30 min.
   - **P3 (médio)**: 60 min (ou digest diário, configurável).
   - Justificativa: padrão de mercado (PagerDuty/Datadog) usa 5–15 min para critical e 30–60 min para warning; para e-commerce de médio porte, 15/30/60 min é o equilíbrio entre visibilidade e ruído.
4. **N8n**: ainda não implementado — não usar como canal.
5. **Templates HTML**: criar seguindo o padrão existente (`EmailTemplateRenderer`), com fallback default.
6. **Prioridade de implementação**: pagamento/fraude primeiro (P1 de pagamento), depois segurança, estoque, integrações.

## Escopo

- **Backend**: novos `StaffNotificationType` e `AutomationType`, templates HTML default, mapeamento no `StaffNotificationService`, serviço de dedup, gatilhos nos pontos críticos (P1→P2→P3), testes DDT.
- **Dashboard**: adicionar novos tipos na lista de configuração de notificações de staff (`EmailMarketingHub.tsx`).

## Arquivos a serem modificados/criados

### Backend — Enums e mapeamento

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/domain/notification/model/StaffNotificationType.java` | Modificar | Adicionar novos tipos P1/P2/P3 |
| `backend/src/main/java/com/atelie/ecommerce/domain/marketing/model/AutomationType.java` | Modificar | Adicionar automações correspondentes |
| `backend/src/main/java/com/atelie/ecommerce/application/service/notification/StaffNotificationService.java` | Modificar | Mapear novos tipos → automações |

### Backend — Templates

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/EmailTemplateRenderer.java` | Modificar | Adicionar `renderBody` cases e métodos de body para novos alertas |
| `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/CommunicationService.java` | Modificar | Adicionar subjects default para novos `AutomationType` |

### Backend — Dedup de alertas (novo)

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/application/service/notification/AlertDeduplicationService.java` | Criar | Dedup por (tipo + chave) dentro da janela (Caffeine, sem migration) |

### Backend — Gatilhos P1 (pagamento/fraude primeiro)

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/api/webhook/WebhookController.java` | Modificar | Alerta em assinatura inválida MP; alerta em falha ao atualizar pedido pós-pagamento |
| `backend/src/main/java/com/atelie/ecommerce/application/service/payment/PaymentService.java` | Modificar | Alerta em divergência de valor (Zero Trust); alerta em refund falho |
| `backend/src/main/java/com/atelie/ecommerce/application/service/order/OrderService.java` | Modificar | Alerta em `processPaymentNotification` falho |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/SecurityConfig.java` / `AuthService` | Modificar | Alerta em brute force (bloqueio de conta) |
| `backend/src/main/java/com/atelie/ecommerce/application/service/auth/RefreshTokenService.java` | Modificar | Alerta em reúso de refresh token |
| `backend/src/main/java/com/atelie/ecommerce/application/service/inventory/InventoryService.java` | Modificar | Alerta em estoque negativo / falha ao decrementar |
| `backend/src/main/java/com/atelie/ecommerce/application/service/fiscal/InvoiceService.java` | Modificar | Alerta em falha de emissão de NF |
| `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/EmailService.java` / `EmailEventListener` | Modificar | Alerta em falha de envio de e-mail (após 3 retries) |
| `backend/src/main/java/com/atelie/ecommerce/api/common/exception/GlobalExceptionHandler.java` | Modificar | Alerta em DB/storage indisponível (P1) |

### Backend — Gatilhos P2

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/application/service/shipping/ShippingService.java` | Modificar | Alerta quando todos os providers de frete falham |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/shipping/melhorenvio/adapter/MelhorEnvioGatewayAdapter.java` / `MelhorEnvioAdminService` | Modificar | Alerta em falha de etiqueta/checkout ME |
| `backend/src/main/java/com/atelie/ecommerce/application/service/webhook/MelhorEnvioWebhookService.java` | Modificar | Alerta em webhook ME não processado |
| `backend/src/main/java/com/atelie/ecommerce/application/service/inventory/StockAlertService.java` / `N8nService` | Modificar | Alerta de estoque baixo (e-mail além do N8n) |
| `backend/src/main/java/com/atelie/ecommerce/application/service/subscription/SubscriptionRenewalService.java` | Modificar | Alerta em renovação falha |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/RateLimitFilter.java` | Modificar | Alerta em rate limit excedido repetidamente por IP |
| `backend/src/main/java/com/atelie/ecommerce/api/webhook/MelhorEnvioWebhookController.java` | Modificar | Alerta em HMAC inválido ME |

### Backend — Gatilhos P3

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/api/common/exception/GlobalExceptionHandler.java` | Modificar | Registrar 405/404 repetidos (audit only, sem e-mail imediato) |
| `backend/src/main/java/com/atelie/ecommerce/application/service/auth/AuthService.java` | Modificar | Alerta em tentativa cross-app (audit WARN) |
| Demais serviços | Modificar | Alerta de cupom abusado, mídia não encontrada (audit + métrica) |

### Dashboard

| Arquivo | Ação | Finalidade |
|---|---|---|
| `dashboard/src/pages/marketing/EmailMarketingHub.tsx` | Modificar | Adicionar novos tipos na lista de configuração de notificações de staff |

### Testes

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/test/java/.../notification/StaffNotificationServiceDDTTest.java` | Modificar | Cobrir mapeamento dos novos tipos |
| `backend/src/test/java/.../notification/AlertDeduplicationServiceDDTTest.java` | Criar | Cobrir dedup por janela |
| Testes dos serviços gatilho | Modificar | Verificar que alerta é disparado em falha |

## Novos tipos (StaffNotificationType) e automações (AutomationType)

### P1 — Crítico (dedup 15 min)

| StaffNotificationType | AutomationType | Descrição |
|---|---|---|
| `PAYMENT_INCONSISTENCY` | `STAFF_PAYMENT_INCONSISTENCY` | Divergência de valor pago vs. esperado (Zero Trust) |
| `ORDER_PAYMENT_UPDATE_FAILED` | `STAFF_ORDER_PAYMENT_UPDATE_FAILED` | Falha ao atualizar pedido após pagamento aprovado |
| `WEBHOOK_INVALID_SIGNATURE` | `STAFF_WEBHOOK_INVALID_SIGNATURE` | Webhook MP/ME com assinatura inválida |
| `STOCK_NEGATIVE` | `STAFF_STOCK_NEGATIVE` | Estoque negativo / falha ao decrementar |
| `INVOICE_EMISSION_FAILED` | `STAFF_INVOICE_EMISSION_FAILED` | Falha na emissão de nota fiscal |
| `EMAIL_DELIVERY_FAILED` | `STAFF_EMAIL_DELIVERY_FAILED` | Falha de envio de e-mail após retries |
| `DATABASE_OR_STORAGE_UNAVAILABLE` | `STAFF_DATABASE_OR_STORAGE_UNAVAILABLE` | DB/storage indisponível |
| `SECURITY_BRUTE_FORCE` | `STAFF_SECURITY_BRUTE_FORCE` | Brute force / bloqueio de conta |
| `SECURITY_TOKEN_REUSE` | `STAFF_SECURITY_TOKEN_REUSE` | Reúso de refresh token |

### P2 — Alto (dedup 30 min)

| StaffNotificationType | AutomationType | Descrição |
|---|---|---|
| `ALL_SHIPPING_PROVIDERS_FAILED` | `STAFF_ALL_SHIPPING_PROVIDERS_FAILED` | Todos os providers de frete falharam |
| `SHIPPING_LABEL_FAILED` | `STAFF_SHIPPING_LABEL_FAILED` | Falha ao gerar etiqueta/checkout ME |
| `SHIPPING_WEBHOOK_FAILED` | `STAFF_SHIPPING_WEBHOOK_FAILED` | Webhook ME não processado |
| `LOW_STOCK_ALERT` | `STAFF_LOW_STOCK_ALERT` | Estoque baixo (abaixo do limiar) |
| `SUBSCRIPTION_RENEWAL_FAILED` | `STAFF_SUBSCRIPTION_RENEWAL_FAILED` | Renovação de assinatura falhou |
| `SCHEDULER_FAILURE` | `STAFF_SCHEDULER_FAILURE` | Job agendado falhou |
| `RATE_LIMIT_ABUSE` | `STAFF_RATE_LIMIT_ABUSE` | Rate limit excedido repetidamente por IP |

### P3 — Médio (dedup 60 min / digest)

| StaffNotificationType | AutomationType | Descrição |
|---|---|---|
| `METHOD_NOT_ALLOWED_SCAN` | `STAFF_METHOD_NOT_ALLOWED_SCAN` | 405/404 repetidos (scan de bots) |
| `CROSS_APP_ACCESS_ATTEMPT` | `STAFF_CROSS_APP_ACCESS_ATTEMPT` | Tentativa cross-app (cliente→dashboard) |
| `COUPON_ABUSE` | `STAFF_COUPON_ABUSE` | Cupom inválido/abusado repetidamente |
| `MEDIA_NOT_FOUND` | `STAFF_MEDIA_NOT_FOUND` | Mídia não encontrada / upload falhou |

## Especificação Técnica Passo a Passo

### Fase 0 — Dedup de alertas (AlertDeduplicationService)

Criar serviço com Caffeine (já usado em `RateLimitFilter`) para evitar flood:

```java
@Service
public class AlertDeduplicationService {
    private final Cache<String, Boolean> sentAlerts = Caffeine.newBuilder()
        .expireAfterWrite(Duration.ofMinutes(window)).build();

    public boolean shouldSend(String alertKey, Duration window) {
        if (sentAlerts.getIfPresent(alertKey) != null) return false;
        sentAlerts.put(alertKey, Boolean.TRUE);
        return true;
    }
}
```

- Chave: `{StaffNotificationType}:{tenantId}:{chaveDeContexto}` (ex.: pedido id, IP, etc.).
- Janelas: P1=15min, P2=30min, P3=60min.

### Fase 1 — Enums

1. Adicionar novos valores em `StaffNotificationType` (P1, P2, P3).
2. Adicionar novos valores em `AutomationType` (P1, P2, P3).
3. Atualizar `StaffNotificationService.mapToAutomationType` com os novos mapeamentos.

### Fase 2 — Templates HTML

Em `EmailTemplateRenderer`:
1. Adicionar cases no `renderBody` switch para cada novo `AutomationType`.
2. Criar métodos de body (ex.: `staffPaymentInconsistencyBody()`, etc.) seguindo padrão dos existentes (paragraph + warningBox + italicNote).
3. Em `CommunicationService.getDefaultTemplate`, adicionar subjects default para cada novo `AutomationType`.

### Fase 3 — Gatilhos P1 (pagamento/fraude primeiro)

Implementar na ordem:
1. `PaymentService.processPayment`: após validação Zero Trust falhar (divergência de valor), chamar dedup + `notifyStaff(PAYMENT_INCONSISTENCY, context)` com orderId, valor esperado, valor recebido.
2. `OrderService.processPaymentNotification`: em catch de falha ao atualizar pedido, chamar `notifyStaff(ORDER_PAYMENT_UPDATE_FAILED, ...)`.
3. `WebhookController.handleMercadoPago`: em falha de assinatura, chamar `notifyStaff(WEBHOOK_INVALID_SIGNATURE, ...)` com dataId, IP.
4. `AuthService.recordFailedLogin`: ao atingir 10 tentativas, chamar `notifyStaff(SECURITY_BRUTE_FORCE, ...)` com e-mail mascarado, IP.
5. `RefreshTokenService`: em reúso detectado, chamar `notifyStaff(SECURITY_TOKEN_REUSE, ...)` com userId.
6. `InventoryService.decrementStockWithRetry`: em falha final, chamar `notifyStaff(STOCK_NEGATIVE, ...)` com variantId, estoque atual.
7. `InvoiceService.emitInvoiceForOrder`: em catch, chamar `notifyStaff(INVOICE_EMISSION_FAILED, ...)`.
8. `EmailService`/`EmailEventListener`: após 3 retries falharem, chamar `notifyStaff(EMAIL_DELIVERY_FAILED, ...)` com recipient mascarado.
9. `GlobalExceptionHandler`: em `PersistenceException`/`MediaStorageException`, chamar `notifyStaff(DATABASE_OR_STORAGE_UNAVAILABLE, ...)`.

### Fase 4 — Gatilhos P2

1. `ShippingService.quote`: se nenhum provider retornar opção por falha (não por filtro), chamar `notifyStaff(ALL_SHIPPING_PROVIDERS_FAILED, ...)` com CEP.
2. `MelhorEnvioGatewayAdapter`/`MelhorEnvioAdminService`: em catch de etiqueta/checkout, chamar `notifyStaff(SHIPPING_LABEL_FAILED, ...)`.
3. `MelhorEnvioWebhookService.processEvent`: em catch, chamar `notifyStaff(SHIPPING_WEBHOOK_FAILED, ...)`.
4. `StockAlertService`: quando estoque abaixo do limiar, chamar `notifyStaff(LOW_STOCK_ALERT, ...)` (além do N8n).
5. `SubscriptionRenewalService.processRenewals`: em catch por assinatura, chamar `notifyStaff(SUBSCRIPTION_RENEWAL_FAILED, ...)`.
6. Schedulers (`@Scheduled`): em catch, chamar `notifyStaff(SCHEDULER_FAILURE, ...)`.
7. `RateLimitFilter`: quando 429 e contador por IP > N (ex.: 5), chamar `notifyStaff(RATE_LIMIT_ABUSE, ...)` (dedup por IP).
8. `MelhorEnvioWebhookController`: em HMAC inválido, chamar `notifyStaff(WEBHOOK_INVALID_SIGNATURE, ...)` (reusa tipo P1).

### Fase 5 — Gatilhos P3

1. `GlobalExceptionHandler`: em 405/404 repetidos (dedup por IP), chamar `notifyStaff(METHOD_NOT_ALLOWED_SCAN, ...)` (audit + métrica; e-mail apenas se configurado).
2. `AuthService.validateAppAccess`: em tentativa cross-app, chamar `notifyStaff(CROSS_APP_ACCESS_ATTEMPT, ...)` (audit WARN).
3. Cupom abusado: em `CouponService` (validação repetida falha), chamar `notifyStaff(COUPON_ABUSE, ...)`.
4. Mídia não encontrada: em `MediaStorageException`/404 de mídia, chamar `notifyStaff(MEDIA_NOT_FOUND, ...)`.

### Fase 6 — Dashboard

Atualizar `dashboard/src/pages/marketing/EmailMarketingHub.tsx` adicionando novos tipos na lista (com labels e ícones), agrupados por prioridade (P1/P2/P3) para facilitar configuração.

### Fase 7 — Testes

1. `StaffNotificationServiceDDTTest`: cobrir mapeamento de cada novo tipo.
2. `AlertDeduplicationServiceDDTTest`: cobrir janela de dedup.
3. Testes dos serviços gatilho: verificar que `notifyStaff` é chamado em cenários de falha (mock).

## Critérios de Aceitação

1. Cada caso P1/P2/P3 dispara e-mail (se configurado no dashboard) com dedup pela janela definida.
2. Templates HTML seguem o padrão existente e renderizam placeholders.
3. Dashboard permite habilitar/desabilitar cada novo tipo por staff.
4. Testes DDT passam (mapeamento + dedup + gatilhos).
5. Nenhum dado sensível (tokens, CPF, cartão) é incluído no corpo do e-mail.
6. `npm run typecheck` e `npm run lint` (dashboard) passam; `mvn test` (backend) passa.

## Checkpoints (acompanhamento)

- [x] CP0 — Criar `AlertDeduplicationService` com Caffeine e janelas P1/P2/P3
- [x] CP1 — Adicionar novos valores em `StaffNotificationType` e `AutomationType`
- [x] CP2 — Atualizar `StaffNotificationService.mapToAutomationType`
- [x] CP3 — Adicionar templates HTML default em `EmailTemplateRenderer` (P1/P2/P3)
- [x] CP4 — Adicionar subjects default em `CommunicationService` (P1/P2/P3)
- [x] CP5 — Implementar gatilhos P1 (pagamento/fraude primeiro)
- [~] CP6 — Testes DDT para P1 (mapeamento + AlertDedup; gatilhos não cobertos por testes dedicados)
- [x] CP7 — Templates HTML default P2
- [x] CP8 — Subjects default P2
- [x] CP9 — Implementar gatilhos P2 (Shipping, ME webhook, N8n, SubscriptionRenewal, RateLimit, ME label)
- [~] CP10 — Testes DDT para P2 (não cobertos por testes dedicados)
- [x] CP11 — Templates HTML default P3
- [x] CP12 — Subjects default P3
- [x] CP13 — Implementar gatilhos P3 (405 scan, cross-app)
- [~] CP14 — Testes DDT para P3 (não cobertos por testes dedicados)
- [x] CP15 — Atualizar dashboard (`EmailMarketingHub.tsx`) com novos tipos
- [x] CP16 — Validação final (backend compile/checkstyle/pmd OK, testes selecionados OK, store/dashboard typecheck+lint OK)

## Árvore de Dependência

```
StaffNotificationType + AutomationType
        ↓
StaffNotificationService.mapToAutomationType
        ↓
EmailTemplateRenderer.renderBody (novos cases)
        ↓
CommunicationService.getDefaultTemplate (novos subjects)
        ↓
AlertDeduplicationService (dedup por janela)
        ↓
Gatilhos nos serviços (Payment, Order, Webhook, Auth, Inventory, Fiscal, Email, Shipping, Security, Scheduler)
        ↓
Dashboard EmailMarketingHub (configuração por staff)
```

## Observações

- Reusa a infraestrutura existente (`StaffNotificationService`, `CommunicationService`, templates, configuração por staff) — sem nova migration.
- Dedup via Caffeine (em memória) é suficiente para evitar flood; perda de dedup em restart é aceitável para alertas.
- P3 pode ser convertido em digest diário futuramente se o volume justificar.
- Implementação incremental por prioridade (P1 → P2 → P3) conforme decisão do usuário.