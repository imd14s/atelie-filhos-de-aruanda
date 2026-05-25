# 🔐 RFC: 3DS 2.0 (three_ds_mode) — Challenge Flow via Mercado Pago

**Status:** Rascunho — aguardando revisão do usuário  
**Data:** 2026-05-24  
**Autor:** Análise arquitetural do codebase existente  
**Tarefa:** TAREFA 6 (task.md L238-255)  
**Branch sugerida:** `docs/rfc-3ds-mercadopago`

---

## 1. Objetivo

Adicionar suporte ao 3DS 2.0 (Three-Domain Secure) na integração Mercado Pago para aumentar a taxa de aprovação de pagamentos com cartão, especialmente para bandeiras/emissores brasileiros que exigem challenge do titular.

**Escopo desta RFC:** Documentação apenas. Nenhuma mudança de código é entregue nesta tarefa.

---

## 2. Contexto e Motivação

### 2.1 Por que 3DS?

- Emissores brasileiros (especialmente **Visa Débito**, **Elo Crédito/Débito**, **Amex** e alguns binários de **Mastercard**) rejeitam pagamentos sem challenge 3DS, retornando `cc_rejected_card_type_not_allowed` ou `cc_rejected_high_risk`.
- A API do Mercado Pago suporta `three_ds_mode` no payload de `/v1/payments`. Quando definido como `"optional"`, o MP avalia automaticamente se o challenge é necessário e retorna os dados para o frontend exibir.
- Sem 3DS, a taxa de aprovação para transações de alto valor ou cartões de débito fica significativamente abaixo do potencial.

### 2.2 Estado Atual do Codebase

**Zero código 3DS existe atualmente.** Nenhum dos seguintes elementos está implementado:

| Componente | Situação Atual |
|---|---|
| `three_ds_mode` no payload MP | Não enviado |
| `three_ds_info` na resposta MP | Não extraído |
| Challenge iframe no frontend | Não implementado |
| Status `pending_challenge` | Não tratado |
| Campo `redirect_url` / `resource_url` | Não propagado |

---

## 3. Fluxo End-to-End Proposto

### 3.1 Diagrama de Sequência

```mermaid
sequenceDiagram
    participant C as Cliente (Browser)
    participant F as Frontend (CheckoutPage)
    participant B as Backend API
    participant MP as Mercado Pago API

    Note over C, MP: Passo 1 — Checkout Normal
    C->>F: Submete dados do cartão
    F->>B: POST /api/checkout (paymentMethod: "card", token, installments, ...)
    B->>MP: POST /v1/payments (three_ds_mode: "optional", token, ...)

    alt Sem Challenge Necessário
        MP-->>B: { status: "approved", ... }
        B-->>F: CheckoutResponse { status: "approved" }
        F->>C: Tela de sucesso
    else Challenge Necessário
        MP-->>B: { status: "in_process", status_detail: "pending_challenge",<br/>three_ds_info: { res_type: "iframe", resource_url: "https://..." } }
        B-->>F: CheckoutResponse { status: "in_process",<br/>metadata.three_ds_info: { resource_url, res_type } }
        Note over F: Passo 2 — Exibir Challenge
        F->>C: Abre iframe com resource_url
        C->>MP: Completa autenticação no iframe
        MP-->>C: Callback/Redirect para página de sucesso
        Note over F, B: Passo 3 — Confirmar Pagamento
        MP->>B: POST /api/webhooks/mercadopago (status: approved)
        B->>B: Atualiza Order → PAID
        C->>F: Polling ou redirect → GET /api/orders/{id}
        F->>C: Exibe confirmação de pagamento
    end
```

### 3.2 Descrição dos Passos

1. **Request com `three_ds_mode: "optional"`** — O backend adiciona o campo no payload enviado ao MP. Isso instrui o MP a avaliar se 3DS é necessário para aquela transação.

2. **MP retorna challenge** — Quando o challenge é necessário, o MP retorna:
   - `status: "in_process"`
   - `status_detail: "pending_challenge"`
   - `three_ds_info.res_type`: Tipo de renderização (`"iframe"`)
   - `three_ds_info.resource_url`: URL do challenge a ser exibido em iframe

3. **Frontend abre iframe MP** — O CheckoutPage renderiza um iframe apontando para `resource_url`. O cliente completa a autenticação (senha do banco, token SMS, etc.) dentro do iframe.

4. **Callback/Redirect** — Após autenticação, o MP redireciona o iframe ou aciona webhook. O frontend detecta a conclusão via:
   - **Opção A (recomendada):** Polling — O frontend faz `GET /api/orders/{id}` a cada 3s por até 5 min, verificando se o status mudou para `PAID` ou `REJECTED`.
   - **Opção B:** Webhook + WebSocket — O backend notifica o frontend em tempo real (requer infraestrutura adicional; fora do escopo inicial).

5. **Backend re-consulta MP** — O webhook (`POST /api/webhooks/mercadopago`) já faz isso via `paymentService.findByExternalId()`. Nenhuma mudança na lógica do webhook é necessária para receber notificações de challenge completado.

---

## 4. Bandeiras e Emissores que Exigem 3DS

| Bandeira | Tipo | Risco sem 3DS | Observação |
|---|---|---|---|
| **Visa** | Débito | **ALTO** — Praticamente 100% de rejeição sem 3DS | Obrigatório para débito; crédito geralmente dispensa |
| **Elo** | Crédito e Débito | **ALTO** — Muitos emissores Elo exigem challenge | Especialmente para tickets > R$ 200 |
| **Mastercard** | Débito | **MÉDIO** — Depende do emissor | Maestro/Debit Mastercard frequentemente exigem |
| **Amex** | Crédito | **MÉDIO** — Amex SafeKey | Maior aprovação com 3DS |
| **Hipercard** | Crédito | **BAIXO** — Raramente exige | Mas pode para tickets altos |
| **Visa** | Crédito | **BAIXO** — Verified by Visa | Raramente exige, mas há ganho marginal |

**Recomendação:** Usar `three_ds_mode: "optional"` para **todos** os pagamentos com cartão. O MP decide automaticamente quando o challenge é necessário, sem impacto em transações que não precisam.

---

## 5. Mudanças Propostas

### 5.1 Backend — `MercadoPagoPaymentDriver.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriver.java`

**Local:** Dentro do bloco `if (isCardPayment)` (~L249-273), adicionar:

```java
// 3DS 2.0: Solicitar challenge quando o emissor exigir
mpRequest.put("three_ds_mode", "optional");
```

**Local:** Na extração da resposta (~L320-334), adicionar extração do `three_ds_info`:

```java
// 3DS: Extrair informações de challenge quando retornado pelo MP
if (mpResponse.get("three_ds_info") instanceof Map threeDsInfo) {
    result.put("three_ds_info", threeDsInfo);
}
```

**Impacto:** 2 linhas no payload de request, ~4 linhas na extração de response.

---

### 5.2 Backend — `MercadoPagoGatewayAdapter.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/infrastructure/payment/MercadoPagoGatewayAdapter.java`

**Local:** `mapToTransactionResult()` (~L210-227), propagar `three_ds_info`:

```java
// 3DS: Propagar challenge info do driver para TransactionResult
.threeDsInfo(payload.get("three_ds_info") instanceof Map tds 
    ? (Map<String, Object>) tds 
    : null)
```

**Impacto:** ~3 linhas.

---

### 5.3 Backend — `TransactionResult.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/domain/payment/model/TransactionResult.java`

Adicionar campo:

```java
private final Map<String, Object> threeDsInfo;
```

Com getter, builder method, e propagação no construtor.

**Impacto:** ~6 linhas (field + getter + builder + construtor).

---

### 5.4 Backend — `PaymentService.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/application/service/payment/PaymentService.java`

**Local:** `processPayment()` (~L112-132), propagar `three_ds_info` para `PaymentMetadata`:

```java
// 3DS: Propagar challenge info para o frontend
Map<String, Object> threeDsInfo = result.getThreeDsInfo();
metadata = new PaymentMetadata(..., threeDsInfo);
```

**Impacto:** ~2 linhas.

---

### 5.5 Backend — `PaymentMetadata.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/domain/payment/model/PaymentMetadata.java`

Adicionar campo:

```java
Map<String, Object> threeDsInfo  // null se não houver challenge
```

**Impacto:** Adição de 1 campo ao record.

---

### 5.6 Backend — `CheckoutResult.java` (Domain DTO)

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/domain/checkout/dto/CheckoutResult.java`

Adicionar campos à inner record `PaymentInfo`:

```java
public record PaymentInfo(
    String status, String provider, String externalId,
    String qrCode, String qrCodeUrl, String cardLastDigits,
    String cardBrand, Integer installments,
    // Novos campos 3DS:
    String threeDsResourceUrl,    // URL do challenge iframe
    String threeDsResType         // Tipo de renderização ("iframe")
) {}
```

**Impacto:** 2 campos novos no record.

---

### 5.7 Backend — `CheckoutService.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/application/service/checkout/CheckoutService.java`

**Local:** Construção do `CheckoutResult.PaymentInfo` (~L157-160), propagar dados 3DS:

```java
// 3DS: Extrair dados de challenge se presentes
String threeDsResourceUrl = null;
String threeDsResType = null;
if (payment.metadata() != null && payment.metadata().threeDsInfo() != null) {
    Map<String, Object> tds = payment.metadata().threeDsInfo();
    threeDsResourceUrl = (String) tds.get("resource_url");
    threeDsResType = (String) tds.get("res_type");
}

CheckoutResult.PaymentInfo paymentInfo = new CheckoutResult.PaymentInfo(
    payment.status(), "MERCADO_PAGO",
    payment.metadata() != null ? payment.metadata().externalId() : null,
    payment.metadata() != null ? payment.metadata().qrCode() : null,
    payment.metadata() != null ? payment.metadata().qrCodeBase64() : null,
    null, null, null,
    threeDsResourceUrl, threeDsResType
);
```

**Impacto:** ~8 linhas.

---

### 5.8 Backend — `CheckoutController.java`

**Arquivo:** `/backend/src/main/java/com/atelie/ecommerce/api/checkout/CheckoutController.java`

**Local:** Mapeamento de `CheckoutResult` → `CheckoutResponse` (~L62-76), propagar 3DS:

```java
// 3DS: Propagar challenge info para o DTO de resposta
String threeDsResourceUrl = paymentResult.threeDsResourceUrl();
String threeDsResType = paymentResult.threeDsResType();
```

Adicionar campos ao `PaymentMetadata` DTO da API (application layer).

**Impacto:** ~4 linhas + adição de campos ao `PaymentMetadata` record da application DTO.

---

### 5.9 Frontend — `payment.ts` (Types)

**Arquivo:** `/store/src/types/payment.ts`

Adicionar campos 3DS à interface `PaymentInfo.metadata`:

```typescript
export interface PaymentInfo {
  status: string;
  provider: string;
  amount: number;
  sandbox: boolean;
  metadata: {
    qr_code?: string;
    qr_code_base64?: string;
    external_id?: string;
    status_detail?: string;
    // Novos campos 3DS:
    three_ds_info?: {
      res_type: string;      // "iframe"
      resource_url: string;  // URL do challenge
    };
    [key: string]: unknown;
  };
}
```

**Impacto:** Aproveita o index signature `[key: string]: unknown` existente — pode funcionar sem mudança, mas adicionar a interface tipada melhora DX e segurança.

---

### 5.10 Frontend — `CheckoutPage.tsx` (Challenge Iframe)

**Arquivo:** `/store/src/pages/CheckoutPage.tsx`

Esta é a mudança mais complexa. Requer:

1. **Novo state para 3DS:**
   ```typescript
   const [threeDsChallenge, setThreeDsChallenge] = useState<{
     resourceUrl: string;
     resType: string;
   } | null>(null);
   ```

2. **Detecção de challenge na resposta do checkout:**
   ```typescript
   // Após orderService.createOrder(o):
   if (result.payment?.metadata?.three_ds_info?.resource_url) {
     setThreeDsChallenge({
       resourceUrl: result.payment.metadata.three_ds_info.resource_url,
       resType: result.payment.metadata.three_ds_info.res_type || 'iframe',
     });
     return; // Não mostrar sucesso ainda
   }
   ```

3. **Renderização do iframe de challenge:**
   ```tsx
   {threeDsChallenge && (
     <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/50">
       <iframe
         src={threeDsChallenge.resourceUrl}
         className="w-full max-w-md h-[500px] rounded-lg border-0"
         title="3DS Authentication"
       />
     </div>
   )}
   ```

4. **Polling de confirmação:** Após o iframe ser exibido, iniciar polling:
   ```typescript
   useEffect(() => {
     if (!threeDsChallenge || !successOrder?.orderId) return;
     
     const interval = setInterval(async () => {
       const order = await orderService.getOrderById(successOrder.orderId);
       if (order.status === 'PAID' || order.status === 'REJECTED') {
         setThreeDsChallenge(null);
         clearInterval(interval);
         // Atualizar UI conforme status
       }
     }, 3000);
     
     const timeout = setTimeout(() => {
       clearInterval(interval);
       setThreeDsChallenge(null);
       addToast('Tempo de autenticação expirado. Tente novamente.', 'error');
     }, 5 * 60 * 1000); // 5 min timeout
     
     return () => { clearInterval(interval); clearTimeout(timeout); };
   }, [threeDsChallenge]);
   ```

**Impacto:** ~50-70 linhas novas (state, detection, iframe render, polling logic).

---

### 5.11 Frontend — `paymentUtils.ts`

**Arquivo:** `/store/src/utils/paymentUtils.ts`

Adicionar mapeamento para status 3DS:

```typescript
case 'pending_challenge':
  return 'Autenticação do cartão necessária. Você será redirecionado.';
case 'in_process':
  return 'Pagamento em processamento. Aguarde a confirmação.';
```

**Impacto:** ~4 linhas.

---

### 5.12 Webhooks — Nenhuma Mudança Necessária

O `WebhookController` existente em `/backend/src/main/java/com/atelie/ecommerce/api/webhook/WebhookController.java` já:
1. Valida assinatura HMAC via `MercadoPagoSecurityService`
2. Busca o pagamento atualizado via `paymentService.findByExternalId(dataId, isLiveMode)`
3. Atualiza o status do pedido via `orderService.processPaymentNotification()`

Quando o challenge 3DS é completado, o MP envia uma notificação webhook com `status: "approved"` (ou `rejected`). O fluxo existente cobre este caso.

**Única consideração:** Garantir que o evento `notification_url` esteja configurado no payload (já é enviado em ~L160-163 do `MercadoPagoPaymentDriver`).

---

### 5.13 Dashboard — Nenhuma Mudança Necessária

A tela admin de pagamentos já exibe o `status` e `status_detail`. Quando um pagamento passa por challenge 3DS, os status `in_process` + `pending_challenge` já serão visíveis.

Opcionalmente, pode-se adicionar um badge visual "3DS" na lista de transações, mas isso é cosmético e fora do escopo.

---

## 6. Resumo de Mudanças por Arquivo

| Arquivo | Camada | Tipo | Linhas Estimadas |
|---|---|---|---|
| `MercadoPagoPaymentDriver.java` | Infrastructure | Modificação | ~6 |
| `MercadoPagoGatewayAdapter.java` | Infrastructure | Modificação | ~3 |
| `TransactionResult.java` | Domain | Modificação | ~6 |
| `PaymentMetadata.java` | Domain | Modificação | ~1 (campo no record) |
| `PaymentService.java` | Application | Modificação | ~2 |
| `CheckoutResult.java` | Domain DTO | Modificação | ~2 (campos no record) |
| `CheckoutService.java` | Application | Modificação | ~8 |
| `CheckoutController.java` | API | Modificação | ~4 |
| `PaymentMetadata.java` (app DTO) | Application DTO | Modificação | ~1 (campo no record) |
| `payment.ts` | Frontend Types | Modificação | ~5 |
| `CheckoutPage.tsx` | Frontend Page | Modificação | ~50-70 |
| `paymentUtils.ts` | Frontend Utils | Modificação | ~4 |
| **Total** | | | **~92-112** |

---

## 7. Matriz de Testes DDT

### 7.1 T01 — Happy Path (Challenge Completo)

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Cartão Visa Débito, emissor exige 3DS |
| **Entrada** | `POST /api/checkout` com `paymentMethod: "card"`, token de cartão débito |
| **Mock MP** | Retorna `{ status: "in_process", status_detail: "pending_challenge", three_ds_info: { res_type: "iframe", resource_url: "https://..." } }` |
| **Esperado Backend** | `CheckoutResponse` com `status: "in_process"` e `metadata.three_ds_info` preenchido |
| **Esperado Frontend** | Iframe de challenge exibido; após autenticação, polling detecta `PAID` |
| **Esperado Webhook** | Notificação recebida, status atualizado para `PAID` |

### 7.2 T02 — Happy Path (Sem Challenge)

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Cartão Visa Crédito, emissor não exige 3DS |
| **Entrada** | `POST /api/checkout` com `paymentMethod: "card"`, token de cartão crédito |
| **Mock MP** | Retorna `{ status: "approved", status_detail: "accredited" }` sem `three_ds_info` |
| **Esperado** | Fluxo normal — nenhuma mudança no comportamento atual |

### 7.3 ERR01 — Challenge Timeout

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Cliente não completa challenge em 5 minutos |
| **Entrada** | Challenge iframe exibido, nenhuma interação do usuário |
| **Esperado Frontend** | Após 5 min, polling cancelado, iframe fechado, toast de erro exibido |
| **Esperado Backend** | Nenhuma notificação webhook recebida; pedido permanece `PENDING` |
| **Ação Recomendada** | Botão "Tentar novamente" que re-submete o checkout |

### 7.4 ERR02 — Challenge Rejeitado pelo Emissor

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Cliente falha autenticação (senha errada 3x) |
| **Entrada** | Challenge completado, mas emissor recusa |
| **Mock MP Webhook** | Notificação com `status: "rejected"`, `status_detail: "cc_rejected_high_risk"` |
| **Esperado** | Polling detecta `REJECTED`; iframe fechado; mensagem amigável exibida |

### 7.5 ERR03 — PIX Não Afetado

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Pagamento PIX com `three_ds_mode: "optional"` no payload |
| **Entrada** | `POST /api/checkout` com `paymentMethod: "pix"` |
| **Esperado** | `three_ds_mode` não é incluído para PIX (validação `isCardPayment`); fluxo PIX inalterado |

### 7.6 SEC01 — Callback Forjado (Webhook Spoofing)

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Ataque envia webhook falso alegando challenge 3DS completado |
| **Entrada** | `POST /api/webhooks/mercadopago` com signature inválida |
| **Esperado** | `MercadoPagoSecurityService.validateSignature()` retorna `false`; response `403 Forbidden` |
| **Verificação** | Status do pedido **não** muda para `PAID` |

### 7.7 SEC02 — Resource URL Maliciosa

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Attacker manipula resposta do backend para injetar URL maliciosa no `three_ds_info.resource_url` |
| **Mitigação** | Frontend valida que `resource_url` pertence ao domínio do Mercado Pago (`*.mercadopago.com` ou `*.mercadolibre.com`) antes de renderizar iframe |
| **Implementação** | Regex/URL validation no `CheckoutPage.tsx` |

### 7.8 INT01 — Cartão Salvo (One-Click) + 3DS

| Aspecto | Detalhe |
|---|---|
| **Cenário** | Compra com cartão salvo (CVV modal) exige challenge |
| **Entrada** | `POST /api/checkout` com `cardId` + `securityCode` |
| **Esperado** | `three_ds_mode: "optional"` incluso; challenge exibido normalmente |
| **Observação** | O token gerado via `createCardToken()` funciona com 3DS da mesma forma |

---

## 8. Riscos e Mitigações

| Risco | Probabilidade | Impacto | Mitigação |
|---|---|---|---|
| Iframe bloqueado por CSP/X-Frame-Options | Média | Alto — Challenge não exibido | Configurar `Content-Security-Policy: frame-src *.mercadopago.com *.mercadolibre.com` |
| Timeout do challenge causa UX ruim | Média | Médio — Cliente confuso | Toast claro + botão "Tentar novamente"; polling com feedback visual |
| Emissores que não suportam 3DS falham com `three_ds_mode: "optional"` | Baixa | Médio | MP lida com fallback internamente; se necessário, mudar para `three_ds_mode: "not_supported"` para bins específicos |
| Aumento de latência (1 round-trip extra para challenge) | Alta | Baixo | Apenas quando challenge é necessário; UX similar a compra em outros e-commerces |
| Regressão em pagamentos que não precisam de 3DS | Baixa | Alto | T02 garante que fluxo sem challenge permanece inalterado |

---

## 9. Estimativa de Esforço

| Fase | Duração Estimada | Detalhes |
|---|---|---|
| **Backend (3DS fields + propagation)** | 2-3 horas | Adicionar campos em 8 arquivos, todos mudanças pequenas e bem-localizadas |
| **Frontend (Challenge iframe + polling)** | 4-6 horas | Lógica de state, renderização condicional, polling, timeout, error handling |
| **Testes DDT (8 cenários)** | 3-4 horas | 3 backend (T01, T02, ERR03) + 2 webhook (SEC01, ERR02) + 3 frontend (T01, ERR01, SEC02) |
| **Testes manuais sandbox** | 2-3 horas | Testar com cartões de débito sandbox, verificar iframe, webhook |
| **Revisão + ajustes** | 1-2 horas | Code review, correções |
| **Total** | **12-18 horas** | ~1.5-2.5 dias úteis |

---

## 10. Ordem de Implementação Sugerida

1. **Backend: campos 3DS no payload** — Adicionar `three_ds_mode: "optional"` no `MercadoPagoPaymentDriver` e propagar `three_ds_info` pela cadeia de response
2. **Backend: testes** — T01, T02, ERR03, SEC01
3. **Frontend: types + detection** — Atualizar `payment.ts`, adicionar state no `CheckoutPage`
4. **Frontend: challenge iframe + polling** — Renderização, timeout, polling
5. **Frontend: testes** — T01, ERR01, SEC02
6. **Integração sandbox** — Testar end-to-end com cartões débito sandbox
7. **CSP configuration** — Ajustar headers de segurança se necessário

---

## 11. Dependências

- **Nenhuma dependência externa nova** — Usa o mesmo SDK MP v2 já integrado
- **Sem necessidade de Payment Brick** — O challenge iframe é renderizado diretamente pela URL retornada pelo MP
- **Webhook já configurado** — `notification_url` já é enviado; o MP enviará notificação após challenge completado

---

## 12. Questões Abertas

1. **CSP headers:** O backend atualmente usa Spring Security. Precisamos verificar se há configuração de `Content-Security-Policy` com `frame-src` restritivo que bloquearia o iframe do MP.
2. **Sandbox testing:** O MP sandbox suporta simulação de challenge 3DS? Se não, testes manuais podem precisar de um cartão de teste específico.
3. **Experiência mobile:** O iframe de challenge funciona bem em dispositivos móveis? Pode ser necessário usar `res_type: "redirect"` como fallback para mobile.
4. **Ordem com status `in_process`:** Quando o challenge é exibido, a ordem já foi criada como `PENDING`. Precisamos definir se o status da ordem deve mudar para `IN_PROCESS` ou permanecer `PENDING` até a confirmação.

---

## 13. Referências

- [Mercado Pago — 3DS 2.0 Documentation](https://www.mercadopago.com.br/developers/pt/docs/checkout-api/additional-content/3ds/open-3ds)
- [Mercado Pago — API Reference: POST /v1/payments](https://www.mercadopago.com.br/developers/pt/reference/payments/_payments/post)
- `docs/spec/checkout-payment.md` — Arquitetura atual de checkout
- `docs/spec/webhooks.md` — Arquitetura de webhooks
- `task.md` L238-255 — Definição da TAREFA 6
