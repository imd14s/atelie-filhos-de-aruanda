# Creator Program - Frontend Documentation

## Visão Geral

Esta documentação descreve a implementação das camadas de frontend para o **Creator Program** no projeto Ateliê Filhos de Aruanda.

## Estrutura de Arquivos Criados

### Types (`/frontend/src/types/`)

- **`creator.ts`** - Types e interfaces do Creator
  - `Creator` - Dados completos do creator
  - `CreatorStatus` - Status do creator (PENDING, APPROVED, REJECTED, SUSPENDED)
  - `CreatorRequest` - Solicitação para se tornar creator
  - `CreatorApprovalRequest` - Configuração de aprovação do admin
  - `CreatorCommissionConfigRequest` - Configuração de comissão
  - `CreatorCouponConfigRequest` - Configuração de cupom
  - `CreatorSupportMessageRequest` - Mensagem de suporte

- **`creatorCoupon.ts`** - Types do cupom do creator
  - `CreatorCoupon` - Dados do cupom
  - `CreatorCouponUpdateRequest` - Atualização de desconto

- **`creatorCommission.ts`** - Types de comissão
  - `CreatorCommission` - Dados de comissão
  - `CommissionStatus` - Status da comissão (PENDING, AVAILABLE, PAID, CANCELLED)
  - `CreatorCommissionSummary` - Resumo para listagem

- **`creatorMetrics.ts`** - Types de métricas
  - `CreatorMetrics` - Métricas do dashboard
  - `MetricsCard` - Resumo para cards

### Services (`/frontend/src/services/`)

- **`creatorService.ts`** - Service principal do Creator
  - `creatorService` - Operações do dashboard do creator
    - `getProfile()` - Perfil do creator
    - `getMetrics()` - Métricas do dashboard
    - `getCommissions()` - Lista de comissões
    - `getCoupon()` - Cupom ativo
    - `sendSupportMessage()` - Envio de mensagem
  - `creatorPublicService` - Operações públicas
    - `applyForCreator()` - Solicitar virar creator
    - `validateCoupon()` - Validar cupom

### Hooks (`/frontend/src/hooks/`)

- **`useCreatorAuth.ts`** - Hooks de autenticação e estado
  - `useCreatorAuth()` - Gerencia estado do creator
  - `useIsCreator()` - Verifica se usuário tem role CREATOR
  - `useCreatorDashboardAccess()` - Verifica acesso ao dashboard

### Components (`/frontend/src/components/`)

- **`CreatorGuard.tsx`** - Componentes de proteção de rota
  - `CreatorGuard` - Protege componentes para creators
  - `ApprovedCreatorGuard` - Exige creator aprovado

### Utils (`/frontend/src/utils/`)

- **`creatorFormatters.ts`** - Utilitários de formatação
  - `formatCurrency()` - Formata BRL
  - `formatDate()` - Formata data
  - `formatDateTime()` - Formata data e hora
  - `formatPercentage()` - Formata porcentagem
  - `calculateCommission()` - Calcula comissão
  - `formatNumber()` - Formata número

## Padrões de Implementação

### 1. Tipagem Rigorosa

- Sem uso de `any`
- Interfaces sincronizadas com DTOs do backend
- Nomes em inglês (padrão do projeto)

### 2. Services Padronizados

```typescript
// Padrão de nomenclatura
export const creatorService = {
  methodName: async (params): Promise<Type> => {
    try {
      const response = await api.get('/endpoint', { headers: TENANT_HEADER });
      return response.data;
    } catch (error) {
      console.error('[serviceName] Erro:', error);
      throw error;
    }
  },
};
```

### 3. Hooks com Callbacks

- `loading` - Estado de carregamento
- `error` - Tratamento de erros
- `data` - Dados da entidade
- `refresh` - Função para recarregar dados

### 4. Feedback de Estado (UI-UX)

Seguindo a skill `ui-ux.md`:
- Loading states
- Error messages
- Empty states
- Success feedback

## Endpoints da API

### Dashboard do Creator (`/api/creator`)

| Método | Endpoint | Descrição | Auth |
|--------|----------|-----------|------|
| GET | `/profile` | Perfil do creator | CREATOR |
| GET | `/metrics` | Métricas do dashboard | CREATOR |
| GET | `/commissions` | Extrato de comissões | CREATOR |
| GET | `/coupon` | Cupom ativo | CREATOR |
| POST | `/support/message` | Enviar mensagem | CREATOR |

### Admin Creator (`/api/admin/creators`)

| Método | Endpoint | Descrição | Auth |
|--------|----------|-----------|------|
| GET | `/` | Listar creators (paginado) | ADMIN |
| GET | `/{id}` | Detalhes do creator | ADMIN |
| POST | `/{id}/approve` | Aprovar creator | ADMIN |
| POST | `/{id}/reject` | Rejeitar creator | ADMIN |
| POST | `/{id}/suspend` | Suspender creator | ADMIN |
| POST | `/{id}/reinstate` | Reativar creator | ADMIN |
| PATCH | `/{id}/commission` | Atualizar comissão | ADMIN |
| PATCH | `/{id}/coupon` | Atualizar cupom | ADMIN |
| GET | `/{id}/commissions` | Comissões do creator | ADMIN |
| GET | `/{id}/metrics` | Métricas do creator | ADMIN |

### Público (`/api/creator`)

| Método | Endpoint | Descrição | Auth |
|--------|----------|-----------|------|
| POST | `/apply` | Solicitar virar creator | USER |
| GET | `/{code}/validate` | Validar cupom | PUBLIC |

## Exemplo de Uso

### No Dashboard do Creator

```typescript
import { useCreatorAuth } from '../hooks/useCreatorAuth';
import { creatorService } from '../services/creatorService';
import { formatCurrency } from '../utils/creatorFormatters';

const CreatorDashboard = () => {
  const { creator, metrics, loading, error } = useCreatorAuth();

  if (loading) return <div>Carregando...</div>;
  if (error) return <div>Erro: {error}</div>;

  return (
    <div>
      <h1>Olá, {creator?.name}</h1>
      <p>Total de Vendas: {formatCurrency(metrics?.totalSales || 0)}</p>
      <p>Comissões Disponíveis: {formatCurrency(metrics?.availableCommissions || 0)}</p>
    </div>
  );
};
```

### Protegendo Rota

```typescript
import { CreatorGuard, ApprovedCreatorGuard } from '../components/CreatorGuard';

// Apenas creators podem ver
<CreatorGuard>
  <CreatorMenu />
</CreatorGuard>

// Apenas creators aprovados
<ApprovedCreatorGuard fallback={<div>Aprovação necessária</div>}>
  <CreatorDashboard />
</ApprovedCreatorGuard>
```

## Próximos Passos (Agentes 5, 6, 7)

### Agente 5 - Dashboard Admin
- Implementar `CreatorList.tsx`
- Criar `CreatorApprovalModal.tsx`
- Página `/creators` e `/creators/:id`

### Agente 6 - Frontend Loja
- Adicionar seção no perfil do usuário
- Implementar `CreatorDashboard.tsx`
- Criar `MyCoupons.tsx`
- Implementar `CommissionStatement.tsx`

### Agente 7 - UI/UX & Testes
- Testes DDT de componentes
- Auditoria de UI/UX
- Validação de fluxo E2E

## Referências

- Backend DTOs: `/backend/src/main/java/com/atelie/ecommerce/application/dto/creator/`
- Especificação: `/docs/spec/affiliate-program.md`
- Task Master: `/task.md`
- UI-UX Skill: `/.agents/skills/ui-ux.md`
