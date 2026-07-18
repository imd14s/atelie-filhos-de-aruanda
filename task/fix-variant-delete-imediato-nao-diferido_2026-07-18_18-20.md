# Correção: Deleção de Variante Imediata (não diferida ao salvar)

**Data de Criação:** 2026-07-18 18:20
**Agente:** OpenCode

## Objetivo

Corrigir o fluxo de deleção de variantes no Dashboard Admin: atualmente, ao clicar no botão de lixeira, a variante some apenas da UI local (estado React) e o `DELETE` HTTP só é disparado ao salvar o formulário. O correto é disparar o `DELETE` imediatamente ao clicar no botão.

## Arquivos a Modificar

| Arquivo | Mudança |
|---------|---------|
| `dashboard/src/components/products/VariantsManager.tsx` | Adicionar prop `onRemove` para deleção imediata |
| `dashboard/src/pages/products/ProductForm.tsx` | Criar `handleRemoveVariant` com API call imediata + remover bloco de deleção de `syncVariantsToBackend` |

## Especificação Técnica

### Passo 1: VariantsManager — adicionar `onRemove` prop

- Adicionar `onRemove?: (variantId: string) => void` à interface `VariantsManagerProps`
- Botão de lixeira (`onClick`) deve chamar `onRemove(variant.id!)` quando fornecido
- Se `onRemove` não for fornecido, manter o `removeVariant` atual como fallback (deleção local apenas)

### Passo 2: ProductForm — `handleRemoveVariant`

- Criar função assíncrona `handleRemoveVariant(variantId: string)`:
  - Se `variantId.startsWith('temp-')`: apenas filtra do estado local (não existe no backend)
  - Caso contrário: chama `ProductService.deleteVariant(id, variantId)` imediatamente
  - **Sucesso:** atualiza `variants` e `originalVariants` com functional update (`prev => prev.filter(v => v.id !== variantId)`) para evitar stale closure
  - **Erro:** `addToast('Erro ao remover variante. Tente novamente.', 'error')` — variante permanece na lista
- Passar `onRemove={handleRemoveVariant}` para `<VariantsManager>`

### Passo 3: ProductForm — remover bloco de deleção de `syncVariantsToBackend`

- Remover linhas 652-662 (bloco `removedVariants` com `for...of` com `deleteVariant`)
- A variável `currentIds` deixa de ser necessária
- A deleção agora é tratada em tempo real pelo `handleRemoveVariant`

## Critérios de Aceitação

1. Ao clicar no botão de lixeira de uma variante existente, o `DELETE /products/{pid}/variants/{vid}` é chamado imediatamente
2. Em caso de sucesso, a variante some da UI e do estado
3. Em caso de erro, a variante permanece na lista e um toast de erro é exibido
4. Variantes `temp-` (não persistidas) são removidas apenas do estado local, sem chamada de API
5. Deleções consecutivas rápidas não sofrem race condition (functional update)
6. `syncVariantsToBackend` não tenta deletar variantes já removidas
7. Testes do ProductForm continuam passando
