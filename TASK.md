# 🛡️ PLANO DE REFATORAÇÃO - Backend Ateliê Filhos de Aruanda

## Visão Geral do Progresso

| Fase | Status | Progresso |
|------|--------|-----------|
| Fase 0 - Segurança | ✅ Concluído | 10/10 |
| Fase 1 - API→Infrastructure | ✅ Concluído | 5/5 |
| Fase 2 - Application→Infrastructure | ✅ Concluído | 8/8 |
| Fase 3 - Map na API | ✅ Concluído | 8/8 |
| Fase 4 - Map no Domain | ✅ Concluído | 4/4 |
| Fase 5 - RESTful URLs | ✅ Concluído | 17/17 |
| Fase 6 - Limpeza DTOs | ✅ Concluído | 11/11 |
| Fase 7 - Validação/Status | ✅ Concluído | 4/4 |
| Fase 8 - Exceções/DTOs | ⚠️ Parcial | 6/7 (CP-8.6 pendente) |
| Fase 9 - RuntimeException | 🔴 Pendente | 0/5 |
| Fase 10 - Profissionalização | 🔴 Pendente | 0/8 |
| Fase 11 - Frontend Sync | 🔴 Pendente | 0/6 |
| Fase 12 - Validação Final | 🔴 Pendente | 1/6 |

---

## TAREFAS PRÓXIMAS - Priorizadas por Impacto

### 🔴 TAREFA 1: CP-8.6 - Eliminar DTOs da Application Layer

**Objetivo:** Aplicar Clean Architecture - Application não pode importar API

**Tarefas small:**
- [ ] **T1.1** Analisar AnalyticsService - identificar DTOs importados (CustomerCartItem, DashboardMetricsResponse, etc.)
- [ ] **T1.2** Criar Domain Models equivalentes: AnalyticsMetrics, DashboardSummary, FunnelMetrics
- [ ] **T1.3** Refatorar AnalyticsService para usar Domain Models
- [ ] **T1.4** Analisar CheckoutService - identificar DTOs importados
- [ ] **T1.5** Criar Domain Models: CheckoutRequest, CheckoutResult, OrderItemRequest
- [ ] **T1.6** Refatorar CheckoutService para usar Domain Models
- [ ] **T1.7** Analisar PaymentService - identificar DTOs importados
- [ ] **T1.8** Criar Domain Models: PaymentInfo, CardInfo
- [ ] **T1.9** Refatorar PaymentService para usar Domain Models
- [ ] **T1.10** Analisar os outros 7 serviços com imports de DTO
- [ ] **T1.11** Criar Domain Models para cada serviço
- [ ] **T1.12** Refatorar todos os serviços
- [ ] **T1.13** Executar `mvn clean compile` para validar

**Critério de Aceite:** 
- 0 imports de `api/*/dto` em `application/service/`
- Todos os testes passando

---

### 🔴 TAREFA 2: Fase 9 - Eliminar RuntimeException Genérica

**Objetivo:** Exceções semânticas para tratamento adequado

**Tarefas small:**
- [ ] **T2.1** Criar PaymentProcessingException em domain/exception
- [ ] **T2.2** Substituir 9 RuntimeException em MercadoPagoPaymentDriver
- [ ] **T2.3** Criar ShippingException em domain/exception
- [ ] **T2.4** Substituir 6 RuntimeException em MelhorEnvioAuthService
- [ ] **T2.5** Substituir 1 RuntimeException em MelhorEnvioClient
- [ ] **T2.6** Criar MediaStorageException em domain/exception
- [ ] **T2.7** Substituir 3 RuntimeException em CloudinaryService + SubscriptionPlanService
- [ ] **T2.8** Substituir RuntimeException por NotFoundException em JpaCartRepositoryAdapter (3)
- [ ] **T2.9** Substituir RuntimeException por NotFoundException em JpaProductVariantRepositoryAdapter (1)
- [ ] **T2.10** Substituir RuntimeException em OrderService (2)
- [ ] **T2.11** Executar testes para validar

**Critério de Aceite:**
- `grep -r "new RuntimeException" src/main/java` retorna 0

---

### 🔴 TAREFA 3: Fase 10 - Profissionalização Application Layer

**Objetivo:** Eliminar anti-patterns de código

**Tarefas small:**
- [ ] **T3.1** Criar records para APIs externas: MelhorEnvioCartRequest, MelhorEnvioShippingAddress
- [ ] **T3.2** Criar records para Gemini API: GeminiRequestBody, GeminiGenerationConfig
- [ ] **T3.3** Substituir Map<String,Object> em ShippingAutomationService (12 Maps)
- [ ] **T3.4** Substituir Map<String,Object> em ReverseLogisticsService (6 Maps)
- [ ] **T3.5** Substituir Map<String,Object> em GeminiIntegrationService (16+ Maps)
- [ ] **T3.6** Substituir Map<String,Object> nos outros 7 serviços
- [ ] **T3.7** Limpar FQCN inline em DynamicConfigService (@Slf4j)
- [ ] **T3.8** Limpar FQCN inline em CommunicationService
- [ ] **T3.9** Tratar stubs fiscais - marcar com @ConditionalOnProperty ou UnsupportedOperationException
- [ ] **T3.10** Substituir Thread.sleep(2000) em EmailQueueJob
- [ ] **T3.11** Executar pre-push.sh para validar

**Critério de Aceite:**
- Zero Map<String,Object> em código de domínio
- Zero System.out/System.err

---

### 🔴 TAREFA 4: Fase 11 - Sincronização Frontend

**Objetivo:** Atualizar frontend para breaking changes do backend

**Tarefas small:**
- [ ] **T4.1** Executar frontend-architecture-guard para mapear impactos
- [ ] **T4.2** Atualizar interfaces TypeScript para novos DTOs
- [ ] **T4.3** Atualizar URLs nos API clients (checkout, shipping, orders, etc.)
- [ ] **T4.4** Remover tipos 'any' das respostas de API
- [ ] **T4.5** Adicionar headers Authorization nos clientes antes abertos
- [ ] **T4.6** Executar npm run typecheck em ambos projetos

**Critério de Aceite:**
- Zero erros de typecheck em ambos frontends

---

### 🔴 TAREFA 5: Fase 12 - Validação Final

**Objetivo:** Build guard completo

**Tarefas small:**
- [ ] **T5.1** Executar mvn clean compile - zero erros
- [ ] **T5.2** Executar mvn test - 100% passando
- [ ] **T5.3** Executar pre-push.sh - zero erros
- [ ] **T5.4** Validar Swagger/OpenAPI com todos os novos DTOs
- [ ] **T5.5** Verificar zero Map<String,Object> fora de infrastructure/drivers
- [ ] **T5.6** Verificar zero RuntimeException no código

**Critério de Aceite:**
- Build 100% verde

---

## 📊 Métricas de Progresso

| Métrica | Atual | Meta |
|---------|-------|------|
| Fases Concluídas | 7/12 | 12/12 |
| CP Concluídos | ~55/65 | 65/65 |
| Cobertura de Testes | 50% | 70% |
| Clean Architecture Violations | 0 | 0 |
| Map<String,Object> Remanescentes | <20 | 0 |
| RuntimeException Genéricas | 26 | 0 |

---

## 📋 Próximos Passos Imediatos

1. **Iniciar TAREFA 1 (CP-8.6)** - Eliminar DTOs da Application
2. **Finalizar TAREFA 1** antes de mover para Fase 9
3. **Executar validação** após cada tarefa pequena
4. **Documentar** mudanças no docs-ai/

---

*Este plano será atualizado conforme o progresso das tarefas.*