# Logs de Erros do Sistema (Backend) — Tabela com Data/Hora no Dashboard

**Data de Criação:** 2026-11-27 18:00
**Agente:** OpenCode (Claude)
**Status:** Aguardando aprovação

## Objetivo da Task

Permitir que o administrador acompanhe **todos os erros de sistema** ocorridos no backend (ex.: login indisponível, gateway de pagamento fora do ar, timeout, exceção não tratada, falha de e-mail, falha de frete) em uma **tabela com data/hora**, separando-os dos **erros de validação/negócio** (4xx causados por input do usuário). A infraestrutura de auditoria (`audit_logs` + `AuditController` + `AuditLogPage`) já existe; a task adiciona a categoria `ERROR`/`WARN` e a captura automática de exceções inesperadas.

## Escopo

- **Backend**: adicionar `ERROR`/`WARN` ao `AuditAction`, criar `@RestControllerAdvice` global para persistir exceções inesperadas (5xx) como `ERROR`, envolver integrações (Melhor Envio, Mercado Pago, e-mail) em try/catch para registrar `ERROR` com contexto, sem logar 4xx como erro de sistema.
- **Dashboard**: adicionar opção `ERROR`/`WARN` no filtro de ação da página de Auditoria (e/ou aba dedicada "Erros do Sistema"), exibindo data/hora, severidade, endpoint, mensagem, usuário e stacktrace resumido.

## Arquivos a serem modificados/criados

### Backend

| Arquivo | Ação | Finalidade |
|---|---|---|
| `backend/src/main/java/com/atelie/ecommerce/domain/audit/model/AuditAction.java` | Modificar | Adicionar `ERROR`, `WARN` (e opcionalmente `INFO`) |
| `backend/src/main/java/com/atelie/ecommerce/api/GlobalExceptionHandler.java` | Criar | `@RestControllerAdvice` que mapeia exceções e persiste `ERROR` para 5xx |
| `backend/src/main/java/com/atelie/ecommerce/application/service/audit/ErrorLogService.java` | Criar | Serviço dedicado para registrar erros de sistema (wrapper de `AuditService`) |
| `backend/src/main/java/com/atelie/ecommerce/application/service/payment/MercadoPagoPaymentDriver.java` (e similares) | Modificar | Envolver chamadas externas em try/catch e registrar `ERROR` |
| `backend/src/main/java/com/atelie/ecommerce/infrastructure/shipping/melhorenvio/...` | Modificar | Registrar `ERROR` em falhas de cotação/etiqueta |
| `backend/src/main/java/com/atelie/ecommerce/application/service/marketing/EmailService.java` | Modificar | Registrar `ERROR` em falhas de envio |
| `backend/src/test/java/.../GlobalExceptionHandlerTest.java` | Criar | Testes DDT: 4xx não gera ERROR; 5xx gera ERROR |

### Dashboard

| Arquivo | Ação | Finalidade |
|---|---|---|
| `dashboard/src/types/audit.ts` | Modificar | Incluir `ERROR`/`WARN` no tipo de ação |
| `dashboard/src/pages/settings/AuditLogPage.tsx` | Modificar | Adicionar opções `ERROR`/`WARN` no select de ação + filtro "Somente erros" |
| `dashboard/src/services/AuditService.ts` | (já existe) | Consumir endpoint com `action=ERROR` |
| `dashboard/tests-e2e/settings-pages.spec.ts` | Modificar | Cenários de filtro por `ERROR` |

## Especificação Técnica Passo a Passo

### 1. Backend — Enum `AuditAction`

```java
public enum AuditAction {
    CREATE, UPDATE, DELETE, LOGIN, LOGOUT,
    ERROR, WARN, INFO
}
```

### 2. Backend — `ErrorLogService`

Criar serviço que encapsula o registro de erros, evitando duplicação e garantindo segurança:

```java
@Service
@RequiredArgsConstructor
public class ErrorLogService {
    private final AuditService auditService;

    public void logSystemError(Exception ex, HttpServletRequest request, UserPrincipal principal) {
        try {
            String endpoint = request.getMethod() + " " + request.getRequestURI();
            String message = ex.getMessage();
            String stack = truncate(stackTraceToString(ex), 4000);
            String details = endpoint + " | " + message + "\n" + stack;
            auditService.log(AuditAction.ERROR, AuditResource.SYSTEM, null, details, principal);
        } catch (Exception ignored) {
            // Nunca mascarar a resposta original
        }
    }

    public void logSystemWarn(String message, HttpServletRequest request, UserPrincipal principal) { ... }
}
```

- `AuditResource.SYSTEM` deve existir (adicionar ao enum `AuditResource` se necessário).
- Truncar stacktrace para não estourar a coluna `details`.

### 3. Backend — `GlobalExceptionHandler`

```java
@RestControllerAdvice
@RequiredArgsConstructor
public class GlobalExceptionHandler {
    private final ErrorLogService errorLogService;

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex, HttpServletRequest req) {
        // Erro do usuário: NÃO registrar como ERROR
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Dados inválidos");
    }

    @ExceptionHandler(BusinessException.class) // exceções de negócio (cupom expirado, estoque, etc.)
    @ResponseStatus(HttpStatus.BAD_REQUEST) // ou 409/422 conforme o caso
    public ProblemDetail handleBusiness(BusinessException ex, HttpServletRequest req) {
        // Erro do usuário/negócio: NÃO registrar como ERROR (opcional WARN)
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest req, Authentication auth) {
        UserPrincipal principal = (auth != null && auth.getPrincipal() instanceof UserPrincipal) ? ... : null;
        errorLogService.logSystemError(ex, req, principal);
        return ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno do sistema");
    }
}
```

**Regra de classificação:**
- 4xx (validação, negócio) → **não** gera `ERROR`.
- 5xx / exceção não mapeada → gera `ERROR`.

### 4. Backend — Integrações

Envolver chamadas externas (Melhor Envio, Mercado Pago, e-mail) em try/catch e registrar `ERROR` com contexto (endpoint, código HTTP, mensagem), sem dados sensíveis (tokens, CPF, cartão):

```java
try {
    // chamada ao gateway
} catch (Exception ex) {
    errorLogService.logSystemError(ex, request, principal);
    throw new ServiceUnavailableException("Serviço de pagamento indisponível", ex);
}
```

### 5. Dashboard — Filtro e exibição

- Adicionar no `<select name="action">` da `AuditLogPage`:
  ```tsx
  <option value="ERROR">Erro do Sistema</option>
  <option value="WARN">Aviso</option>
  ```
- (Opcional) adicionar aba "Erros do Sistema" que pré-filtra `action=ERROR` e exibe coluna de stacktrace resumido.
- Atualizar `dashboard/src/types/audit.ts` para incluir `'ERROR' | 'WARN'` no tipo de ação.

### 6. Testes

**Backend (DDT):**
- `GlobalExceptionHandlerTest`: validação 4xx → sem `AuditLog` ERROR; exceção genérica → 1 `AuditLog` ERROR persistido; integração com falha → 1 `AuditLog` ERROR.

**Dashboard (E2E):**
- Cenário: filtrar por `ERROR` retorna apenas registros de erro; tabela exibe data/hora.

## Critérios de Aceitação

1. Erros de validação (4xx) **não** aparecem como `ERROR` na tabela.
2. Exceções inesperadas (5xx) aparecem como `ERROR` com data/hora, endpoint, mensagem e stacktrace resumido.
3. Falhas de integração (Melhor Envio, Mercado Pago, e-mail) aparecem como `ERROR`.
4. Dashboard permite filtrar por `ERROR`/`WARN` e exibe a tabela com data/hora.
5. Dados sensíveis não são persistidos nos detalhes.
6. Retenção de 90 dias aplicada aos erros (reuso do cleanup existente).

## Árvore de Dependência

```
AuditAction (enum) ← ErrorLogService ← GlobalExceptionHandler
                              ↑
                      Integrações (Melhor Envio, Mercado Pago, Email)
                              ↓
                    AuditController (/api/admin/audit-logs)
                              ↓
                    Dashboard AuditLogPage (filtro ERROR/WARN)
```

## Observações

- Reusa a tabela `audit_logs` e o cleanup de 90 dias já existentes — sem nova migration.
- Não altera o comportamento de respostas HTTP existentes além de centralizar o tratamento de exceções.
- Aprovação necessária antes da implementação.