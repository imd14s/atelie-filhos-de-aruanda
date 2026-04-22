# 🛡️ Auditoria Integral - Backend

## 📋 Checklist de Correção

### 🏗️ Fase 1: Build & Infrastructure
- [/] Corrigir ruleset do `pmd.xml` (Referência `naming.xml`)
- [/] Restaurar imports básicos (`java.util.List`, `Optional`) em arquivos críticos:
    - [ ] `SystemConfigGateway.java`
    - [ ] `CreateOrderRequest.java`
    - [ ] `SubscriptionRequest.java`
- [/] Resolver erros de anotações Lombok/Spring não encontradas (`@Data`, `@Service`, etc.)

### 🔄 Fase 2: Limpeza de Duplicidade
- [ ] Remover métodos conflitantes em Repositórios:
    - [ ] `JpaUserAddressRepository.java`
    - [ ] `JpaProductRepository.java`
    - [ ] `JpaProductVariantRepository.java`
- [ ] Remover métodos duplicados em `JpaBlogRepository.java`

### 🌐 Fase 3: Resolução de Ambiguidade
- [ ] Unificar DTO `CartSyncRequest` e corrigir colisão no `CartController.java`
- [ ] Corrigir referência ambígua em `AdminConfigController.java`

### 🧱 Fase 4: Mappers & Domínio
- [ ] Corrigir `AffiliatePersistenceMapper.java` (Sincronizar campos do `Affiliate` e `AffiliateCoupon`)
- [ ] Validar getters/setters em entidades e modelos de domínio do módulo `affiliate`

---
**Objetivo:** Build status `SUCCESS` com 0 erros de compilação e 0 violações críticas.
