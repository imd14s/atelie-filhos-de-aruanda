# Dashboard — Tela "Destaques da Home"

## Objetivo Técnico

Permite ao administrador do dashboard **marcar variantes de produto como destaque** do carrossel
"Destaques do Ateliê" da vitrine e **definir a ordem de exibição**. É a tela que substitui o link
"Novo Produto" no menu lateral (o botão "+ Novo Produto" da tela de Listagem continua existindo).

## Localização

- Página: `dashboard/src/pages/home/HomeHighlightsPage.tsx`
- Teste: `dashboard/src/pages/home/HomeHighlightsPage.test.tsx`
- Serviço: `dashboard/src/services/HomeHighlightService.ts`
- Tipos: `dashboard/src/types/homeHighlight.ts`
- Rota: `dashboard/src/App.tsx` → `/home-highlights`
- Menu: `dashboard/src/components/layout/DashboardLayout.tsx` (grupo "Produtos")

## Tecnologias e Bibliotecas

- React 18 + TypeScript (sem `any`, sem `@ts-ignore`)
- Tailwind CSS 3 (mobile-first)
- **Drag & drop HTML5 nativo** (padrão já usado em `pages/blog/BlogPostForm.tsx`) — sem dependência nova
- `lucide-react` para ícones (`Star`, `Plus`, `Trash2`, `GripVertical`, `Search`, `Package`)
- Feedback: `useToast()` (context próprio do dashboard)

## Especificação de UI

### Estrutura

```
[ Título + contador de destaques + instrução ]
[ Espaço de destaques ]              <- grid de cards (drop target de adição/ordenação)
[ Busca ]
[ Listagem de variantes ]            <- linhas (drop target de remoção)
```

### Área de destaques (cards)

- Grid `grid-cols-2 sm:grid-cols-3 lg:grid-cols-4`
- Cada card: **foto** (capa da variante), **título com truncamento CSS** (`truncate`), SKU, cor,
  tamanho, preço e o **ícone de lixeira no canto superior direito**
- `data-testid="highlight-card"` e `data-testid="highlight-remove"`
- Numeração da ordem (`#1`, `#2`, ...) no canto inferior direito
- `draggable`: arrastar sobre outro card reordena

### Listagem de variantes (linhas)

- Formato de **lista/tabela**: foto, título truncado, SKU, cor, tamanho, preço, estoque
- **Ícone "+" no canto superior direito** (mesma posição da lixeira nos cards)
- `data-testid="candidate-row"` e `data-testid="candidate-add"`
- Busca por título, cor, tamanho ou SKU (debounce de 400 ms) com scroll infinito

### Interações

| Ação | Resultado |
|------|-----------|
| Clicar no "+" | adiciona a variante ao fim da lista de destaques e ela some da listagem |
| Arrastar da listagem para o espaço | adiciona a variante (mesmo efeito do "+") |
| Clicar na lixeira | remove o destaque e a variante volta para a listagem |
| Arrastar o card para a listagem | remove o destaque (mesmo efeito da lixeira) |
| Arrastar um card sobre outro | reordena (a nova ordem é salva ao soltar) |

A persistência é **imediata** (não há botão "salvar"): cada ação chama
`PUT /api/admin/home-highlights` com a lista completa. Em caso de erro, a lista é recarregada do
servidor e um toast de erro é exibido.

## Contrato de API

| Método | Endpoint | Retorno |
|--------|----------|---------|
| GET | `/admin/home-highlights` | `HomeHighlight[]` (ordenado por `position`) |
| PUT | `/admin/home-highlights` | body `{ variantIds: string[] }` → `HomeHighlight[]` |
| GET | `/admin/home-highlights/candidates?q=&page=&size=` | `{ content, totalPages, totalElements }` |

Tipos: `HomeHighlight` e `HighlightCandidate` em `src/types/homeHighlight.ts`.

## Garantia de Qualidade

Cenários cobertos em `HomeHighlightsPage.test.tsx`:

| Cenário | Descrição |
|---------|-----------|
| R01 | Exibe os destaques na ordem e os candidatos disponíveis |
| R02 | Botão "+" adiciona o item e o remove da listagem |
| R03 | Lixeira remove o destaque e a variante volta para a listagem |
| R04 | Arrastar da listagem para o espaço adiciona o item |
| R05 | Arrastar o destaque de volta para a listagem remove o item |
| R06 | Arrastar um destaque sobre outro altera a ordem de exibição |
| R07 | Estado vazio é exibido quando nada foi marcado |

## Credenciais e Variáveis de Ambiente

- `VITE_API_URL` — base da API (padrão `http://localhost:8000`)
- Autenticação: cookie/sessão do dashboard (o interceptor `src/api/axios.ts` adiciona o bearer e o
  header `X-App-ID: dashboard`)
