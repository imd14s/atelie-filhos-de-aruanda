# Correção: DELETE de Variante não persiste no banco (Flush JPA)

**Data de Criação:** 2026-07-18 19:30
**Agente:** OpenCode

## Objetivo

Corrigir bug no backend onde o `DELETE /products/{productId}/variants/{variantId}` retorna `204 No Content` mas a variante **não é removida do banco de dados**. Após refresh, a variante reaparece.

## Root Cause

O `ProductVariantService.delete()` chama `variantRepository.delete(variantEntity)` que internamente agenda a remoção via `EntityManager.remove()`. Porém, sem um `flush()` explícito, o SQL DELETE pode não ser executado antes do commit da transação em certos cenários de FlushMode.

O teste DDT (`ProductVariantServiceDDTTest.java:544`) usa `doNothing().when(variantRepository).delete(...)` — mock silencioso, nunca detectou o bug.

## Arquivo a Modificar

| Arquivo | Mudança |
|---------|---------|
| `backend/src/main/java/com/atelie/ecommerce/application/service/catalog/product/ProductVariantService.java` | Adicionar `variantRepository.flush()` após `variantRepository.delete(variantEntity);` |

## Especificação Técnica

### Linha 382 do ProductVariantService.java

```java
// ANTES:
variantRepository.delete(variantEntity);

// DEPOIS:
variantRepository.delete(variantEntity);
variantRepository.flush(); // força execução imediata do SQL DELETE
```

### Justificativa do `flush()`

- `EntityManager.remove()` apenas **agenda** a deleção (não executa o SQL imediatamente)
- `flush()` força a execução do SQL pending antes do retorno do método
- O commit da transação acontece normalmente depois

### Por que não `clear()` ou повысить isolation level:

- `clear()` desanexaria todas as entidades do contexto — desnecessário ePotentialmente impacta outras operações
- Isolation level é overkill — o problema é de flush, não de isolamento

## Critérios de Aceitação

1. Ao clicar em deletar variante no dashboard, o request retorna 204
2. Após refresh da página, a variante **não reaparece**
3. Compilação do backend passa: `mvn clean compile`
4. Testes do backend continuam passando: `mvn test`
5. Não há regressão nos testes existentes de `ProductVariantServiceDDTTest`
