# Sumário de Erros - Backend Tests

**Data da Auditoria:** 2026-04-30  
**Status:** 93.2% aprovação (2163/2689 testes passando)  
**Falhas:** 99 testes (89 failures + 10 errors)

---

## 📊 Visão Geral Rápida

| Prioridade | Task | Descrição | Qtd | Status |
|------------|------|-----------|-----|--------|
| 🔴 MÁXIMA | 22 | Mapeamento e Campos Nulos | 4 | Pendente |
| 🔴 MÁXIMA | 23 | Autenticação (401/403) | 12 | Pendente |
| 🔴 MÁXIMA | 24 | Lógica de Negócio (500) | 25+ | Pendente |
| 🟢 CONCLUÍDA | 25 | Validação de URL | 0/4 | ✅ Concluída |
| 🟡 ALTA | 26 | Mock/Stubbing | 10+ | Pendente |
| 🟢 MÉDIA | 27 | equals/hashCode | 8 | Pendente |
| 🟢 CONCLUÍDA | 28 | NullPointerException | 0/7 | ✅ Concluída |
| 🟡 ALTA | 29 | Integração Banco | 8 | Pendente |
| 🟢 BAIXA | 30 | Newsletter Msg | 1 | Pendente |
| 🟡 ALTA | 31 | Validação Senha | 1 | Pendente |
| 🟡 ALTA | 32 | Shipping/Frete | 6 | Pendente |

---

## 🎯 Distribuição para Múltiplos Agentes

### Agente 1: Tasks 22 e 28
**Foco:** Mapeamento e NullPointerException  
**Arquivos Principais:**
- `ProductResponseMapper.java`
- `AdminUserMapper.java`
- `ProductService.java`
- `ProductMediaIntegrityTest.java`

**Erros a Corrigir:**
- AdminStaffNotificationControllerTest - name null
- ProductControllerIntegrationTest - imageId null
- ProductManagementControllerIntegrationTest - title null
- ProductServiceDDTTest - getDescription() null
- ProductMediaIntegrityTest - JsonNode null

---

### Agente 2: Task 23
**Foco:** Autenticação  
**Arquivos Principais:**
- `AffiliatePublicControllerDDTTest.java`
- `CustomerCardControllerDDTTest.java`

**Erros a Corrigir:**
- 6 testes em AffiliatePublicControllerDDTTest (401 errors)
- 6 testes em CustomerCardControllerDDTTest (403 errors)

**Solução:** Adicionar `@WithMockUser` ou configurar `SecurityContext`

---

### Agente 3: Task 24
**Foco:** Lógica de Negócio (500 errors)  
**Arquivos Principais:**
- `AffiliateService.java`
- `SubscriptionCouponService.java`
- `UserSubscriptionService.java`
- `PaymentSettingsService.java`

**Erros a Corrigir:**
- 9 testes em AffiliateControllerDDTTest
- 9 testes em SubscriptionCouponControllerDDTTest
- 10 testes em UserSubscriptionControllerDDTTest
- 2 testes em PaymentSettingsControllerTest

---

### Agente 4: Task 32
**Foco:** Shipping
**Arquivos Principais:**
- `ShippingService.java`
- `ShippingControllerDDTTest.java`

**Erros a Corrigir:**
- ~~4 testes de validação de URL (regex muito restritiva)~~ ✅ TASK 25 CONCLUÍDA
- 6 testes de shipping (providers não configurados)

---

### Agente 5: Tasks 26 e 27
**Foco:** Mock/Stubbing e equals/hashCode  
**Arquivos Principais:**
- Domain models: `Affiliate`, `BlogPost`, `UserAddress`, `EmailCampaign`, `MediaAsset`
- Testes: `ProductInventoryDDTTest`, `ProductServiceCoverageTest`, `ProductServiceDDTTest`

**Erros a Corrigir:**
- 10+ testes com stubbing desatualizado
- 8 testes de equals/hashCode/toString

---

### Agente 6: Task 29
**Foco:** Integração Banco  
**Arquivos Principais:**
- `AffiliateMetricsServiceDDTTest.java`
- `ProductCatalogIntegrationDDTTest.java`
- `OrderControllerIntegrationTest.java`

**Erros a Corrigir:**
- 2 testes de AffiliateMetricsService (dados não persistidos)
- 5 testes de ProductCatalogIntegration (vazamento de estado)
- 1 teste de OrderController (Optional vazio)

---

## 📋 Checklist de Validação

Após cada correção, o agente DEVE:

1. **Rodar teste individualmente:**
   ```bash
   cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test
   ```

2. **Validar resultado:**
   - ✅ Sucesso: Prosseguir para próxima correção
   - ❌ Falha: Investigar causa raiz

3. **Reportar:**
   - Se passar: Continuar
   - Se falhar por bug no código: **RELATAR AO USUÁRIO**
   - Se falhar por erro no teste: Corrigir e validar

4. **Documentar:** Registrar solução no `docs/MEMORIA.md`

---

## 📚 Arquivos de Referência

- **Detalhamento Completo:** `.agents/workflows/auditoria-erros.md`
- **Tasks no task.md:** Tasks 22-32
- **Memória:** `docs/MEMORIA.md`
- **Regras DDT:** `.agents/skills/ddt.md`

---

## ⚠️ Regras Críticas

1. **NUNCA** modifique testes sem autorização - são fonte da verdade
2. **SEMPRE** rode testes individualmente para validar
3. **SEMPRE** reporte bugs no código de produção
4. **MANTENHA** padrão DDT com categorias [CF]/[BC]/[FE]/[FI]/[SI]/[SA]/[SD]
5. **NUNCA** remova testes falhando - corrija ou adicione comentários

---

## 🎯 Meta

**Objetivo:** Atingir 100% dos testes passando (2689/2689)  
**Progresso Atual:** 93.2% (2163/2689)  
**Distância:** 99 testes para corrigir

**Ação Imediata:** Cada agente deve pegar uma task e começar as correções seguindo o fluxo de validação.
