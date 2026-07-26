# Correção: Criação de Variante — Campos Ausentes e Estoque Duplicado

**Data de Criação:** 2026-07-18 17:04
**Agente:** OpenCode

## Objetivo

Corrigir 3 bugs críticos na criação e atualização de variantes de produto:

1. **CreateVariantRequest incompleto:** Não aceita `title`, `description`, `media` (fotos/vídeos), `weight`, `height`, `width`, `length` — variantes são criadas sem esses dados
2. **Estoque dobra na criação (10 → 20):** `ProductVariantService.create()` seta stock na entidade E chama `inventoryService.addMovement()` que adiciona novamente
3. **Estoque dobra na atualização via `patchVariants()` (35 → 70):** `ProductService.patchVariants()` gera movimento IN/OUT e `InventoryPersistenceGateway.save()` adiciona ao estoque já setado

## Arquivos a Modificar

### Bug #1 — CreateVariantRequest incompleto

| Arquivo | Mudança |
|---------|---------|
| `backend/src/main/java/.../application/dto/catalog/product/CreateVariantRequest.java` | Adicionar campos: `title`, `description`, `weight`, `height`, `width`, `length`, `media` |
| `backend/src/main/java/.../application/service/catalog/product/ProductVariantService.java` | Propagar `title`, `description`, `weight`, `height`, `width`, `length`, `media` no `create()` |
| `dashboard/src/pages/products/ProductForm.tsx` | Adicionar `title`, `description`, `media` (fotos) no `createPayload` de `syncVariantsToBackend` |

### Bug #2 — Estoque dobra na criação

| Arquivo | Mudança |
|---------|---------|
| `backend/src/main/java/.../application/service/catalog/product/ProductVariantService.java` | Remover chamada a `inventoryService.addMovement()` nas linhas 110-113 (estoque inicial já setado no builder) |

### Bug #3 — Estoque dobra na atualização via patchVariants

| Arquivo | Mudança |
|---------|---------|
| `backend/src/main/java/.../application/service/catalog/product/ProductService.java` | Em `patchVariants()`, substituir geração de `InventoryMovementRequest` por `variantRepository.incrementStock()`/`decrementStock()` direto (não passar pelo `InventoryPersistenceGateway.save()` que reaplica) |

## Especificação Técnica Passo a Passo

### Passo 1: CreateVariantRequest — adicionar campos faltantes

Arquivo: `backend/src/main/java/.../application/dto/catalog/product/CreateVariantRequest.java`

Adicionar ao record:
```java
String title,
String description,
BigDecimal weight,
BigDecimal height,
BigDecimal width,
BigDecimal length,
List<MediaItem> media
```

Adicionar inner record `MediaItem` (igual ao do `UpdateVariantRequest`):
```java
public record MediaItem(String url, String type, Boolean isCover, Integer sortOrder) {}
```

Adicionar imports necessários: `java.util.List`, `java.math.BigDecimal`.

### Passo 2: ProductVariantService.create() — propagar campos novos

Arquivo: `backend/src/main/java/.../application/service/catalog/product/ProductVariantService.java`

No builder da entidade (linhas 95-105), adicionar:
```java
.title(request.title())
.description(request.description())
.weight(request.weight())
.height(request.height())
.width(request.width())
.length(request.length())
```

Após salvar (`saved = variantRepository.save(variant)`), se `request.media()` não for nulo, chamar `syncMedia(saved, request.media())` — reutilizando o método `syncMedia` já existente (linha 234), que aceita `List<UpdateVariantRequest.MediaItem>`. É necessário adaptar ou criar overload que aceite `CreateVariantRequest.MediaItem`.

**Solução para media:** Como `syncMedia` espera `List<UpdateVariantRequest.MediaItem>`, criar um overload ou converter `CreateVariantRequest.MediaItem` → `UpdateVariantRequest.MediaItem` via mapeamento manual no `create()`.

### Passo 3: ProductForm.tsx — adicionar campos no createPayload do syncVariantsToBackend

Arquivo: `dashboard/src/pages/products/ProductForm.tsx`

Função `syncVariantsToBackend`, bloco `createPayload` (linhas 667-675), adicionar:
```typescript
title: created.title,
description: created.description?.replace(/&nbsp;/g, ' '),
weight: created.weight,
height: created.height,
width: created.width,
length: created.length,
media: buildVariantMediaPayload(created, resolveUrl),
```

### Passo 4: ProductVariantService.create() — remover chamada duplicada de addMovement

Arquivo: `backend/src/main/java/.../application/service/catalog/product/ProductVariantService.java`

Remover (ou comentar) o bloco:
```java
if (stock > 0) {
    inventoryService.addMovement(saved.getId(), MovementType.IN, stock, "Estoque inicial da variante",
            "ProductVariantService");
}
```

Justificativa: O estoque já foi setado no builder (`.stock(stock)`) e persistido via `variantRepository.save(variant)`. A chamada ao `InventoryPersistenceGateway.save()` adicional lê o stock atual e ADICIONA novamente, dobrando o valor. O registro do movimento inicial deve ser opcional e, quando necessário, deve usar `incrementStock` direto (sem re-aplicar).

### Passo 5: ProductService.patchVariants() — corrigir dupla aplicação de estoque

Arquivo: `backend/src/main/java/.../application/service/catalog/product/ProductService.java`

No bloco de stock (linhas 462-470), substituir a geração de `InventoryMovementRequest`:
```java
if (variantMap.get("stock") != null) {
    int newStock = Integer.parseInt(variantMap.get("stock").toString());
    int oldStock = variant.getStock() != null ? variant.getStock() : 0;
    if (oldStock != newStock) {
        variant.setStock(newStock);
        if (newStock > oldStock) {
            variantRepository.incrementStock(variantId, Math.abs(newStock - oldStock));
        } else {
            variantRepository.decrementStock(variantId, Math.abs(newStock - oldStock));
        }
    }
}
```

Remover o acúmulo em `movements` e o loop de `inventoryService.addMovement` após o save (linhas 389-392).

**Atenção:** Verificar se `movements` ainda é usado para outros propósitos (não-stock). Se não houver mais nenhum movimento, remover a variável `movements` e o loop, simplificando o `patchProduct()`.

### Passo 6: Atualizar CreateVariantRequest para validar campos opcionais corretamente

Adicionar validações nos campos comuns:
- `title`: `@Size(max = 255)`
- `description`: `@Size(max = 10000)`
- `weight`, `height`, `width`, `length`: `@PositiveOrZero`

### Passo 7: Verificar testes existentes e rodar validação

- Rodar compilação do backend: `mvn clean compile` dentro da branch
- Rodar testes do backend: `mvn test`
- Rodar typecheck e linter do dashboard

## Critérios de Aceitação

1. `CreateVariantRequest` aceita `title`, `description`, `weight`, `height`, `width`, `length`, `media`
2. Ao criar variante com `initialStock=10`, o estoque no banco é **10** (não 20)
3. Ao criar variante com título, descrição, mídia e dimensões, todos são persistidos
4. Ao atualizar estoque via PATCH de produto (`patchVariants`), o valor é o correto (não dobra)
5. Ao criar variante, o movimento de inventário (se existir) não duplica o estoque
6. Compilação do backend (`mvn clean compile`) passa sem erros
7. Testes do backend passam (`mvn test`)
8. Typecheck e linter do dashboard passam sem erros

## Riscos e Observações

- A remoção do `inventoryService.addMovement()` no `create()` elimina o registro de movimento de estoque inicial. Se houver regra de auditoria que dependa desse movimento (ex: relatório "entradas por motivo"), pode ser necessário registrar o movimento sem duplicar o stock. Solução alternativa: chamar `repository.save()` apenas para o movimento (sem o `InventoryPersistenceGateway.save()` que altera stock).
- O método `variantRepository.incrementStock()` e `decrementStock()` existem no `JpaProductVariantRepository` — confirmar assinatura e comportamento antes de usar.
