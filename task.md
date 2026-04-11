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

### AGENTE 4: Frontend Foundations & API Shared Logic

**Responsabilidade**: Estabelecer a base técnica robusta para ambos os projetos (Admin e Loja), garantindo tipos e serviços sincronizados.

#### Tarefas:

1. **Shared Types & Interfaces**
   - [ ] Criar `/types/creator.ts` (interfaces sincronizadas com DTOs do Backend)
   - [ ] Criar `/types/creatorCoupon.ts` e `/types/creatorCommission.ts`
   - [ ] Criar `/types/creatorMetrics.ts` (Dashboard Data)

2. **API Services (Standardized)**
   - [ ] Implementar `creatorAdminService.ts` (operações exclusivas de Admin)
   - [ ] Implementar `creatorService.ts` (operações do Criador & Públicas)
   - [ ] Garantir interceptores de erro e feedbacks globais (Loading/Error)

3. **Core Hooks & UI Logic**
   - [ ] Criar `useCreatorAuth.ts` (Hook para gerir o estado de criador do user)
   - [ ] Criar `CreatorGuard.tsx` (Componente de proteção de rota e visibilidade)
   - [ ] Implementar utilitários de formatação de moeda e datas para o programa.

#### Critério de Pronto:
- [ ] Tipagem 100% rigorosa (sem `any`)
- [ ] Services cobrindo 100% dos endpoints
- [ ] Hooks fundamentais testados unitariamente

---

### AGENTE 5: Dashboard Admin - Gestão & Configuração

**Responsabilidade**: Implementar a interface administrativa de larga escala usando Tailwind CSS.

#### Tarefas:

1. **Admin Components (Tailwind)**
- [x] `CreatorList.tsx` (listagem com filtros avançados)
- [x] `CreatorApprovalModal.tsx` (fluxo de aprovação com config de taxa)
- [x] `CreatorMetricsCard.tsx` (visão geral administrativa)

2. **Páginas & Rotas**
- [x] `/creators` (Dashboard de gestão de criadores)
- [x] `/creators/:id` (Perfil detalhado e histórico de comissões)
- [x] **Configurações do Programa**: Criar página dedicada para definir taxas padrão, limites de cupons e regras globais.

3. **Validação UI/UX (@.agents/skills/ui-ux.md)**
- [x] Implementar Skeletons para carregamento de listas.
- [x] Feedbacks visuais de sucesso ao aprovar/rejeitar.
- [x] Implementar DDT tests para componentes.

4. **Tipos e Serviços**
- [x] Criar `/types/creator.ts` e tipos relacionados.
- [x] Implementar `creatorAdminService.ts` (operações exclusivas de Admin).
- [x] Implementar `creatorService.ts` (operações do Criador & Públicas).

#### Critério de Pronto:
- [x] Página de gestão administrativa funcional.
- [x] Todos os componentes seguindo o Design System.
- [x] Layout Mobile-First garantido.
- [x] DDT tests implementados para componentes principais.

---

### AGENTE 6: Frontend Loja - Hub do Criador (Perfil)

**Responsabilidade**: Integrar as ferramentas do criador no perfil do cliente, com foco em retenção e clareza.

#### Tarefas:

1. **Integração no Perfil (User Profile)**
   - [ ] Adicionar seção "Central do Criador" no menu lateral do perfil.
   - [ ] **Visibilidade**: Exibir apenas se o usuário tiver `role === 'CREATOR'`.

2. **Creator Hub Components**
   - [ ] `CreatorDashboard.tsx` (Visão geral de ganhos e vendas)
   - [ ] `MyCoupons.tsx` (Gestão e compartilhamento do cupom único)
   - [ ] `CommissionStatement.tsx` (Tabela detalhada de comissões/lançamentos)

3. **UX & Estilização (Vanilla CSS / Modules)**
   - [ ] Garantir harmonia com o tema visual da loja.
   - [ ] Implementar Toasts de feedback em ações (Ex: copiar código do cupom).

#### Critério de Pronto:
- [ ] Dashboad do criador acessível via perfil do usuário.
- [ ] Dados sincronizados em tempo real com a API.
- [ ] 0 problemas de responsividade em mobile.

---

### AGENTE 7: UI/UX Engineering & DDT Verification

**Responsabilidade**: Validar a qualidade visual, acessibilidade e cobertura de testes de todo o frontend.

#### Tarefas:

1. **Testes DDT de Componentes (100% Coverage)**
   - [ ] Implementar suítes `.test.tsx` (Vitest + RTL)
   - [ ] Mockar cenários de erro, lista vazia e loading em todos os componentes.

2. **Auditoria de UI/UX (Polimento Final)**
   - [ ] Validar feedbacks de estado (Skill UI-UX item 4)
   - [ ] Garantir acessibilidade (Aria-labels, navegação por teclado).
   - [ ] Otimizar performance (Lazy loading de tabelas pesadas).

3. **Validação de Fluxo E2E (Simulação UI)**
   - [ ] Validar o fluxo: Aplicação -> Aprovação Admin -> Notificação -> Acesso ao Hub.

#### Critério de Pronto:
- [ ] 100% de testes passando (`npm test`).
- [ ] Zero erros de tipagem (`npm run typecheck`).
- [ ] Auditoria visual aprovada (Mobile-First rigoroso).

---

## 📅 CRONOGRAMA SUGERIDO

| Fase | Duração | Agentes | Entregáveis |
|------|---------|---------|-------------|
| **Fase 1** | 2 dias | Todos | Documentação + DDT Plans |
| **Fase 2** | 3 dias | Agente 1 | Database + Domain + Testes |
| **Fase 3** | 4 dias | Agente 2 | Repositories + Services + Testes |
| **Fase 4** | 4 dias | Agente 3 | APIs + Controllers + Testes |
| **Fase 5** | 6 dias | Agentes 4, 5, 6, 7 | Infra, Admin, Loja e UX |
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
| F10 | UI Admin | Agente 5 | Pendente | `AdminCreator.test.tsx` |
| F11 | UI Dashboard (Loja)| Agente 6 | Pendente | `CreatorHub.test.tsx` |
| F12 | UX & Qualidade UI | Agente 7 | Pendente | `UIUXAudit` |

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
