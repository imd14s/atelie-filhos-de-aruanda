---
description: 
---

# Padrão de Código
- Sempre que for se comunicar com usuario fale pt-br de maneira abistrata e tecnica, explicando oque esta acontecendo, oque sera modificado e workflow que sera realizado.
- Todo codigo devem ser escritos em inglês
- Usando o padrão camelCase para renomear variáveis e funções.
- Nomes devem ter no mínimo 4 caracteres (exceções: sku, url, cep, api, cpf, cnpj, gtin).
- Nunca deve usar apenas uma letra para renomear, sempre um use nomes descritivos.
- Sempre comentar cada função explicando o que ela faz oque ela espera e oque ele retorna.

# workflow de imprementação e correções.
- sempre crie um worktree (em um diretório externo, ex: ../nome-da-task) e uma branch simultaneamente a partir da branch dev.
- As branchs e worktrees criados devem conter o nome da task ou nome descritivo da ação.
- O agente deve sempre mudar para o diretório do worktree isolado (cd ../nome-da-task) antes de ler, modificar ou trabalhar no código.
- as branchs só podem ser mergiadas com a branch dev quando autorizado pelo usuário (o agente Tech Lead pode revisar, mas a aprovação do merge é sua).
- nunca modifique ou trabalhe na branch main ou mergie outra branch com ela sem autorização do usuário.
- sempre trabalhamos na branch dev e ramificações dela isoladas em worktrees.
- Para Validar as Task você deve executar os testes individualmente da task dentro do seu respectivo worktree. Após todos os Testes das Task passarem, você irá rodar o script referente ao projeto, ex: ./scripts/backend.sh para o projeto backend, para garantir que as mudanças não quebraram outra parte do código.
- Ao final do merge com a branch dev, o worktree utilizado pelo agente deve ser removido (git worktree remove ../nome-da-task) e a branch criada para implementar a task deve ser deletada.

# workflow de contexto 
 - sempre Leia ./docs/MASTER_INDEX.md
 - Antes de imprementar uma funcionalidade leia ./agents/skills/ddt.md.
 - Sempre que for criar um novo elemento nos projetos Frontend Loja e Dashboard Admin leia .agents/skills/ui-ux.md.
 - mantenha atualizado as docs referente.

# debugs
- ao se deparar com erro, leia ./docs/MEMORIA.md.
- sempre que se depara com um erro, bugs, informações que for inportante para evitar erros futuros, relate o erro e a solução no ./docs/MEMORIA.md.

# hierarquia
- respeite a hierarquia banco de dados > tests backend(API) > backend(API) > tests projetos frontend > projeto frontend. essa é a hierarquia de fonte de verdade.

# camadas de testes frontend (Loja e Dashboard Admin)
Os projetos frontend têm 3 camadas distintas de teste. Cada camada tem propósito diferente — não confunda nem misture:

1. **Unit (Jest + @testing-library/react)** — `src/**/*.test.tsx`
   - Testa componente isolado com `jest.mock(...)` para serviços/dependências.
   - Roda rápido (<1s/teste). Não precisa backend.
   - Comando: `npx jest --testPathIgnorePatterns='/tests-e2e/'`
   - Use para: lógica interna de componente, estados, props, callbacks.

2. **Integration (MSW — Mock Service Worker)** — futuro, ver TAREFA 56
   - Testa fluxo entre componentes com handlers HTTP fixturados (não `jest.mock` do módulo).
   - Handlers MSW devem refletir contratos OpenAPI/Swagger do backend.
   - Use para: validar contrato de API consumido pelo frontend sem subir backend real.

3. **E2E (Playwright)** — `tests-e2e/*.spec.ts`
   - Testa aplicação inteira em browser real contra backend Spring Boot rodando em `localhost:8080`.
   - Login real via API (`auth-helpers.ts`), sem mocks.
   - **Foco em segurança e fluxo de usuário**: SQL injection, XSS, RBAC, falhas de autenticação, isolamento de tenant.
   - Comando: `npx playwright test` (precisa backend + frontend rodando).
   - Use para: jornadas críticas de usuário, validação de invariantes de segurança, regressão de UX.

**REGRA:** Testes integration e E2E **NÃO podem usar `jest.mock(ProductService)` ou similares** — esse anti-padrão reimplementa o backend em TS, divergindo silenciosamente. Para esses casos, use MSW (camada 2) ou Playwright contra backend real (camada 3).

# Regras de trabalho
- Nunca crie codigo ou faça modificações direto nas branchs dev e main.
- Nunca modifique um Test eles são fontes de verdade.
- Nunca modifique o projeto Backend sem autorização.
- Nunca modifique arquivos de configuração que validão codigos como `checkstyle.xml`, `pmd.xml`, `eslint.config.js`, `pre-push.sh`.
- Sempre que tiver que mexe em um Test explique para ao usuario porque precisa modificar e aguarde autorização.