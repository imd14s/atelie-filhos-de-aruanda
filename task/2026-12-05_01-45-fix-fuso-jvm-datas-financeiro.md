# Fix — Datas do Financeiro voltam um dia quando a JVM sobe em UTC

**Data de Criação:** 2026-12-05 01:45
**Agente:** OpenCode

## Objetivo

Eliminar a dependência do fuso horário da JVM na leitura das datas sem horário do módulo Financeiro, para que a esteira de integração (que executa em UTC) volte a ficar verde sem mascarar um defeito de produção.

## Sintoma na CI

Três testes de `FinanceControllerIntegrationTest` falhavam apenas na CI:

| Teste | Assertiva | Esperado | Recebido |
|-------|-----------|----------|----------|
| `summary_ShouldCombineSiteAndManualSales` | `$.today.grossValue` | 300.0 | 200.0 |
| `summary_ShouldRespectPeriodWindows` | `$.periodTotals.grossValueManual` (7d) | 20.0 | 10.0 |
| `summary_WhenFilteringByOrigin_ShouldRecortarTodosOsIndicadores` | `$.today.grossValue` | 100.0 | 0.0 |

Em todos os casos o lançamento manual feito "hoje" desaparecia dos recortes de hoje e de 7 dias, embora continuasse aparecendo no recorte de 30 dias.

## Reprodução local

```powershell
cd backend
mvn test "-Dtest=FinanceControllerIntegrationTest" "-DargLine=-Duser.timezone=UTC"
```

- Sem `-Duser.timezone=UTC` (JVM em `America/Sao_Paulo`): 23/23 passam.
- Com `-Duser.timezone=UTC` (mesmo cenário da CI): exatamente as 3 falhas acima.

Diagnóstico instrumentado temporariamente em `FinanceSummaryService`:

```
today=2026-12-05 rangeStart=2026-11-22
sales=[Trinta dias:2026-11-24, Sete dias:2026-11-28, Hoje:2026-12-04]
defaultZone=America/Sao_Paulo
```

As vendas foram gravadas em 25/11, 29/11 e 05/12, mas foram lidas como 24/11, 28/11 e 04/12 — um dia antes. O fuso padrão já era `America/Sao_Paulo` no momento da leitura, provando que a camada de persistência capturou o fuso de inicialização da JVM (UTC) antes da troca.

## Causa raiz

`EcommerceApplication.initializeTimeZone()` era anotado com `@PostConstruct`. A camada de persistência (H2/Hibernate) inicializa e captura o fuso padrão durante o bootstrap do contexto, antes da execução do `@PostConstruct`. Nas colunas `DATE` sem fuso (`sale_date`, `expense_date`, `next_delivery`), a conversão intermediária com o fuso capturado (UTC) subtrai um dia ao ler.

Em produção e no ambiente local o processo sobe com `TZ=America/Sao_Paulo` (docker-compose), então o defeito não aparecia. Na CI a JVM sobe em UTC.

## Arquivos alterados

| Arquivo | Alteração |
|---------|-----------|
| `backend/src/main/java/com/atelie/ecommerce/EcommerceApplication.java` | Fuso padrão da JVM fixado em bloco estático (executa no carregamento da classe), com comentário explicando o motivo; removido o `@PostConstruct`. |
| `docs/spec/finance.md` | Seção "Fuso horário da persistência" documentando a regra. |
| `docs/MEMORIA.md` | Registro do bug, causa raiz, correção e lição aprendida. |

Nenhum teste foi alterado.

## Especificação técnica

1. Manter `TimeZone.setDefault(TimeZone.getTimeZone("America/Sao_Paulo"))` no carregamento de `EcommerceApplication`, antes de qualquer bean.
2. Garantir que a aplicação não dependa de `TZ` do host para calcular os recortes de hoje/mês/período.
3. A suíte é validada com a JVM em UTC (mesmo cenário dos runners da CI), provando que a aplicação se comporta igual em qualquer fuso de inicialização.

## Critérios de aceitação

- [ ] `mvn test -Dtest=FinanceControllerIntegrationTest -DargLine=-Duser.timezone=UTC` → 23/23.
- [ ] Suíte backend completa com `-DargLine=-Duser.timezone=UTC` sem regressões.
- [ ] `mvn checkstyle:check pmd:check` sem erros.
- [ ] `docs/spec/finance.md` e `docs/MEMORIA.md` atualizados.
- [ ] Nenhum teste existente modificado.

## Validação

- Antes da correção: 3 falhas com `-Duser.timezone=UTC`.
- Depois da correção: `FinanceControllerIntegrationTest` 23/23 com `-Duser.timezone=UTC`.
- Suíte backend completa com `-DargLine=-Duser.timezone=UTC` (mesmo cenário da CI): **4514 testes, 0 falhas, 2 ignorados**, em 12 min.
- `mvn checkstyle:check pmd:check -q`: sem erros.
- Reports: `backend/target/surefire-reports`.
