# Guest Checkout — Compra sem Criar Conta, com Histórico Vinculado por E-mail

**Data de Criação:** 2026-11-18 01:12
**Agente:** OpenCode (glm-5.3-flash-free)
**Branch:** `feat/guest-checkout` (worktree a partir da `dev` @ `d1d50aeb`)
**Status:** 📝 PLANEJADA — AGUARDANDO APROVAÇÃO DO DONO

---

## Objetivo (linguagem de negócio)

Hoje, um visitante que chega à loja **não consegue finalizar uma compra** sem criar conta: o botão
"Finalizar Pedido" vira "Entrar para Finalizar Pedido" (abre o modal de login), os métodos de
pagamento ficam escondidos e a API recusa o checkout de quem não está logado. Isso derruba conversão.

Após esta task, um visitante poderá:

1. **Comprar sem conta**: escolhe produtos, informa nome, e-mail, CPF/CNPJ e endereço no checkout,
   paga via PIX ou cartão — igual a quem tem conta, **inclusive com o desconto do PIX**;
2. **Usar cupons públicos** no checkout (com todos os limites do cupom respeitados — ver regras);
3. **Acompanhar a compra pelo e-mail**: a confirmação do pagamento e as atualizações chegam no
   e-mail informado na compra (não haverá consulta de pedido anônima via site — decisão do dono);
4. **Ver a compra no histórico quando criar conta**: se a pessoa comprar como visitante e depois
   **criar/confirmar uma conta com o mesmo e-mail**, todos os pedidos antigos daquele e-mail passam
   a aparecer no histórico da conta (vínculo por e-mail, confirmado em conta ativa);
5. **Se o e-mail já pertencer a uma conta ativa** no momento da compra (visitante comprou sem
   logar), o pedido **já nasce vinculado a essa conta** (verificação por **id** da conta; o e-mail
   é usado apenas quando não existe conta).

Regras de paridade: o comprador visitante é tratado como uma "pessoa identificada por e-mail".
Limites **por usuário** de cupom passam a valer **por e-mail** para visitante. Múltiplas compras
do mesmo e-mail como visitante **são permitidas e nunca geram erro** (não existe restrição de
unicidade no e-mail do pedido).

---

## Hierarquia de Verdade

Banco de Dados → Testes Backend → Backend → Testes Frontend → Frontend

---

## Diagnóstico — Onde estão as travas hoje (código real, dev @ d1d50aeb)

### Trava 1 — Loja esconde pagamento e troca o CTA por "Entrar"
`store/src/pages/CheckoutPage.tsx`:
| Linha | O que acontece hoje |
|---|---|
| 87 | `const user = JSON.parse(localStorage.getItem('user') || '{}')` — fonte do "está logado" |
| 150 | Desconto PIX condicionado a `!!user.id` (guest não vê o desconto) |
| 478 | Cupom: `if (!code || !user.id || cart.length === 0) return;` — guest não valida cupom |
| 1116 | Checkbox "Salvar este endereço" só com `user.id` (**correto — manter**) |
| 1190 | Seção Pagamento: `user.id ? (PIX/cartão) : "Aguardando identificação"` |
| 1297-1309 | Banner "Finalização Restrita — Logue para concluir seu pedido" |
| **1544-1550** | **CTA crítico:** sem `user.id`, botão "Entrar para Finalizar Pedido" abre `AuthModal` em vez de chamar `handleSubmit` |
| 358-379 | Polling PIX a cada 5s via `GET /api/orders/{id}` (401 para guest — ver Trava 3) |

### Trava 2 — Backend recusa checkout/cupom de anônimo
`backend/src/main/java/com/atelie/ecommerce/infrastructure/config/security/SecurityConfig.java`:
| Linha | Regra hoje | Efeito no guest |
|---|---|---|
| 110-111 | `/api/checkout/**` → `hasAnyAuthority(ROLE_CUSTOMER, ROLE_ADMIN, ROLE_EMPLOYEE)` | **TRAVA PRINCIPAL:** `POST /api/checkout` → 401 |
| 121-123 | `/api/catalog/coupons/**` → authenticated (só `GET .../me` é público) | Guest não valida cupom (401) |
| 107 | `/api/cart/**` → autenticado | OK — carrinho guest é localStorage (design oficial, `docs/spec/cart.md`) |
| 156 | `anyRequest().authenticated()` | `GET /orders/**` protegido (**mantém-se — decisão do dono**) |

### Trava 3 — Acompanhamento pós-compra
- `OrderController.java` linha 96: `GET /api/orders/{id}` protegido por `@orderAuthorizer.canAccess`; `OrderAuthorizer.canAccess` (linhas 34-36) devolve `false` para anônimo.
- `CheckoutPage` polling (358-379) quebraria com 401 para guest + interceptor do `api.ts` (linhas 128-137) dispararia toast espúrio "Sua sessão expirou".
- **Solução adotada (dono):** polling **só para logados**; para guest, a tela mostra o QR Code + mensagem clara "a confirmação chega no seu e-mail". Nenhuma rota de pedido fica pública.

### ✅ O que JÁ suporta guest (não alterar)
- **Schema:** `orders.user_id` é **nullable** (`V1__init_schema.sql` linha 685) + `customer_email` (linha 687); FK com `ON DELETE SET NULL`. Entidade coerente (`OrderEntity.java` linhas 48-50).
- **Serviços:** `CheckoutService` já trata `principal == null` como "Anônimo" (linhas 69, 74, 125, 138-141, 207-219); `OrderService.createOrder` aceita `userId null` (linhas 136-140); driver Mercado Pago tem teste "anonymous PIX must succeed" (`MercadoPagoPaymentDriverDDTTest` linhas 1094-1114).
- **E-mails:** confirmação vai para `order.customerEmail` (`OrderService` linhas ~344-352) + notificação de staff — independem de login.
- **Carrinho:** guest usa `cart_guest` em localStorage com migração para a conta no login (`cartService.ts` linhas 22, 68, 165, 185-213).
- **Frete e documentos:** `POST /api/shipping/quotes` e `/api/documents/**` já são públicos.
- **Rotas da loja:** `/checkout` e `/carrinho` não têm guard (só a trava de UI da Trava 1).

### ❌ Lacunas de cupom para guest (código real)
- `CouponService.validateRegularCoupon` linhas 299-303: cupom exclusivo (`is_public=false`) com `userId null` → **NullPointerException** em `!userId.equals(coupon.getOwnerId())` (sem null-check).
- `CouponService.incrementUsage` linhas 403-419: só grava em `coupon_usages` **se `userId != null`** — limite global incrementa, mas **limite por usuário é inexistente para guest**.
- `coupon_usages.user_id` é **NOT NULL** (`V1__init_schema.sql` linhas 409-415) — impossível registrar uso por e-mail sem migration.
- Contagem per-user: `JpaCouponUserUsageGateway.getUsageCount` (linhas 20-23) conta por `(coupon_id, user_id)` — sem noção de e-mail.

### ❌ Lacuna de histórico (código real)
- `GET /orders/me` → `OrderService.getUserOrders` (linhas 722-730) → `JpaOrderRepository.findByUserId` (linhas 78/83): filtra **apenas** por `user_id`. Pedido guest (`user_id null`) **nunca aparece**.
- `AuthService.registerCustomer` (linhas 106-152) e `verifyCustomer` (linhas 177-189): **nenhuma referência a pedidos** — criar conta não resgata histórico do e-mail. Não existe `findByCustomerEmail` em lugar nenhum.
- **Consequência:** sem a task, a compra do visitante ficaria "órfã" para sempre no site (só no e-mail).

---

## Decisões de Modelagem (lidas da memória do projeto)

| Decisão | Justificativa |
|---|---|
| **Vínculo por id quando existe conta; e-mail quando não** | Id é imutável e é a chave de autorização existente (`OrderAuthorizer` compara só `user_id`). E-mail entra como identidade de fallback **apenas** para guest, e o vínculo por e-mail acontece **uma única vez** (no backfill de confirmação de conta), após o qual o pedido volta a ser autorizado por id. |
| **Backfill no `verifyCustomer` (e não no `registerCustomer`)** | Conta só se torna ativa na verificação do e-mail. Vincular pedidos no register permitiria "reservar" pedidos de terceiros registrando e-mail alheio sem prover posse. Confirmar posse do e-mail é o gate LGPD-correct. |
| **`coupon_usages.customer_email` nullable + `user_id` vira nullable** | Permite registrar uso de guest por e-mail; o backfill de conta completa o `user_id` dessas linhas (mesma estratégia dos pedidos). Índice composto `(coupon_id, customer_email)` para a contagem. |
| **Nenhuma restrição nova de unicidade em `orders.customer_email`** | Comprador pode fazer quantas compras quiser com o mesmo e-mail (comportamento de qualquer e-commerce). A lição da MEMORIA sobre índices únicos parciais sobre flags mutáveis reforça: unicidade aqui seria um footgun — **não criar**. |
| **Contagem per-user do guest = por e-mail** | `getUsageCount(couponId, userId, email)` conta `user_id = X OR customer_email = E`. Guest com e-mail E é bloqueado se E já usou (mesmo que o uso tenha sido de conta vinculada ao mesmo e-mail). Paridade com "1x por conta". Limitação conhecida e aceita: 2 e-mails diferentes = 2 "pessoas" (igual a 2 contas hoje). |
| **Corrida de uso simultâneo do cupom permanece tolerada** | Validação ocorre no checkout e o consumo é registrado na aprovação do pagamento — a mesma janela de corrida já existe hoje entre contas logadas. Não ampliar escopo com lock distribuído. |
| **`GET /api/orders/**` permanece autenticado** | Decisão do dono: acompanhamento do guest é por e-mail. Evita criar rota pública de dados pessoais (surface de ataque zero). |
| **Rate limit de checkout mantido como está** | Espec (`checkout-payment.md` "Security Considerations") já prevê rate limiting no checkout; liberar o endpoint não o remove. Validação de CPF/CNPJ (`/api/documents/**`) já é pública e protege dados de entrada. |
| **Sem alteração em `PUBLIC_ENDPOINTS` do `api.ts`** | O header Bearer só é anexado quando existe token; com checkout/cupom públicos não há 401 esperado → o interceptor de refresh não dispara. O polling que causava 401 (linha 358-379) deixa de rodar para guest. |

---

## Regras de Negócio (matriz de cenários)

### Checkout e pedido
| # | Cenário | Resultado esperado |
|---|---|---|
| C01 | Guest completa checkout (PIX) | Pedido criado `user_id = null`, `customer_email = informado`, desconto PIX aplicado, QR devolvido |
| C02 | Guest completa checkout (cartão) | Idem C01, sem opção "salvar cartão" |
| C03 | Guest com e-mail que já tem **conta ativa** | Pedido criado com `user_id = <id da conta>` (busca por e-mail → vínculo por **id**). Compra aparece no histórico da conta |
| C04 | Guest com e-mail de conta **não verificada/inativa** | Pedido fica `user_id = null` (guest puro) — não vincula a conta pendente |
| C05 | Logado faz checkout | Fluxo atual inalterado (id na sessão, nunca por e-mail) |
| C06 | Duas compras guest com o **mesmo e-mail** | **Ambas criadas sem erro** (sem violação de unicidade; 2 pedidos independentes) |
| C07 | Guest paga o PIX | Webhook aprova → e-mail de confirmação no `customer_email`; `coupon_usages` do cupom usado é registrado **por e-mail** |
| C08 | PIX expira / recusado | Pedido cancelado, estoque restaurado, uso de cupom liberado (fluxo atual, agora cobrindo guest) |
| C09 | Conta nova **verificada** com e-mail X | `UPDATE orders SET user_id = :id WHERE customer_email = X AND user_id IS NULL` + `UPDATE coupon_usages SET user_id = :id WHERE customer_email = X AND user_id IS NULL` → histórico completo aparece |
| C10 | Guest usa cupom com limite por usuário (ex.: 1x) pela 2ª vez (mesmo e-mail, mesmo cupom) | **Negado com mensagem amigável** ("Você/e-mail já utilizou este cupom") — nunca NPE/500 |
| C11 | Guest usa cupom **exclusivo/afiliado** | Negado com "Este cupom é exclusivo" (null-safe, sem 500) |
| C12 | Guest usa cupom global além do `usage_limit` | Negado (contador global já cobre guest hoje) |
| C13 | Polling pós-compra | Logado: continua (5s). Guest: **não roda**; tela exibe QR + aviso de confirmação por e-mail |

### Cupons — o que muda e o que NÃO muda
- **Muda:** validação pública (guest consegue aplicar); uso registrado por e-mail; limite per-user enforce por e-mail.
- **Não muda:** limite global; cupons exclusivos/afiliados exigem login; cupom de afiliado segue no `AffiliateCouponServiceImpl` (já null-safe, linha 130).

---

## Arquivos a Criar/Modificar

### Backend — infraestrutura
| Arquivo | Ação |
|---|---|
| `backend/src/main/resources/db/migration/V13__guest_checkout_email_linkage.sql` | **novo** — (1) `ALTER TABLE coupon_usages ALTER COLUMN user_id DROP NOT NULL;` (2) `ALTER TABLE coupon_usages ADD COLUMN customer_email varchar(255);` (3) índice `idx_coupon_usages_coupon_email (coupon_id, customer_email)`; (4) índice parcial para backfill `idx_orders_guest_email ON orders (customer_email) WHERE user_id IS NULL`. **Sem unicidade nova.** Conferir maior versão em ambos os diretórios de migration (lição MEMORIA: colisão V2). |
| `backend/.../infrastructure/persistence/marketing/entity/CouponUsageEntity.java` | **modificar** — `user_id` nullable; campo `customer_email` |
| `backend/.../infrastructure/persistence/marketing/JpaCouponUsageRepository.java` | **modificar** — contagem por `(couponId, email)` e query de backfill |
| `backend/.../infrastructure/persistence/marketing/gateway/JpaCouponUserUsageGateway.java` | **modificar** — `getUsageCount(couponId, userId, email)` (OR por user/email) e `incrementUsage(..., email)` |
| `backend/.../domain/marketing/gateway/CouponUserUsageGateway.java` | **modificar** — port com assinaturas novas |
| `backend/.../infrastructure/persistence/order/JpaOrderRepository.java` | **modificar** — `linkGuestOrdersByEmail(email, userId)` (update) |

### Backend — domain/application
| Arquivo | Ação |
|---|---|
| `backend/.../application/service/marketing/CouponService.java` | **modificar** — (a) null-safe no cupom exclusivo (linha 299-303); (b) `validate(...)` passa a receber e-mail do carrinho/checkout; (c) `incrementUsage/decrementUsage` com e-mail; (d) mensagem de limite per-user para guest |
| `backend/.../application/service/order/OrderService.java` | **modificar** — (a) `createOrder` recebe `customerEmail` (já existe no request) e, **se principal for null e existir conta ATIVA com o e-mail**, resolve o `userId` da conta (C03) — verificação por id após o lookup; (b) `approveOrder` registra uso de cupom com e-mail do pedido; (c) `cancelOrder`/refund libera uso |
| `backend/.../application/service/checkout/CheckoutService.java` | **modificar** — propagar `customerEmail` do request para validação de cupom (guest) |
| `backend/.../application/service/auth/AuthService.java` | **modificar** — `verifyCustomer` executa backfill de pedidos + usos de cupom por e-mail (C09) |
| `backend/.../infrastructure/config/security/SecurityConfig.java` | **modificar** — `/api/checkout/**` e `POST /api/catalog/coupons/validations` → `permitAll` (ordem de matchers: regra específica antes da broad `/api/catalog/coupons/**`) |

### Store (frontend)
| Arquivo | Ação |
|---|---|
| `store/src/pages/CheckoutPage.tsx` | **modificar** — (a) seção Pagamento visível sem `user.id` (linha 1190); (b) CTA chama `handleSubmit` sem login (1544-1550) — banner "Finalização Restrita" removido, mantendo opção de login/criar conta como *atalho discreto*; (c) cupom sem `user.id` (478); (d) desconto PIX para todos (150); (e) polling condicionado a `user.id` (358-379) + estado de "confirmação por e-mail" para guest; (f) aviso LGPD curto no bloco de dados pessoais ("usamos seus dados para processar o pedido") |
| `store/src/services/orderService.ts` | **verificar** — `createOrder` já não envia userId; nada a mudar salvo ajustes de tipo |
| `store/src/services/api.ts` | **sem mudança** (ver Decisões) |
| `store/src/pages/Home.tsx`/`PublicCouponBanner.tsx` | **sem mudança** (cupom público já exibido a todos) |

### Testes (⚠️ exige autorização do dono para modificar os existentes)
| Arquivo | Ação |
|---|---|
| `backend/.../api/checkout/CheckoutSecurityDDTTest.java` | **modificar (autorização)** — SA "anônimo não pode fazer checkout" (linhas 246-252) passa a exigir **sucesso**; SA "role inválida" (254-263) revisado (matcher público → role inválida também passa; o gate real vira dados do pedido) |
| `backend/.../api/marketing/CouponControllerTest.java` | **modificar (autorização)** — anônimo `POST /validations` passa a 200 (linhas 141-148); manter testes de login-required para exclusivos |
| `backend/.../application/service/marketing/CouponServiceDDTTest.java` | **modificar/aditivo** — C10 (limite por e-mail), C11 (exclusivo null-safe), C12 (global) |
| `backend/.../application/service/auth/AuthServiceDDTTest.java` (ou DDT do verifyCustomer) | **novo/aditivo** — C09 backfill (pedidos + cupons), C04 (conta não verificada não vincula) |
| `backend/.../application/service/order/OrderServiceDDTTest.java` | **aditivo** — C01, C03, C06 (duas compras mesmo e-mail), C07 (registro por e-mail na aprovação) |
| `backend/.../application/security/RoleRulesIntegrationTest.java` | **sem mudança** — carrinho continua 401 para anônimo |
| `store/src/pages/CheckoutPage.test.tsx` | **aditivo** — cenários guest: CTA finaliza, cupom aplica, desconto PIX aparece, polling não roda, aviso de e-mail exibido |
| `store/tests-e2e/checkout-orders.spec.ts` | **modificar** — cenário `{userType: 'guest', paymentMethod: 'pix'}` (linhas 18-20) agora deve concluir o fluxo completo até a tela com QR |

### Documentação
| Arquivo | Ação |
|---|---|
| `docs/spec/checkout-payment.md` | atualizar tabelas de API (checkout público), regras (guest, cupom por e-mail) |
| `docs/spec/auth-user.md` | registrar backfill na verificação de conta |
| `docs/MAP_SCHEMA.md` | `coupon_usages` (colunas novas) + índices |
| `docs/MEMORIA.md` | registrar decisões e lições desta task |

---

## Fluxo de Implementação (TDD/DDT — testes primeiro)

1. **Migration V13** + entidades/repositórios (base para os testes de integração).
2. **Backend — cupons:** testes DDT (C10, C11, C12) → implementar null-safe + e-mail → verde.
3. **Backend — pedido/vínculo:** testes (C01, C03, C06, C07, C09) → implementar resolução de conta por e-mail, registro por e-mail na aprovação, backfill no `verifyCustomer` → verde.
4. **Backend — segurança:** atualizar (com autorização) `CheckoutSecurityDDTTest`/`CouponControllerTest` → liberar matchers → verde.
5. **Store:** testes de componente guest → implementar CheckoutPage → verde.
6. **E2E:** guest+PIX até o QR.
7. **Validação final:** `npm run typecheck` + `npm run lint` (store), suíte backend impactada, **`./pre-push.sh`** antes de reportar conclusão.
8. Commits atômicos na branch do worktree; merge para `dev` após aprovação.

---

## Critérios de Aceite

- [ ] Visitante finaliza compra PIX **e** cartão sem criar conta (sem tela de login no caminho).
- [ ] Desconto PIX idêntico para logado e visitante.
- [ ] Cupom público aplicável por visitante; exclusivo/afiliado negado sem erro 500.
- [ ] Limite por usuário de cupom bloqueia 2ª tentativa do **mesmo e-mail** com mensagem amigável.
- [ ] Limite global do cupom respeitado para visitante.
- [ ] Duas compras guest com o mesmo e-mail → 2 pedidos, **zero erro**.
- [ ] Compra de visitante com e-mail de conta ativa já nasce no histórico dessa conta.
- [ ] Conta nova verificada resgata pedidos + usos de cupom do e-mail (histórico completo).
- [ ] Guest: polling desligado, tela mostra confirmação por e-mail; logado: polling intacto.
- [ ] Nenhuma rota de leitura de pedido fica pública; carrinho continua 401 para anônimo.
- [ ] Aviso LGPD presente no checkout.
- [ ] `pre-push.sh` verde (typecheck, lint, testes backend/dashboard/store).

---

## Fora de Escopo

- Assinaturas de planos (`SubscriptionCheckoutPage`) e cartões salvos — continuam exigindo conta.
- Newsletter para visitante (`POST /newsletter/subscriptions` segue autenticado).
- Carrinho anônimo server-side (`carts.user_id` NOT NULL permanece; guest continua em localStorage).
- Carrinho abandonado rastreável para guest.
- Página pública de rastreio por e-mail/link com token (futuro, se o dono quiser).
- Lock distribuído para corrida de cupom simultâneo.
