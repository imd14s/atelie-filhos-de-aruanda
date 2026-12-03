# Home — botão "Ver todos" nas promoções e fundos alternados

**Data de Criação:** 2026-11-21 14:10
**Agente:** OpenCode

---

## Objetivo

Acrescentar, em cada carrossel de promoção da Home, um botão "Ver todos" que leva à página com
todas as variantes daquela promoção. Padronizar a alternância de fundos das seções da Home.

## Arquivos Afetados

| Arquivo | Alteração |
|---------|-----------|
| `store/src/pages/Home.tsx` | Helper `sectionBackground`, contador de seções renderizadas, botão nas promoções |
| `store/src/pages/Home.test.tsx` | Cenários H09–H12 (botão, navegação, ordem visual e fundos) |
| `store/docs/promotions.md` | Home e garantia de qualidade |
| `docs/spec/promotions.md` | Regra 12 e validação |
| `docs/MEMORIA.md` | Decisão e lição aprendida |

## Critérios de Aceitação

1. Ordem dentro da promoção: título, carrossel, botão "Ver todos".
2. Botão com `data-testid="promotion-view-all-{slug}"`.
3. Clique navega para `/promocao/{slug}`.
4. Fundos alternam por seção renderizada: branco, off-white, branco, off-white...
5. Sem destaques, a primeira promoção começa com `bg-white`.
6. Título da promoção continua linkado.

## Validação

- `npm test -- --runInBand src/pages/Home.test.tsx` → 12/12
- `npm run typecheck` → limpo
- `npm run lint` → limpo
