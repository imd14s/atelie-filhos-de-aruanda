# 🛡️ Auditoria e Plano de Saneamento de Nomenclatura (Checkstyle) - FASE 2

## 📊 Relatório da Auditoria (Status Remanescente)

- **Total de Violações Restantes:** ~94 erros (Redução de 68% após a Fase 1).
- **Distribuição dos Erros:**
  - `application/dto`: ~25 erros (Contratos de API).
  - `application/validator`: 0 erros ✅ (Regras de validação corrigidas).
  - `infrastructure/service/media`: 0 erros ✅ (LocalStorageService corrigido).
  - `infrastructure/persistence`: ~80 erros (Módulos: Marketing, Subscription, Blog, Review).
  - `infrastructure/security`: 0 erros ✅ (Filtros e guards corrigidos).

## ⚠️ Protocolo de Compatibilidade (Revisão)

> [!IMPORTANT]
> A renomeação de campos curtos (`id`, `url`, `cep`) exige cuidado redobrado para não quebrar integrações.

- **DTOs:** Usar `@JsonProperty("id")` ao renomear campos em DTOs de resposta/requisição.
- **Validadores:** Ajustar as mensagens de erro se elas referenciarem o nome do parâmetro.
- **Entidades:** Manter `@Column(name = "id")` se a coluna no banco não puder ser alterada.

---

## 📋 Lista de Tarefas (Workstreams Remanescentes)

### 🧱 Workstream 1: Núcleo de Dados e Persistência (Agente A) ✅ PARCIALMENTE CONCLUÍDO
*Foco: Módulos secundários de persistência*
- `[ ]` **Marketing:** Corrigir entidades e repositories de Newsletter, EmailCampaign e EmailTemplate (`id`).
- `[ ]` **Subscription:** Corrigir entidades de Planos e Assinaturas de Usuários (`id`).
- `[ ]` **Blog & Review:** Corrigir entidades de Post, Comment e Review (`id`).
- `[ ]` **Geral:** Limpar resíduos em `infrastructure/persistence/product` e `infrastructure/persistence/order`.

### 📦 Workstream 2: Contratos e DTOs de Aplicação (Agente B) 🕒 PENDENTE
*Foco: DTOs em application.dto*
- `[ ]` **Configuração & Admin:** Corrigir `AiConfigRequest`, `AiConfigResponse`, `StaffUserResponse`, `ServiceProviderResponse` (`id`).
- `[ ]` **Marketing DTOs:** Corrigir `EmailTemplateRequest`, `EmailCampaignRequest` (`id`).
- `[ ]` **Settings & User:** Corrigir `PaymentProviderResponse`, `UserProfileResponse` (`id`).

### 🔌 Workstream 3: Orquestração e Infraestrutura (Agente C) ✅ CONCLUÍDO
*Foco: Serviços de Infra e Validadores*
- `[x]` **Media Storage:** Corrigir `LocalStorageService` (parâmetros `id`, `url`).
- `[x]` **Segurança:** Corrigir filtros e guards em `infrastructure/security` e `infrastructure/config/security` (`env`, `key`).
- `[x]` **Validadores Customizados:** Corrigir todos os validadores em `application/validator` (`cep`, `cpf`, `cnpj`, `url`).

---

## 🔄 Próximos Passos Recomendados

1.  **Prioridade 1:** Iniciar o Workstream 2 (DTOs) pois afeta a documentação do Swagger e o Frontend.
2.  **Prioridade 2:** Corrigir as Entidades remanescentes (Workstream 1).

---
**Build Status:** ~94 erros de nomenclatura detectados. Objetivo: 0 erros mantendo 100% de estabilidade.
