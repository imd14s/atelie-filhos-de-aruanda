# 🚀 Início Rápido - Correção de Erros

## Visão Geral

**Objetivo:** Corrigir 99 testes falhando (93.2% → 100%)  
**Data:** 2026-04-30

## Onde Começar

1. **Leia o sumário:** `.agents/workflows/SUMARIO-ERROS.md`
2. **Escolha uma task:** Tasks 22-32 no `task.md`
3. **Leia o detalhamento:** `.agents/workflows/auditoria-erros.md`

## Fluxo de Trabalho

### Para Cada Correção

```bash
# 1. Rodar teste individualmente
cd backend && mvn test -pl . -Dtest="<NomeDaClasseDeTeste>" -Dspring.profiles.active=test

# 2. Validar resultado
# - Sucesso: ✅ Próximo teste
# - Falha: Investigar causa

# 3. Se necessário, rodar todos os testes
cd backend && mvn test -pl . -Dspring.profiles.active=test
```

### Quando Reportar

✅ **NÃO reporta, continue:**
- Erro de asserção no teste
- Mock mal configurado
- Dados de teste incompletos

❌ **REPORTA ao usuário:**
- Bug no código de produção (NPE, 500 error)
- Falta de implementação
- Decisão de negócio necessária
- Configuração quebrada

## Tasks por Prioridade

### 🔴 Prioridade MÁXIMA

**Task 22:** Mapeamento e Campos Nulos (4 testes)  
**Task 23:** Autenticação (12 testes)  
**Task 24:** Lógica de Negócio - 500 Errors (25+ testes)  
**Task 28:** NullPointerException (7 testes)

### 🟡 Prioridade ALTA

**Task 25:** Validação de URL (4 testes)  
**Task 26:** Mock/Stubbing (10+ testes)  
**Task 29:** Integração Banco (8 testes)  
**Task 31:** Validação Senha (1 teste)  
**Task 32:** Shipping/Frete (6 testes)

### 🟢 Prioridade MÉDIA/BAIXA

**Task 27:** equals/hashCode (8 testes)  
**Task 30:** Newsletter Msg (1 teste)

## Exemplo de Correção

### Cenário: AdminStaffNotificationControllerTest falhando

**Passo 1:** Identificar erro
```
JSON path "$[0].name" expected:<Test User> but was:<null>
```

**Passo 2:** Ler teste para entender contexto
```bash
# Abrir arquivo do teste
code backend/src/test/java/.../AdminStaffNotificationControllerTest.java:217
```

**Passo 3:** Identificar mapper responsável
```java
// Verificar qual mapper está sendo usado
AdminUserMapper ou StaffResponseMapper
```

**Passo 4:** Corrigir mapper
```java
// Adicionar mapeamento do campo name
target.setName(source.getName());
```

**Passo 5:** Validar correção
```bash
cd backend && mvn test -pl . -Dtest="AdminStaffNotificationControllerTest" -Dspring.profiles.active=test
```

**Passo 6:** Documentar
```markdown
## 2026-04-30 - Correção AdminStaffNotificationControllerTest
**Problema:** name field null
**Causa:** Mapper não mapeando campo
**Solução:** Adicionado mapeamento no AdminUserMapper
**Arquivos:** AdminUserMapper.java
```

## Ferramentas Úteis

### Comandos Maven
```bash
# Teste único
mvn test -Dtest="ClassName"

# Pacote de testes
mvn test -Dtest="ClassName#method*"

# Com profile
mvn test -pl . -Dspring.profiles.active=test
```

### Debug
```bash
# Ver logs detalhados
mvn test -X

# Ver apenas falhas
mvn test | grep "FAILURE\|ERROR"
```

## Regras de Ouro

1. ✅ **NUNCA** modifique testes sem autorização
2. ✅ **SEMPRE** valide com comando específico
3. ✅ **MANTENHA** padrão DDT
4. ✅ **DOCUMENTE** no MEMORIA.md
5. ✅ **REPORTA** bugs de produção

## Próximos Passos

1. Escolha uma task do SUMARIO-ERROS.md
2. Leia o detalhamento em auditoria-erros.md
3. Comece as correções
4. Valide cada correção
5. Documente soluções

**Boa sorte! 🚀**
