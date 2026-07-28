# Unificar Visual dos Templates de Email com OrderDetailPage

**Data de Criação:** 2026-07-27 14:00
**Agente:** OpenCode

## Problema

O visual dos templates de email transacional está espalhado em **3 locais diferentes**, cada um com seu próprio HTML, gerando divergência visual:

| Local | Arquivo | Status |
|-------|---------|--------|
| 1 | `EmailTemplateRenderer.buildCustomerItemRow()` | ✅ Corrigido |
| 2 | `EmailTemplateService.buildEditorSafeOrderItemsHtml()` | ❌ Formato `<p><img><strong><br><span>` antigo |
| 3 | `EmailMarketingHub.tsx` `MOCK_TEMPLATE_HTML` | ❌ Old: Playfair, `#0f2a44`, `#666666`, "Resumo do Pedido" |

## Correções

### 1. EmailTemplateService.java — Eliminar `buildEditorSafeOrderItemsHtml`

**Problema:** `getDefaultContentForType()` e `renderDraft()` SOBRESCREVEM o `{{{order_items}}}` com HTML do método antigo, ignorando o `EmailTemplateRenderer.buildCustomerItemsHtml()` que já está correto.

**Solução:** Remover a sobrescrita especial — usar direto o valor do `previewContext`, que já vem do `buildCustomerItemsHtml()`.

**Arquivo:** `backend/src/main/java/.../EmailTemplateService.java`
- Linha 161-163: remover `if ("order_items".equals(...))` — usar `value` direto do entry
- Linha 185-187: remover `if ("order_items".equals(...))` — usar `value` direto do entry
- Linha 378-395: deletar método `buildEditorSafeOrderItemsHtml()` inteiro
- Linha 397-404: deletar método `escapeHtml()` duplicado (já existe em `EmailTemplateRenderer`)

### 2. EmailMarketingHub.tsx — Reescrever MOCK_TEMPLATE_HTML

**Problema:** O template de exemplo carregado ao clicar "Carregar Exemplo" usa CSS antigo.

**O que mudar em MOCK_TEMPLATE_HTML (linhas 415-485):**
- Header "Resumo do Pedido" → "Resumo"
- `font-family:'Playfair Display'` → `'Lato', Arial, sans-serif` nos headers
- `color:#0f2a44` → `color:#1f2937` nos headers
- `color:#666666` → `color:#4b5563` nas labels
- Desconto: `font-weight:600` → `font-weight:bold`
- `border-top:1px solid #e5e7eb` → `border-top:1px solid #f3f4f6`
- `color:#333333` → `color:#1f2937` no total
- Payment: formato antigo → `float:right` com indigo-600 (#4f46e5)
- Shipping: formato antigo → `float:right` com gray-500 (#6b7280)
- Header "Produtos Adquiridos": Playfair + `#0f2a44` → Lato + `#1f2937`

### 3. EmailTemplateRenderer.java — Verificar e Ajustar

- `buildCustomerItemRow()`: já corrigido (table-based, cores exatas)
- `orderItemsSection()`: já corrigido (Lato, bold, `#1f2937`)
- `orderFinancialSummary()`: já corrigido ("Resumo", cores exatas)
- `buildStaffItemsTable()` / `buildStaffItemRow()`: usar `#e5e7eb` no border (atual `#eeeeee`)
- `buildPriceDropCard()`: usar `#e5e7eb` no border (atual `#eeeeee`)
- `buildStaffProductCard()`: usar `#e5e7eb` no border (atual `#eeeeee`)

## Critérios de Validação

1. `mvn test` no backend — 34 testes passando
2. `npx tsc --noEmit` no dashboard — sem erros
3. Visual do preview de email no dashboard deve ter:
   - Cards com `bg-white`, `border #e5e7eb`, `rounded-md`
   - Headers: Lato 14px bold `#1f2937`
   - Labels: `#4b5563` (gray-600)
   - Total: `#1f2937` 16px bold
   - Items: imagem 64x64 p-1, nome 14px semibold `#1f2937`, detalhes/qtd 12px `#9ca3af`, preço 14px bold `#1f2937`
