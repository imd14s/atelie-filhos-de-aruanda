# Dashboard — Tela de Cupons: Faixa de Cupom da Loja + Limite Total Ilimitado

## Objetivo Técnico

Permite ao administrador **ligar/desligar** a faixa de cupom exibida no topo da vitrine e
**escolher qual cupom** aparece nela (no máximo 1). Também adiciona o toggle **"Ilimitado"** no
campo "Limite Total" do formulário de cupom.

## Localização

- Página: `dashboard/src/pages/marketing/CouponList.tsx`
- Seção da faixa: `dashboard/src/pages/marketing/CouponStripSection.tsx`
- Modal de cupom: `dashboard/src/pages/marketing/CouponModal.tsx`
- Serviço: `dashboard/src/services/MarketingService.ts` (`getCouponStrip` / `updateCouponStrip`)
- Tipos: `dashboard/src/types/marketing.ts` (`CouponStrip`, `CouponStripCoupon`, `Coupon.usageLimit`)
- Rota: `dashboard/src/App.tsx` → `/marketing/coupons`
- Testes: `dashboard/src/pages/marketing/CouponList.test.tsx`, `CouponModalUnlimited.test.tsx`

## Tecnologias e Bibliotecas

- React 18 + TypeScript (sem `any`, sem `@ts-ignore`)
- Tailwind CSS 3 (mobile-first)
- **Drag & drop HTML5 nativo** (mesmo padrão de `HomeHighlightsPage`/`BlogPostForm`)
- `lucide-react` (`GripVertical`, `Plus`, `Trash2`, `Ticket`)
- Feedback: `useToast()` (context próprio do dashboard)

## Especificação de UI

### Estrutura da tela

```
[ Título + descrição ]
[ Toggle "Exibir faixa de cupom na loja" ]   <- data-testid="strip-toggle"
[ Espaço da faixa (1 slot) ]                 <- data-testid="coupon-strip-section"
[ Busca + tabela de cupons ]                 <- linhas data-testid="coupon-row"
```

### Espaço da faixa (`CouponStripSection`)

- Renderizado **somente** quando o toggle está ligado (`strip.enabled === true`)
- Slot único; `data-testid="coupon-strip-row"` quando há cupom, `coupon-strip-empty` quando vazio
- Lixeira (`data-testid="coupon-strip-remove"`) remove o cupom da faixa
- É **drop target** de remoção (arrastar o cupom da faixa de volta para a tabela) e de adição

### Tabela de cupons

- Cada linha: `data-testid="coupon-row"`, arrastável (`draggable`)
- **Botão "+"** (`data-testid="coupon-add-to-strip"`) adiciona o cupom à faixa (substitui o atual)
- Corpo da tabela: `data-testid="coupon-table-body"` — drop target de remoção
- Coluna "Limite Total" exibe **"Ilimitado"** quando `usageLimit === null`

### Interações

| Ação | Resultado |
|------|-----------|
| Ligar/desligar o toggle | Persiste `enabled`; **desligar limpa** a seleção |
| Clicar no "+" de uma linha | Define aquele cupom como o da faixa |
| Arrastar uma linha para o espaço | Mesmo efeito do "+" |
| Clicar na lixeira do slot | Limpa o cupom da faixa |
| Arrastar o cupom da faixa para a tabela | Mesmo efeito da lixeira |

### Modal de cupom — Limite Total

- Campo `data-testid="coupon-usage-limit-input"` (padrão visível)
- Toggle `data-testid="coupon-unlimited-toggle"` (`aria-checked`):
  - **Ligado**: esconde o campo e envia `maxUsage: null` (ilimitado)
  - **Desligado**: mostra o campo e envia o valor informado
- O **Limite por Usuário** permanece sempre visível e editável (não muda com o toggle)

## Contrato de Props

| Componente | Prop | Tipo | Obrigatório | Descrição |
|------------|------|------|-------------|-----------|
| `CouponStripSection` | `strip` | `CouponStrip` | sim | Estado da faixa (`enabled` + `coupon`) |
| `CouponStripSection` | `onRemove` | `() => void` | sim | Remove o cupom da faixa |
| `CouponStripSection` | `onDropCoupon` | `(couponId: string) => void` | sim | Recebe cupom solto no espaço |
| `CouponModal` | `initialData` | `Coupon` (opcional) | não | Quando presente, edita; `maxUsage`/`usageLimit` nulos abrem o toggle ligado |

## Contrato de API (consumido)

| Método | Rota | Uso |
|--------|------|-----|
| GET | `/api/admin/marketing/coupon-strip` | Carrega o estado da faixa |
| PUT | `/api/admin/marketing/coupon-strip` | Grava `{ enabled, couponId }` |

## Garantia de Qualidade

| Arquivo | Cenários |
|---------|----------|
| `CouponList.test.tsx` | 8: espaço oculto/visível, toggle, "+", lixeira, drag & drop (adicionar/remover), coluna "ilimitado" |
| `CouponModalUnlimited.test.tsx` | 8: toggle nasce desligado, some/volta o campo, payload nulo/preenchido, edição de ilimitado, limite por usuário intacto |

## Variáveis de Ambiente

Nenhuma nova. Usa o `api` (axios) já configurado no dashboard.
