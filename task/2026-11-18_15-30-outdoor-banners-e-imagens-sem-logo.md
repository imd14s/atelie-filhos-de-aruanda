# Outdoor Configurável na Home + Imagens de Banner/Blog sem Logo

**Data de Criação:** 2026-11-18 15:30
**Agente:** OpenCode (Big Pickle)
**Branch:** `feat/outdoor-banners` (a partir da `dev`)
**Status:** ✅ IMPLEMENTADO — backend, dashboard, store, testes e documentação concluídos

---

## Objetivo (linguagem de negócio)

- A loja passa a exibir, acima do Hero da Home, um **outdoor** (faixa de banners) de largura total.
- O administrador cadastra quantos banners quiser, com uma **foto para computador** e outra para **celular**.
- Cada banner pode levar a um **produto escolhido** ou a um **endereço digitado** (página do site ou link externo).
- A tela do painel tem **link "Outdoor" no grupo Marketing**, prévia com setas, editar/excluir e reordenação por setas ou arrastando.
- O botão "Adicionar banner" abre um popup parecido com o de cupom, com recorte/esticamento da imagem.
- Banners do outdoor e imagens dentro do blog são salvos **sem a logo**; produtos e variantes continuam com fundo removido e logo estampada.

---

## Critérios de Aceite

| # | Critério | Validação |
|---|---|---|
| 1 | Outdoor aparece antes do `<Hero />`, ocupando 100% da largura | `store/src/pages/Home.tsx` + `OutdoorCarousel.test.tsx` |
| 2 | Sem banner salvo, nada é renderizado; sem limite máximo | `OutdoorCarousel` retorna `null` com lista vazia |
| 3 | Setas escondidas com 1 banner | teste `com apenas um banner esconde as setas` |
| 4 | Artes desktop 1920x600 e mobile 800x600 exibidas nos campos | `OUTDOOR_IMAGE_SIZES` + `outdoorFormUtils.test.ts` |
| 5 | Lista de variantes igual à do popup de cupom + URL interna/externa | `OutdoorBannerModal` + validação de URL |
| 6 | Recorte com `react-easy-crop` (arrastar, ampliar, girar) | `OutdoorCropModal` |
| 7 | Reordenação por setas e drag & drop persistida | `PATCH /reorder` + `OutdoorPage.test.tsx` |
| 8 | Blog sem logo; produtos/variantes com logo | `imageUploadMode.test.ts` + `RichTextEditor` |
| 9 | APIs públicas/admin com autorização e DTOs | `OutdoorBannerControllerIntegrationTest` |

---

## Hierarquia de Verdade

Banco de Dados → Testes Backend → Backend → Testes Frontend → Frontend

---

## Decisões Técnicas

| Decisão | Justificativa |
|---|---|
| Tabela `outdoor_banners` (V14) com `variant_id ON DELETE SET NULL` | Curadoria visual é dado, não layout. Diferente de `home_highlights` (`CASCADE`), o banner inválido permanece no painel para correção e só some da vitrine. |
| `GET /api/home/outdoor` separado do admin | Vitrine pública recebe somente banners visíveis com `linkUrl` já resolvido; painel recebe todos, inclusive os inválidos. |
| `POST /api/media` para banners e blog; `POST /api/products/images` intacto para produtos | `ImageProcessingService.applyWatermark()` é a causa da logo. Centralizar os dois caminhos evita afetar catálogo. |
| `react-easy-crop` 6.2.5 | Biblioteca pronta, mantida e com suporte a React 18; canvas final gera JPEG exato nas dimensões pedidas. |
| `RichTextEditor` com `imageUpload?: 'branded' \| 'plain'` (padrão `branded`) | Mudar o upload global quebraria produtos/campanhas/carrinho abandonado. Apenas `BlogPostForm` usa `plain`. |
| Reordenação deduplicada no backend (LinkedHashSet) | Evita reaparecimento de ids repetidos enviados pelo drag & drop e garante posições contínuas 0..n-1. |

---

## Arquivos Criados/Modificados

### Backend
- `backend/src/main/resources/db/migration/V14__create_outdoor_banners.sql`
- `backend/src/main/java/com/atelie/ecommerce/domain/outdoor/` — `OutdoorBanner`, `OutdoorLinkType`, `OutdoorBannerRepository`
- `backend/src/main/java/com/atelie/ecommerce/application/dto/outdoor/` — request/response DTOs
- `backend/src/main/java/com/atelie/ecommerce/application/service/outdoor/OutdoorBannerService.java`
- `backend/src/main/java/com/atelie/ecommerce/api/outdoor/OutdoorBannerController.java`
- `backend/src/main/java/com/atelie/ecommerce/api/admin/AdminOutdoorBannerController.java`
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/outdoor/` — entidade, JPA, adaptador
- Testes: `OutdoorBannerServiceDDTTest` (17), `OutdoorBannerControllerIntegrationTest` (9)

### Dashboard
- `dashboard/src/pages/marketing/OutdoorPage.tsx`
- `dashboard/src/pages/marketing/outdoor/OutdoorBannerModal.tsx` e `OutdoorCropModal.tsx`
- `dashboard/src/services/OutdoorBannerService.ts`, `dashboard/src/types/outdoor.ts`
- `dashboard/src/utils/outdoorFormUtils.ts`, `dashboard/src/utils/imageUploadMode.ts`
- `dashboard/src/components/common/RichTextEditor.tsx`, `dashboard/src/pages/blog/BlogPostForm.tsx`
- Rota `/marketing/outdoor` em `App.tsx` e link no menu Marketing
- Dependência `react-easy-crop@6.2.5`

### Store
- `store/src/components/OutdoorCarousel.tsx`
- `store/src/pages/Home.tsx` (outdoor antes do Hero)
- `store/src/services/marketingService.ts` + `store/src/types/marketing.ts`
- `store/src/services/api.ts` (`/home/outdoor` em `PUBLIC_ENDPOINTS`)

### Documentação
- `docs/spec/outdoor.md`, `backend/docs/outdoor.md`, `dashboard/docs/outdoor.md`, `store/docs/outdoor.md`
- `docs/MASTER_INDEX.md`, `MAP_SCHEMA.md`, `MAP_BACKEND.md`, `MAP_DASHBOARD.md`, `MAP_STORE.md`, `MEMORIA.md`

---

## Validação

- Backend: `mvn -o -Dtest=OutdoorBannerServiceDDTTest,OutdoorBannerControllerIntegrationTest test` → 26 testes, 0 falhas.
- Dashboard: `npm run typecheck`, `npm run lint`, Jest (4 suítes novas / 18 testes) → OK.
- Store: `npm run typecheck`, `npm run lint`, Jest (suítes impactadas + Home) → OK.
- Validação final (conforme solicitado): somente os testes impactados foram executados novamente:
  - backend 26 testes verdes;
  - dashboard 4 suítes / 18 testes verdes;
  - store 3 suítes / 10 testes verdes.
- `pre-push.sh` não foi usado na validação final: a suíte completa do backend estourou o heap da JVM nesta máquina (232 testes sem falhas antes do OOM) e uma nova tentativa foi interrompida por reinício do servidor. Nenhuma falha de código foi encontrada.
