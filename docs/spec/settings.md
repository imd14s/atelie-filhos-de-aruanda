# ⚙️ Settings & Configuration - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Settings & Configuration** centraliza todas as configurações dinâmicas do sistema: configurações de sistema (chave-valor), provedores de serviço, configurações de IA, analytics settings, feature flags, regras de roteamento, staff notifications, providers configs e endpoints públicos expostos ao frontend.

### Problemas Resolvidos

- Configurações hardcoded no código (dificuldade de alteração)
- Dificuldade em alternar provedores de serviço
- Sem configurações dinâmicas expostas ao frontend
- Falta de controle sobre features (feature flags)
- Múltiplos provedores sem gestão centralizada

### Objetivos

1. CRUD de configurações do sistema (chave-valor)
2. CRUD de provedores e suas configurações
3. Gestão de feature flags (ativa/desativa sem deploy)
4. Configurações de IA (modelo, prompt, parâmetros)
5. Analytics settings (rastreamento, métricas)
6. Regras de roteamento de serviço
7. Staff notifications config
8. Endpoints públicos para configs do frontend

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant D as Dashboard Admin
    participant B as Backend API
    participant DB as Banco de Dados
    participant S as Store Frontend

    Note over D, B: Configurações do Sistema
    D->>B: POST /api/admin/configs
    B->>DB: Salva config (chave, valor, tipo)
    D->>B: GET /api/admin/configs
    B-->>D: Todas as configs

    Note over D, B: Provedores
    D->>B: POST /api/admin/providers
    B->>DB: Cria provedor
    D->>B: GET /api/admin/provider-configs
    B-->>D: Configs dos provedores

    Note over D, B: Feature Flags
    D->>B: POST /api/admin/features
    B->>DB: Salva flag
    D->>B: GET /api/admin/features
    B-->>D: Lista de flags

    Note over D, B: Staff Notifications
    D->>B: PUT /api/admin/staff-notifications/configs
    B->>DB: Salva config de notificação
    D->>B: GET /api/admin/staff-notifications/configs
    B-->>D: Configs do usuário

    Note over B, S: Público
    S->>B: GET /api/config/public/mercado-pago/public-key
    B-->>S: Chave pública MP
    S->>B: GET /api/config/public/analytics
    B-->>S: Configs de analytics
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | SystemConfigService, DynamicConfigService, ProviderConfigService, AiConfigService, FeatureFlagService, StaffNotificationService |
| **dashboard (admin)** | CRUD de configs, provedores, flags, regras |
| **store (frontend)** | Consumo de configs públicas (MP key, analytics) |

## APIs REST

### System Configs (`/api/admin/configs`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/configs` | Listar configurações |
| POST | `/api/admin/configs` | Criar/atualizar configuração |
| DELETE | `/api/admin/configs/{id}` | Remover configuração |

### AI Configs (`/api/configs/ai`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/configs/ai` | Listar configurações de IA |
| POST | `/api/configs/ai` | Salvar configuração de IA |

### Analytics Settings (`/api/settings/analytics`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/settings/analytics` | Ver configurações de analytics |

### Feature Flags (`/api/admin/features`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/features` | Listar feature flags |
| POST | `/api/admin/features` | Criar/atualizar feature flag |

### Providers (`/api/admin/providers`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/providers` | Listar provedores |
| POST | `/api/admin/providers` | Criar provedor |
| PUT | `/api/admin/providers/{id}` | Atualizar provedor |
| PATCH | `/api/admin/providers/{id}` | Atualização parcial |
| DELETE | `/api/admin/providers/{id}` | Remover provedor |

### Provider Configs (`/api/admin/provider-configs`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/provider-configs` | Listar configs de provedores |

### Rules (`/api/admin/rules`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/rules` | Listar regras de roteamento |
| POST | `/api/admin/rules` | Criar regra |
| PUT | `/api/admin/rules/{id}` | Atualizar regra |
| DELETE | `/api/admin/rules/{id}` | Remover regra |

### Staff Notifications (`/api/admin/staff-notifications`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/staff-notifications/configs` | Ver configs do usuário |
| PUT | `/api/admin/staff-notifications/configs` | Atualizar configs do usuário |
| GET | `/api/admin/staff-notifications/users` | Listar usuários staff |

### Public Config Endpoints - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/config/public/mercado-pago/public-key` | Chave pública Mercado Pago |
| GET | `/api/config/public/mercado-pago/installments` | Configuração de parcelas |
| GET | `/api/config/public/analytics` | Configurações de analytics |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `SystemConfigService` | CRUD de configurações do sistema |
| `DynamicConfigService` | Configurações dinâmicas (evict de cache) |
| `ProviderConfigService` | Gestão de provedores e suas configs |
| `AiConfigService` | Configurações de IA |
| `FeatureFlagService` | Feature flags |
| `StaffNotificationService` | Configurações de notificação staff |
| `PublicConfigService` | Endpoints públicos de configuração |

## Regras de Negócio

### 1. System Configs

- Configurações no formato chave-valor
- Tipos suportados: STRING, INTEGER, BOOLEAN, JSON
- Configs são cacheadas e refresh via POST /api/admin/cache/refresh

### 2. Provedores

- Cadastro de provedores de serviço (pagamento, frete, fiscal, email)
- Provider configs contêm dados de conexão (API keys, endpoints)
- Cada provedor é identificado por tipo e nome

### 3. Feature Flags

- Ativação/desativação sem deploy
- Flags consultadas em runtime
- Logs de mudança registrados em audit_logs

### 4. Regras de Roteamento

- Definem qual provedor usar para cada tipo de serviço
- Ordem de precedência configurável
- Avaliadas em runtime para cada operação

### 5. Staff Notifications

- Cada staff configura quais tipos de notificação recebe
- Eventos: NEW_CONTACT_MESSAGE, STOCK_ALERT, ORDER_STATUS_CHANGE

### 6. Configurações Públicas

- Expostas ao frontend sem autenticação
- Cacheadas por 5 minutos
- Incluem: chave pública MP, parcelas, analytics tracking ID

## Request / Response Examples

### GET /api/config/public/mercado-pago/public-key
```json
{
  "publicKey": "APP_USR-xxxx-xxxx-xxxx-xxxx"
}
```

### GET /api/config/public/mercado-pago/installments
```json
{
  "maxInstallments": 12,
  "minInstallmentValue": 10.00,
  "interestRates": {
    "6": 0,
    "12": 2.5
  }
}
```

## Frontend Components

### Dashboard Admin

- **SystemConfigsPage**: CRUD de configurações chave-valor
- **ProvidersPage**: CRUD de provedores
- **ProviderConfigsPage**: Configurações detalhadas por provedor
- **FeatureFlagsPage**: Gestão de feature flags
- **RulesPage**: Gestão de regras de roteamento
- **StaffNotificationConfigPage**: Configuração individual de notificações
- **AiConfigPage**: Configurações de IA
- **ConfigService**: getAll, upsert, delete

### Store (Frontend)

- **MercadoPagoConfig**: Consome configs públicas para inicializar CardPaymentBrick
- **AnalyticsConfig**: Consome configs públicas para inicializar tracking

## Security Considerations

- Todos os endpoints de admin/config exigem role ADMIN
- Endpoints públicos são apenas leitura e não expõem dados sensíveis
- API keys armazenadas com criptografia
- Cache de configs públicas evita carga excessiva no banco

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `DEFAULT_PAYMENT_PROVIDER` | Provedor de pagamento padrão | Sim |
| `DEFAULT_MAX_INSTALLMENTS` | Máximo de parcelas padrão | Não |
| `DEFAULT_MIN_INSTALLMENT` | Valor mínimo parcela | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### ⚙️ Settings & Configuration
- **Arquivo:** `docs/spec/settings.md`
- **Domínio:** Configuration
- **Descrição:** Configurações do sistema, provedores, IA, feature flags, regras de roteamento e endpoints públicos
```
