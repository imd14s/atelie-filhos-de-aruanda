# Correção: Botão Deletar Variante Ausente e Preço Original na Edição

**Data de Criação:** 2026-07-18 15:41
**Agente:** OpenCode

## Objetivo

Corrigir dois problemas no Dashboard Admin:
1. Botão de deletar variante não aparece no `VariantsManager` quando há 1 única variante
2. `originalPrice` não é enviado nas chamadas granulares de variante (criação e edição via PATCH), nem aceito pelos DTOs do backend

## Arquivos a Modificar

### Frontend (Dashboard)

| Arquivo | Mudança |
|---------|---------|
| `dashboard/src/components/products/VariantsManager.tsx` | Remover condição `variants.length > 1` que esconde o botão de deletar |
| `dashboard/src/pages/products/ProductForm.tsx` | Adicionar `originalPrice` em `buildVariantPatchPayload` e no `createPayload` de `syncVariantsToBackend` |
| `dashboard/src/pages/products/ProductFormGaps.test.tsx` | Adicionar mocks de `addVariant`, `patchVariant`, `deleteVariant` |

### Backend (API)

| Arquivo | Mudança |
|---------|---------|
| `backend/src/main/java/.../dto/catalog/product/UpdateVariantRequest.java` | Adicionar campo `originalPrice` |
| `backend/src/main/java/.../dto/catalog/product/CreateVariantRequest.java` | Adicionar campo `originalPrice` (opcional) |
| `backend/src/main/java/.../service/catalog/product/ProductVariantService.java` | Aplicar `originalPrice` no `create()` e `update()` |

## Especificação Técnica Passo a Passo

### Passo 1: VariantsManager — sempre exibir botão deletar

- Arquivo: `dashboard/src/components/products/VariantsManager.tsx`
- Linha 109: Remover `{variants.length > 1 && (` — o botão de lixeira deve aparecer para toda variante, inclusive a última
- A validação de "pelo menos 1 variante" já existe no `onSubmit` do `ProductForm` (linha 749) e no backend (409 Conflict)

### Passo 2: ProductForm — adicionar `originalPrice` no PATCH payload

- Arquivo: `dashboard/src/pages/products/ProductForm.tsx`
- Função `buildVariantPatchPayload` (linha 601-623): Adicionar:
  ```typescript
  originalPrice: variant.originalPrice ?? null,
  ```

### Passo 3: ProductForm — adicionar `originalPrice` no createPayload

- Arquivo: `dashboard/src/pages/products/ProductForm.tsx`
- Função `syncVariantsToBackend`, `createPayload` (linha 666-673): Adicionar:
  ```typescript
  originalPrice: created.originalPrice ?? null,
  ```

### Passo 4: Backend — UpdateVariantRequest

- Adicionar campo: `@PositiveOrZero BigDecimal originalPrice`
- Documentar no Javadoc do record

### Passo 5: Backend — CreateVariantRequest

- Adicionar campo opcional: `@PositiveOrZero BigDecimal originalPrice`

### Passo 6: Backend — ProductVariantService.create()

- Linha ~95: após montar o builder, se `request.originalPrice() != null`, setar no builder:
  ```java
  .originalPrice(request.originalPrice())
  ```

### Passo 7: Backend — ProductVariantService.update()

- Linha ~175-177 (bloco de `price`): adicionar bloco análogo para `originalPrice`:
  ```java
  if (request.originalPrice() != null) {
    variant.setOriginalPrice(request.originalPrice());
  }
  ```

### Passo 8: ProductFormGaps.test.tsx — adicionar mocks ausentes

- Adicionar no mock do ProductService:
  ```typescript
  addVariant: jest.fn().mockResolvedValue({ data: { id: 'v-new' } }),
  patchVariant: jest.fn().mockResolvedValue({ data: {} }),
  deleteVariant: jest.fn().mockResolvedValue({ data: {} }),
  ```

## Critérios de Aceitação

1. Botão de lixeira (deletar) aparece para TODA variante, inclusive a última
2. Ao clicar em deletar, a variante some da lista local
3. Ao salvar um produto existente após deletar variante, `deleteVariant` é chamado no backend
4. `originalPrice` é enviado no PATCH de edição de variante
5. `originalPrice` é enviado ao criar nova variante via POST granular
6. Backend aceita e persiste `originalPrice` nos endpoints granulares
7. Testes do ProductForm continuam passando
8. Compilação do backend (`mvn clean compile`) passa sem erros
