# Plano de Trabalho — Edição de Produtos/Variantes/Mídia

> **Origem:** Auditoria de testes apontou brechas, falsos positivos e endpoints faltantes que impedem garantir o fluxo de edição.
> **Decisão arquitetural:** Opção **A** — criar endpoints REST dedicados (`PATCH/DELETE` por variante e mídia). O `PUT /products/{id}` continua existindo para criação/atualização completa, mas operações granulares passam a ter rota própria.
> **Modelo de execução:** múltiplos agentes em paralelo, **um worktree por TASK**, branch a partir de `dev`, merge em `dev` só após autorização do usuário.

---

## ⚙️ Regras de engajamento (vale para todas as TASKs)

1. **Worktree obrigatório:** `git worktree add -b <branch> ../<nome-task> dev`. Trabalhe sempre no diretório do worktree, nunca em `/home/imdias/workspace/AtelieFilhosDeAruanda-` direto.
2. **Nomenclatura:** branch e worktree devem usar o nome da TASK (ex: `fix/product-variant-patch-endpoint`, worktree `../product-variant-patch-endpoint`).
3. **Hierarquia de verdade:** Banco > Testes Backend > Backend > Testes Frontend > Frontend. Backend antes do dashboard nos requisitos correlatos.
4. **Não modificar testes existentes** sem autorização do usuário. Se um teste existente atrapalhar, parar e pedir.
5. **Não modificar `checkstyle.xml`, `pmd.xml`, `eslint.config.js`, `pre-push.sh`** sob nenhuma hipótese.
6. **Comunicação em pt-br**, código em inglês com camelCase, identificadores ≥ 4 caracteres (exceto `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin`).
7. **Comentários de função:** explicar o que faz, o que espera, o que retorna. Não comente o óbvio.
8. **Validação:** ao final de cada TASK, rodar a suite específica do worktree (Jest para dashboard, Maven para backend) e o script global (`./scripts/backend.sh` ou `./scripts/dashboard.sh`) antes de pedir merge.
9. **Merge na `dev` exige autorização explícita do usuário.** Após merge: `git worktree remove ../<nome>` + `git branch -d <branch>`.
10. **Documentar em `docs/MEMORIA.md`** o que foi feito, com seção datada, motivação, arquivos alterados, e lição aprendida (se houver).

---

## 🗺️ Grafo de dependências

```
        [F1A]──┐
        [F1B]──┤
        [F1C]──┤
               ├──► (limpeza concluída) ──► [F3A] ─┐
                                            [F3B] ─┤
                                            [F3C] ─┤
                                                   ├──► [F4A] ──► [F4B] ─► [F2A]
                                                   ├──► [F4C] ──┘         [F2B]
                                                   └──► [F4D]              [F2C]
```

- **F1\*** (limpeza de falsos positivos): podem rodar em paralelo. Sem dependências.
- **F3\*** (cobertura backend dos endpoints atuais): podem rodar em paralelo entre si, mas idealmente depois de F1 para não competir com testes que mentem.
- **F4\*** (endpoints REST novos): cada um pode rodar em paralelo; dependem de F3 só conceitualmente (não em código).
- **F2\*** (testes dos componentes UI do dashboard): dependem de F4 para os fluxos de delete granular usarem os endpoints novos. Podem rodar em paralelo entre si.

---

## 🧹 FASE 1 — Limpar falsos positivos (3 TASKs paralelas)

### TASK F1A — Limpar assertions tautológicas no E2E
- **Branch:** `cleanup/e2e-catalog-tautological-assertions`
- **Worktree:** `../e2e-catalog-tautological-assertions`
- **Escopo:** `dashboard/tests-e2e/catalog.spec.ts`
- **O que fazer:**
  1. Localizar todas as ocorrências de `expect(true).toBeTruthy()` e `expect(... || true).toBeTruthy()` (≈30 ocorrências).
  2. Para cada uma, decidir:
     - Se o teste **pode** ser corrigido (há um seletor real para assertir): trocar pela assertion real.
     - Se não pode (depende de fluxo não implementado): converter para `test.skip(..., { reason })` documentando o motivo.
  3. Remover comentários "Pass either way", "may succeed even if no explicit success message", "just verify test runs without crash".
- **Critérios de aceitação:**
  - `grep "expect(true).toBeTruthy" dashboard/tests-e2e/catalog.spec.ts` retorna 0 linhas.
  - `grep "|| true).toBeTruthy" dashboard/tests-e2e/catalog.spec.ts` retorna 0 linhas.
  - Todo `test.skip` tem comentário explicando por que está skipado.
  - `npx playwright test --list` continua listando os testes (não foi deletado, foi skipado/consertado).
- **Atenção:** este é o único tipo de mudança em teste autorizada por antecipação — falsos positivos não são "fonte de verdade", são ruído.

### TASK F1B — Remover DDT duplicados no backend
- **Branch:** `cleanup/product-variant-ddt-duplicates`
- **Worktree:** `../product-variant-ddt-duplicates`
- **Escopo:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductVariantDDTTest.java`
- **O que fazer:**
  1. Remover os métodos `priceAndStockValidation_DDT` (L281-289) e `securityValidation_DDT` (L291-299). Ambos apenas filtram e re-executam `variantScenarios_DDT(scenario)` — inflam contagem sem cobrir nada novo.
  2. Verificar que `variantScenarios_DDT` continua exercitando todos os cenários (já exercita).
- **Critérios de aceitação:**
  - `mvn test -Dtest=ProductVariantDDTTest` continua passando.
  - Contagem cai de N×3 para N (esperado).
- **Atenção:** confirmar com o usuário antes de deletar testes — embora seja remoção de redundância, regra é não modificar testes sem autorização. Se houver dúvida, marcar como `@Disabled` com motivo.

### TASK F1C — Corrigir teste XSS falso positivo
- **Branch:** `fix/media-xss-test-validates-sanitization`
- **Worktree:** `../media-xss-test-validates-sanitization`
- **Escopo:** `backend/src/test/java/com/atelie/ecommerce/api/media/MediaControllerDDTTest.java::upload_XSSInFilename_ShouldBeHandled`
- **O que fazer:**
  1. Hoje o teste mocka `mediaService.upload` para sucesso e afirma 201 → não valida XSS, valida apenas que o controller retorna 201 se o service não joga.
  2. Reescrever para que valide o filename SANITIZADO armazenado no `MediaAsset.getOriginalFilename()` (que aparece no body ou no banco).
  3. Opção: usar `ArgumentCaptor<MultipartFile>` para capturar o que chegou no service e verificar que o filename original passou inalterado (sanitização é responsabilidade do service) **OU** rodar service real com `@SpringBootTest` sem `@MockBean` no service, mocando só o `MediaStorageProvider`.
- **Critérios de aceitação:**
  - Teste falha se removermos a sanitização do `MediaApplicationService`.
  - Cobre XSS no filename + retorno do controller.
- **Atenção:** este teste é fonte de verdade — vai precisar de autorização do usuário **explícita** porque está modificando um teste existente. Ler `pre.md` "Sempre que tiver que mexe em um Test explique...".

---

## 🧪 FASE 3 — Cobertura backend dos fluxos já suportados (3 TASKs paralelas)

> Rodar idealmente depois de F1 para não ter ruído de testes mentindo. Mas tecnicamente não há dependência de código.

### TASK F3A — Testes do PUT /api/products/{id} (multipart)
- **Branch:** `test/product-controller-put-integration`
- **Worktree:** `../product-controller-put-integration`
- **Escopo:** `backend/src/test/java/com/atelie/ecommerce/api/catalog/product/ProductControllerIntegrationTest.java`
- **O que fazer:** adicionar testes para `PUT /api/products/{id}` (multipart) cobrindo:
  1. `update_ChangeMainVariant_ShouldSwap` — produto com A=main, B=secondary; PUT com A=secondary, B=main → backend persiste swap correto, `variantRepository.resetMainVariant` é chamado.
  2. `update_ReplaceCoverImage_ShouldKeepSingleCover` — variante com mídia M1=cover; PUT com M1=normal, M2=cover → exatamente 1 cover ao final.
  3. `update_ClearAllMediaAndAddNew_ShouldReplace` — variante com 3 mídias; PUT com 2 mídias completamente novas → exatamente 2 ao final, antigas deletadas (verificar via `MediaCleanupRegistrar`).
  4. `update_DeleteVariant_ShouldRemoveFromProduct` — produto com A,B,C; PUT com só A,C → B deletada (verificar persistência).
  5. `update_AddNewVariant_ShouldAppend` — produto com A; PUT com A,B → B persistida com IDs novos.
  6. `update_Unauthorized_ShouldReturn401` / `update_NonAdmin_ShouldReturn403`.
- **Critérios de aceitação:**
  - 6 testes novos passando.
  - Não modifica nenhum teste existente.
  - `mvn test -Dtest=ProductControllerIntegrationTest` verde.

### TASK F3B — Testes de service para transições de variante
- **Branch:** `test/product-service-variant-transitions`
- **Worktree:** `../product-service-variant-transitions`
- **Escopo:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/product/ProductServiceDDTTest.java`
- **O que fazer:** adicionar cenários ao `productServiceScenarios()`:
  1. `S_UPDATE_CHANGE_MAIN` — usuário muda qual variante é principal (estado inicial: A=main; novo: B=main).
  2. `S_UPDATE_REPLACE_COVER` — usuário troca a mídia de capa de uma variante.
  3. `S_UPDATE_CLEAR_AND_REUPLOAD_MEDIA` — usuário envia array `media:[]` seguido de novas mídias.
  4. `S_UPDATE_DELETE_VARIANT` — usuário remove variante B do produto.
- **Critérios de aceitação:**
  - 4 cenários novos no DDT atual passando.
  - Cada cenário verifica via `argThat(...)` na entity persistida (não só status HTTP).
  - **Falhar se a lógica do service estiver errada** — não pode passar com mock complacente.

### TASK F3C — Happy path de upload de vídeo
- **Branch:** `test/media-video-upload-happy-path`
- **Worktree:** `../media-video-upload-happy-path`
- **Escopo:** `backend/src/test/java/com/atelie/ecommerce/api/media/MediaControllerDDTTest.java` + `MediaApplicationServiceDDTTest.java`
- **O que fazer:**
  1. Adicionar teste de happy path `upload_Mp4Video_ShouldSucceed` em `MediaControllerDDTTest`.
  2. Adicionar `upload_WebmVideo_ShouldSucceed`.
  3. Validar no `MediaApplicationService` que vídeos passam pela mesma pipeline mas com `type` corretamente classificado como vídeo (não imagem).
  4. Adicionar cenário de tamanho máximo de vídeo (boundary): `upload_VideoExceedsLimit_ShouldFail`.
- **Critérios de aceitação:**
  - 3 testes novos passando.
  - O service real (não mocado) classifica corretamente o tipo MIME do vídeo.

---

## 🆕 FASE 4 — Endpoints REST dedicados (4 TASKs paralelas)

> Decisão arquitetural: opção **A** — endpoints granulares. O `PUT /products/{id}` continua para fluxos completos, mas o dashboard passa a usar os endpoints novos quando o usuário edita só uma variante ou uma mídia.

### TASK F4A — PATCH /api/products/{productId}/variants/{variantId}
- **Branch:** `feat/variant-patch-endpoint`
- **Worktree:** `../variant-patch-endpoint`
- **Escopo:**
  - `backend/src/main/.../api/catalog/product/ProductVariantController.java`
  - `backend/src/main/.../application/service/catalog/product/ProductVariantService.java`
  - `backend/src/main/.../application/dto/catalog/product/UpdateVariantRequest.java` (novo DTO)
  - `backend/src/test/.../api/catalog/product/ProductVariantControllerIntegrationTest.java`
  - `backend/src/test/.../application/service/catalog/product/ProductVariantServiceDDTTest.java`
- **O que fazer:**
  1. Criar `UpdateVariantRequest` (record) com todos os campos editáveis da variante (`title`, `description`, `sku`, `gtin`, `price`, `stock`, `weight`, `height`, `width`, `length`, `color`, `size`, `active`, `isMain`).
  2. Implementar `ProductVariantService.update(productId, variantId, request)`:
     - 404 se produto ou variante não existem.
     - 409 se SKU duplicado (em outra variante).
     - Se `isMain=true`, chamar `variantRepository.resetMainVariant(productId)` antes de marcar essa variante.
     - Validar via `SecurityValidator` (mesmas regras de create).
  3. Endpoint `@PatchMapping("/{productId}/variants/{variantId}")` com `@PreAuthorize("hasRole('ADMIN')")`.
  4. Testes:
     - Service: happy path, NotFound (produto), NotFound (variante), SKU duplicado, tornar principal (verifica `resetMainVariant`), update parcial (só title).
     - Controller: 200 ADMIN, 401 sem auth, 403 CUSTOMER, 404 produto inexistente, 422 payload inválido.
- **Critérios de aceitação:**
  - Endpoint testado nas duas camadas.
  - `mvn test -Dtest=ProductVariantServiceDDTTest,ProductVariantControllerIntegrationTest` verde.
  - OpenAPI doc atualizada (anotação `@Operation`).

### TASK F4B — DELETE /api/products/{productId}/variants/{variantId}
- **Branch:** `feat/variant-delete-endpoint`
- **Worktree:** `../variant-delete-endpoint`
- **Depende:** F4A (compartilha controller, mas pode ser desenvolvido em paralelo se conflito de imports for resolvido no merge).
- **Escopo:** mesmos arquivos da F4A.
- **O que fazer:**
  1. `ProductVariantService.delete(productId, variantId)`:
     - 404 se não existir.
     - 409 se for a única variante do produto (produto precisa de ao menos 1 variante).
     - 409 se for a `main` E houver outras variantes — exigir que o usuário promova outra primeiro **OU** auto-promover a primeira não-deletada (decisão: auto-promover, mas documentar).
     - Limpar mídias da variante via `MediaCleanupRegistrar`.
  2. Endpoint `@DeleteMapping("/{productId}/variants/{variantId}")` com `@PreAuthorize("hasRole('ADMIN')")`. Retorna 204.
  3. Testes:
     - Service: happy path, NotFound, última variante, deletando main com fallback, RBAC.
     - Controller: 204, 401, 403, 404, 409 conflict.
- **Critérios de aceitação:** análogos à F4A.

### TASK F4C — DELETE /api/media/{id}
- **Branch:** `feat/media-delete-endpoint`
- **Worktree:** `../media-delete-endpoint`
- **Escopo:**
  - `backend/src/main/.../api/media/MediaController.java`
  - `backend/src/main/.../application/service/media/MediaApplicationService.java`
  - testes correspondentes
- **O que fazer:**
  1. `MediaApplicationService.delete(mediaId)`:
     - 404 se não existir.
     - Validar autorização (admin ou owner — definir com base em quem subiu).
     - Remover do storage provider (Cloudinary/S3/local) + deletar registro em banco.
     - Se a mídia está vinculada a uma variante e é a única `isCover`, escolher outra como cover OU deixar variante sem cover (decisão: promover a próxima mídia como cover automaticamente; documentar).
  2. Endpoint `@DeleteMapping("/{id}")` com `@PreAuthorize("hasRole('ADMIN')")`. Retorna 204.
  3. Testes:
     - Service: happy path, NotFound, mídia é única cover (promove outra), erro do storage provider (rollback).
     - Controller: 204, 401, 403, 404.
- **Critérios de aceitação:**
  - Não deixa mídia órfã no storage provider em caso de sucesso.
  - Rollback transacional em caso de falha parcial.

### TASK F4D — PATCH /api/media/{id}/cover (set cover)
- **Branch:** `feat/media-set-cover-endpoint`
- **Worktree:** `../media-set-cover-endpoint`
- **Escopo:** mesmos arquivos da F4C.
- **O que fazer:**
  1. `MediaApplicationService.setAsCover(mediaId)`:
     - 404 se não existir.
     - 422 se for vídeo (`video/*` não pode ser capa).
     - Resetar todas as outras mídias da MESMA variante para `isCover=false` antes de marcar essa como `true`.
  2. Endpoint `@PatchMapping("/{id}/cover")` com `@PreAuthorize("hasRole('ADMIN')")`. Retorna 200 com a mídia atualizada.
  3. Testes:
     - Service: happy path (imagem), erro (vídeo), reset de outras mídias da variante, NotFound.
     - Controller: 200, 401, 403, 404, 422.
- **Critérios de aceitação:**
  - Invariante: por variante, exatamente 1 mídia com `isCover=true` (já validado em `shouldMaintainSingleCoverPerVariant`, mas agora via novo endpoint).

---

## 🎨 FASE 2 — Testes dos componentes UI reais (3 TASKs paralelas)

> Depende das tasks F4 — os testes vão usar os endpoints novos. Pode usar MSW para mock HTTP se quiser, mas **não** usar `jest.mock(ProductService)` para esses testes específicos (regra do pre.md).

### TASK F2A — Suite de testes do MediaGallery
- **Branch:** `test/media-gallery-component`
- **Worktree:** `../media-gallery-component`
- **Escopo:**
  - `dashboard/src/components/products/MediaGallery.test.tsx` (novo)
- **O que fazer:** testar o componente real (não mockar):
  1. `should render empty state when no media`.
  2. `should add image when file selected (image/jpeg, image/png)`.
  3. `should add video when video file selected (video/mp4, video/webm)`.
  4. `should mark first image as cover automatically`.
  5. `should prevent video from being cover`.
  6. `should swap cover when user clicks "Definir Capa" on another image`.
  7. `should remove media when user clicks "Remover"`.
  8. `should clear all media and accept new uploads`.
  9. `should call onChange with correct array on every mutation`.
  10. `should display correct preview (img vs video) per type`.
- **Critérios de aceitação:**
  - Cobertura > 80% do componente real (`MediaGallery.tsx`).
  - Não usa `jest.mock` no próprio MediaGallery.
  - Pode usar `URL.createObjectURL` mock global (já existe em outros testes).

### TASK F2B — Suite de testes do VariantsManager
- **Branch:** `test/variants-manager-component`
- **Worktree:** `../variants-manager-component`
- **Escopo:**
  - `dashboard/src/components/products/VariantsManager.test.tsx` (novo)
- **O que fazer:** testar o componente real:
  1. `should render empty state when no variants`.
  2. `should render list of variants with their info (sku, title, price, stock, isMain badge)`.
  3. `should mark variant as main when user clicks the "tornar principal" toggle`.
  4. `should auto-unmark previous main when another is promoted`.
  5. `should edit variant fields and call onChange with updated variant`.
  6. `should delete variant and call onChange with reduced list`.
  7. `should refuse to delete last variant (UI feedback)`.
  8. `should auto-promote first variant when current main is deleted`.
  9. `should cancel edit and restore previous state`.
- **Critérios de aceitação:**
  - Cobertura > 80% do componente real.
  - Cada teste verifica o **callback `onChange`** com o payload correto, não só DOM.

### TASK F2C — Testes E2E reais com Playwright (substituir os falsos)
- **Branch:** `test/catalog-e2e-real-assertions`
- **Worktree:** `../catalog-e2e-real-assertions`
- **Depende:** F1A (precisa estar limpo) + F4 (precisa dos endpoints novos pra os fluxos funcionarem)
- **Escopo:**
  - `dashboard/tests-e2e/catalog.spec.ts`
- **O que fazer:** transformar os `test.skip` que F1A criou em testes reais:
  1. Login admin → criar produto → adicionar variante secundária → tornar a secundária principal → verificar via API que `isMain` mudou.
  2. Editar variante existente → verificar que apenas essa variante foi alterada via `PATCH /variants/{id}`.
  3. Deletar variante → verificar que o produto continua com as outras variantes.
  4. Adicionar 3 imagens → trocar capa → verificar invariante (1 cover).
  5. Adicionar vídeo → verificar que renderiza como `<video>` e não vira capa.
  6. Deletar todas as mídias → adicionar 2 novas → verificar via API.
- **Critérios de aceitação:**
  - 6+ specs sem `expect(true).toBeTruthy()`.
  - Cada spec faz assertion contra DOM + uma chamada de API real para confirmar persistência.
  - Roda contra backend Spring Boot em `localhost:8080`.

---

## 📦 Integração final (TASK FINAL — sequencial, 1 agente)

### TASK FINAL — Integrar endpoints novos no dashboard
- **Branch:** `feat/dashboard-uses-granular-endpoints`
- **Worktree:** `../dashboard-uses-granular-endpoints`
- **Depende:** F4A, F4B, F4C, F4D, F2A, F2B.
- **Escopo:**
  - `dashboard/src/services/ProductService.ts` (ou MediaService)
  - `dashboard/src/components/products/VariantsManager.tsx`
  - `dashboard/src/components/products/MediaGallery.tsx`
- **O que fazer:**
  1. Adicionar `ProductService.patchVariant(productId, variantId, payload)`.
  2. Adicionar `ProductService.deleteVariant(productId, variantId)`.
  3. Adicionar `MediaService.delete(mediaId)`.
  4. Adicionar `MediaService.setAsCover(mediaId)`.
  5. Atualizar `VariantsManager` para chamar os endpoints granulares ao invés de retornar tudo para o ProductForm fazer PUT.
  6. Atualizar `MediaGallery` idem.
  7. Verificar visualmente no navegador que o fluxo funciona end-to-end.
- **Critérios de aceitação:**
  - Os testes da F2A, F2B continuam passando (eles testam o componente atualizado).
  - Os testes E2E da F2C passam contra backend real.
  - Dev server roda sem erros, edição/delete/swap funcionam visualmente.

---

## ✅ Definition of Done global

Para considerar o tema "edição de produtos/variantes" como **garantido**, todas as TASKs acima precisam estar:

1. Mergeadas em `dev` (com autorização do usuário).
2. Sem nenhum `expect(true).toBeTruthy()` no codebase de testes.
3. Sem `jest.mock` em testes que validam `MediaGallery` ou `VariantsManager` reais.
4. Endpoints REST documentados em OpenAPI/Swagger.
5. `docs/MEMORIA.md` com entrada datada para cada TASK.
6. `./scripts/backend.sh` e `./scripts/dashboard.sh` verdes.

---

## 🚦 Convenções para o agente executor

Antes de pegar uma TASK:
1. **Ler todo este `task.md`** para entender o contexto e as dependências.
2. **Confirmar que as TASKs das quais depende já estão em `dev`** (via `git log dev --oneline`).
3. **Ler `.agents/workflows/pre.md`** e o `docs/MASTER_INDEX.md`.
4. **Antes de implementar funcionalidade nova**, ler `agents/skills/ddt.md`.
5. **Antes de criar elemento UI**, ler `.agents/skills/ui-ux.md`.

Durante a execução:
- Marcar a TASK como "em andamento" no nome do worktree/branch (não há sistema central — o worktree na pasta indica posse).
- Se travar em algo, **parar e perguntar ao usuário**. Não inventar regras nem alterar testes.
- **Não fazer push para o remoto** sem autorização.

Ao concluir:
- Commit com `Co-Authored-By: Claude Opus 4.7 <noreply@anthropic.com>`.
- Pedir autorização para merge em `dev`.
- Após merge: remover worktree e branch.

---

## 💰 FASE 5 — Cobrança superior ao apresentado (cupom + cap de desconto total)

> **Origem:** auditoria do incidente FRETE15 em 2026-05-26 — cupom FIXED R$ 5 sobre produto R$ 5 + frete R$ 15 → backend truncou silenciosamente o desconto para R$ 2,50 e cobrou R$ 17,50 em vez dos R$ 15 mostrados na tela.
> **Decisões consolidadas com o usuário (2026-05-26):**
> - **Teto correto = 28,75% do subtotal**, não 50% (regra antiga) nem 30% (intuição inicial). Vem da matemática da regra atual: cupom até 25% + PIX 5% sobre `(subtotal − cupom)` = `0,25 + 0,05 × 0,75 = 0,2875`. Mantém PIX acumulativo (não duplica desconto).
> - Brecha descoberta: cupom **FIXED** só tem cap de **R$ 15 no cadastro**, sem cap percentual no momento da aplicação. Cupom FIXED R$ 5 sobre subtotal R$ 5 = 100% — escapa do "máximo 25%" porque essa validação só vale para `PERCENTAGE`.
> - Mover a regra para `CouponService.validate` e **rejeitar** quando excede (não mais truncar). Cap no `OrderService` vira defesa em profundidade (lança exception).
> - Autorizado reverter o teste `createOrder_CombinedDiscountCappedAt50Percent` que cristalizava o comportamento errado.

### Grafo de dependências da Fase 5

```
[F5A] ─┐
       ├──► [F5C] (testes do backend novos + revertido)
[F5B] ─┘
[F5D] (frontend) ──── pode ir em paralelo com F5A/F5B
[F5E] (E2E contrato) ── depende de F5A, F5B, F5D
```

### TASK F5A — Mover cap de desconto para validação do cupom (backend)
- **Branch:** `fix/coupon-discount-cap-validate-rejection`
- **Worktree:** `../coupon-discount-cap-validate-rejection`
- **Escopo:**
  - `backend/src/main/.../application/service/marketing/CouponService.java`
  - `backend/src/main/.../application/service/checkout/CheckoutValidationService.java` (orquestra a chamada — verificar se precisa ajuste de assinatura para receber o método de pagamento)
  - `backend/src/main/.../domain/marketing/model/vo/CouponValidationResult.java` (já tem campo `message` — usar)
- **Constantes a centralizar (criar em `CouponDiscountPolicy` ou similar):**
  ```java
  public static final BigDecimal MAX_COUPON_PERCENT  = new BigDecimal("0.25");   // 25%
  public static final BigDecimal PIX_DISCOUNT_PERCENT = new BigDecimal("0.05");  // 5%
  public static final BigDecimal MAX_TOTAL_DISCOUNT_PERCENT = new BigDecimal("0.2875"); // 28,75% (cupom 25% + PIX 5% sobre subtotal-cupom)
  ```
- **O que fazer:**
  1. Adicionar parâmetro `paymentMethod` (e/ou flag `pixEligible`) na assinatura de `validate(...)` para que a regra calcule o teto real.
  2. Calcular `effectiveCap = subtotal × MAX_TOTAL_DISCOUNT_PERCENT`. Para FIXED, o `discountAmount` é o `min(coupon.value, subtotal)`. Verificar `discountAmount > effectiveCap`:
     - Se sim → retornar `CouponValidationResult.invalid("Este cupom excede o desconto máximo permitido (28,75% do subtotal). Total seria R$ X.")`.
     - Se PIX: o checkout deve simular o PIX já incluído nesta validação para evitar passar `valid` aqui e estourar o cap depois (preventivo).
  3. Atualizar `CheckoutValidationService.validateCoupon` e callers para repassar o `paymentMethod`.
  4. Cap PERCENTAGE no cadastro continua 25% (`validateCouponValue` em `CouponService:184-198`). Cap FIXED no cadastro continua R$ 15. Mas o **cap real entra na hora da aplicação**.
- **Critérios de aceitação:**
  - Cupom FIXED R$ 5 + subtotal R$ 5 (com ou sem PIX) → 100% do subtotal → `invalid("...28,75%...")`. **Reproduz e bloqueia o bug FRETE15.**
  - Cupom FIXED R$ 5 + subtotal R$ 100 → 5% do subtotal → `valid` (5 ≤ 28,75).
  - Cupom PERCENTAGE 25% + PIX → simula soma 28,75% → `valid` (no limite).
  - Cupom PERCENTAGE 25% + PIX + qualquer brinde adicional → `invalid` (ultrapassa).
  - Frontend (que já chama `validateCoupon`) recebe HTTP 400 com a `message` imediatamente.
- **Atenção:** mexer em testes existentes do `CouponServiceDDTTest` exige autorização explícita do usuário. Se algum teste validar `valid=true` com desconto > 28,75%, parar e pedir.

### TASK F5B — Remover truncamento silencioso e endurecer defesa em profundidade
- **Branch:** `fix/order-service-no-silent-discount-cap`
- **Worktree:** `../order-service-no-silent-discount-cap`
- **Depende:** F5A (precisa estar mergeado em `dev` — senão a defesa lança exception incorretamente).
- **Escopo:**
  - `backend/src/main/.../application/service/order/OrderService.java:250-254`
- **O que fazer:**
  1. Trocar o truncamento por:
     ```java
     BigDecimal maxDiscount = totalOrder.multiply(MAX_TOTAL_DISCOUNT_PERCENT)
         .setScale(2, RoundingMode.HALF_UP);
     if (finalDiscount.compareTo(maxDiscount) > 0) {
         log.error("Defesa em profundidade: desconto R$ {} excede 28,75% (cap R$ {}). Validação do cupom deveria ter rejeitado. Pedido: {}",
                   finalDiscount, maxDiscount, order.getId());
         throw new IllegalStateException("Desconto inválido para este pedido. Operação cancelada.");
     }
     ```
  2. Importar `MAX_TOTAL_DISCOUNT_PERCENT` da F5A (constante centralizada).
  3. Adicionar comentário explicando que isso é **defesa em profundidade** — se chegou aqui, `CouponService.validate` falhou em rejeitar.
- **Critérios de aceitação:**
  - O fluxo normal nunca dispara essa exception (porque F5A já rejeitou).
  - Se alguém burlar a validação (chamar `createOrder` direto), backend para o pedido em vez de cobrar a mais.
- **Atenção:** este TASK quebra o teste `createOrder_CombinedDiscountCappedAt50Percent` propositalmente. Coordenar com F5C.

### TASK F5C — Atualizar testes do backend para o novo contrato
- **Branch:** `test/order-service-discount-rejection`
- **Worktree:** `../order-service-discount-rejection`
- **Depende:** F5A + F5B (precisa do código atualizado).
- **Escopo:**
  - `backend/src/test/.../application/service/order/OrderServiceCoverageTest.java`
  - `backend/src/test/.../application/service/checkout/CheckoutServiceDDTTest.java`
  - `backend/src/test/.../application/service/marketing/CouponServiceDDTTest.java`
- **O que fazer:**
  1. **Reverter** `createOrder_CombinedDiscountCappedAt50Percent` (autorizado pelo usuário em 2026-05-26):
     - Trocar `assertEquals(0, result.getDiscount().compareTo(new BigDecimal("100.00")), ...)` por `assertThrows(IllegalStateException.class, () -> orderService.createOrder(request, null))`.
     - Renomear para `createOrder_DiscountExceeds50Percent_ShouldThrow` e atualizar `@DisplayName`.
  2. Adicionar em `CouponServiceDDTTest` cenário `T_DISCOUNT_CAP_EXCEEDED`: cupom FIXED R$ 50, subtotal R$ 5, frete R$ 15 → `validate` retorna `invalid` com message contendo "50%".
  3. Adicionar em `CheckoutServiceDDTTest` cenário `CH-COUPON-EXCEEDS-50`: simula request com cupom inválido por exceder 50% → checkout falha com 400 e mensagem.
  4. Manter `CH08 [BC] Desconto no Limite 50%` mas confirmar que o cenário usa `discount == exactly 50%` (caso de borda válido). Se hoje passar com >50%, ajustar.
- **Critérios de aceitação:**
  - Suite Maven verde após as mudanças.
  - O cenário FRETE15 do log (R$5/R$15/cupomR$5) passa via cobertura DDT.
  - Documentar em `docs/MEMORIA.md` por que o teste foi revertido.

### TASK F5D — Frontend store: validar cupom no backend antes de exibir desconto
- **Branch:** `fix/store-checkout-coupon-remote-validation`
- **Worktree:** `../store-checkout-coupon-remote-validation`
- **Escopo:**
  - `store/src/pages/CheckoutPage.tsx`
  - `store/src/services/marketingService.ts` (verificar se `validateCoupon` já passa o frete)
  - `store/src/utils/checkoutCalculations.ts` (eventualmente — discutir se a função local continua existindo)
  - `store/src/pages/CheckoutPage.test.tsx`
  - `store/src/utils/checkoutCalculations.test.ts`
- **O que fazer:**
  1. No `CheckoutPage`, quando o usuário aplicar um cupom:
     - Chamar `marketingService.validateCoupon(code, userId, subtotal, productIds, shippingCost)` — passar **shippingCost também**.
     - Se backend retornar `valid=false`, exibir `message` da API como erro (já tem toast em outros locais; usar o padrão).
     - Se `valid=true`, usar `discountAmount` retornado pelo backend como fonte de verdade (não recalcular localmente).
  2. Adicionar parâmetro `shippingCost` em `marketingService.validateCoupon` e na chamada HTTP.
  3. Refatorar `calculateCouponDiscount` para receber `discountAmount` do backend (passar a função para checar consistência, não para gerar valor).
  4. Testes:
     - `CheckoutPage.test.tsx`: cenário "cupom rejeitado pelo backend exibe mensagem" e "frontend usa discountAmount do backend, ignora cálculo local".
     - `checkoutCalculations.test.ts`: cenário "cupom FIXED de R$ 5 + subtotal R$ 5 + frete R$ 15" → fixture do backend retorna invalid → função local **não calcula nada**.
- **Critérios de aceitação:**
  - Bug do log não acontece mais: usuário recebe mensagem ao aplicar FRETE15 com produto incompatível antes de tentar pagar.
  - `transaction_amount` enviado ao backend **sempre** bate com o total exibido no resumo (cobertura via teste).
  - Sem `expect(true).toBeTruthy()` em nenhum dos novos testes.

### TASK F5E — E2E contrato: total exibido === total cobrado
- **Branch:** `test/checkout-contract-amount-equality`
- **Worktree:** `../checkout-contract-amount-equality`
- **Depende:** F5A, F5B, F5D (todos mergeados em `dev`).
- **Escopo:**
  - `store/tests-e2e/checkout.spec.ts` (criar se não existir) ou onde for a suite real de checkout do store.
- **O que fazer:**
  1. Spec Playwright: login real → carrinho com produto R$ X → aplicar cupom limite → ler o total exibido na UI → submeter pagamento → interceptar a chamada `POST /checkout` (ou a request ao MP via fixture) → assertar que `transaction_amount === total exibido`.
  2. Spec adicional: cupom que excede 50% → tentar aplicar → assertar mensagem de erro **antes** do botão de pagar ser habilitado.
  3. Sem `expect(true).toBeTruthy()`. Assertions reais.
- **Critérios de aceitação:**
  - Spec falha se a divergência valor cobrado vs valor exibido voltar a aparecer.
  - Roda contra backend Spring Boot real em `localhost:8080`.

---

### Definition of Done da Fase 5

1. Cupom que excede o cap é **rejeitado** no `validate` e o frontend mostra a mensagem antes do submit.
2. Caso a validação seja burlada, o `OrderService` **não cobra a mais** — joga exception.
3. Teste `createOrder_CombinedDiscountCappedAt50Percent` revertido (autorização registrada em `MEMORIA.md`).
4. `transaction_amount` no payload do Mercado Pago === `finalTotal` exibido na tela (cobertura E2E).
5. Entrada datada em `docs/MEMORIA.md` com o incidente FRETE15, causa-raiz e fix.

---

**Última atualização:** 2026-05-26 — adicionada Fase 5 (cobrança superior, incidente FRETE15).

---

## 💳 FASE 6 — Cobertura 100% Mercado Pago (prioridade máxima — integração externa)

> **Origem:** auditoria 2026-05-26 da integração MP nos 3 projetos. Densidade de testes é alta no backend (15+ classes) mas há **brechas críticas em idempotência de webhook**, refund concorrente, erros silenciosos no controller, cobertura rasa no dashboard e ausência de testes contra sandbox real.
> **Decisões consolidadas com o usuário:**
> - **Webhook deve retornar 5xx em erros transitórios** (atualmente retorna 200 OK silenciosamente). MP retenta automaticamente em 5xx; isso fecha o gap de falhas mascaradas.
> - Cobertura 100% inclui: backend driver + webhook + refund, store SDK + checkout flow, dashboard PaymentPage config + RBAC, **e** smoke E2E contra sandbox MP.

### Grafo de dependências da Fase 6

```
[F6A] (idempotência webhook) ──┐
                                ├──► [F6C] (E2E sandbox)
[F6B] (refund lock + 5xx) ─────┤
[F6D] (refund parcial) ─────────┘
[F6E] (dashboard config) ─── pode ir em paralelo
[F6F] (PII mascaramento) ─── pode ir em paralelo
```

> ⚠️ **F6A toca `cancelOrder`** — mesma função que a Fase 5 (F5B) pode modificar. Se as duas correrem em paralelo, alinhar merge order: F5B → F6A.

---

### TASK F6A — Idempotência de webhook (cancelOrder + tabela de eventos)
- **Branch:** `feat/webhook-idempotency-events-table`
- **Worktree:** `../webhook-idempotency-events-table`
- **Prioridade:** P0 (bloqueante para produção)
- **Escopo:**
  - `backend/src/main/.../api/webhook/WebhookController.java`
  - `backend/src/main/.../application/service/order/OrderService.java` (`cancelOrder`)
  - `backend/src/main/resources/db/migration/V<NEXT>__webhook_processed_events.sql` (nova migration)
  - Novo: `backend/src/main/.../infrastructure/persistence/webhook/WebhookEventEntity.java` + repository
  - Novo: `backend/src/main/.../application/service/webhook/WebhookIdempotencyService.java`
- **O que fazer:**
  1. Criar tabela `webhook_processed_events`:
     ```sql
     CREATE TABLE webhook_processed_events (
         id UUID PRIMARY KEY,
         provider VARCHAR(50) NOT NULL,         -- 'MERCADO_PAGO'
         data_id VARCHAR(255) NOT NULL,         -- dataId do payload
         request_id VARCHAR(255),               -- x-request-id (telemetria)
         processed_at TIMESTAMP NOT NULL DEFAULT NOW(),
         payload_hash VARCHAR(64),              -- SHA-256 do payload (dedupe perfeito)
         result VARCHAR(50),                    -- SUCCESS / SKIPPED / ERROR
         CONSTRAINT uq_webhook_event UNIQUE (provider, data_id)
     );
     ```
  2. `WebhookIdempotencyService.alreadyProcessed(provider, dataId)`: retorna `true` se evento já gravado.
  3. `WebhookController` deve, ANTES de chamar `processPaymentNotification`, consultar o service. Se já processado, logar `INFO` e retornar 200 sem reprocessar.
  4. Após processar com sucesso, gravar evento.
  5. Tornar `cancelOrder` idempotente: **early return** se `order.getStatus() == OrderStatus.CANCELED` (igual ao `approveOrder` faz para PAID). Sem isso, mesmo com a dedupe externa, qualquer chamada interna duplicada quebra estoque.
- **Critérios de aceitação:**
  - Teste de integração: 2 chamadas idênticas ao webhook resultam em 1 `processPaymentNotification` apenas; segunda retorna 200 sem efeito colateral.
  - Teste unitário: `cancelOrder` chamado 2x não duplica movimentos de estoque IN nem notificações para staff.
  - Não há condição de race (a constraint `UNIQUE (provider, data_id)` + tratamento de `DataIntegrityViolationException` decide quem ganha).
- **Atenção:** `MercadoPagoSubscriptionWebhookController` precisa do mesmo tratamento. Auditar e aplicar (pode virar sub-task F6A2 se ficar muito grande).

### TASK F6B — Lock de refund + retornar 5xx em erros transitórios
- **Branch:** `fix/webhook-5xx-on-transient-errors-and-refund-lock`
- **Worktree:** `../webhook-5xx-on-transient-errors-and-refund-lock`
- **Prioridade:** P0
- **Escopo:**
  - `backend/src/main/.../api/webhook/WebhookController.java`
  - `backend/src/main/.../application/service/order/OrderService.java` (`refundOrder`)
  - `backend/src/main/.../application/service/payment/PaymentService.java`
- **O que fazer:**
  1. **Webhook 5xx:**
     - `paymentService.findByExternalId(dataId, isLiveMode)` retornando `null`/`isError()` → distinguir entre "MP retornou 404" (erro de cliente, 200 OK) e "timeout/5xx do MP" (erro transitório, retornar 503). Pode exigir refatoração do `TransactionResult` para sinalizar o tipo de erro.
     - `IllegalArgumentException` no parse do orderId continua sendo `BusinessException` (4xx) — payload realmente inválido.
     - Manter 200 para `dataId == null` (pings de teste do MP).
     - Manter 200 para `external_reference == null` (já registrado, sem ação possível).
  2. **Lock de refund:**
     - `refundOrder` adquire `SELECT ... FOR UPDATE` (via `findByIdWithLock`) no início.
     - Detectar `RefundId` já presente → early return com o resultado anterior (idempotente).
     - O tratamento de "2063 already refunded" continua para casos onde a flag local não foi atualizada.
- **Critérios de aceitação:**
  - Teste: simular `paymentService` lançando timeout → controller retorna 503 (e MP retenta).
  - Teste: 2 chamadas simultâneas a `refundOrder` (CompletableFuture) → apenas um refund real é executado no `paymentService`.
  - `WebhookIntegrationTest` cresce de 85 para ≥ 200 linhas com novos cenários.

### TASK F6C — Smoke E2E contra Mercado Pago sandbox
- **Branch:** `test/mp-sandbox-e2e-smoke`
- **Worktree:** `../mp-sandbox-e2e-smoke`
- **Prioridade:** P1
- **Depende:** F6A e F6B (estado consistente para o smoke).
- **Escopo:**
  - `backend/src/test/.../integration/MercadoPagoSandboxSmokeTest.java` (novo, gated por env var `MP_SANDBOX_ACCESS_TOKEN`)
  - `store/tests-e2e/checkout-mp-sandbox.spec.ts` (novo, gated por `RUN_MP_SANDBOX=true`)
- **O que fazer:**
  1. Backend: teste de integração que usa o **access token de sandbox real** (não mocado), faz POST no `/v1/payments` com PIX + cartão de teste, valida estrutura do response, faz refund. Skip silencioso se a env var não estiver setada (CI normal não roda; pre-release roda).
  2. Store: Playwright spec faz o checkout completo até receber `payment.status` do MP. Token do cartão de teste do MP é hardcoded no spec.
  3. **Sem `expect(true).toBeTruthy()`** (ver Fase 1).
- **Critérios de aceitação:**
  - CI principal não quebra quando MP estiver fora — testes são `@EnabledIfEnvironmentVariable`.
  - Quando rodados, testes capturam regressões de contrato real (ex: MP renomeou campo `last_name` para `surname` — caso fictício mas o tipo de bug que só pega em prod).

### TASK F6D — Refund parcial + uso de paidAmount
- **Branch:** `fix/refund-uses-actual-paid-amount`
- **Worktree:** `../refund-uses-actual-paid-amount`
- **Prioridade:** P1
- **Escopo:**
  - `backend/src/main/.../application/service/order/OrderService.java::refundOrder`
  - `backend/src/main/.../domain/order/model/Order.java` (adicionar `paidAmount` se ainda não existir)
- **O que fazer:**
  1. Pedidos têm `finalTotal` (esperado) e podem ter `paidAmount` (real, vindo do webhook). Hoje `refundOrder` usa `finalTotal` cego.
  2. Salvar `paidAmount` quando o webhook approved chega (`processPaymentNotification`).
  3. No `refundOrder`, usar `order.getPaidAmount() != null ? order.getPaidAmount() : order.getFinalTotal()`.
  4. Suporte a refund parcial: novo parâmetro opcional `amount` no método. Se `amount < paidAmount`, MP aceita refund parcial.
- **Critérios de aceitação:**
  - Teste: pedido pago R$ 95 (com R$ 5 de desconto não reconhecido pelo MP) → refund usa R$ 95, não `finalTotal`.
  - Teste: refund parcial de R$ 30 sobre pedido de R$ 100 → MP recebe `amount=30`.

### TASK F6E — Dashboard PaymentPage cobertura completa
- **Branch:** `test/dashboard-payment-page-full-coverage`
- **Worktree:** `../dashboard-payment-page-full-coverage`
- **Prioridade:** P1
- **Escopo:**
  - `dashboard/src/pages/settings/PaymentPage.tsx`
  - `dashboard/src/pages/settings/components/MercadoPagoForm.tsx` (sem teste hoje)
  - `dashboard/src/pages/settings/PaymentPage.test.tsx` (estender)
  - `dashboard/src/pages/settings/components/MercadoPagoForm.test.tsx` (novo)
- **O que fazer:**
  1. Testar `MercadoPagoForm`:
     - Render dos campos (`accessToken`, `publicKey`, `webhookSecret`, `webhookUrl`, flags `pixActive`/`cardActive`, `pixDiscountPercent`, `maxInstallments`, `interestFree`).
     - Validação de URL de webhook (usa `isSafeWebhookUrl` já testado isoladamente — agora integrar).
     - Mensagem de erro quando salvar falha (4xx, 5xx).
     - RBAC: só ADMIN vê o form (testar com role CUSTOMER → form não renderiza).
     - Mascaramento de `accessToken` no display (tipo `password`).
  2. Estender `PaymentPage.test.tsx`:
     - Filtrar standalone PIX (já tem); adicionar cenário "todos providers desativados".
     - Toggle de provider ativo/inativo.
     - Loading state (skeleton).
- **Critérios de aceitação:**
  - Cobertura > 80% nos dois arquivos.
  - Testes não usam `jest.mock` no próprio `MercadoPagoForm`.

### TASK F6F — Validar mascaramento de PII por teste
- **Branch:** `test/mp-driver-pii-masking-coverage`
- **Worktree:** `../mp-driver-pii-masking-coverage`
- **Prioridade:** P2
- **Escopo:**
  - `backend/src/test/.../infrastructure/service/payment/MercadoPagoPaymentDriverObfuscationDDTTest.java` (já existe — estender)
  - Eventual utility: `backend/src/main/.../infrastructure/service/payment/PayloadMasker.java` (extrair se inline)
- **O que fazer:**
  1. Auditar todos os `log.info`/`log.error` do `MercadoPagoPaymentDriver` (668 linhas). Confirmar que CPF, email, telefone, token e cardId são mascarados em **todos** os caminhos (sucesso, erro, retry).
  2. Adicionar teste DDT com matriz: para cada caminho de log, capturar `LogEvent` (Logback test appender) e verificar que o output não contém o valor cru.
  3. Casos especiais: payload de erro do MP (4xx) que vem como string crua, exceções não previstas (stack trace pode vazar variáveis em scope).
- **Critérios de aceitação:**
  - Teste captura logs e verifica regex de mascaramento.
  - Sem `expect(true).toBeTruthy()`.

---

### Definition of Done da Fase 6

1. Webhook idempotente (mesmo evento processado 1× só) — confirmado por teste end-to-end.
2. `cancelOrder` idempotente — chamado 2× não duplica side effects.
3. Webhook retorna 5xx em erros transitórios → MP retenta automaticamente.
4. Refund tem lock pessimista — race condition controlado por teste.
5. Refund usa `paidAmount` real (não `finalTotal` cego).
6. Cobertura dashboard PaymentPage + MercadoPagoForm ≥ 80%.
7. Smoke contra sandbox MP existe (mesmo que gated por env var).
8. Mascaramento PII validado por teste em todos os logs do `MercadoPagoPaymentDriver`.
9. Entradas datadas em `docs/MEMORIA.md` para cada TASK.
10. `./scripts/backend.sh` + `./scripts/dashboard.sh` verdes. Sem novos `expect(true).toBeTruthy()`.

---

**Última atualização:** 2026-05-26 — adicionada Fase 6 (cobertura 100% Mercado Pago, prioridade máxima).
