# 📋 Planejamento: Implementação de Funcionalidades Pendentes

## Visão Geral
Implementar funcionalidades ausentes no backend e frontend para garantir 100% de cobertura de testes E2E, seguindo o padrão Data-Driven Testing (DDT).

---

## 🔴 Funcionalidades Críticas Pendentes

### 1. Staff Notifications - API Endpoints
**Status:** ❌ 4 testes falhando (timeouts)
**Testes Afetados:**
- SNC01: Enable ORDER_PLACED notification
- SNC02: Disable NEW_BLOG_COMMENT notification
- SNC03: Toggle ORDER_CANCELLED notification
- SNC04: Save notification configurations

**Ações Necessárias:**
1. ✅ Criar DTOs para notificações (CreateNotificationConfigDTO, UpdateNotificationConfigDTO)
2. ✅ Implementar Controller: `StaffNotificationController`
3. ✅ Implementar Service: `StaffNotificationService`
4. ✅ Implementar Repository: `StaffNotificationRepository`
5. ✅ Criar Entity: `StaffNotification`
6. ✅ Implementar testes unitários DDT
7. ✅ Implementar testes de integração

**Arquivos Backend:**
```
backend/src/main/java/com/atelie/ecommerce/entity/StaffNotification.java
backend/src/main/java/com/atelie/ecommerce/repository/StaffNotificationRepository.java
backend/src/main/java/com/atelie/ecommerce/service/StaffNotificationService.java
backend/src/main/java/com/atelie/ecommerce/controller/StaffNotificationController.java
backend/src/main/java/com/atelie/ecommerce/dto/StaffNotificationDTO.java
```

**Arquivos Frontend:**
```
dashboard-admin/src/services/StaffNotificationService.ts
dashboard-admin/src/types/staff-notification.ts
dashboard-admin/src/pages/staff-notifications/StaffNotificationPage.tsx
```

---

### 2. Security - XSS & SQL Injection Protection
**Status:** ❌ 3 testes falhando
**Testes Afetados:**
- SNSEC01: XSS injection in user search
- SNSEC02: SQL injection in user search
- SNSEC03: Non-admin trying to access page
- FRSEC03: HTML injection in search field

**Ações Necessárias:**
1. ✅ Implementar sanitização de inputs no backend
2. ✅ Criar utilitário de sanitização: `InputSanitizer`
3. ✅ Implementar validadores de XSS/SQL Injection
4. ✅ Adicionar filtros de segurança no Spring Security
5. ✅ Implementar testes de segurança DDT

**Arquivos Backend:**
```
backend/src/main/java/com/atelie/ecommerce/security/InputSanitizer.java
backend/src/main/java/com/atelie/ecommerce/security/SecurityValidator.java
backend/src/main/resources/application-security.properties
```

**Arquivos Frontend:**
```
dashboard-admin/src/utils/sanitize.ts
dashboard-admin/src/hooks/useSecurity.ts
```

---

### 3. Favorites Ranking - Campaign Creation
**Status:** ❌ 1 teste falhando (redirect)
**Testes Afetados:**
- FR06: Create campaign from favorite product

**Ações Necessárias:**
1. ✅ Implementar endpoint de criação de campanha
2. ✅ Criar integração Favorites → Email Marketing
3. ✅ Implementar redirect correto
4. ✅ Criar testes DDT para campanha

**Arquivos Backend:**
```
backend/src/main/java/com/atelie/ecommerce/entity/FavoriteCampaign.java
backend/src/main/java/com/atelie/ecommerce/service/FavoriteCampaignService.java
backend/src/main/java/com/atelie/ecommerce/controller/FavoriteCampaignController.java
```

---

## 📊 Cronograma de Implementação

### Fase 1: Security First (Prioridade Máxima)
**Duração:** 2 dias
- [ ] Implementar `InputSanitizer`
- [ ] Adicionar validadores de XSS/SQL
- [ ] Criar testes de segurança DDT
- [ ] Validar com testes SNSEC01-SNSEC03

### Fase 2: Staff Notifications
**Duração:** 3 dias
- [ ] Modelagem do banco de dados
- [ ] Implementar Entity/Repository
- [ ] Implementar Service/Controller
- [ ] Criar testes DDT (SNC01-SNC04)
- [ ] Implementar frontend

### Fase 3: Favorites Campaign
**Duração:** 1 dia
- [ ] Implementar endpoint de campanha
- [ ] Criar integração Favorites
- [ ] Corrigir redirect
- [ ] Validar teste FR06

---

## 🧪 Estratégia de Testes DDT

### Para Cada Funcionalidade:

1. **Análise de Fronteiras e Ameaças:**
   - Identificar limites de valores
   - Mapear vetores de ataque (XSS, SQL, Injection)
   - Definir casos de erro catastrófico

2. **Matriz DDT:**
```typescript
interface NotificationScenario {
  scenarioId: string;
  description: string;
  notificationType: 'ORDER_PLACED' | 'NEW_BLOG_COMMENT' | 'ORDER_CANCELLED';
  enabled: boolean;
  expectedResult: 'success' | 'validation_error' | 'security_error';
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}
```

3. **Cobertura Exigida:**
   - ✅ Caminho feliz (100%)
   - ✅ Validações de domínio (100%)
   - ✅ Segurança (100%)
   - ✅ Tratamento de erros (100%)
   - ✅ Resiliência (95%)

---

## 📝 Checklist de Implementação

### Backend
- [ ] Entities criadas e mapeadas
- [ ] Repositories com métodos customizados
- [ ] Services com regras de negócio
- [ ] Controllers com validação de entrada
- [ ] DTOs de request/response
- [ ] Testes unitários (JUnit + Mockito)
- [ ] Testes de integração
- [ ] Testes de segurança

### Frontend
- [ ] Types/Interfaces definidas
- [ ] Services com axios/fetch
- [ ] Hooks customizados
- [ ] Componentes UI
- [ ] Testes E2E (Playwright)
- [ ] Validações de formulário
- [ ] Tratamento de erros

### Documentação
- [ ] MAP_SPEC.md atualizado
- [ ] README das funcionalidades
- [ ] Exemplos de uso
- [ ] Casos de teste documentados

---

## 🎯 Critérios de Aceite

### Para cada funcionalidade:
1. ✅ 100% dos testes DDT passando
2. ✅ Nenhum erro de segurança (XSS, SQL Injection)
3. ✅ Validações de RBAC funcionando
4. ✅ Tratamento de erros adequado
5. ✅ Logs de auditoria implementados
6. ✅ Documentação atualizada

### Métricas de Qualidade:
- **Cobertura de Código:** ≥ 95%
- **Testes de Segurança:** 100% aprovados
- **Tempo de Resposta:** < 200ms (p95)
- **Erros em Produção:** 0

---

## 🚀 Próximos Passos Imediatos

1. **Hoje:** Implementar `InputSanitizer` e testes de segurança
2. **Amanhã:** Criar modelagem de Staff Notifications
3. **Dia 3:** Implementar Service/Controller de Notifications
4. **Dia 4:** Frontend de Notifications + testes
5. **Dia 5:** Favorites Campaign + validação final

---

## 📚 Referências

- **DDT Guide:** `.agents/skills/data-driven-testing/ddt.md`
- **MAP_SPEC:** `docs/MAP_SPEC.md`
- **Security:** `docs/SECURITY.md`
- **Backend:** `backend/src/main/java/com/atelie/ecommerce/`
- **Frontend:** `dashboard-admin/src/`

---

## ⚠️ Riscos e Mitigações

| Risco | Impacto | Mitigação |
|-------|---------|-----------|
| Vazamento de dados em testes | Alto | Usar dados fictícios |
| Quebra de funcionalidades existentes | Médio | Testes de regressão |
| Performance degradada | Baixo | Testes de carga |
| Segurança insuficiente | Crítico | Revisão de código + pentest |

---

**Status do Planejamento:** ✅ Aprovado para implementação
**Data Início:** Imediato
**Previsão Conclusão:** 5 dias úteis
