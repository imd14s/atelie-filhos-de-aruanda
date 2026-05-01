# TASK LIST — Implementação e Correção de Testes Backend

> **Objetivo:** Implementar testes faltantes e corrigir testes incompletos para atingir 100% de cobertura.
> **Referências:** `.agents/workflows/pre.md` | `.agents/skills/ddt.md` | `docs/MAP_SPEC.md`
> **Status Atual:** 52% concluído | 215 DDT tests | 274 test files no total
> **Meta:** 100% testes passando | 0 falhas críticas

---

## 🔄 FLUXO OBRIGATÓRIO POR TASK

Cada agente DEVE seguir este fluxo para CADA task:

1. **CRIAR BRANCH** a partir da `dev`:
   ```bash
   git checkout dev
   git pull
   git checkout -b feature/<task-id>-<nome-task>
   ```

2. **LER** as referências:
   - `.agents/workflows/pre.md` - Padrões de código
   - `.agents/skills/ddt.md` - Metodologia DDT
   - `docs/MAP_SPEC.md` - Especificações

3. **IMPLEMENTAR** a task seguindo a especificação

4. **VALIDAR** individualmente:
   ```bash
   cd backend && mvn test -pl . -Dtest="<ClasseDeTeste>" -Dspring.profiles.active=test
   ```

5. **REPORTAR**:
   - ✅ Sucesso: `100% testes passando`
   - ❌ Falha: Reportar erro específico e causa raiz

6. **MERGE** na `dev` APÓS validação:
   ```bash
   git checkout dev
   git merge feature/<task-id>-<nome-task>
   git push origin dev
   ```

---

## 📊 STATUS ATUAL POR TASK

| Task | Status | % | Prioridade |
|------|--------|---|------------|
| 1 | ✅ CONCLUÍDA | 100% | - |
| 2 | ✅ CONCLUÍDA | 100% | - |
| 3 | ✅ CONCLUÍDA | 100% | - |
| 4 | ✅ CONCLUÍDA | 100% | - |
| 5 | ✅ CONCLUÍDA | 100% | - |
| 6 | 🟡 PARCIAL | 20% | CRÍTICA |
| 7 | 🟡 PARCIAL | 20% | ALTA |
| 8 | 🟡 PARCIAL | 80% | CRÍTICA |
| 9 | ✅ CONCLUÍDA | 100% | CRÍTICA |
| 10 | 🟡 PARCIAL | 83% | ALTA |
| 11 | ❌ NÃO INICIADA | 0% | ALTA |
| 12 | 🟡 PARCIAL | 40% | ALTA |
| 13 | ❌ NÃO INICIADA | 0% | ALTA |
| 14 | 🟡 PARCIAL | 75% | ALTA |
| 15 | 🟡 PARCIAL | 33% | ALTA |
| 16 | 🟡 PARCIAL | 66% | MÉDIA |
| 17 | ✅ CONCLUÍDA | 100% | - |
| 18 | ✅ CONCLUÍDA | 100% | - |
| 19 | [/] EM PROGRESSO | 66% | ALTA |
| 20 | ✅ CONCLUÍDA | 100% | - |
| 21 | ✅ CONCLUÍDA | 100% | - |

---

## 🔥 TASKS PRIORITÁRIAS (IMPLEMENTAR)

### TASK 4.3 — CategoryServiceDDTTest ✅ CONCLUÍDA
**Branch:** `feature/task-4.3-category-service-ddt`
**Arquivo:** `backend/src/test/java/com/atelie/ecommerce/application/service/catalog/category/CategoryServiceDDTTest.java`
**Cenários:**
- [CF] Criar categoria -> categoria salva
- [CF] Atualizar categoria -> categoria atualizada
- [CF] Deletar categoria -> categoria removida
- [FE] Criar categoria com nome duplicado -> 409
- [FE] Deletar categoria com produtos -> 409
- [FE] Categoria inexistente -> 404
- [SI] XSS no nome da categoria -> rejeitado

### TASK 5.3-5.6 — Order Services ✅ CONCLUÍDA
**Branch:** `feature/task-5-order-services-ddt`
**Arquivos:**
- `OrderServiceDDTTest.java`
- `OrderControllerDDTTest.java`
- `ShippingAutomationServiceDDTTest.java`
- `ReverseLogisticsServiceDDTTest.java`

### TASK 6.1 — PaymentServiceDDTTest [FALTA]
**Branch:** `feature/task-6-payment-service-ddt`
**Arquivo:** `backend/src/test/java/com/atelie/ecommerce/application/service/payment/PaymentServiceDDTTest.java`
**Cenários:**
- [CF] Processar pagamento PIX -> pagamento aprovado
- [CF] Processar pagamento cartão -> pagamento aprovado
- [FE] Pagamento com valor inválido -> 400
- [FE] Pagamento com método não suportado -> 400
- [FI] Gateway timeout -> fallback
- [SA] Acessar pagamento de outro -> 403
- [SD] Dados cartão não persistidos em texto puro

### TASK 7.2-7.5 — User Services [FALTA]
**Branch:** `feature/task-7-user-services-ddt`
**Arquivos:**
- `UserServiceDDTTest.java`
- `UserProfileServiceDDTTest.java`
- `UserDeletionServiceDDTTest.java`
- `UserPromotionServiceDDTTest.java`

### TASK 9 — Affiliate Services [NÃO INICIADA]
**Branch:** `feature/task-9-affiliate-services-ddt`
**Arquivos:**
- `AffiliateServiceDDTTest.java`
- `AffiliateCommissionServiceDDTTest.java`
- `AffiliateCouponServiceDDTTest.java`

### TASK 11 — Blog Controllers [NÃO INICIADA]
**Branch:** `feature/task-11-blog-controllers-ddt`
**Arquivos:**
- `AdminBlogControllerDDTTest.java`
- `BlogServiceDDTTest.java`
- `BlogControllerDDTTest.java`

### TASK 13 — Fiscal Services [NÃO INICIADA]
**Branch:** `feature/task-13-fiscal-services-ddt`
**Arquivos:**
- `FiscalIntegrationServiceDDTTest.java`
- `InvoiceServiceDDTTest.java`

### TASK 17 — API Mappers [CONCLUÍDA]
**Branch:** `feature/task-17-api-mappers-ddt`
**Arquivos:**
- `ProductResponseMapperDDTTest.java`
- `ProductRequestMapperDDTTest.java`
- `OrderMapperDDTTest.java`
- `CartMapperDDTTest.java`
- `AffiliateMapperDDTTest.java`
- `BlogMapperDDTTest.java`
- `UserAddressMapperDDTTest.java`
- `AdminMappersDDTTest.java`
- `MarketingMappersDDTTest.java`
- `UserSubscriptionMapperDDTTest.java`

### TASK 18 — Infrastructure Mappers [CONCLUÍDA]
**Branch:** `feature/task-18-infra-mappers-ddt`
**Arquivos:**
- `PersistenceMappersBatch1DDTTest.java`
- `PersistenceMappersBatch2DDTTest.java`
- `PersistenceMappersBatch3DDTTest.java`
- `PersistenceMappersBatch4DDTTest.java`

---

## 🛠️ CORREÇÕES NECESSÁRIAS

### TESTES COM ERROS DE LÓGICA
1. **AffiliateMetricsServiceDDTTest** - Dados não persistidos
2. **ShippingServiceDDTTest** - NullPointerException
3. **ProductServiceCoverUniquenessDDTTest** - Media set não inicializada
4. **ProductSpecificationTest** (13 testes) - Query JPQL com campo inválido
5. **OrderControllerIntegrationTest** - Optional vazio

### TESTES COM ERROS DE CONFIGURAÇÃO
- Lista completa na seção "TESTES FALHANDO" abaixo

---

## 📋 TESTES FALHANDO (CORRIGIR)

### 1. Erros de Configuração Spring Boot
**Solução:** Adicionar `@SpringBootTest(classes=Application.class)`
**Testes:**
- `CouponControllerTest`
- `EmailCampaignControllerIntegrationTest`
- `EmailConfigControllerTest`
- `EmailQueueControllerIntegrationTest`
- `EmailSignatureControllerDDTTest`
- `EmailTemplateControllerTest`
- `MarketingMetricsControllerTest`
- `NewsletterControllerIntegrationTest`
- `ProductFavoriteControllerTest`
- `ProductFavoriteIntegrationTest`
- `ProductQuestionControllerTest`
- `ProductSubscriptionControllerTest`
- `ProductViewHistoryControllerTest`
- `StockMovementDDTTest`
- `MediaStorageIntegrationTest`
- `ProductCatalogIntegrationDDTTest`

### 2. UnnecessaryStubbingException
**Solução:** Usar `@MockitoSettings(strictness = Strictness.LENIENT)`
**Testes:**
- `AuthServiceDDTTest` (múltiplos cenários)
- `AuthServiceCoverageTest`
- `ProductQuestionServiceTest`
- [x] Estabilizar testes de Blog e Mídia
    - [x] Corrigir conflitos de FK em AdminBlogControllerDDTTest (uso de Product real)
    - [x] Adicionar validação de existência de post em BlogController
    - [x] Implementar proteção contra path traversal em MediaApplicationService
    - [x] Corrigir segurança (401 vs 403) em MediaController e SecurityConfig
- [x] Corrigir mapeamento de URLs em AnalyticsSettingsControllerDDTTest
- [x] Padronizar erros de validação para 400 Bad Request
[/] Resolver falhas de compilação por instabilidade do Lombok (Remediação manual iniciada)
- [ ] `OrderMapperDDTTest` - Erro de escala BigDecimal
- [ ] `AdminDashboardServiceDDTTest` - UnnecessaryStubbing
- [ ] `PaymentServiceDDTTest` - Divergência de valores
- [ ] `S3StorageServiceDDTTest` - Erro de conexão Localstack/Minio
- [ ] `CategoryIntegrationTest` - Falhas 500 e NPE

---

## 📝 REGRAS OBRIGATÓRIAS

1. **NUNCA** modifique código de produção sem autorização
2. **NUNCA** modifique testes existentes sem autorização — são fonte da verdade
3. **SEMPRE** c branch a partir da `dev`
4. **SEMPRE** valide individualmente antes de mergar
5. **SEMPRE** merge na `dev` após validação
6. **TODO** código em inglês, camelCase, nomes descritivos
7. **TODO** comentário de função explica o que faz, espera e retorna
8. **DDT** matrizes com `expectedErrorType` e `securityLevel`
9. **CATEGORIAS:** [CF] Caminho Feliz, [BC] Boundary, [FE] Falha Domínio, [FI] Falha Infra, [SI] Segurança Injeção, [SA] Segurança Acesso, [SD] Segurança Dados

---

## 🎯 ORDEM DE EXECUÇÃO

1. **Fase 1 (CRÍTICA):** Tasks 4, 5, 6, 8, 9 — Services sem teste
2. **Fase 2 (ALTA):** Tasks 7, 10, 11, 12, 13, 14, 17, 19 — Services e Mappers
3. **Fase 3 (MÉDIA):** Tasks 16, 18, 20 — Auxiliares e Infrastructure

---

## 📊 MODELO DE RELATÓRIO

```markdown
## Relatório de Execução

### Task: <Nome da Task>
**Branch:** `feature/<task-id>-<nome>`

**Status:** ✅ APROVADO | ❌ REPROVADO

**Resultado:**
- Total: X testes
- Sucesso: Y
- Falhas: Z
- Tempo: Ws

**Problemas Encontrados:**
- [Se houver] Descrever erro
- [Se bug] Descrever onde ocorre

**Ações Tomadas:**
- [x] Implementado X
- [x] Corrigido Y
- [x] Validado Z

**Próximo Passo:**
- Descrever próxima ação
```

---

## ⚠️ IMPORTANTE
- A branch `dev` deve SEMPRE estar estável
- Tasks são independentes — cada agente pega uma task
- Validação individual é obrigatória antes do merge
- Relatar imediatamente bugs no código de produção
- Documentar tudo no `docs/MEMORIA.md`
