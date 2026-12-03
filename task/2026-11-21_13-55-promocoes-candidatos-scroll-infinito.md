# Promoções — scroll infinito na lista de variantes candidatas

**Data de Criação:** 2026-11-21 13:55
**Agente:** OpenCode

---

## Problema

A lista "Adicionar produtos" da tela de promoções exibia apenas as primeiras 40 variantes do
catálogo, mesmo havendo mais produtos cadastrados.

## Causa Raiz

`PromotionsPage.loadCandidates()` pedia somente `page=0&size=40` e substituía o estado com
`data.content`. O backend já retornava `content`, `totalPages` e `totalElements`, mas o frontend
ignorava `totalPages` e nunca solicitava a próxima página.

## Solução

| Arquivo | Alteração |
|---------|-----------|
| `dashboard/src/pages/marketing/PromotionsPage.tsx` | Estado de paginação, `loadCandidates(pageNumber, reset)`, `handleCandidateScroll`, `onScroll` no container e skeleton no rodapé |
| `dashboard/src/pages/marketing/PromotionsPage.test.tsx` | Cenários I01–I03: acréscimo da página 2, fim da paginação e reset na busca |
| `dashboard/docs/promotions.md` | Contrato paginado e comportamento do scroll |
| `docs/spec/promotions.md` | Regra 11 e validação do dashboard |
| `docs/MEMORIA.md` | Causa raiz, decisão e lição aprendida |

## Critérios de Aceitação

1. `GET /admin/promotions/candidates` continua recebendo `q`, `page` e `size=40`.
2. Ao rolar até o fim da lista, `page + 1` é buscado e o conteúdo é acrescentado.
3. `hasMoreCandidates` usa `page + 1 < totalPages`.
4. `isFetchingNextCandidates` impede requisições duplicadas.
5. Busca e troca de promoção reiniciam em `page=0` e substituem a lista.
6. Respostas antigas são descartadas por `candidatesRequestRef`.

## Validação

- `npm test -- --runInBand src/pages/marketing/PromotionsPage.test.tsx` → 13/13
- `npm test -- --runInBand src/pages/marketing/PromotionsPageDrag.test.tsx` → 5/5
- `npm run typecheck` → limpo
- `npm run lint` → limpo
