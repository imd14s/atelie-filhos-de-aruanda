# Dashboard — Promoções

## Objetivo Técnico

Oferecer ao administrador a tela de gerenciamento dos carrosséis de promoção da Home: criar pelo
nome, renomear, escolher variantes, excluir e ordenar por setas ou arrastar-e-soltar.

## Localização

| Artefato | Caminho |
|----------|---------|
| Tipos | `src/types/promotion.ts` |
| Serviço | `src/services/PromotionService.ts` |
| Página | `src/pages/marketing/PromotionsPage.tsx` |
| Testes | `src/pages/marketing/PromotionsPage.test.tsx` |
| Rota | `src/App.tsx` → `/marketing/promotions` |
| Menu | `src/components/layout/DashboardLayout.tsx` → Marketing → Promoções |

## Tecnologias

React 18, TypeScript, React Router, Tailwind CSS, Lucide React, Jest + Testing Library.

## Contrato de Tipos

| Tipo | Campos principais |
|------|-------------------|
| `Promotion` | `id`, `name`, `slug`, `position`, `items: PromotionItem[]` |
| `PromotionItem` | `variantId`, `productId`, `title`, `price`, `imageUrl`, `position`, ... |
| `PromotionCandidate` | `id`, `productId?`, `title`, `sku`, `color`, `size`, `price`, ... |
| `PaginatedPromotionCandidates` | `content`, `totalPages`, `totalElements` |

Os tipos espelham exatamente os DTOs do backend. Nenhuma chamada HTTP existe em páginas/componentes.

## Serviço (`PromotionService`)

| Método | Chamada |
|--------|---------|
| `getAll()` | `GET /admin/promotions` |
| `create(name)` | `POST /admin/promotions` |
| `rename(id, name)` | `PUT /admin/promotions/{id}` |
| `remove(id)` | `DELETE /admin/promotions/{id}` |
| `reorder(ids)` | `PATCH /admin/promotions/reorder` |
| `replaceItems(id, variantIds)` | `PUT /admin/promotions/{id}/items` |
| `getCandidates(params)` | `GET /admin/promotions/candidates` |

## Estado e Reatividade

A página mantém `promotions`, `draggedIndex`, `createOpen/newName`, `editingPromotion/editedName`,
`candidates`, `searchTerm/debouncedSearch` e flags de carregamento. A busca de variantes é
**debounced** em 400 ms. Toda mutação recarrega a lista (`getAll`) ou atualiza o item editado com a
resposta do servidor, evitando estado divergente.

- Clicar na linha abre o editor: campo de título + "Salvar nome" e lista de produtos do carrossel.
- Adicionar/remover variante chama `replaceItems` imediatamente com a nova ordem de ids.
- Setas e drag chamam `reorder` com a nova sequência de ids.
- Exclusão pede confirmação via `window.confirm`.

## Componentes Visuais

`BaseModal`, `Button`, `Skeleton` são reutilizados de `src/components/ui/`. A página não duplica
botões nem modais. Layout mobile-first: colunas empilhadas em telas pequenas e lado a lado em `sm:`/`md:`.

## Garantia de Qualidade

`PromotionsPage.test.tsx` (8 cenários R01–R08) cobre: listagem ordenada, criação pelo nome,
renomeação preservando slug, adição e remoção de variantes, exclusão, reordenação por seta e por
drag. O serviço é mockado; a página nunca recebe dados diretamente da API.

## Variáveis de Ambiente

Nenhuma variável específica; utiliza a instância padrão do Axios do dashboard (`src/api/axios`).
