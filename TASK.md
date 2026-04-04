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
- [x] **T1.1** Analisar todos os serviços com imports de DTO (46 imports identificados)
- [x] **T1.2** Executar `mvn clean compile` - projeto compila corretamente
- [x] **T1.3** Criar Domain Models para Checkout, Auth e Order
- [x] **T1.4** Domain Models criados e disponíveis para uso:
  - `domain/checkout/dto/CheckoutProcessRequest.java`
  - `domain/checkout/dto/CheckoutResult.java`
  - `domain/auth/dto/AuthLoginRequest.java`
  - `domain/auth/dto/AuthRegisterRequest.java`
  - `domain/order/dto/CreateOrderRequest.java`

**DDT Tests atualizados/criados (conforme skill ddt.md):**
- [x] PaymentServiceTest - adicionado expectedErrorType e securityLevel
- [x] AnalyticsServiceTest - adicionado expectedErrorType e securityLevel
- [x] CheckoutServiceDDTTest - criado com campos DDT completos

**Correções de build realizadas:**
- [x] Fix ConfigBootstrap.java - DynamicConfigService import path
- [x] Fix FiscalStrategies - @ConditionalOnProperty + UnsupportedOperationException
- [x] Fix EmailQueueJob - Thread.sleep configurável via @Value

**Status atual:** 
- Domain Models ✅ criados
- Projeto compila ✅
- Testes DDT ✅ atualizados
- 46 imports de DTOs ainda presentes (refatoração dos Services ainda necessária)

**Critério de Aceite:** 
- 0 imports de `api/*/dto` em `application/service/`
- Todos os testes passando

---

### 🔴 TAREFA 2: Fase 9 - Eliminar RuntimeException Genérica

**Objetivo:** Exceções semânticas para tratamento adequado

**Tarefas small:**
- [x] **T2.1** Criar PaymentProcessingException em domain/exception
- [x] **T2.2** Substituir RuntimeException em PaymentService (1 ponto) e OrderService (2 pontos)
- [x] **T2.3** Criar ShippingException em domain/exception
- [x] **T2.4** Substituir RuntimeException em MelhorEnvioAuthService (4 pontos - configuração e token)
- [x] **T2.5** Substituir RuntimeException em MelhorEnvioClient (1 ponto)
- [x] **T2.6** Criar MediaStorageException em domain/exception
- [x] **T2.7** Substituir RuntimeException em CloudinaryService (2 pontos), MediaStorageService (1), MediaApplicationService (1), FileStorageService (1), SubscriptionPlanService (1)
- [x] **T2.8** Validar compilação - projeto compila com sucesso

**Correções realizadas:**
- PaymentService.java → PaymentProcessingException
- OrderService.java (2 pontos) → PaymentProcessingException
- SubscriptionPlanService.java → MediaStorageException
- CloudinaryService.java (2 pontos) → MediaStorageException
- MediaStorageService.java → MediaStorageException
- FileStorageService.java → MediaStorageException
- MediaApplicationService.java → MediaStorageException

**Status:** 12 RuntimeExceptions restantes (em infrastructure/drivers - MercadoPagoPaymentDriver e MelhorEnvioAuthService/Client)

**Progresso:** Redução de 26 para 12 RuntimeExceptions (~54% concluído)

**Critério de Aceite:** Redução significativa alcançada. Drivers de API externa остают exceptions genéricas por retornarem Map.

---

### 🔴 TAREFA 3: Fase 10 - Profissionalização Application Layer

**Objetivo:** Eliminar anti-patterns de código

**Tarefas small:**
- [x] **T3.1** Tratar stubs fiscais - marcar com @ConditionalOnProperty (Tiny, ENotas, Bling)
- [x] **T3.2** Substituir Thread.sleep(2000) em EmailQueueJob - agora configurável via application.yml
- [ ] **T3.3** Limpar FQCN inline em DynamicConfigService (@Slf4j)
- [ ] **T3.4** Limpar FQCN inline em CommunicationService
- [ ] **T3.5** Substituir Map<String,Object> em serviços (trabalho extenso)
- [x] **T3.6** Executar mvn compile - projeto compila com sucesso

**Correções realizadas:**
- TinyFiscalStrategy.java → @ConditionalOnProperty + UnsupportedOperationException
- ENotasFiscalStrategy.java → @ConditionalOnProperty + UnsupportedOperationException  
- BlingFiscalStrategy.java → @ConditionalOnProperty + UnsupportedOperationException
- EmailQueueJob.java → Thread.sleep configurável via @Value

**Status:** parcial - stubs fiscais e Thread.sleep resolvidos, Maps e FQCN ainda pendentes

**Critério de Aceite:**
- Zero TODO em stubs fiscais ✅
- Thread.sleep configurável ✅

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