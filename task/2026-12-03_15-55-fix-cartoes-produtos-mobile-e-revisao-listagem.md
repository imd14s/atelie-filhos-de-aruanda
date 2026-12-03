# Correção dos Cartões de Produto no Mobile e Revisão da Listagem de Produtos

**Data de Criação:** 2026-12-03 15:55
**Agente:** opencode/Minimax-M3.1-Flash
**Status:** Concluída em 2026-12-03
**Origem:** solicitação do usuário — "a página products está com erro nos cards, a imagem está gigantesca na versão mobile; revise a página para identificar outras falhas" (`http://localhost:3000/products`)

---

## 1. Objetivo da Task

Corrigir a listagem de produtos do painel administrativo (`/products`) no celular, onde a miniatura do produto ocupava a tela inteira, e revisar a página inteira para eliminar outras falhas de usabilidade e de comportamento (filtros sem efeito, paginação interrompida no mobile, alvos de toque pequenos, ação sem retorno e estilo inline).

---

## 2. Problemas Identificados

| # | Sintoma (visão do usuário) | Causa técnica |
|---|---------------------------|---------------|
| 1 | Miniatura do produto gigantesca no celular | O slot de ícone do `MobileCard` não tinha caixa fixa (`p-2` sem `h/w`) e a imagem usava `w-full h-full`; o navegador resolvía a dependência circular com o tamanho intrínseco da foto |
| 2 | A ordenação por estoque não fazia nada | `stockSort` existia no estado e no seletor, mas não era aplicado em `displayProducts` |
| 3 | No mobile, a lista parava na primeira página | O scroll infinito estava ligado ao `onScroll` da tabela do desktop, que não existe no mobile |
| 4 | Zoom undesired ao tocar nos filtros no iOS | `select` com `text-sm` (14px) abaixo do mínimo de 16px; alvos abaixo de 44px |
| 5 | Toque sem retorno em produto com variante pai órfã | `onOpen` ignorava o clique quando havia erro de integridade |
| 6 | Título do produto com estilo inline | `style={{ maxWidth: '250px' }}` no título da tabela |

---

## 3. Arquivos Alterados

| Arquivo | Alteração |
|---------|-----------|
| `dashboard/src/components/ui/MobileCard.tsx` | Slot do ícone passou a ter caixa fixa de 40×40, centralizada e com recorte (`overflow-hidden`) |
| `dashboard/src/components/products/ProductListCard.tsx` | Miniatura com `object-cover` e `width/height` 40; ação "Corrigir" em produto com erro de integridade; remoção do preço duplicado |
| `dashboard/src/pages/products/ProductsPage.tsx` | Ordenação por estoque aplicada; botão "Carregar mais produtos" no mobile; alvos de toque e fonte mínima; `aria-label`/`aria-pressed`; remoção do estilo inline; toque em produto com erro leva à edição |
| `dashboard/src/components/products/ProductListCard.test.tsx` | **Novo** teste unitário (4 cenários) para fixar o comportamento do cartão |
| `docs/spec/catalog.md` | Especificação da listagem no dashboard (desktop/mobile, filtros, paginação, integridade) |
| `docs/MAP_DASHBOARD.md` | Mapa do painel atualizado com o comportamento mobile e da ordenação |
| `docs/MEMORIA.md` | Registro do bug, da causa raiz, da correção e da lição |

---

## 4. Especificação Técnica

1. **Componente base (`MobileCard`)**
   - Slot do ícone: `flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-lg bg-indigo-50 text-indigo-600`.
   - Motivo: caixa fixa impede que qualquer conteúdo enviado como ícone (imagem ou SVG) estoure o cartão.

2. **Cartão do produto (`ProductListCard`)**
   - Imagem: `width={40}`, `height={40}`, `loading="lazy"`, `decoding="async"`, `className="h-full w-full object-cover"`, `alt` descritivo (`Foto do produto {nome}`).
   - Fallback: em erro de carregamento ou sem imagem, exibe o ícone de pacote.
   - Ações: `Editar` (sempre) e `Variantes`; quando há erro de integridade, `Editar` vira `Corrigir` e `Variantes` é removida.
   - Preço aparece uma única vez (grade de informações), sem duplicação na barra de ações.

3. **Página (`ProductsPage`)**
   - Ordenação: após os filtros, copia a lista e ordena pelo estoque (estoque da variante no modo Variantes, estoque do produto no modo Produtos); direção `asc`/`desc` conforme o seletor. O estoque do produto é fórmula agregada no banco (`@Formula`), portanto não é ordenável com segurança pelo backend.
   - Paginação mobile: botão "Carregar mais produtos" (mesma fonte `loadProducts(page + 1, false)`), exibido quando `!loading && !isFetchingNextPage && hasMore`.
   - Controles: `min-h-[44px]`, fonte `text-base sm:text-sm` nos selects, `aria-label` na busca e nos selects, `aria-pressed` nos botões de modo, `type="search"` na busca.
   - Título da tabela: `max-w-[250px]` via Tailwind (sem `style` inline).

4. **Teste novo** (`ProductListCard.test.tsx`)
   - Imagem com dimensões fixas e classes de recorte.
   - Fallback de pacote sem imagem.
   - Ações `Editar`/`Variantes` chamando os callbacks.
   - `Corrigir` no lugar de `Variantes` quando há erro de integridade.

---

## 5. Critérios de Aceitação / Validação

- [x] Miniatura do produto limitada a 40×40 no celular (sem estouro de layout).
- [x] Ordenação por estoque altera a ordem dos itens exibidos.
- [x] Mobile carrega páginas adicionais sob demanda.
- [x] Filtros e busca com alvo mínimo de 44px e fonte ≥16px no mobile.
- [x] Produto com erro de integridade responde ao toque levando à correção.
- [x] Nenhum `style` inline na listagem; nenhum `any`/`@ts-ignore`.
- [x] `npm run typecheck` e `npm run lint` sem erros ou avisos.
- [x] Suíte do dashboard verde (58 suítes / 484 testes, incluindo o novo teste do cartão).
- [x] `npm run build` do painel verde.
- [x] `scripts/pre-push.sh` verde (backend, loja e painel).
- [x] Documentação (`docs/spec/catalog.md`, `docs/MAP_DASHBOARD.md`, `docs/MEMORIA.md`) refletindo a implementação.
- [x] Alterações do usuário (`README.md`, `task.md`, `controle_de_estoque.xlsx`) preservadas fora dos commits.
- [x] Sem push da `dev`.
