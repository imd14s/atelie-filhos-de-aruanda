# fase 1 (CONCLUÍDA ✅)
todas essas atualizações voce tem permissão para atualizar os tests.
[x] caso a variavel não contenha cor ou tamanho, o tamanho default, unico, cor não tem default pois o produto não tem cor predominante logo é um campo descartado, o slug fica com titulo + tamanho, é imposivel produtos cor, tamaho e tituros iguais, verificar se a logica do projeto condiz com isso.
[x] corrigir as url para padrão portugues manter em ingles apenas palaves que ja foram adotadas como login, cookies, etc.
[x] busca urls que não estão usando slog como caminho e corrigir ex: categorias esta usando id na url.
[x] melhorar a busca serch para encontra produtos quando digitado saia roza, encontra mesmo que não contenho roza no titulo porem tem na cor mesma logica pelo tamanho, em outras paravras adicionar o titulo da variavel, cor e tamanho no include da busca do heard.
[x] na fita e em todos os lugares que fala do frete gratis e informa o servico de frete, J3 Flex remova o nome J3 flex exemplo: de:Frete Grátis para regiões selecionadas com J3 Flex . para: Frete Grátis para regiões selecionadas.

[x] o carrinho deve conte a mesma logica de frete gratis. quando tiver disponibilidade da j3 flex exibir a barra de progresso caso não tenha chegado na meta, exibir com a mensagem, caso tenha chegado exibr o valor correto gratis, não o valor 0,00, quando o valor total alterar devido adicionar ou remover produto o frete deve ser recaulculado.


[x] as url das categorias devem ser montadas com slug não com id.

[x] iniciar uma auditoria nos tests referente aos cupoms para identificar se ha tests com falso possitios, tests com construção fraca, tests que mockan muitos dados e não valida a logica e conta. (achados na seção "Auditoria de cupom — achados" abaixo)

[x] modificar o metodo de cobra disconto agora os discontos devem ser somados para poder ser discontado, ex: pix 5% bemvindo 25% disconto de 30%. (branch fix/desconto-aditivo — backend.sh + FE jest/tsc verdes; aguardando merge)
    - Hoje o desconto é COMPOSTO, não somado: PIX incide sobre (subtotal − cupom). `CouponDiscountPolicy` define `MAX_TOTAL_DISCOUNT_PERCENT = 0.2875` (0.25 + 0.05*0.75) e o FE (`store/src/utils/checkoutCalculations.ts:calculatePixDiscount`) usa `base = subtotal − couponDiscount`.
    - Novo comportamento: descontos ADITIVOS → cupom 25% + PIX 5% = 30% sobre o subtotal cheio.
    - Pontos a alterar (fonte de verdade = backend): (1) `CouponDiscountPolicy.MAX_TOTAL_DISCOUNT_PERCENT` 0.2875 → 0.30 e `calculateEffectiveCap` (PIX deixa de multiplicar por 0.75); (2) `formatCapPercent` "28,75%" → "30%"; (3) a conta de cobrança real em `OrderService.createOrder` (PIX sobre subtotal, não sobre subtotal−cupom); (4) FE `calculatePixDiscount` (base = subtotal cheio); (5) atualizar testes que travam 28,75%: `CouponServiceDDTTest.DiscountCapDDT` e `checkoutCalculations.test.ts`.

# Auditoria de cupom — achados (2026-06-09)
Crivo: (a) falso positivo — passa pelo motivo errado; (b) construção fraca — assere pouco/tautologia; (c) over-mock — a regra real nunca roda; (d) rótulo falso — [SI]/[SA] sem o ataque correspondente.
> Todos os 12 corrigidos na branch `fix/coupon-tests-audit` (125/125 nas 7 classes tocadas; backend.sh verde; mergeada na dev em 2026-06-10).

## 🔴 Crítico — a regra real nunca executa / conta não validada
[x] C1. `backend/.../api/marketing/CouponDDTTest.java:49-91` — controller test com regras de negócio INVENTADAS ("Desconto não pode ser maior que 100%", "Cupom expirado", "Valor mínimo de compra não atingido"…) que não existem no `CouponService`; o serviço é `@MockBean` devolvendo os resultados fabricados → assere que o mock devolve o que mandaram. `expectedHttpStatus` sempre 200 (decorativo); `$.discountAmount` só `.exists()`.
[x] C2. `backend/.../service/subscription/SubscriptionCouponServiceDDTTest.java:69-73` — o teste calcula `isValid` no próprio corpo e faz `when(coupon.isValid()).thenReturn(isValid)`; o `SubscriptionCouponEntity.isValid()` de produção nunca executa (lógica reimplementada no teste).
[x] C3. Desconto de cupom de AFILIADO sem asserção de valor — `AffiliateCouponServiceImpl.validate` calcula `cartTotal*%/100` (5% de 100 = 5,00); `AffiliateCouponServiceDDTTest.java:179-184` chama 5x e assere só `valid()`, nunca `discountAmount()`.
[x] C4. `backend/.../service/marketing/CouponServiceTest.java:96-106` (`validate_Ddt`) — monta o cupom sem `type`/`value` → `calculateDiscount` retorna ZERO em todos os 15 cenários; o teste só checa `valid()`/`message()`, nunca a conta.

## 🟡 Construção fraca — smoke test disfarçado de DDT
[x] W1. `backend/.../api/marketing/CouponControllerTest.java:90-112` — mocka `CouponValidationResult` e o mapper, assere só `status().isOk()` + `verify`; não checa corpo (valid/discount/finalTotal). Os 3 cenários têm asserções idênticas.
[x] W2. `backend/.../persistence/marketing/CouponRepositoryTest.java:62-70` — casos de erro esperam `Exception.class` (tipo mais amplo); passaria por qualquer falha, não prova que foi a CHECK constraint de valor.
[x] W3. `SubscriptionCouponServiceDDTTest.java:249-263` (`generateCoupons`) — assere só `result.size()`; desconto (10%) e validade (30d) do plano nunca conferidos nos cupons gerados.

## 🟠 Rótulo de segurança falso / tautologia
[x] S1. `backend/.../domain/affiliate/model/AffiliateCouponDDTTest.java:143-152` ([SI]) — "teste XSS" com `code("TESTCODE")`, sem payload e sem asserção de XSS.
[x] S2. `SubscriptionCouponServiceDDTTest.java:127-130` ([SI]) — SQLi/XSS com `couponExists=false` → só "não encontrado", igual a typo; repositório mockado, nenhuma defesa de injeção roda.
[x] S3. `SubscriptionCouponServiceDDTTest.java:191-192` (T04 [SA]) — nome diz "bloquear cupom de outra assinatura" mas o teste espera sucesso (`isValid=true`).
[x] S4. Campos decorativos nunca aseridos — `securityLevel`/`expectedErrorType` em `CouponServiceTest.java:90` e enum `SecurityLevel` em `SubscriptionCouponServiceDDTTest.java:38`. Efeito: em `CouponServiceTest`, "Dono diferente" (l.156) e "Cupom exclusivo" (l.170) têm inputs idênticos → duplicata.
[x] S5. `AffiliateCouponDDTTest` T01–T04 e T21–T23 — tautologias de builder (`builder().x(v)` → `assertEquals(v, getX())`).

## 🟢 Bem construídos (referência do que está certo — não mexer)
- `CouponServiceDDTTest.validateDDT:576-587` (discountAmount exato) e `DiscountCapDDT:1462-1584` (cap PIX/não-PIX, boundaries, replay FRETE15).
- `CouponEntityTest` (defaults `onCreate`), `checkoutCalculations.test.ts` (money math FE), `marketingService.test.ts` (normalização de contrato), `CouponModal.test.tsx` (boundary 25%/R$15), auth de controller (401 anônimo).

# fase 2

[x] adicionar um editor de imagem para mudar o formato para webp e adicionar uma marca dagua no canto INFERIOR direito. (branch feat/product-image-watermark-webp — backend.sh verde; mergeada na dev)
    - ImageProcessingService: recebe a imagem do produto/variante, aplica o logo (classpath:logo.png) como marca d'água no canto inferior direito com opacidade 80% ANTES de converter para WebP (mais leve, qualidade preservada).
    - Implementado com Scrimage (já no pom) em vez de Thumbnailator — Thumbnailator não escreve WebP; Scrimage faz watermark + encode WebP nativo (cwebp/dwebp).
    - Escopo: só imagens de produto/variante via MediaStorageProvider.uploadProductImage(); vídeos e demais mídias (review/blog/perfil) seguem upload() cru. Decisão pelo MIME (shouldProcess).
    - Posição definida como inferior direito (a spec original dizia superior; ajustado por decisão do usuário em 2026-06-10).
    - Removidos os fallbacks de localhost de application.yml/@Value (env vars obrigatórias; .env provê os valores em dev/prod).
    - Testes: ImageProcessingServiceDDTTest (magic bytes WebP, posição, dimensões, resiliência); MediaStorageIntegrationTest passou a usar JPEG real no fixture (o upload agora decodifica a imagem).

# fase 3

[x] correção do pagamento uma compra de 129 frete 8,89, desconto cupom 32,25, desconto pix 6,45.  total: 99,19, como gerol uma conta de 100,80, todos os tests referentes a processo de pagamento estão comprometidos, é inaceitavel ter tests verdes com esse erro grotesco de logica, isso é pagamento os valores devem ser extritamente verdadeiros, os tests devem ser restritivos para garantir funcionalidade. os tests devem garantir que os calculos estão sendo feito com precisão estamos trabalhando com dinheiro prioridade maxima, todos os tests de ecosistema do pagamento devem ser revisto com olhar de um profissional.
    (branch fix/payment-tests-money-audit — sweep C/W/O/S do ecossistema de pagamento; cenário exato travado com dente; suite backend + FE verdes; aguardando autorização de merge)

## Diagnóstico (Fase 3)
- O bug do dinheiro JÁ estava corrigido na `dev`: a lógica é ADITIVA (merge `e713b4cd`). O caminho atual gera **99,19**, não 100,80. O 100,80 era o cálculo COMPOSTO anterior (PIX 5% sobre `subtotal − cupom`).
  - Fonte de verdade: `OrderService.createOrder` (PIX sobre `totalOrder` cheio), `Order.getFinalTotal` = `subtotal + frete − desconto`, `CouponService.calculateDiscount` (percentual), `CheckoutService` envia `getFinalTotal` ao gateway. FE: `checkoutCalculations.ts`.
- O problema real era **testes frouxos**: ficavam verdes durante o bug porque mockavam a camada da conta e/ou nunca travavam o valor EXATO quando cupom PERCENTUAL e PIX se combinam.

## Correções aplicadas (endurecimento com "dente")
- [x] `OrderServiceTest.MoneyScenario` — novo **M07** (cupom 25% = 32,25 + PIX 5% sobre 129 cheio = 6,45 → desc 38,70 / final 99,19). Dente: mutação para PIX composto quebra M02/M06/M07 com 100,80. 38,70 = teto PIX (30% de 129) → cobre a fronteira do cap.
- [x] `CheckoutFlowIntegrationDDTTest.pixWithPercentageCoupon_chargesAdditiveFinalTotal_notCompound` — integração REAL (Checkout+Order+Payment); assere `saved.getFinalTotal()` E captura o `PaymentRequest` para travar que o valor REALMENTE cobrado no gateway == 99,19 (Zero-Trust de valor). Dente comprovado.
- [x] FE `checkoutCalculations.test.ts` — caso numérico exato do incidente (subtotal 129, frete 8,89, cupom 25%, PIX 5% → 99,19).
- [x] `PaymentServiceDDTTest` (W → corrigido) — happy-path PIX e cartão agora travam, via ArgumentCaptor, que o gateway é cobrado EXATAMENTE o valor solicitado (`getAmount()`); antes só checavam status/paymentMethodId/installments.

## Achados auditados — já robustos (não mexer)
- `OrderServiceTest.MoneyScenario` M01–M06 (additive exato), `OrderServiceDDTTest` P01–P03 (approved exato; rejected; **subpagamento rejeitado** com `SecurityException` "insuficiente" — paga 50,00 e falha).
- `CheckoutFlowIntegrationDDTTest` cartão 2x (paidAmount=110 com juros do MP travado na criação). `CouponServiceDDTTest` (discountAmount exato; cap PIX/não-PIX).

## Achados registrados — over-mock aceito como ORQUESTRAÇÃO (não validam dinheiro; conta real coberta acima)
- (O) `CheckoutServiceDDTTest` — mocka `orderService.createOrder` em todos os cenários; testa orquestração e só assere `status`. Não mente sobre dinheiro (não assere valores do mockOrder). PORÉM cenários de erro `[SI]/[SA]` são tautológicos: `doThrow(...)` → `assertThrows(Exception)` "sem validar mensagem". Recomendação futura: mover defesas de injeção para teste real de `CheckoutValidationService`.
- (O) `CheckoutDDTTest`, `CheckoutControllerTest`/`IntegrationTest`, `CheckoutSecurityDDTTest`, `PaymentControllerIntegrationTest` — mockam serviços na camada de controller (apropriado para teste de controller, desde que não afirmem validar a conta).
- (W) FE `CheckoutPage.test.tsx` — `createOrder` mockado; assere só `cardId`/`paymentMethod`, não os campos de dinheiro (math coberto em `checkoutCalculations.test.ts`).

## Auditoria quantitativa (por que a suíte ficava verde com o bug)
- **~950 testes de pagamento executados; só ~26 verificam a aritmética do dinheiro** (valor exato de desconto/finalTotal/valor cobrado). O resto valida entrada inválida, exceções, segurança, boundary e plumbing — nada disso pega 100,80 vs 99,19.
- Provas: `CouponServiceDDTTest` (130 testes, só ~4 asseram `discountAmount` exato; 16 só `valid()`/`message()`); `PaymentServiceDDTTest` (50) + `PaymentProcessingDDTTest` (50) testavam o MESMO `PaymentService` sem travar o valor cobrado; 73 linhas `assertThrows`; `AffiliateCouponDDTTest` com tautologias de Lombok.

## Consolidação (cortar redundância — autorizado pelo usuário)
- [x] **Removido `PaymentProcessingDDTTest` (50 testes)** — matriz paralela e mais fraca do mesmo `PaymentService`; cobertura subsumida por `PaymentServiceDDTTest` (PIX/cartão/cartão-salvo/parcelas/segurança, agora com captor de valor) + `MercadoPagoGatewayAdapterDDTTest`/`MercadoPagoPaymentWebhookDDTTest` (refund, webhook, `findByExternalId`). Nenhuma cobertura real perdida.
- [x] **`AffiliateCouponDDTTest`**: removido bloco `BasicMethods` (T25 builder-independente, T26 toString, T27 equals/hashCode) — testavam Lombok, não regra de negócio. Mantida a validação real de desconto máximo (5%).
- Princípio: dinheiro precisa de teste que RODE A CONTA e trave o valor; multiplicar casos de erro/boundary só incha a suíte. Foco em lógica, não em variações negativas.