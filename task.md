#  Feature aruanda_versão_0.4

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
    (branch fix/payment-tests-money-audit — mergeada na dev; trava do cálculo aditivo com dente + corte de 53 testes redundantes)

## Diagnóstico (Fase 3)
- O bug do dinheiro JÁ estava corrigido na `dev`: a lógica é ADITIVA (merge `e713b4cd`). O caminho atual gera **99,19**, não 100,80. O 100,80 era o cálculo COMPOSTO anterior (PIX 5% sobre `subtotal − cupom`).
  - Fonte de verdade: `OrderService.createOrder` (PIX sobre `totalOrder` cheio), `Order.getFinalTotal` = `subtotal + frete − desconto`, `CouponService.calculateDiscount` (percentual), `CheckoutService` envia `getFinalTotal` ao gateway. FE: `checkoutCalculations.ts`.
- O problema real eram **testes frouxos**: ficavam verdes durante o bug porque mockavam a camada da conta e/ou nunca travavam o valor EXATO quando cupom PERCENTUAL e PIX se combinam.

## Correções aplicadas (endurecimento com "dente")
- [x] `OrderServiceTest.MoneyScenario` — novo **M07** (cupom 25% = 32,25 + PIX 5% sobre 129 cheio = 6,45 → desc 38,70 / final 99,19). Dente: mutação para PIX composto quebra M02/M06/M07 com 100,80. 38,70 = teto PIX (30% de 129) → cobre a fronteira do cap.
- [x] `CheckoutFlowIntegrationDDTTest.pixWithPercentageCoupon_chargesAdditiveFinalTotal_notCompound` — integração REAL (Checkout+Order+Payment); assere `saved.getFinalTotal()` E captura o `PaymentRequest` para travar que o valor REALMENTE cobrado no gateway == 99,19 (Zero-Trust de valor).
- [x] FE `checkoutCalculations.test.ts` — caso numérico exato do incidente (subtotal 129, frete 8,89, cupom 25%, PIX 5% → 99,19).
- [x] `PaymentServiceDDTTest` (W → corrigido) — happy-path PIX e cartão agora travam, via ArgumentCaptor, que o gateway é cobrado EXATAMENTE o valor solicitado (`getAmount()`).

## Auditoria quantitativa (por que a suíte ficava verde com o bug)
- **~950 testes de pagamento; só ~26 verificavam a aritmética do dinheiro** (valor exato de desconto/finalTotal/valor cobrado). O resto valida entrada inválida, exceções, segurança, boundary e plumbing — nada disso pega 100,80 vs 99,19.
- Provas: `CouponServiceDDTTest` (130 testes, só ~4 asseram `discountAmount` exato); `PaymentServiceDDTTest` (50) + `PaymentProcessingDDTTest` (50) testavam o MESMO `PaymentService` sem travar o valor cobrado; 73 linhas `assertThrows`; `AffiliateCouponDDTTest` com tautologias de Lombok.

## Consolidação (corte de redundância — autorizado)
- [x] **Removido `PaymentProcessingDDTTest` (50 testes)** — matriz paralela e mais fraca do mesmo `PaymentService`; cobertura subsumida por `PaymentServiceDDTTest` + `MercadoPagoGatewayAdapterDDTTest`/`MercadoPagoPaymentWebhookDDTTest`. Nenhuma cobertura real perdida.
- [x] **`AffiliateCouponDDTTest`**: removido bloco `BasicMethods` (builder/toString/equals — testavam Lombok). Mantida a validação real de desconto máximo (5%).
- Validação final: backend **4148 → 4095 testes (−53), 0 falhas**; checkstyle/PMD limpos; FE jest/typecheck/lint limpos. **Nenhuma alteração de produção.**

## Achados registrados — over-mock aceito como ORQUESTRAÇÃO (não validam dinheiro; conta real coberta acima)
- (O) `CheckoutServiceDDTTest` — mocka `orderService.createOrder`; testa orquestração e só assere `status`. Cenários `[SI]/[SA]` tautológicos (`doThrow` → `assertThrows(Exception)`). Recomendação futura: mover defesas de injeção para teste real de `CheckoutValidationService`.
- (O) controllers de checkout/payment — mockam serviços (apropriado para teste de controller). (W) FE `CheckoutPage.test.tsx` — `createOrder` mockado; math coberto em `checkoutCalculations.test.ts`.

# fase 4

## Tarefa 1

> Status: IMPLEMENTADO (mergeado na dev — feat/dashboard-bg-removal) — aguardando validação visual no browser.
> - Remoção **client-side** no browser do admin (`@imgly/background-removal`, ONNX/WASM) → zero custo de CPU/RAM no VPS. Escopo: **Auto IA + pincel de refino** (apagar/restaurar) com rastro azul, desfazer e aprovar.
> - `MediaEditorModal.tsx` (novo): clique na miniatura abre modal; vídeo só reproduz; imagem tem ações (Definir Capa, Remover Fundo) + editor. Resultado (fundo branco) substitui `file` e sobe pelo pipeline existente (watermark+WebP da Fase 2). **Sem alteração de backend.**
> - `backgroundRemoval.ts` (util novo) + integração no `MediaGallery.tsx`; stub `MediaService.removeBackground` aposentado.
> - Runtime ONNX/wasm em chunk lazy (baixa só ao abrir o editor; cache no browser); modelo via CDN do @imgly.
> - Gate verde: typecheck + lint + jest (383) + build. Falta: validar a qualidade real do recorte/pincel no navegador (modelo baixa na 1ª vez).

[x] precisamos adicionar a funcionalidade de remoção de fundo da imagen, com ou sem IA, no projeto dashboard no momento da criação ou edição do produto ao clickar no elemento <div class="relative group rounded-lg overflow-hidden border h-40 bg-gray-100"><img src="http://localhost:8000/api/local-media/0c6c631f-24e5-49bc-84e5-9fd4b7f58174.webp" alt="Media Preview" class="w-full h-full object-cover transition-all duration-300 ring-4 ring-amber-500 ring-offset-2 scale-[0.98] rounded-lg shadow-xl shadow-amber-500/20"><div class="absolute top-0 left-0 bg-gradient-to-r from-amber-600 to-amber-400 text-white text-[10px] font-bold px-2 py-1 rounded-br-lg shadow-md z-20 flex items-center gap-1 uppercase tracking-wider"><svg xmlns="http://www.w3.org/2000/svg" width="10" height="10" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="3" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-wand-sparkles" aria-hidden="true"><path d="m21.64 3.64-1.28-1.28a1.21 1.21 0 0 0-1.72 0L2.36 18.64a1.21 1.21 0 0 0 0 1.72l1.28 1.28a1.2 1.2 0 0 0 1.72 0L21.64 5.36a1.2 1.2 0 0 0 0-1.72"></path><path d="m14 7 3 3"></path><path d="M5 6v4"></path><path d="M19 14v4"></path><path d="M10 2v2"></path><path d="M7 8H3"></path><path d="M21 16h-4"></path><path d="M11 3H9"></path></svg>Capa Principal</div><div class="absolute inset-0 bg-black/50 opacity-0 group-hover:opacity-100 transition-opacity flex flex-col justify-between p-2 pointer-events-none group-hover:pointer-events-auto"><div class="flex justify-end"><button type="button" title="Remover" class="absolute top-2 right-2 p-1 bg-red-500 text-white rounded-full opacity-0 group-hover:opacity-100 transition shadow-lg hover:bg-red-600 z-30"><svg xmlns="http://www.w3.org/2000/svg" width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-x" aria-hidden="true"><path d="M18 6 6 18"></path><path d="m6 6 12 12"></path></svg></button></div><div class="flex gap-2"><button type="button" class="text-xs px-2 py-1 rounded bg-indigo-600 text-white">Capa</button><button type="button" title="Remover Fundo (IA)" class="bg-purple-600 text-white p-1 rounded hover:bg-purple-700"><svg xmlns="http://www.w3.org/2000/svg" width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-wand-sparkles" aria-hidden="true"><path d="m21.64 3.64-1.28-1.28a1.21 1.21 0 0 0-1.72 0L2.36 18.64a1.21 1.21 0 0 0 0 1.72l1.28 1.28a1.2 1.2 0 0 0 1.72 0L21.64 5.36a1.2 1.2 0 0 0 0-1.72"></path><path d="m14 7 3 3"></path><path d="M5 6v4"></path><path d="M19 14v4"></path><path d="M10 2v2"></path><path d="M7 8H3"></path><path d="M21 16h-4"></path><path d="M11 3H9"></path></svg></button></div></div></div>.

ele deve abrir a imagen em um modal para visualização dela inteira, caso click em video deve abrir o video para reprodução apenas isso, para imagen o modal deve conter os botoes que ja existe como torna capa, o label informativo de imagem capa caso seja, e botão de remover fundo, ao clicak deve aparecel o icone de loade como aparece no momento de salvando o produto, apois deve aparecer a imagem com fundo removido, (em outras palavras o produto com fundo branco), seria ideal ter opção de selecionar o produto antes de iniciar a remoção de fundo, ex: um botão de varinha magina que ao selecionar eu posso manter o botão de click presionada e por onde eu passar vai deixando um rastro azul transparente para facilitar a identificação do objeto(produto) que devera ter seu fundo removido e passara a ser um fundo branco, apois a remoção do fundo deve ter opção de desfazer ou aprovar.

quero opções para realização dessa tarefa levando em consideração o local de produção uma vps Núcleo da CPU 1 Memória 4 GB Espaço em disco 50 GB Largura de banda 4 TB, essa função é somente para inserção e edição de fotos do produto.

## Tarefa 2

[x] quero conectar a ia para gerar e melhorar titulo e descrição, ao clickar no elemento: <button type="button" class="flex items-center gap-1.5 px-3 py-1 bg-indigo-50 text-indigo-600 rounded-lg text-[10px] font-black uppercase tracking-tighter hover:bg-indigo-100 disabled:opacity-50 transition-colors"><svg xmlns="http://www.w3.org/2000/svg" width="12" height="12" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" class="lucide lucide-wand-sparkles" aria-hidden="true"><path d="m21.64 3.64-1.28-1.28a1.21 1.21 0 0 0-1.72 0L2.36 18.64a1.21 1.21 0 0 0 0 1.72l1.28 1.28a1.2 1.2 0 0 0 1.72 0L21.64 5.36a1.2 1.2 0 0 0 0-1.72"></path><path d="m14 7 3 3"></path><path d="M5 6v4"></path><path d="M19 14v4"></path><path d="M10 2v2"></path><path d="M7 8H3"></path><path d="M21 16h-4"></path><path d="M11 3H9"></path></svg> Gerar via IA</button>.

ele deve pega a imagem capa, o titulo e descrição, temos um modelo parão de descrição e titulo que devem ser respeitado, a melhora de descrição não pode remover as imagens da descrição caso tenha, e deve ser possivel desfazer caso a modificação não seja adequada, para essa conexão tenho vertex ia da google possivel encontra informações do funcionamento dela no diretorio ~/workspace/N8N/ .

quero sugestões para a ultilização de modelos como fazer a ia respeitar esse modelos, como fazer a integração. não quero subir um sistema n8n, devido a limitação da vps Núcleo da CPU 1 Memória 4 GB Espaço em disco 50 GB Largura de banda 4 TB. 

ação esperada.

adicione a foto do produto.
escrevo o titulo: Saia de Cetim

descrição: Roda (Largura total) 3,00 metros
Altura (Comprimento)
90 cm a 95 cm
Cintura (Elástico)
70 cm a 140 cm (repouso ao estiramento máximo)
Veste (Manequim)
36 ao 52

ele entrega:
sem autera a imagem capa.
titulo:
Saia de Cetim 3m de Roda Umbanda Candomblé Ateliê Filhos de Aruanda

descrição:
SEJA BEM-VINDO(A) AO ATELIÊ FILHOS DE ARUANDA, MUITO AXÉ!

Apresentamos nossa saia de cetim para Umbanda e Candomblé, uma peça desenvolvida para garantir elegância, movimento e respeito aos fundamentos litúrgicos. Se você busca comprar saia de cetim dourada , comprar saia de cetim amarela de alta qualidade, com excelente caimento e acabamento refinado, esta peça é a escolha ideal para suas giras, festas e obrigações.

Confeccionada com todo o cuidado artesanal, nossa saia une o brilho do tecido à praticidade necessária para o dia a dia religioso, sendo um dos itens mais procurados em nosso catálogo de artigos religiosos de matriz africana.

Diferenciais e Qualidade Premium 

Movimento Incrível: Com 3 metros de roda, esta saia proporciona o movimento amplo e fluido necessário para as danças ritualísticas, trazendo imponência e beleza ao seu trabalho espiritual.

Ajuste Inteligente: O cós conta com a combinação de elástico reforçado e cordão, permitindo um ajuste perfeito ao corpo. Isso garante conforto e segurança durante toda a gira.

Versatilidade de Tamanhos: Desenvolvida em tamanho único, a peça atende confortavelmente do manequim 38 ao 52, adaptando-se perfeitamente à sua necessidade.
Acabamento Artesanal: Possui um delicado detalhe na barra, conferindo um toque de sofisticação e zelo que só uma peça feita à mão pode oferecer.

Especificações Técnicas 

Especificação
Medida Aproximada
Roda (Largura total)
3,00 metros
Altura (Comprimento)
90 cm a 95 cm
Cintura (Elástico)
70 cm a 140 cm (repouso ao estiramento máximo)
Veste (Manequim)
36 ao 52
Tecido
Cetim de alta qualidade

Cuidados e Recomendações 

Lavagem: Por ser um tecido delicado, recomendamos a lavagem à mão para preservar a integridade do cetim e dos detalhes da barra.
Nota de Exclusividade: Este é um produto artesanal, feito com muita dedicação, carinho e axé. Pequenas variações entre uma peça e outra podem ocorrer, garantindo a exclusividade do seu produto.

Atenção: Imagens meramente ilustrativas. A cor real do produto pode variar conforme o brilho e as configurações do seu dispositivo de visualização.
Ficou com alguma dúvida sobre o tamanho ou cores disponíveis? Estamos sempre à disposição no campo de perguntas abaixo para ajudar você a levar o melhor axé para a sua vida!

Esta cor é amplamente utilizada para honrar Oxum, Iansã (em qualidades como Oyá Bagán), a Pombagira Cigana do Ouro, , e é essencial para a falange das Ciganas da Linha do Oriente e das Baianas da Linha de Oxum.

## Tarefa 3

[x] analise o sistema de descrição do produto, colo uma descrição nela com a quantidade de espações e formatação correta, porem no site store a formatação se quebra com mais saltos de linha, as vezes volto no produto entro na edição apago um salto de linha salvo novamente e os erros são corrigos, investigue, todos para identificar erros compare um com outro para verificar se esta passando alguma coisa neles.

antes de propor mudanças me traga o relatorio.

## Tarefa 4

[x] vamos remover a opção de clientes adicionar fotos ou videos nas avaliações, no projeto dashboard que faz a avaliação mock e store que contem a avaliação feita pelo clientes.


# Feaature aruanda_versão_1.0

usu dos cupons
cupons publico
cupons exclusivo de produtos publico ou não
cupons exclusivo para assinantes

assinatura
produtos definido pelo admin
cliente escolhe os produtos pre-definido pelo admin - com desconto referente a rotatividade, ex: a cada 7 dias 30% de desconto, a cada 14 dias 15% a cada mês 5% 

[] corrigir criação de cupon ligado a um produto.
[] corrigir painel de analise para reporta o valor da venda não valor do produto sem desconto, entender melhor o ideal.
[] Ajuste de tests E2E.
[] correção de wornigs backend
[] processo manual de pagamento de comisção para afiliado
[] Melhorar visualização de historico de vendas do afiliado, melhorar visualização de ganhos disponiveis.
[] identifica como historico de comissõe é exibido.
[] adicionar filtros para exibir clientes com asinatura newsletter ativas.

[] melhora a logica de recomendação dos produtos.
[] auditora todos os tests para identificar amadorismo e possibilidade de falso possitivo.
[] corrigir filtros ordenação de produtos/variavel projeto dashboard

[] adicionar opção de de gegar etiqueta automatica ou manual, conexão com impressora para imprimir direto.
[] adicionar opção de gerar Nota Fiscal automatica ou manual, envio para email ou impressão.

[] entender a ligação de googel analytics e google ads com dashboard.