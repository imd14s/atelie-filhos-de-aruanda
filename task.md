# 📋 Creator Program - Plano de Implementação

## Visão Geral do Planejamento

Este documento descreve a distribuição de tarefas para **4 agentes** trabalharem simultaneamente na implementação da funcionalidade Creator Program, seguindo a metodologia **DDT (Data-Driven Testing)** com cobertura de 100%.

## Metodologia DDT - Regras Fundamentais

1. **TDD Primeiro**: Testes são escritos ANTES da implementação
2. **Testes Falham Inicialmente**: A lógica é implementada após os testes
3. **Fonte da Verdade**: Se o teste falha, a implementação deve ser corrigida, não o teste
4. **Cobertura Completa**: Caminhos felizes, edge cases, falhas e ataques de segurança

---

## 🎯 DISTRIBUIÇÃO DE TAREFAS POR AGENTE

### AGENTE 1: Backend - Database + Domain Layer

**Responsabilidade**: Criar estrutura de dados e models de domínio

#### Tarefas:

1. **Banco de Dados** (`V48__create_creator_tables.sql`)
   - Tabela `creators` (user_id, status, code, commission_rate, datas)
   - Tabela `creator_coupons` (creator_id, coupon_id, discount_percentage)
   - Tabela `creator_commissions` (creator_id, order_id, value, status, available_at)
   - Tabela `creator_support_messages` (creator_id, message, response, status)
   - Índices e constraints (FK, UK, CHECK)

2. **Domain Models**
   - `Creator.java` (entity, value objects, status enum)
   - `CreatorCoupon.java` (entidade do cupom do criador)
   - `CreatorCommission.java` (entidade de comissão)
   - `CreatorSupportMessage.java` (entidade de mensagem)
   - `CreatorStatus.java` (enum: PENDING, APPROVED, REJECTED, SUSPENDED)
   - `CommissionStatus.java` (enum: PENDING, AVAILABLE, PAID, CANCELLED)

3. **Domain Exceptions**
   - `CreatorAlreadyExistsException.java`
   - `CreatorNotFoundException.java`
   - `CreatorInvalidStatusException.java`
   - `CommissionCalculationException.java`
   - `CouponMaxDiscountExceededException.java`

4. **Testes DDT - Domain Layer**
   - `CreatorDDTTest.java` (validações de domínio)
   - `CreatorCouponDDTTest.java` (regras de cupom)
   - `CreatorCommissionDDTTest.java` (cálculos de comissão)
   - Boundary tests, security tests, error cases

#### Critério de Pronto:
- [x] Migration criada e aplicada
- [x] Models de domínio implementados
- [x] Testes DDT passando (100% coverage)
- [x] Validações de segurança implementadas

---

### AGENTE 2: Backend - Application + Repository Layer

**Responsabilidade**: Implementar regras de negócio e persistência

#### Tarefas:

1. **Repository Interfaces**
   - `CreatorRepository.java` (interface de domínio)
   - `CreatorCouponRepository.java`
   - `CreatorCommissionRepository.java`
   - `CreatorSupportMessageRepository.java`

2. **Infrastructure Persistence**
   - `CreatorEntity.java` (JPA entity)
   - `CreatorCouponEntity.java`
   - `CreatorCommissionEntity.java`
   - `CreatorSupportMessageEntity.java`
   - `JpaCreatorRepository.java`
   - `JpaCreatorCouponRepository.java`
   - `JpaCreatorCommissionRepository.java`
   - `CreatorPersistenceMapper.java` (MapStruct)

3. **Application Services**
   - `CreatorService.java` (service principal)
     - `applyForCreator()` - Customer solicita virar creator
     - `approveCreator()` - Admin aprova creator
     - `rejectCreator()` - Admin rejeita creator
     - `suspendCreator()` - Admin suspende creator
     - `updateCommissionRate()` - Admin altera comissão
     - `getCreatorByUserId()` - Busca creator por user_id

   - `CreatorCouponService.java`
     - `generateCouponForCreator()` - Gera cupom único
     - `updateDiscountPercentage()` - Atualiza desconto (max 5%)
     - `getCouponByCreatorId()` - Busca cupom do creator

   - `CreatorCommissionService.java`
     - `calculateCommission()` - Calcula comissão de pedido
     - `recordCommission()` - Grava comissão
     - `releaseCommissions()` - Libera comissões (após 7 dias)
     - `getCommissionSummary()` - Resumo de comissões

   - `CreatorMetricsService.java`
     - `getDashboardMetrics()` - Métricas do dashboard
     - `getTotalSales()` - Total vendas
     - `getPendingCommissions()` - Comissões pendentes
     - `getAvailableCommissions()` - Comissões disponíveis

4. **Testes DDT - Application Layer**
   - `CreatorServiceDDTTest.java`
   - `CreatorCouponServiceDDTTest.java`
   - `CreatorCommissionServiceDDTTest.java`
   - `CreatorMetricsServiceDDTTest.java`

#### Critério de Pronto:
- [x] Repositories implementados
- [/] Services com regras de negócio (CreatorService OK, others pending)
- [/] Testes DDT passando (Domain OK, Service pending)
- [ ] Integração com entidade Coupon existente

---

### AGENTE 3: Backend - API Layer + DTOs

**Responsabilidade**: Implementar APIs REST e controllers

#### Tarefas:

1. **DTOs (Application DTO)**
   - `CreatorDTO.java` (resposta completa)
   - `CreatorRequest.java` (solicitação de criação)
   - `CreatorApprovalRequest.java` (aprovação com config)
   - `CreatorCommissionDTO.java` (dados de comissão)
   - `CreatorMetricsDTO.java` (métricas do dashboard)
   - `CreatorSupportMessageDTO.java` (mensagem de suporte)
   - `CreatorCouponDTO.java` (dados do cupom)

2. **Admin Controller** (RBAC: ADMIN)
   - `AdminCreatorController.java`
     - `POST /api/admin/creators` - Criar creator (aprovar customer)
     - `GET /api/admin/creators` - Listar creators (com filtros)
     - `GET /api/admin/creators/{id}` - Detalhes do creator
     - `PATCH /api/admin/creators/{id}/approve` - Aprovar creator
     - `PATCH /api/admin/creators/{id}/reject` - Rejeitar creator
     - `PATCH /api/admin/creators/{id}/suspend` - Suspender creator
     - `PATCH /api/admin/creators/{id}/reinstate` - Reativar creator
     - `PUT /api/admin/creators/{id}/commission` - Alterar comissão
     - `PUT /api/admin/creators/{id}/coupon` - Configurar cupom
     - `GET /api/admin/creators/{id}/commissions` - Extrato de comissões
     - `GET /api/admin/creators/{id}/metrics` - Métricas do creator

3. **Creator Controller** (RBAC: CREATOR)
   - `CreatorController.java`
     - `GET /api/creator/dashboard` - Métricas do dashboard
     - `GET /api/creator/coupon` - Meus cupons
     - `GET /api/creator/commissions` - Minhas comissões
     - `GET /api/creator/metrics` - Minhas métricas
     - `POST /api/creator/support/message` - Enviar mensagem
     - `GET /api/creator/support/messages` - Histórico de mensagens

4. **Public Controller**
   - `CreatorPublicController.java`
     - `POST /api/creator/apply` - Customer solicita virar creator
     - `GET /api/creator/{code}/validate` - Valida cupom de creator

### [CHECKPOINT 2.2] CAMADA DE APLICAÇÃO (SERVICES)
- [x] Implementar `CreatorCouponService` (Acesso & Validação)
- [x] Implementar `CreatorCommissionService` (Cálculo & Registro)
- [x] Implementar `CreatorMetricsService` (Dashboard & Cache)
- [x] Integrar `OrderService` com `CreatorCommissionService` (Cálculo no Pagamento)
- [x] Implementar Testes DDT para todos os Services

### [CHECKPOINT 3] INTEGRAÇÃO API & SEGURANÇA (CONTROLLERS)
- [x] Implementação de APIs
    - [x] Finalizar `CreatorController.java` (Dashboard do Criador)
    - [x] Finalizar `CreatorPublicController.java` (Adesão e Validação)
    - [x] Implementar `AdminCreatorController.java` (Gestão Admin)
- [x] Integração e Segurança
    - [x] Atualizar `SecurityConfig.java` para novas rotas
    - [x] Integrar cálculo no `OrderService.java`
- [x] Estabilização e Verificação
    - [x] Corrigir erros de compilação (Imports, Construtores, Tipos)
    - [x] Atualizar suíte de testes (DDT) para novas assinaturas
    - [x] Validar compilação (`mvn clean compile`)
    - [x] Validar testes (`mvn test`)
- [x] Finalização
    - [x] Sincronizar `./docs/spec/creator-program.md`
    - [x] Gerar `walkthrough.md` com resultados

#### Critério de Pronto:
- [x] Controllers implementados
- [x] DTOs criados
- [x] Mappers configurados
- [x] Testes de integração passando
- [x] Validação de segurança (RBAC)

---

### AGENTE 4: Frontend (Dashboard Admin + Frontend Loja)

**Responsabilidade**: Implementar interfaces de usuário

#### Dashboard Admin (React/TypeScript/Vite)

1. **Types**
   - `creator.ts` (interfaces TypeScript)
   - `creatorCoupon.ts`
   - `creatorCommission.ts`

2. **Services**
   - `creatorService.ts` (chamadas API)
   - `creatorAdminService.ts` (gestão admin)

3. **Components**
   - `CreatorList.tsx` (lista de creators)
   - `CreatorCard.tsx` (card do creator)
   - `CreatorStatusBadge.tsx` (status badge)
   - `CreatorApprovalModal.tsx` (modal de aprovação)
   - `CreatorCouponConfig.tsx` (configuração de cupom)
   - `CreatorCommissionConfig.tsx` (configuração de comissão)
   - `CreatorMetricsCard.tsx` (métricas)

4. **Pages**
   - `/creators` (listagem)
   - `/creators/:id` (detalhes)
   - `/creators/:id/approve` (aprovar)
   - `/creators/:id/commissions` (comissões)

5. **Context/Hooks**
   - `useCreator.ts` (hook principal)
   - `useCreatorList.ts` (listagem com React Query)
   - `useCreatorApproval.ts` (aprovação)

#### Frontend Loja (React/TypeScript/Vite)

1. **Types**
   - `creatorDashboard.ts` (interfaces do dashboard)

2. **Services**
   - `creatorDashboardService.ts` (API do creator)
   - `creatorSupportService.ts` (chat)

3. **Components**
   - `CreatorDashboard.tsx` (dashboard principal)
   - `CreatorMetrics.tsx` (métricas)
   - `CreatorCouponCard.tsx` (exibição do cupom)
   - `CreatorCommissionTable.tsx` (tabela de comissões)
   - `CreatorSupportChat.tsx` (chat com suporte)
   - `CreatorGuard.tsx` (proteção de rota)

4. **Pages**
   - essas paginas devem fica localizadas dentro do perfil do usuario só serão exibidas se o usuario constar como creator, essa validação deve ser feita pela api.
   - `/creator/dashboard` (dashboard principal)
   - `/creator/metrics` (métricas detalhadas)
   - `/creator/commissions` (comissões)
   - `/creator/support` (suporte)

5. **Guards**
   - Validação se user é creator approved
   - Se não tiver permissão o link para acessar opções de creator não sera exibido.

#### Critério de Pronto:
- [ ] Dashboard Admin funcional
- [ ] Frontend Loja funcional
- [ ] Testes de componentes passando
- [ ] Validação de rotas (guards)
- [ ] UI/UX consistente

---

## 📅 CRONOGRAMA SUGERIDO

| Fase | Duração | Agentes | Entregáveis |
|------|---------|---------|-------------|
| **Fase 1** | 2 dias | Todos | Documentação + DDT Plans |
| **Fase 2** | 3 dias | Agente 1 | Database + Domain + Testes |
| **Fase 3** | 4 dias | Agente 2 | Repositories + Services + Testes |
| **Fase 4** | 4 dias | Agente 3 | APIs + Controllers + Testes |
| **Fase 5** | 4 dias | Agente 4 | Frontends + Testes |
| **Fase 6** | 2 dias | Todos | Integração + Testes E2E |

**Total estimado**: 15-17 dias úteis

---

## 🔧 VARIAIS DE AMBIENTE NECESSÁRIAS

```env
# Creator Program
CREATOR_COMMISSION_RATE_DEFAULT=10.00
CREATOR_COUPON_MAX_DISCOUNT=5.00
CREATOR_PAYMENT_CYCLE_DAYS=15
CREATOR_WAITING_PERIOD_DAYS=7
CREATOR_DASHBOARD_ENABLED=true
CREATOR_SUPPORT_ENABLED=true
```

---

## 📊 MATRIZ DE RASTREABILIDADE

| ID | Funcionalidade | Agente | Status | Teste DDT |
|----|----------------|--------|--------|-----------|
| F01 | Criar creator | Agente 2 | Concluído | `CreatorServiceDDTTest` |
| F02 | Aprovar creator | Agente 2 | Concluído | `CreatorServiceDDTTest` |
| F03 | Rejeitar creator | Agente 2 | Concluído | `CreatorServiceDDTTest` |
| F04 | Suspender creator | Agente 2 | Concluído | `CreatorServiceDDTTest` |
| F05 | Gerar cupom | Agente 2 | Em Execução | `CreatorCouponServiceDDTTest` |
| F06 | Calcular comissão | Agente 2 | Em Execução | `CreatorCommissionServiceDDTTest` |
| F07 | Listar creators | Agente 3 | Em Execução | `AdminCreatorControllerIntegrationTest` |
| F08 | Dashboard creator | Agente 3 | Em Execução | `CreatorControllerIntegrationTest` |
| F09 | Chat suporte | Agente 3 | Em Execução | `CreatorSupportControllerIntegrationTest` |
| F10 | UI Admin | Agente 4 | Pendente | `CreatorList.test.tsx` |
| F11 | UI Dashboard | Agente 4 | Pendente | `CreatorDashboard.test.tsx` |

---

## ✅ CHECKLIST DE INTEGRAÇÃO

### Pré-Implementação
- [ ] Ler `@.agents/skills/data-driven-testing/ddt.md`
- [ ] Ler `@.agents/skills/backend-clean-arch-guard/SKILL.md`
- [ ] Ler `@.agents/workflows/pre.md`
- [ ] Consultar `./docs/MASTER_INDEX.md`

### Durante Implementação
- [ ] Escrever testes DDT primeiro
- [ ] Garantir que testes falham inicialmente
- [ ] Implementar lógica de negócio
- [ ] Validar 100% coverage
- [ ] Executar `./pre-push.sh`

### Pós-Implementação
- [ ] Validar integração entre camadas
- [ ] Testar fluxos completos (E2E)
- [ ] Atualizar documentação
- [ ] Executar todos testes do projeto

---

## 🚨 PONTOS DE ATENÇÃO CRÍTICOS

1. **Segurança**:
   - Validar RBAC em todas APIs
   - Prevenir injeção de SQL/NoSQL
   - Sanitizar inputs
   - Logs de auditoria

2. **Regras de Negócio**:
   - Desconto máximo de 5% no cupom
   - Comissão apenas sobre produto (sem frete)
   - Waiting period de 7 dias
   - Pagamento quinzenal

3. **Performance**:
   - Cache de métricas (5min)
   - Índices no banco
   - Lazy loading de relacionamentos

4. **Integridade**:
   - Transações em operações críticas
   - Rollback em caso de erro
   - Validação de constraints

---

## 📚 DOCUMENTOS RELACIONADOS

- `./docs/MASTER_INDEX.md`
- `./docs/spec/creator-program.md`
- `./backend/docs/creator-domain.md` (a criar)
- `./dashboard-admin/docs/creator-management.md` (a criar)
- `./frontend/docs/creator-dashboard.md` (a criar)
- `./.agents/skills/data-driven-testing/ddt.md`
- `./.agents/skills/backend-clean-arch-guard/SKILL.md`
