# Planejamento de Implementação - Regras de Negócio Faltantes

## Resumo do Code Review Revisado

Após verificação detalhada no código fonte, aqui está a correção das regras:

### ✅ Regras Implementadas Corretamente

| ID | Área | Regra | Verificação |
|----|------|-------|-------------|
| G07 | Pagamentos | Webhook payment.created/updated | ✅ Implementado em `WebhookController.java` (linha 50-99) |
| G02 | Blog | Profundidade máx categorias | ✅ Implementado: 2 níveis (linha 55-57 BlogService) |
| - | Produto | Lock pessimista | ✅ Existe em ProductRepository e ProductVariantRepository |

### ❌ Regras NÃO Implementadas (Corregido)

| ID | Área | Regra | Evidência |
|----|------|-------|-----------|
| G01 | Cupons | Desconto máximo de 50% | ❌ CouponService.create() não valida |
| G03 | Afiliados | Anti auto-compra (creator usar próprio cupom) | ❌ Não há validação de ownerId no CouponService.validate() |
| G04 | Assinaturas | Status MP (pending, in_process, etc) | ❌ SubscriptionRenewalService só trata "approved" e "failed" |
| G05 | Blog | Notificação quando comentário é moderado | ❌ updateCommentStatus() não envia email ao usuário |
| G06 | Blog | Audit log de moderação | ❌ Sem registro de histórico |
| G08 | Segurança | Rate limiting no service (login) | ❌ Apenas para verificationCode, não para senha |
| G09 | Segurança | Credential Stuffing validation | ❌ Sem validação contra senhas vazadas |
| G10 | Estoque | Lock pessimista para decremento | ❌ JpaInventoryRepository não tem @Lock |

---

## Plano de Ação por Agente

### Agente 1: Cupons e Marketing
**Responsável:** Validar regras de cupons

| ID | Tarefa | Descrição | Prioridade |
|----|--------|-----------|------------|
| G01 | Validar desconto máx 50% | Adicionar validação no CouponService.create() | Alta |

**Arquivos a modificar:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/CouponService.java`

---

### Agente 2: Afiliados e Criadores
**Responsável:** Implementar validações de segurança

| ID | Tarefa | Descrição | Prioridade |
|----|--------|-----------|------------|
| G03 | Anti auto-compra | Impedir creator de usar próprio cupom no CouponService.validate() | Alta |

**Arquivos a modificar:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/CouponService.java`

---

### Agente 3: Assinaturas
**Responsável:** Tratar todos os status do Mercado Pago

| ID | Tarefa | Descrição | Prioridade |
|----|--------|-----------|------------|
| G04 | Status MP | Implementar handlers para pending, in_process, cancelled, paused, etc | Média |

**Arquivos a modificar:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/subscription/SubscriptionRenewalService.java`

---

### Agente 4: Blog e Conteúdo
**Responsável:** Notificações e audit log

| ID | Tarefa | Descrição | Prioridade |
|----|--------|-----------|------------|
| G05 | Notificação moderação | Enviar email quando comentário for aprovado/rejeitado | Baixa |
| G06 | Audit log | Registrar histórico de moderação | Baixa |

**Arquivos a modificar:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/blog/BlogService.java` (updateCommentStatus)

---

### Agente 5: Segurança
**Responsável:** Implementar proteções adicionais

| ID | Tarefa | Descrição | Prioridade |
|----|--------|-----------|------------|
| G08 | Rate limiting service | Implementar contador de tentativas no login | Média |
| G09 | Credential Stuffing | Adicionar validação contra senhas vazadas | Alta |

**Arquivos a modificar:**
- `backend/src/main/java/com/atelie/ecommerce/application/service/auth/AuthService.java`

---

### Agente 6: Estoque
**Responsável:** Implementar lock pessimista

| ID | Tarefa | Descrição | Prioridade |
|----|--------|-----------|------------|
| G10 | Race condition | Implementar @Lock no JpaInventoryRepository | Alta |

**Arquivos a modificar:**
- `backend/src/main/java/com/atelie/ecommerce/infrastructure/persistence/inventory/jpa/JpaInventoryRepository.java`
- `backend/src/main/java/com/atelie/ecommerce/domain/inventory/InventoryGateway.java`

---

## Detalhamento das Implementações

### G01: Validar desconto máximo de 50%

```java
// Em CouponService.create() - adicionar após linha 38
if (coupon.getType() == Coupon.CouponType.PERCENTAGE 
    && coupon.getValue() != null 
    && coupon.getValue().compareTo(new BigDecimal("50")) > 0) {
    throw new IllegalArgumentException("Desconto máximo permitido é 50%");
}
```

### G03: Anti auto-compra

```java
// Em CouponService.validate() - adicionar após linha 105
// Verificar se o cupom pertence a um afiliado e se o usuário é o criador
if (coupon.getOwnerId() != null && userId != null && coupon.getOwnerId().equals(userId)) {
    return CouponValidationResult.invalid("Criadores não podem usar seus próprios cupons");
}
```

### G10: Lock pessimista para estoque

```java
// Em JpaInventoryRepository.java
@Lock(LockModeType.PESSIMISTIC_WRITE)
@Query("SELECT i FROM InventoryMovementEntity i WHERE i.variantId = :variantId ORDER BY i.createdAt DESC LIMIT 1")
Optional<InventoryMovementEntity> findFirstByVariantIdWithLock(@Param("variantId") UUID variantId);
```

---

## Status de Implementação

| Agente | Tarefas | Status |
|--------|---------|--------|
| Agente 1 | G01 - Desconto 50% | [X] |
| Agente 2 | G03 - Anti auto-compra | [X] |
| Agente 3 | G04 - Status MP | [X] |
| Agente 4 | G05 - Notificação Blog | [X] |
| Agente 4 | G06 - Audit log Blog | [ ] |
| Agente 5 | G08 - Rate limiting | [X] |
| Agente 5 | G09 - Credential Stuffing | [X] (REMOVIDO a pedido do usuário) |
| Agente 6 | G10 - Lock pessimista | [X] |

**Implementadas: 7/8**

---

*Planejamento corrigido em 2026-04-16*

---

## 🔐 Segurança: Login com Google (Sincronização Frontend/Backend)

**Status:** ✅ Concluído (2026-04-20)

| Tarefa | Descrição | Status |
|--------|-----------|--------|
| OIDC Flow | Migração de Access Token para ID Token (JWT) | [X] |
| DTO Cleanup | Simplificação do GoogleLoginRequest no Backend | [X] |
| UI Update | Implementação do componente oficial `<GoogleLogin />` | [X] |
| Test Stability | Correção do ApplicationContext nos testes de integração | [X] |

**Arquivos modificados:**
- `backend/src/main/java/com/atelie/ecommerce/application/dto/auth/GoogleLoginRequest.java`
- `backend/src/main/java/com/atelie/ecommerce/application/service/auth/AuthServiceCoverageTest.java`
- `backend/src/main/resources/application.yml`
- `frontend/src/components/AuthModal.tsx`