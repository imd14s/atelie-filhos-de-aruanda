# Reordenação da Hierarquia de Preços do ProductCard

**Data de Criação:** 2026-07-18 15:03
**Agente:** OpenCode (Claude)

## Objetivo

Modificar a ordem de exibição dos preços no componente `ProductCard` da loja (Store), seguindo o novo layout definido pelo usuário: preço original (riscado) → preço à vista (herói em 44px) → PIX (verde com % OFF) → parcelamento 3x (último).

## Arquivos a Modificar

### Store Frontend
1. `store/src/components/ProductCard.tsx` — Alterar estrutura JSX do bloco de preços
2. `store/src/components/ProductCard.price.test.tsx` — Atualizar asserções de ordem DOM e badge PIX
3. `store/src/components/ProductCard.installment.test.tsx` — Adicionar mock do PaymentContext
4. `store/src/components/ProductCard.test.tsx` — Adicionar mock do PaymentContext

## Especificação Técnica

### 1. ProductCard.tsx — Alterações

**Importar `usePayment`:**
```tsx
import { usePayment } from '../context/PaymentContext';
```

**Extrair `pixDiscountPercent` dentro do componente (após linha 29, junto aos outros hooks/contextos):**
```tsx
const { settings } = usePayment();
const pixDiscountPercent = settings?.mercadoPago?.methods?.pix?.discountPercent ?? 0;
const pixActive = settings?.mercadoPago?.methods?.pix?.active ?? false;
const hasPix = pixActive && pixDiscountPercent > 0;
const pixPrice = hasPix ? currentPrice * (1 - pixDiscountPercent / 100) : null;
```

**Calcular `pixPriceFormatted` junto aos outros formatadores (após linha 167):**
```tsx
const pixPriceFormatted = pixPrice !== null
  ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(pixPrice)
  : null;
```

**Substituir bloco de preços (linhas 222-263):**

Layout antigo:
```
hasDiscount → originalPrice (riscado)
  └── installment3x (HERÓI) → cashPrice + % OFF badge
  └── (sem installment) → cashPrice (HERÓI) + % OFF badge
```

Layout novo:
```
hasDiscount → originalPrice (riscado)
priceFormatted → 44px azul-profundo bold (NOVO HERÓI)
  ├── hasPix → pixPriceFormatted (green-600) + "no PIX (pixDiscountPercent% OFF)"
  └── installment3xFormatted → "ou 3x de X" (gray-600, ÚLTIMO)
```

Regras de exibição condicional:
- PIX: exibido apenas se `pixActive === true && pixDiscountPercent > 0`
- Parcela: exibida apenas se `installment3xFormatted !== null`
- Sempre manter a ordem: original → big price → [PIX] → [parcela]
- Quando não há PIX nem parcela, exibir apenas original + big price

### 2. Testes — Atualizações

**ProductCard.price.test.tsx:**
- Adicionar mock do `PaymentContext` com `pixDiscountPercent: 5`
- Atualizar descrição do teste de "parcela como herói" para "cash price como herói"
- Inverter asserção de ordem DOM: parcela agora DEVE vir DEPOIS do cash price
- Substituir `getByText('8% OFF')` por `getByText(/no PIX.*5%/i)`

**ProductCard.installment.test.tsx:**
- Adicionar mock do `PaymentContext` com `pixDiscountPercent: 0` (PIX inativo)

**ProductCard.test.tsx:**
- Adicionar mock do `PaymentContext` com `pixDiscountPercent: 0` (PIX inativo)

## Critérios de Aceitação

- [ ] ProductCard exibe preços na ordem: original (riscado) → big price (44px) → PIX (verde) → parcela (último)
- [ ] PIX price é calculado com `currentPrice * (1 - pixDiscountPercent/100)`
- [ ] PIX badge mostra `pixDiscountPercent` (não `discountPercentage`)
- [ ] PIX não aparece quando `pixActive === false` ou `pixDiscountPercent === 0`
- [ ] Parcela 3x permanece na última posição quando disponível
- [ ] Todos os testes passam com `npx jest`
- [ ] TypeScript typecheck passa com `npx tsc --noEmit`
