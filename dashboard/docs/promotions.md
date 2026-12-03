# Dashboard — Promoções

## Objetivo Técnico

Oferecer ao administrador a tela de gerenciamento dos carrosséis de promoção da Home: criar pelo
nome, renomear, escolher variantes, excluir e ordenar por setas ou arrastar-e-soltar. As variantes
podem ser arrastadas do catálogo para dentro do carrossel e reordenadas por arraste.

## Localização

| Artefato | Caminho |
|----------|---------|
| Tipos | `src/types/promotion.ts` |
| Serviço | `src/services/PromotionService.ts` |
| Página | `src/pages/marketing/PromotionsPage.tsx` |
| Testes | `src/pages/marketing/PromotionsPage.test.tsx` |
| Testes de arraste | `src/pages/marketing/PromotionsPageDrag.test.tsx` |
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
`candidates`, `searchTerm/debouncedSearch`, `candidatePage`, `hasMoreCandidates`,
`isFetchingNextCandidates` e flags de carregamento. A busca de variantes é **debounced** em 400 ms.
Toda mutação recarrega a lista (`getAll`) ou atualiza o item editado com a resposta do servidor,
evitando estado divergente.

- Clicar na linha abre o editor: campo de título + "Salvar nome" e lista de produtos do carrossel.
- A lista "Adicionar produtos" busca `GET /admin/promotions/candidates` com `page`, `size=40` e `q`.
  O backend devolve `content`, `totalPages` e `totalElements`; o painel usa `totalPages` para saber
  se ainda há mais variantes.
- Ao rolar a lista até o fim, a próxima página é buscada e **acrescentada** ao catálogo exibido. Um
  skeleton aparece no rodapé durante o carregamento. A flag `isFetchingNextCandidates` impede
  requisições duplicadas e `candidatesRequestRef` descarta respostas antigas após uma nova busca.
- Alterar o termo de busca (ou abrir outra promoção) reinicia em `page=0` e **substitui** a lista,
  preservando o mesmo comportamento de paginação da tela de Produtos.
- Adicionar/remover variante chama `replaceItems` imediatamente com a nova ordem de ids. Um ref
  `savingItemsRef` bloqueia gravações concorrentes enquanto a requisição está pendente, e os botões
  ficam desabilitados durante o salvamento.
- Arrastar um candidato do catálogo para a lista (ou para uma posição específica) insere a variante
  no ponto de soltura. Arrastar um item já escolhido para outro item move-o para aquela posição. Um ref
  guarda a posição de destino; `stopPropagation` no item evita que a lista sobrescreva essa posição.
- Botões de seta para cima/baixo em cada item oferecem alternativa por teclado ao arraste.
- Setas e drag chamam `reorder` com a nova sequência de ids.
- Exclusão pede confirmação via `window.confirm`.

## Componentes Visuais

`BaseModal`, `Button`, `Skeleton` são reutilizados de `src/components/ui/`. A página não duplica
botões nem modais. Layout mobile-first: colunas empilhadas em telas pequenas e lado a lado em `sm:`/`md:`.

## Garantia de Qualidade

`PromotionsPageDrag.test.tsx` (R11–R13, com 3 cenários DDT de reordenação) cobre arraste do catálogo
para o fim, para uma posição específica e a reordenação de itens já escolhidos.

`PromotionsPage.test.tsx` (13 cenários R01–R10 + I01–I03) cobre: listagem ordenada, criação pelo
nome, renomeação preservando slug, adição e remoção de variantes, exclusão, reordenação por seta e
por drag, bloqueio de gravação concorrente, exibição da mensagem de erro, carga da primeira página
com acréscimo da segunda ao rolar, ausência de nova requisição quando `totalPages` foi atingido e
reset da paginação ao mudar a busca. `PromotionService.test.ts` (S01–S03) cobre a extração da
mensagem do corpo HTTP, de `Error` comuns e o fallback.

## Variáveis de Ambiente

Nenhuma variável específica; utiliza a instância padrão do Axios do dashboard (`src/api/axios`).
