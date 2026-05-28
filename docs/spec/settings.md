# ⚙️ Settings & Configuration - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Settings & Configuration** é responsável pela gestão de configurações globais do sistema, incluindo configurações de pagamento, provedores de serviço, configurações de IA e configurações públicas (expostas ao frontend).

### Problemas Resolvidos

- Configurações hardcoded no código
- Dificuldade em alterar provedores
- Sem configurações dinâmicas para o frontend
- Falta de controle sobre features

### Objetivos

1. Configurações de pagamento (parcelamento, provedores)
2. Provedores de serviço (shipping, fiscal, email)
3. Configurações de IA
4. Configurações públicas para frontend
5. Feature flags

## APIs REST

### Payment Settings (`/api/settings/payment`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/settings/payment/providers` | Listar provedores |
| POST | `/api/settings/payment/providers` | Adicionar provedor |
| PUT | `/api/settings/payment/providers/{id}` | Atualizar provedor |
| DELETE | `/api/settings/payment/providers/{id}` | Remover provedor |
| GET | `/api/settings/payment/installments` | Configuração de parcelas |
| PUT | `/api/settings/payment/installments` | Atualizar parcelas |

### Analytics Settings (`/api/settings/analytics`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/settings/analytics` | Ver configurações |
| PUT | `/api/settings/analytics` | Atualizar configurações |

### Public Config (`/api/configs/public`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/configs/public` | Configurações públicas |

### AI Config (`/api/configs/ai`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/configs/ai` | Listar IAs |
| POST | `/api/configs/ai` | Criar IA |
| PUT | `/api/configs/ai/{id}` | Atualizar IA |
| DELETE | `/api/configs/ai/{id}` | Remover IA |

### Service Providers (`/api/admin/providers`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/providers` | Listar provedores |
| POST | `/api/admin/providers` | Criar provedor |
| PUT | `/api/admin/providers/{id}` | Atualizar provedor |
| DELETE | `/api/admin/providers/{id}` | Remover provedor |

### Provider Config (`/api/admin/provider-configs`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/provider-configs` | Listar configs |
| POST | `/api/admin/provider-configs` | Criar config |
| PUT | `/api/admin/provider-configs/{id}` | Atualizar config |

### Feature Flags (`/api/admin/feature-flags`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/feature-flags` | Listar flags |
| PUT | `/api/admin/feature-flags/{name}` | Ativar/desativar |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `PaymentSettingsService` | Configurações de pagamento |
| `ServiceProviderConfigService` | Gestão de provedores |
| `PublicConfigService` | Configurações públicas |
| `AiConfigService` | Configurações de IA |
| `SystemConfigService` | Configurações do sistema |
| `DynamicConfigService` | Configurações dinâmicas |
| `FeatureFlagService` | Feature flags |

## Regras de Negócio

### 1. Payment Providers

| Provider | Descrição |
|----------|-----------|
| MercadoPago | Pagamentos (pix, cartão) |
| Stripe | Futuro: pagamentos alternativos |

### 2. Parcelas

- Quantidade máxima configurável
- Taxa de juros configurável por parcela
- Parcela mínima configurável

### 3. Feature Flags

- Ativação sem deploy
- Suporta percentage rollout (futuro)
- Logs de mudança de flag

### 4. Configurações Públicas

- Expostas ao frontend (sem autenticação)
- Inclui: promoções ativas, banners, configs de checkout
- Cacheadas por 5 minutos

## Request/Response Examples

### GET /api/configs/public
```json
{
  "storeName": "Ateliê Filhos de Aruanda",
  "storeLogo": "https://cdn.example.com/logo.png",
  "currency": "BRL",
  "minInstallmentValue": 10.00,
  "maxInstallments": 12,
  "supportEmail": "contato@atelie.com"
}
```

### PUT /api/settings/payment/installments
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

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `DEFAULT_PAYMENT_PROVIDER` | Provedor padrão | Sim |
| `DEFAULT_MAX_INSTALLMENTS` | Máximo de parcelas | Não |
| `DEFAULT_MIN_INSTALLMENT` | Valor mínimo parcela | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Listar configurações públicas
- [CF] Atualizar parcelas
- [CF] Ativar feature flag
- [CF] Adicionar provedor

### Cenários de Falha
- [FE] Configuração inválida
- [SA] Usuário não-admin tenta acessar

---

## Bloco para MASTER_INDEX.md

```markdown
### ⚙️ Settings & Configuration
- **Arquivo:** `docs/spec/settings.md`
- **Domínio:** Configuration
- **Descrição:** Configurações de pagamento, provedores, IA, feature flags
```
