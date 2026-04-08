# 🏗️ TASK.md - Reestruturação e Qualidade do Backend

## 📊 Status Atual (Sprint 12)

| Métrica | Valor | Meta |
|---------|-------|------|
| **Erros de Compilação** | 0 (Estável) | 0 |
| **Avisos do Mapper** | 12+ (Crítico) | 0 |
| **Cobertura de Linha** | 42.1% (Em progresso) | 90% |
| **Cobertura de Branch** | 16.2% (Em progresso) | 85% |

---

## 📋 DIVISÃO DE TAREFAS POR AGENTE (FOCO BACKEND)

### 📂 AGENTE 1: Persistência e Mapeamento (MapStruct & Lombok)

**Objetivo:** Eliminar 100% dos avisos de compilação e garantir integridade de dados entre camadas.

1. **Correção de Mappers:**
   - [ ] `UserPersistenceMapper`: Mapear ou ignorar explicitamente `verificationCodeAttempts` e `verificationCodeLockedUntil`.
   - [ ] `ProductPersistenceMapper`: Mapear explicitamente `discountPercentage`, `marketplaces`, `lastNotifiedPrice`.
   - [ ] `ProductPersistenceMapper`: Corrigir mapeamento de `media` (Entity -> Domain) para evitar avisos de propriedades não mapeadas.
2. **Correção de Lombok:**
   - [ ] Adicionar `@Builder.Default` em listas inicializadas nas entidades:
     - `SubscriptionPlanEntity`
     - `SubscriptionEntity`
     - `ProductVariantEntity`
3. **Validação:** Rodar `mvn clean compile` e garantir **ZERO WARNINGS** relacionados a mappers.

---

### 📂 AGENTE 2: Qualidade e Cobertura (DDT - Data Driven Testing)

**Objetivo:** Elevar a cobertura de testes para os domínios core, seguindo a `MAP_SPEC.md`.

1. **Domínio Marketing (Cobertura Crítica):**
- [x] Implementar `EmailCampaignDDTTest` cobrindo cenários de agendamento e destinatários.
- [x] Implementar `AbandonedCartDDTTest` validando gatilhos de recuperação.
2. **Domínio Assinaturas (Subscription):**
- [x] Implementar ciclo de vida completo em `SubscriptionLifecycleDDTTest`.
3. **Verificação de Cobertura:**
- [ ] Rodar `mvn jacoco:report` e validar se a cobertura de linha do backend subiu para **pelo menos 60%**.

---

### 📂 AGENTE 3: Regras de Negócio de Catálogo (Integridade)

**Objetivo:** Garantir que o `ProductService` respeite rigorosamente as regras da `spec/backend/product-service.md`.

1. **Unicidade de Capa:**
   - [x] Garantir no `ProductService` que apenas uma imagem tenha `isCover=true` por variante.
   - [x] Criar teste DDT específico para esta regra de integridade (`ProductServiceCoverUniquenessDDTTest`).
2. **Cálculo de Desconto:**
   - [x] Implementar a lógica de cálculo automático do `discountPercentage` com base no `price` e `originalPrice`.
3. **Mídia e Cloudinary:**
   - [x] Validar se o fluxo pós-transação de upload para o Cloudinary está persistindo as URLs corretamente no banco.

---

### 📂 AGENTE 4: Hardening de Pagamentos e Segurança

**Objetivo:** Resolver débitos técnicos de infraestrutura e segurança na camada de pagamento.

1. **Integração Mercado Pago:**
   - [ ] Adicionar `deviceId` (X-Idempotency-Key / Fingerprint) no `MercadoPagoPaymentDriver` para evitar erros 500/duplicated payments.
   - [ ] Resolver avisos de métodos depreciados no `PaymentService` (transição para `spring-boot-starter-web` RestClient se aplicável).
2. **Arquitetura Protegida:**
   - [ ] Rodar `CleanArchitectureTest` (ArchUnit) e garantir que não há vazamentos da camada de `infrastructure` para a `api`.

---

## ✅ CHECKPOINT GLOBAL

1. [ ] `mvn clean compile` -> 0 Avisos
2. [ ] `mvn test` -> 100% Pass
3. [ ] `mvn jacoco:report` -> Cobertura > 60%
4. [ ] `./pre-push.sh` -> Sucesso Total

---

*Última atualização: 2026-04-08*
*Prioridade: ALTA (Dívida Técnica e Cobertura)*

## ✅ Resumo da Sprint 12 - Agente 2 (Qualidade e Cobertura)

### Testes DDT Implementados

1. **SubscriptionLifecycleDDTTest** (18 testes)
   - Criação de assinatura (T01-T08)
   - Cancelamento (T09-T11)
   - Listagem (T12-T13)
   - Validações de segurança (T14-T18)

2. **AbandonedCartDDTTest** (30 testes)
   - Obter configuração (T01-T06)
   - Atualizar configuração (T07-T12)
   - Validação de gatilhos (T13-T18)
   - Validações de segurança (T19-T24)
   - Edge cases (T25-T30)

### Métricas de Cobertura Atualizadas

- Total de testes DDT: 1246 → 1308 (+62 testes)
- Cobertura de Linha: 40.4% → 42.1% (+1.7%)
- Cobertura de Branch: 14.9% → 16.2% (+1.3%)

*Prioridade: ALTA (Dívida Técnica e Cobertura)*
