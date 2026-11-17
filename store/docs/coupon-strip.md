# Store — Faixa de Cupom da Loja

## Objetivo Técnico

A faixa animada exibida no topo de **todas** as páginas da loja passa a mostrar o cupom
**curado pelo administrador** no painel. Antes, a loja escolhia sozinha o "melhor cupom público"
(maior desconto percentual). Agora respeita a decisão do admin: se a faixa está desligada ou sem
cupom, **nada é exibido**.

## Localização

- Componente: `store/src/components/PublicCouponBanner.tsx`
- Serviço: `store/src/services/marketingService.ts` (`getCouponStrip`)
- Tipos: `store/src/types/marketing.ts` (`CouponStrip`, `CouponStripCoupon`)
- Teste: `store/src/components/PublicCouponBanner.test.tsx`

## Tecnologias e Bibliotecas

- React 18 + TypeScript
- `axios` via `src/services/api.ts` (base `${VITE_API_URL}/api`, header `X-Tenant-ID`)
- `lucide-react` (`Sparkles`, `Copy`, `Check`) e `Intl.NumberFormat` (BRL)
- Nenhuma dependência nova

## Especificação de UI

| Elemento | Comportamento |
|----------|---------------|
| Faixa (marquee) | Renderizada **somente** quando `coupon` não é nulo (faixa desligada/sem cupom → `null`) |
| Texto | "Economize **{desconto}** com o cupom {em compras acima de R$ X,00}" |
| Desconto percentual | Exibe `X%` |
| Desconto fixo | Exibe o valor em **R$** (`Intl.NumberFormat` pt-BR) |
| Código do cupom | Botão clicável que **copia** o código; ícone muda para check por 2 s |
| `data-testid` | `public-coupon-banner` |

> **Correção de bug:** a versão anterior montava o texto com percentual fixo e mostrava "10%" mesmo
> para cupom de valor fixo. Agora o rótulo é derivado de `discountType`.

## Contrato de API (consumido)

| Método | Rota | Resposta |
|--------|------|----------|
| GET | `/api/catalog/coupons/strip` | `{ enabled: boolean, coupon: CouponStripCoupon \| null }` |

### Normalização (`getCouponStrip`)

- Sem `coupon` na resposta → `{ enabled, coupon: null }`
- Em erro de rede → `{ enabled: false, coupon: null }` (a loja simplesmente não exibe a faixa)
- `minPurchaseValue` e `expiresAt` são opcionais

## Garantia de Qualidade

| Arquivo | Cenários |
|---------|----------|
| `PublicCouponBanner.test.tsx` | 5: faixa desligada, faixa sem cupom, cupom percentual exibido, valor fixo em R$, valor mínimo de compra |

## Variáveis de Ambiente

Nenhuma nova. Usa `VITE_API_URL` e o header de tenant já existentes.
