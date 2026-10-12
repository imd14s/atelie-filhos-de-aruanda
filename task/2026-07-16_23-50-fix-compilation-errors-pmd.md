# Fix: Compilation Errors e PMD Violations

**Data de Criação:** 2026-07-16 23:50
**Agente:** Claude

## Objetivo
Corrigir erros de compilação (Lombok não processando) e violação PMD (AvoidShortVariableNames) para permitir build do backend.

## Arquivos Modificados
1. `backend/.../MelhorEnvioGatewayAdapter.java` — `e` → `exception` (PMD)
2. `backend/.../AdminOrderController.java` — remove duplicate field
3. `backend/.../DynamicConfigService.java` — explicit Logger
4. `backend/.../AuditService.java` — explicit Logger + fluent setters
5. `backend/.../CheckoutValidationService.java` — explicit Logger
6. `backend/.../VertexProductContentService.java` — explicit Logger, fix import order
7. `backend/.../AuditLog.java` — remove Lombok, explicit getters/setters + fluent builder
8. `backend/.../ProductService.java` — replace builder() with new + setters
9. `backend/.../SubscriptionCustomizationRequest.java` — explicit getters/setters + fluent builder
10. `backend/.../SubscriptionCustomizationResponse.java` — explicit getters/setters + fluent builder
11. `backend/.../SubscriptionCustomizationCalculateResponse.java` — explicit getters/setters
12. `backend/.../SubscriptionCustomizationEntity.java` — explicit getters/setters
13. `backend/.../JpaAuditGateway.java` — remove .build() call
14. `backend/.gitignore` — add target-old/

## Validação
- `mvn compile` ✅
- `mvn checkstyle:check` ✅
- `mvn pmd:check` ✅
- Testes afetados: AuditDDTTest (5), AdminMappersDDTTest (23), SubscriptionCustomizationControllerDDTTest (9), AuditControllerTest (3) — todos passaram (40/40)

## Branch
`fix/compilation-errors-pmd`

## Status
✅ Concluída e mergeada com `dev`
