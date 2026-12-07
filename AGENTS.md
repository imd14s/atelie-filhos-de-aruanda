# Agent Instructions — Ateliê Filhos de Aruanda

## Instruções Essenciais (Leitura Obrigatória)

Antes de QUALQUER alteração, leia silenciosamente nesta ordem:

1. **`./docs/MEMORIA.md`** — Memória persistente do projeto. Contém bugs documentados, decisões arquiteturais e lições aprendidas. **Nunca repita erros já documentados.**
2. **`./docs/MASTER_INDEX.md`** — Índice central com mapas de contexto de todas as áreas (Backend, Store, Dashboard, Schema).
3. **`./docs/spec/[dominio].md`** — Especificação da funcionalidade que você vai alterar (localize via MASTER_INDEX).
4. **`./task/`** — Tasks existentes e seu status atual.

## Comunicação

- Responda sempre em **português (pt-BR)**
- Descreva funcionalidades em **linguagem de usuário/negócio**, não em nomes técnicos
- Exceção: na criação de tasks, que devem conter detalhes técnicos

## Padrões de Código

| Regra | Descrição |
|-------|-----------|
| Idioma | Código em **inglês** |
| Nomenclatura | **camelCase** para variáveis e funções |
| Tamanho mínimo | Nomes com **no mínimo 4 caracteres** |
| Exceções | `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin` |
| Nomes descritivos | Nunca use nomes de uma letra |
| Documentação | **Comente cada função** (o que faz, parâmetros, retorno) |

## Hierarquia de Fontes de Verdade

```
banco de dados
  → tests backend (API)
    → backend (API)
      → tests projetos frontend
        → projeto frontend
```

## Fluxo de Trabalho

### Planejamento
1. Leia `./docs/MEMORIA.md` para evitar erros conhecidos
2. Leia `./docs/MASTER_INDEX.md` para localizar a área de atuação
3. Leia a spec correspondente em `./docs/spec/`
4. Identifique arquivos afetados e riscos

### Execução (Single-Agent — fluxo padrão)
1. **Operações curtas**: trabalhe direto na branch `dev` (nunca na `main`)
2. **Operações grandes ou complexas**: crie uma branch própria (worktree) a partir da `dev`
3. Faça commits atômicos e pequenos
4. Rode `npm run typecheck` e `npm run lint` após cada mudança
5. Rode testes impactados

### Validação Final
- Rode `pre-push.sh` **somente quando o usuário solicitar** e **antes de subir para a branch `main` remota** — nunca por iniciativa própria
- No dia a dia, valide com compilação/typecheck, lint e testes impactados
- Se houver erros, corrija autonomamente até compilar perfeitamente

## Regras Estritas

| # | Regra |
|---|-------|
| 1 | **Nunca** modifique a branch `main` diretamente. Operações curtas vão direto na `dev`; grandes ou complexas usam branch própria (worktree) |
| 2 | **Nunca** modifique testes sem autorização |
| 3 | **Nunca** modifique o backend sem autorização |
| 4 | **Nunca** modifique arquivos de config (eslint, checkstyle, pmd, pre-push) |
| 5 | Frontend: **tolerância zero** para `any` ou `@ts-ignore` |
| 6 | Backend: respeite **Clean Architecture** (domain/application/api/infrastructure) |

## Skills Disponíveis

Carregue a skill adequada antes de implementar:

| Skill | Quando usar |
|-------|-------------|
| `tdd-ddt` | Testes TDD e Data-Driven Testing |
| `ui-ux-engineering` | Componentes visuais, layouts, UI/UX |
| `backend-clean-arch-guard` | Endpoints, serviços, entidades no backend |
| `frontend-architecture-guard` | Novos módulos ou reestruturação no frontend |
| `api-security-enforcer` | Endpoints, autenticação, dados sensíveis |
| `seo-optimization` | Meta tags, JSON-LD, performance web |
| `lgpd-compliance-ecommerce` | Dados pessoais, LGPD, cookies |
| `pipeline-guardian` | CI/CD, pipelines |
| `make-docs` | Documentação técnica |
| `api-melhor-envio` | Integração Melhor Envio (frete, etiquetas) |

## Memória do Projeto

O arquivo `./docs/MEMORIA.md` é o registro permanente de conhecimento.

### Quando consultar
- **Início de toda sessão/task** — leia completo
- **Ao encontrar erro não óbvio** — busque sintomas similares

### O que registrar
- **Bugs e correções:** causa raiz, solução, arquivos, validação
- **Decisões arquiteturais:** alternativas consideradas, motivo da decisão
- **Lições aprendidas:** padrões que deram certo/errado
- **Workarounds:** gambiarras necessárias, flags de ambiente

## Testes Frontend

| Camada | Tecnologia | Onde | Foco |
|--------|------------|------|------|
| Unit | Jest + Testing Library | `src/**/*.test.tsx` | Componente isolado |
| Integration | MSW (futuro) | `src/**/*.integration.test.tsx` | Contrato API |
| E2E | Playwright | `tests-e2e/*.spec.ts` | Segurança, RBAC, fluxo completo |

## Especificações

Todas as specs ficam em `./docs/spec/`. O MASTER_INDEX.md mapeia cada domínio ao arquivo correspondente.
