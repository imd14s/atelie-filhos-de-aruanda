# 📋 Plano de Execução — Correções da Auditoria Mercado Pago

**Origem:** `docs/AUDIT_MERCADOPAGO_2026-05-24.md` (worktree `audit/mercadopago-payment`).
**Contexto:** Migração para VPS Hostinger com Caddy/Traefik (sem Koyeb/Cloudflare).
**Branch base de todas as tarefas:** `dev` (HEAD atual `7cd000363`).

## ✅ Status (2026-05-25)

| Task | Branch | Tests | Merge |
|---|---|---|---|
| T01 | `fix/webhook-data-id-normalization` | 24/24 + integration 2/2 | ✅ `91e5e8e33` |
| T02 | `fix/mp-driver-duplicate-search-call` (bundled em T05) | 89/89 (driver bundle) | ✅ `0b32d3216` |
| T03 | `feat/webhook-ipn-form-encoded` | 33/33 webhook + 24/24 security | ✅ `5b4a13faa` |
| T04 | `feat/mp-category-mapping` | 62/62 (mapper + adapter) | ✅ `d2996820b` |
| T05 | `fix/mp-idempotency-key-attempt` (bundle) | 89/89 (driver bundle) | ✅ `0b32d3216` |
| T06 | bundle | 89/89 (driver bundle) | ✅ `0b32d3216` |
| T07 | `fix/mp-notification-url-validation` | BE 38/38 + FE 14/14 | ✅ `f90263007` |
| T08 | `fix/forward-headers-trusted-proxies` | 9/9 | ✅ `689f7f59a` |
| T09 | `perf/payment-context-cache` | 10/10 | ✅ `2d9577813` |
| T10 | `fix/mp-script-injection-idempotent` | 5/5 useMercadoPago | ✅ `abb5c90e3` |

## ⚙️ Regras gerais (obrigatórias)

Toda tarefa segue **`.agents/workflows/pre.md`** e **`.agents/skills/ddt.md`**:

1. **Worktree isolado:** `git worktree add -b <branch> ../<dir> dev`. Trabalhar via `cd ../<dir>`.
2. **TDD primeiro:** escrever o teste DDT → falhar → implementar → passar → refatorar.
3. **Padrão DDT:** matriz tipada (`Record` em Java, `readonly` array em TS) com `scenarioId`, `description`, `securityLevel: 'LOW'|'MEDIUM'|'HIGH'|'CRITICAL'`, `expectedErrorType`. Inclui XSS, SQL injection, RBAC, boundary, isolamento de tenant quando aplicável.
4. **Validação local:** rodar testes específicos da tarefa + `./pre-push.sh`.
5. **Documentação:** ao terminar, registrar em `docs/MEMORIA.md` o problema, solução, testes, lição aprendida.
6. **Hierarquia:** Banco → testes backend → backend → testes frontend → frontend.
7. **Sem merge automático em `dev`:** aguardar aprovação do usuário.
8. **Sem modificar `pre-push.sh`, `checkstyle.xml`, `pmd.xml`, `eslint.config.js`.**

## 🔀 Mapa de conflitos de arquivos

| Arquivo | Tarefas que tocam |
|---|---|
| `MercadoPagoPaymentDriver.java` | T02 (executeSearch), T05 (executePayment idempotency), T06 (obfuscatePayload), T07 (URL validation) |
| `MercadoPagoSecurityService.java` | T01 |
| `WebhookController.java` | T03 |
| `MercadoPagoGatewayAdapter.java` | T04 |
| `application-prod.yml` | T08 |
| `MercadoPagoForm.tsx` (dashboard) | T07 |
| `PaymentContext.tsx` (store) | T09 |
| `useMercadoPago.ts` (store) | T10 |

**Tarefas em arquivos disjuntos podem ser mergidas em qualquer ordem.** Tarefas no mesmo arquivo (T02/T05/T06/T07 em `MercadoPagoPaymentDriver.java`) **validam independentemente** (testes próprios), mas o segundo/terceiro merge precisa de rebase trivial sobre o anterior.

---

## 🔴 T01 — Normalizar `dataId` no manifest HMAC (trim + lowercase)

**Severidade:** Alta.  
**Branch:** `fix/webhook-data-id-normalization`  
**Worktree:** `../webhook-data-id-normalization`  
**Arquivo único:** `backend/src/main/java/com/atelie/ecommerce/application/service/payment/MercadoPagoSecurityService.java`

### Problema
`extractDataId` retorna o `data.id` "cru". O MP gera o HMAC com `data.id.trim().toLowerCase()`. Para IDs alfanuméricos (subscriptions, alguns refunds), qualquer espaço/case diferente faz o manifest divergir → 403 silencioso.

### Especificação
Em `MercadoPagoSecurityService.validateSignature`, antes de montar o manifest:
```java
String normalizedDataId = dataId.trim().toLowerCase();
String normalizedTs = timestamp.trim();
String normalizedReqId = requestId.trim();
String manifest = "id:" + normalizedDataId + ";request-id:" + normalizedReqId + ";ts:" + normalizedTs + ";";
```

### Testes DDT (TDD primeiro)
Criar/expandir `MercadoPagoSecurityServiceDDTTest`. Matriz mínima:

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | dataId numérico puro (regressão) | LOW | `"123456"` | valida |
| T02 | dataId alfanumérico minúsculo | LOW | `"abc123"` | valida |
| BV01 | dataId com espaço à esquerda | MEDIUM | `" abc123"` | valida após trim |
| BV02 | dataId com espaço à direita | MEDIUM | `"abc123 "` | valida após trim |
| BV03 | dataId UPPERCASE | MEDIUM | `"ABC123"` | valida após lowercase |
| BV04 | dataId misto + espaço | MEDIUM | `" AbC123 "` | valida após normalização |
| SEC01 | dataId com null byte (`\\0`) | HIGH | `"abc\\u0000"` | rejeita |
| SEC02 | dataId com newline | HIGH | `"abc\\n123"` | rejeita ou trata como literal |
| SEC03 | requestId com espaço (proxy artifact) | MEDIUM | `" req-xyz "` | valida após trim |

### Critérios de aceite
- [ ] Suíte `MercadoPagoSecurityServiceDDTTest` 100% passando.
- [ ] `WebhookIntegrationTest` continua passando (zero regressão).
- [ ] `./pre-push.sh` clean.
- [ ] Registrado em `docs/MEMORIA.md`.

---

## 🟠 T02 — Remover GET duplicado em `executeSearch`

**Severidade:** Média.  
**Branch:** `fix/mp-driver-duplicate-search-call`  
**Worktree:** `../mp-driver-duplicate-search-call`  
**Arquivo:** `backend/src/main/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriver.java` (apenas método `executeSearch`, linhas 478-518).
**Conflito:** mesmo arquivo de T05, T06, T07 — mas métodos diferentes (rebase trivial).

### Problema
`executeSearch` faz `restClient.get()` duas vezes seguidas (linhas 491-500 e 491-500 de novo), descartando o primeiro retorno. Custo: 2× chamadas ao MP por busca.

### Especificação
Remover o primeiro `restClient.get()` (linhas 491-500). Manter apenas a atribuição a `responseData`. Garantir comportamento idêntico do método público.

### Testes DDT (TDD primeiro)
Expandir `MercadoPagoPaymentDriverDDTTest` (nova matriz `SearchExternalReferenceDDTTest`):

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | external_reference encontrado | LOW | `"order-uuid-1"` | `found=true`, 1 chamada HTTP |
| T02 | external_reference não encontrado | LOW | `"order-uuid-missing"` | `found=false`, 1 chamada HTTP |
| BV01 | external_reference vazio | MEDIUM | `""` | `found=false`, **0 chamadas HTTP** |
| BV02 | external_reference null | MEDIUM | `null` | `found=false`, **0 chamadas HTTP** |
| SEC01 | external_reference com `'OR 1=1` | HIGH | `"' OR 1=1--"` | trata como literal, sem injeção |
| RES01 | MP retorna 5xx | MEDIUM | qualquer | `error=true`, 1 chamada |

**Asserção crítica:** usar `Mockito.verify(restClient, times(1)).get(...)` para garantir que só 1 GET acontece (vs 2 atualmente).

### Critérios de aceite
- [ ] Asserção `times(1)` na nova matriz.
- [ ] Suíte `MercadoPagoPaymentDriverDDTTest` 100% passando.
- [ ] `./pre-push.sh` clean.

---

## 🟠 T03 — Suporte a IPN form-encoded no `WebhookController`

**Severidade:** Média.  
**Branch:** `feat/webhook-ipn-form-encoded`  
**Worktree:** `../webhook-ipn-form-encoded`  
**Arquivo único:** `backend/src/main/java/com/atelie/ecommerce/api/webhook/WebhookController.java`

### Problema
`extractDataId` só parseia JSON. MP envia IPN clássico (`id=123&topic=payment`) que vira 200 OK sem processamento. Pagamentos via integrações legadas ficam pendurados em PENDING.

### Especificação
Em `extractDataId`:
1. Tentar JSON primeiro (comportamento atual).
2. Se falhar, detectar form-encoded por `rawPayload.contains("id=")` e fazer split por `&`.
3. Mesma normalização (`trim().toLowerCase()`) — alinhado com T01.

### Testes DDT (TDD primeiro)
Expandir `MercadoPagoPaymentWebhookDDTTest`:

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | JSON V2 `{"data":{"id":"123"}}` (regressão) | LOW | JSON | extrai `"123"` |
| T02 | IPN form `id=456&topic=payment` | LOW | form | extrai `"456"` |
| BV01 | IPN com query string mista | MEDIUM | `topic=payment&id=789` | extrai `"789"` |
| BV02 | Payload vazio | MEDIUM | `""` | retorna `null`, status 200 |
| BV03 | JSON malformado | MEDIUM | `"{not-json"` | retorna `null`, status 200 |
| SEC01 | Form com `id=<script>alert(1)</script>` | HIGH | injeção | extrai literal, não executa |
| SEC02 | Form com null byte | HIGH | `"id=abc\\u0000"` | rejeita ou trata como literal |
| SEC03 | Form sem `id=` (só topic) | MEDIUM | `"topic=payment"` | retorna `null`, status 200 |

### Critérios de aceite
- [ ] Matriz 8+ cenários, todos passando.
- [ ] `WebhookIntegrationTest` continua verde.
- [ ] `./pre-push.sh` clean.

---

## 🟠 T04 — Mapeamento de categorias domésticas → categorias Mercado Pago

**Severidade:** Média.  
**Branch:** `feat/mp-category-mapping`  
**Worktree:** `../mp-category-mapping`  
**Arquivos:**
- (novo) `backend/src/main/java/com/atelie/ecommerce/infrastructure/payment/MercadoPagoCategoryMapper.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/payment/MercadoPagoGatewayAdapter.java` (linha 117 — trocar `"others"` por `mapper.map(item.getCategoryId(), item.getCategoryName())`)

### Problema
`additional_info.items.category_id="others"` é o pior valor para scoring antifraude MP. Para produtos religiosos/esotéricos `"art"` ou `"home"` é mais adequado.

### Especificação
Criar classe `MercadoPagoCategoryMapper` com método `String map(String domesticCategoryId, String domesticCategoryName)`:
- Tabela de equivalência via `Map<String, String>` (chave: keyword lowercase em PT do nome da categoria; valor: categoria MP oficial).
- Categorias MP oficiais: `art`, `baby`, `coupons`, `electronics`, `entertainment`, `fashion`, `food`, `health`, `home`, `learnings`, `pets`, `services`, `sports`, `tickets`, `travels`, `virtual_goods`, `others`.
- Heurísticas: `incenso|vela|imagem|santo|orisha|orixá|guia|colar|terço` → `home`; `livro|curso|consulta` → `services`; default → `others`.

### Testes DDT (TDD primeiro)
`MercadoPagoCategoryMapperDDTTest`:

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | "Vela 7 dias" → home | LOW | name="Vela 7 dias" | `"home"` |
| T02 | "Livro Umbanda" → services | LOW | name="Livro Umbanda" | `"services"` |
| T03 | "Incenso de Sândalo" → home | LOW | name="Incenso..." | `"home"` |
| BV01 | name null | MEDIUM | name=null | `"others"` |
| BV02 | name vazio | MEDIUM | name="" | `"others"` |
| BV03 | name com 256+ chars | MEDIUM | string longa | `"others"` (não crasha) |
| BV04 | name desconhecido | MEDIUM | name="Foo Bar" | `"others"` |
| SEC01 | name com XSS payload | HIGH | name="<script>" | `"others"`, sem eval |
| SEC02 | name com null byte | HIGH | name="abc\\0" | `"others"` |
| CASE01 | name UPPERCASE | LOW | name="VELA" | `"home"` |
| CASE02 | name com acentos | LOW | name="orixá" | `"home"` |

### Critérios de aceite
- [ ] 10+ cenários cobrindo todas as categorias mapeadas.
- [ ] Asserção que `MercadoPagoGatewayAdapter` chama o mapper (com `verify`).
- [ ] Suíte completa MP passando.
- [ ] `./pre-push.sh` clean.

---

## 🟡 T05 — `Idempotency-Key` composta (orderId + attemptId)

**Severidade:** Baixa.  
**Branch:** `fix/mp-idempotency-key-attempt`  
**Worktree:** `../mp-idempotency-key-attempt`  
**Arquivos:**
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriver.java` (linha 357 — `executePayment`)
- `backend/src/main/java/com/atelie/ecommerce/domain/payment/model/PaymentRequest.java` (adicionar campo `attemptId`)
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/payment/MercadoPagoGatewayAdapter.java` (propagar `attemptId`)
- `backend/src/main/java/com/atelie/ecommerce/application/service/checkout/CheckoutService.java` (gerar `attemptId = UUID.randomUUID()` a cada chamada)

**Conflito:** mesmo arquivo de T02, T06, T07 — métodos diferentes (rebase trivial).

### Problema
`X-Idempotency-Key = orderId` faz o MP cachear a primeira rejeição. Cliente que tenta de novo recebe a mesma rejeição.

### Especificação
- Adicionar `String attemptId` em `PaymentRequest` (default: `UUID.randomUUID().toString()` no builder).
- `CheckoutService.processCheckout`: gerar novo `attemptId` em cada execução.
- `MercadoPagoPaymentDriver.executePayment` linha 357:
  ```java
  String attemptId = coerceToString(request.get("attemptId"));
  String idempotencyKey = (orderId != null && attemptId != null)
      ? orderId + ":" + attemptId
      : UUID.randomUUID().toString();
  ```

### Testes DDT (TDD primeiro)
Expandir `PaymentProcessingDDTTest`:

| scenarioId | description | securityLevel | input | expected header `X-Idempotency-Key` |
|---|---|---|---|---|
| T01 | orderId + attemptId presentes | LOW | order="o1", attempt="a1" | `"o1:a1"` |
| T02 | duas chamadas mesmo orderId, attemptIds diferentes | LOW | a1, a2 | keys diferentes |
| BV01 | orderId presente, attemptId null | MEDIUM | order="o1", attempt=null | UUID aleatório válido |
| BV02 | orderId null | MEDIUM | order=null | UUID aleatório |
| SEC01 | attemptId com `:` interno (injeção) | HIGH | attempt="a:b:c" | header literal `"o1:a:b:c"` |
| SEC02 | attemptId com newline | HIGH | attempt="a\\n" | rejeita ou sanitiza |

### Critérios de aceite
- [ ] Asserção do header `X-Idempotency-Key` capturado por `ArgumentCaptor`.
- [ ] Teste E2E de "tentar de novo" sem cache do MP (mock).
- [ ] `./pre-push.sh` clean.

---

## 🟡 T06 — Ofuscar `phone` e `address` no `obfuscatePayload` (LGPD)

**Severidade:** Baixa (mas risco LGPD elevado em VPS).  
**Branch:** `fix/mp-obfuscate-lgpd`  
**Worktree:** `../mp-obfuscate-lgpd`  
**Arquivo:** `backend/src/main/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriver.java` (apenas método `obfuscatePayload`, linhas 401-425).

**Conflito:** mesmo arquivo de T02, T05, T07 — método disjunto (rebase trivial).

### Problema
Logs vazam `payer.phone.number`, `payer.address.zip_code/street_name/street_number`, `additional_info.shipments.receiver_address` em claro. Em VPS Hostinger, logs ficam no disco sem criptografia gerenciada.

### Especificação
Estender `obfuscatePayload`:
- `phone.number` → manter `area_code`, mascarar `number` (manter últimos 2 dígitos).
- `address.street_name`/`street_number` → `"***"`.
- `address.zip_code` → manter 5 primeiros, mascarar resto (`"01310-***"`).
- Mesmo tratamento para `additional_info.shipments.receiver_address`.

### Testes DDT (TDD primeiro)
`MercadoPagoPaymentDriverObfuscationDDTTest`:

| scenarioId | description | securityLevel | input campo | expected output |
|---|---|---|---|---|
| T01 | phone.number 9 dígitos | LOW | `"912345678"` | `"*******78"` |
| T02 | address.street_name | LOW | `"Rua Augusta"` | `"***"` |
| T03 | address.zip_code | LOW | `"01310-100"` | `"01310-***"` |
| BV01 | phone null | MEDIUM | null | sem campo no log |
| BV02 | zip_code com 5 dígitos só | MEDIUM | `"01310"` | `"01310-***"` |
| BV03 | shipments.receiver_address presente | MEDIUM | objeto completo | tudo mascarado |
| REG01 | email continua ofuscado | LOW | `"foo@bar.com"` | `"foo***m"` |
| REG02 | identification.number continua `***` | LOW | `"12345678900"` | `"***"` |
| REG03 | token continua `***` | LOW | qualquer | `"***"` |
| SEC01 | log não contém CPF do payload | CRITICAL | `"12345678900"` | substring **não** aparece |
| SEC02 | log não contém endereço completo | HIGH | full address | substring **não** aparece |

### Critérios de aceite
- [ ] Asserção `assertThat(logOutput).doesNotContain(cpf, fullStreet, fullPhone)` em cenários SEC.
- [ ] Cenários REG garantem que ofuscação anterior não regrediu.
- [ ] `./pre-push.sh` clean.

---

## 🟡 T07 — Validar `notification_url` (HTTPS + hosts públicos)

**Severidade:** Baixa.  
**Branch:** `fix/mp-notification-url-validation`  
**Worktree:** `../mp-notification-url-validation`  
**Arquivos:**
- `dashboard/src/pages/settings/components/MercadoPagoForm.tsx` (validação no submit + UI error)
- `backend/src/main/java/com/atelie/ecommerce/application/service/config/ServiceProviderConfigService.java` (validação server-side ao salvar — verificar caminho exato no projeto)
- (opcional) `backend/src/main/java/com/atelie/ecommerce/infrastructure/service/payment/MercadoPagoPaymentDriver.java` (validação no envio — descartar URL inválida com warning)

**Conflito:** mesmo arquivo MP driver — método disjunto se for adicionada validação ali (rebase trivial).

### Problema
Dashboard aceita `javascript:`, `file://`, `http://192.168.0.1`, `http://169.254.169.254`. Em multi-tenant, admin malicioso pode usar isso pra sondar rede interna via webhook do backend.

### Especificação
Função `isSafeWebhookUrl(url: string): boolean`:
- Protocolo deve ser `https:` (somente).
- Host não pode ser IP literal (regex `/^\d+\.\d+\.\d+\.\d+$/`).
- Host não pode estar em RFC1918 (`10.*`, `172.16-31.*`, `192.168.*`), `127.*`, `169.254.*`, `0.0.0.0`, `::1`, hostnames `localhost`.
- Replicar validação em backend (Java) usando `java.net.URI` + checagem de host.

### Testes DDT (TDD primeiro)
**Frontend** (`MercadoPagoForm.test.tsx`):

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | URL HTTPS pública válida | LOW | `"https://api.minhaloja.com/api/webhooks/mercadopago"` | aceita |
| SEC01 | URL `http:` (não HTTPS) | HIGH | `"http://..."` | rejeita |
| SEC02 | `javascript:` | CRITICAL | `"javascript:alert(1)"` | rejeita |
| SEC03 | `file://` | CRITICAL | `"file:///etc/passwd"` | rejeita |
| SEC04 | IP RFC1918 | HIGH | `"https://192.168.1.1/..."` | rejeita |
| SEC05 | IP link-local AWS metadata | CRITICAL | `"https://169.254.169.254/..."` | rejeita |
| SEC06 | `localhost` | HIGH | `"https://localhost/..."` | rejeita |
| BV01 | string vazia | MEDIUM | `""` | rejeita |
| BV02 | URL malformada | MEDIUM | `"htt p://x"` | rejeita |

**Backend** (DDT espelhado em `ServiceProviderConfigServiceDDTTest`).

### Critérios de aceite
- [ ] DDT frontend + backend, 9+ cenários cada.
- [ ] UI exibe mensagem clara (ex.: "URL deve ser HTTPS público").
- [ ] `./pre-push.sh` clean (lint + typecheck + jest).

---

## 🟠 T08 — Endurecer `forward-headers-strategy` para Caddy/Traefik

**Severidade:** Média.  
**Branch:** `fix/forward-headers-trusted-proxies`  
**Worktree:** `../forward-headers-trusted-proxies`  
**Arquivos:**
- `backend/src/main/resources/application-prod.yml` (mudar estratégia + adicionar trusted-proxies)
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/RateLimitFilter.java` (apenas se for necessário validar IP origem)

### Problema
`forward-headers-strategy: native` faz o Spring confiar em qualquer `X-Forwarded-For`. Se a porta 8000 vazar no firewall, atacante forja o header e burla `RateLimitFilter`.

### Especificação
Em `application-prod.yml`:
```yaml
server:
  forward-headers-strategy: framework
  tomcat:
    remoteip:
      remote-ip-header: X-Forwarded-For
      protocol-header: X-Forwarded-Proto
      internal-proxies: "127\\.0\\.0\\.1|172\\.(1[6-9]|2[0-9]|3[01])\\..*"
```

(Regex inclui localhost + redes Docker padrão. **Confirmar a faixa real do bridge do VPS** antes de fechar o commit.)

### Testes DDT (TDD primeiro)
**Não é trivial testar config Spring em unit test.** Estratégia:

1. Teste de integração `ForwardHeadersConfigTest` com `@SpringBootTest`:
   - Envia request com `X-Forwarded-For: 1.2.3.4` direto (sem proxy local).
   - Verifica que `request.getRemoteAddr()` **não** retorna `1.2.3.4` (porque IP de origem não está na lista de trusted-proxies).
2. Teste positivo: request via `127.0.0.1` com `X-Forwarded-For: 1.2.3.4` → `getRemoteAddr()` retorna `1.2.3.4`.

Matriz mínima:

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | Origem 127.0.0.1 + XFF=1.2.3.4 | LOW | localhost+XFF | remoteAddr=1.2.3.4 |
| SEC01 | Origem externa simulada + XFF spoofed | CRITICAL | external+XFF | remoteAddr=origem real (não XFF) |
| SEC02 | XFF chain `1.2.3.4, 10.0.0.1` (último confiável) | HIGH | chain | remoteAddr=1.2.3.4 (primeiro não-proxy) |

### Critérios de aceite
- [ ] Teste de integração novo passando.
- [ ] `RateLimitFilter` continua funcionando.
- [ ] `./pre-push.sh` clean.
- [ ] Documentar em `docs/MEMORIA.md` a regex usada e como ajustar para Docker bridge real.

---

## 🟡 T09 — Cache de `PaymentContext` (TanStack Query ou localStorage)

**Severidade:** Baixa (perf/UX).  
**Branch:** `perf/payment-context-cache`  
**Worktree:** `../payment-context-cache`  
**Arquivos:**
- `store/src/context/PaymentContext.tsx`
- `store/src/context/PaymentContext.test.tsx`

### Problema
Cada mount do `PaymentProvider` chama `GET /config/public/mercado-pago/public-key`. Em SPAs com error boundary que remontam, é repetido N vezes.

### Especificação
Opção A (simples): cache em `localStorage` com TTL 5min e fallback HTTP em erro de parse.
Opção B (canônica): introduzir TanStack Query se ainda não está no projeto.

**Recomendado:** Opção A — não cria dependência nova, sem regressão de tipos.

### Testes DDT (TDD primeiro)

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | Primeiro fetch popula cache | LOW | API responde 200 | 1 GET, settings populado |
| T02 | Segundo mount usa cache | LOW | cache fresh | 0 GETs, settings populado |
| BV01 | Cache expirado (TTL > 5min) | MEDIUM | timestamp antigo | refetch acontece |
| BV02 | Cache corrompido (JSON inválido) | MEDIUM | localStorage com `"{not-json"` | fallback HTTP, cache limpo |
| SEC01 | Cache não contém PII | HIGH | settings | sem CPF/email/token |
| SEC02 | Cache não persiste tokens MP | HIGH | settings | nenhum access_token salvo |

### Critérios de aceite
- [ ] DDT frontend cobre 6+ cenários.
- [ ] Sem TanStack Query novo no `package.json` se for Opção A.
- [ ] `npx jest store/src/context/PaymentContext.test.tsx` 100%.
- [ ] `./pre-push.sh` clean.

---

## 🟡 T10 — Idempotência de scripts MP (`useMercadoPago` + `index.html` preload)

**Severidade:** Baixa.  
**Branch:** `fix/mp-script-injection-idempotent`  
**Worktree:** `../mp-script-injection-idempotent`  
**Arquivos:**
- `store/src/hooks/useMercadoPago.ts`
- `store/index.html` (adicionar `<link rel="preconnect">` e/ou `<script async data-mp-loaded>`)
- `store/src/hooks/useMercadoPago.test.tsx` (existe? Caso não, criar)

### Problema
`document.body.appendChild(script)` em remount cria scripts duplicados. Guard `if (!window.MercadoPago)` ajuda mas não previne race condition entre múltiplos `useEffect` simultâneos.

### Especificação
- Mover injeção do SDK MP (`https://sdk.mercadopago.com/js/v2`) para `index.html` (preload no `<head>`).
- `useMercadoPago` apenas aguarda `window.MercadoPago` estar disponível (com timeout).
- Script `security.js` continua dinâmico (depende de `MP_DEVICE_SESSION_ID`), mas adicionar `<script data-mp-security-loaded="true">` antes de injetar; novo mount verifica o atributo.

### Testes DDT (TDD primeiro)

| scenarioId | description | securityLevel | input | expected |
|---|---|---|---|---|
| T01 | Primeiro mount → instancia MP | LOW | publicKey ok | `mp` populado |
| T02 | Remount não duplica scripts | LOW | já montado | `document.querySelectorAll('[data-mp-loaded]').length === 1` |
| T03 | Sem publicKey → não tenta carregar | LOW | settings=null | `mp=null`, 0 scripts |
| BV01 | SDK demora > timeout | MEDIUM | mock delay | erro claro, não pendura |
| SEC01 | Script não recebe URL controlada por user | CRITICAL | qualquer | URL hardcoded MP, sem template |

### Critérios de aceite
- [ ] DDT 5+ cenários.
- [ ] `npx jest` no test do hook 100%.
- [ ] `./pre-push.sh` clean.

---

## 📦 Tarefas de infraestrutura (fora de código, escopo VPS)

Estas **não viram tarefa de agente** mas estão no checklist da migração (ver `docs/AUDIT_MERCADOPAGO_2026-05-24.md` seção 6):

- **INFRA-1:** Configurar Caddy/Traefik com allowlist de IPs MP em `/api/webhooks/mercadopago`.
- **INFRA-2:** Configurar `ufw` bloqueando porta 8000 externa.
- **INFRA-3:** Monitor TLS externo (UptimeRobot ou Better Stack).
- **INFRA-4:** `fail2ban` + rate limit no reverse proxy.
- **INFRA-5:** `logrotate` com cifragem ou envio para serviço externo (Loki/Logtail).
- **INFRA-6:** Backup automatizado do banco (cron + dump).

---

## ✅ Matriz de paralelismo

Tarefas que **podem rodar em paralelo sem qualquer conflito** (arquivos disjuntos):

| Grupo | Tarefas |
|---|---|
| A (backend service/api) | T01, T03, T04, T08 |
| B (frontend store) | T09, T10 |
| C (frontend dashboard + backend config service) | T07 (parcial) |

Tarefas que **compartilham `MercadoPagoPaymentDriver.java`** (validam isoladamente, merge sequencial trivial):

| Grupo D | T02, T05, T06, T07 (parcial) |
|---|---|

**Sugestão de roadmap paralelo (3 agentes):**
- Agente 1: T01 → T03 → T04 → T08 (Grupo A).
- Agente 2: T02 → T05 → T06 (Grupo D, mesmo arquivo, sequencial intra-agente).
- Agente 3: T09 → T10 → T07 (mix de frontend e validação).

Cada agente abre seu próprio worktree, valida sua tarefa, registra em `MEMORIA.md`, e aguarda merge autorizado pelo usuário.
