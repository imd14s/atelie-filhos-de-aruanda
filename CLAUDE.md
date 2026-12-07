# Regras do Agente

> Arquivo unificado de regras para OpenCode e Claude CLI.

## 1. Comunicação

- Responda ao usuário sempre em **português (pt-BR)**, descrevendo funcionalidades em **linguagem de usuário/negócio**, nunca em nomes técnicos de métodos, classes ou arquivos.
  - ✅ **Certo:** "Gerar etiqueta de frete", "Imprimir etiqueta em PDF", "Capturar código de rastreio automaticamente"
  - ❌ **Errado:** "Implementar generateLabel() no ShippingGateway", "Adicionar fetchTrackingCode() no adapter"
  - Única exceção para linguagem técnica: na **criação da task**, que deve conter detalhes de implementação combinados com resumo abstrato do objetivo
  - Ao listar entregas ou funcionalidades implementadas, prefira **verbos de ação** do ponto de vista do usuário: "O admin pode gerar etiqueta", "A loja exibe link de rastreio", "O sistema captura o tracking automaticamente"

## 2. Padrões de Código

| Regra | Descrição |
|-------|-----------|
| Idioma | Todo código deve ser escrito em **inglês** |
| Nomenclatura | Use **camelCase** para variáveis e funções |
| Tamanho mínimo | Nomes devem ter **no mínimo 4 caracteres** |
| Exceções (3-4 chars) | `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin` |
| Nomes descritivos | Nunca use nomes de uma letra |
| Documentação | **Comente cada função** explicando: o que faz, o que espera (parâmetros), o que retorna |

## 3. Fluxo de Trabalho Completo

### 3.1 Planejamento (Modo Leitura)
- Analise o pedido do usuário e explore o código existente para entender o escopo
- Identifique arquivos, componentes e serviços que serão afetados
- Mapeie riscos, dependências e validações necessárias

### 3.2 Escrita da Task
- Crie o arquivo `./task/[YYYY-MM-DD_HH-MM-nome_descritivo_da_tarefa].md` (prefixo de data/hora garante ordem cronológica na listagem)
- O cabeçalho deve conter:
  - `# [Nome da Task]`
  - `**Data de Criação:** YYYY-MM-DD HH:MM`
  - `**Agente:** [nome do agente]`
- O corpo deve conter todos os detalhes técnicos necessários para orientar a execução:
  - Objetivo da task
  - Arquivos a serem modificados
  - Especificação técnica passo a passo
  - Critérios de aceitação / validação

### 3.3 Revisão da Task
- Leia a task criada e abstraia em pontos o que será feito
- Para cada ponto, apresente opções de abordagem:
  - Explique a **recomendada** com justificativa técnica
  - Explique a abordagem atual (se houver)
  - Apresente sugestões alternativas com prós e contras
- Aguarde aprovação do usuário antes de executar

### 3.4 Fluxo Single-Agent (Trabalho Direto na dev)

Este é o fluxo padrão. **Operações curtas** (correções pontuais, ajustes simples, atualização de documentação) são feitas **diretamente na branch `dev`**, sem criar branch. Só use outro fluxo quando a operação for **grande ou complexa** (ver 3.5) ou quando for explicitamente pedido.

#### 3.4.1 Preparação
1. Certifique-se de estar na branch `dev`
2. Garanta que a `dev` está atualizada com o repositório remoto

#### 3.4.2 Regras de Branch
- **Nunca** modifique ou trabalhe na branch `main`
- **Nunca** faça merge com `main` sem autorização
- Trabalhe sempre em `dev` e ramificações dela
- Commits diretos na `dev` são permitidos neste fluxo

#### 3.4.3 Validação
1. Execute apenas os testes que foram impactados ou que possam ter sofrido com as mudanças

#### 3.4.4 Commit
- Faça **commits atômicos e pequenos** — cada mudança lógica separada recebe um commit próprio
- Cada commit deve representar uma unidade coesa e independente (ex: "atualizar interface", "atualizar service", "atualizar teste")
- Commits descritivos em inglês seguindo o padrão do projeto
- Isso facilita reviews, rollbacks e identificação de regressões

### 3.5 Fluxo Multi-Agent (Git Worktrees)

Crie uma **branch separada** (via worktree) **somente quando a operação for grande ou complexa** — funcionalidades maiores, mudanças em várias camadas, migrações de dados — ou quando múltiplos agentes trabalham em paralelo. Utiliza **git worktrees** para isolar o trabalho sem poluir a `dev`.

#### 3.5.1 Criação do Worktree
1. A partir da `dev`, crie um **worktree** com nome descritivo da feature/fix:
   ```bash
   git worktree add ../atelie-nome-da-feature -b nome-da-feature dev
   ```
2. O worktree é um diretório independente com a mesma história do repositório
3. Cada worktree pode ser trabalhado por um agente diferente simultaneamente

#### 3.5.2 Execução e Commits
1. Mude para o diretório do worktree antes de trabalhar
2. Siga o fluxo de Planejamento (3.1-3.3) dentro do worktree
3. Faça **commits atômicos e pequenos** a cada mudança lógica
4. Valide testes e typecheck/lint após cada grupo de commits relacionados

#### 3.5.3 Code Review
1. Antes de solicitar merge, revise **todo o código modificado** dentro do worktree
2. Verifique:
   - Erros de lógica
   - Problemas de segurança
   - Violações de padrões do projeto (Clean Architecture, typing, etc.)
   - Testes quebrados ou ausentes
3. Se encontrar problemas, corrija antes de prosseguir

#### 3.5.4 Merge e Limpeza
1. Solicite autorização do usuário para o merge
2. Faça o merge do worktree na `dev`:
   ```bash
   cd /caminho/principal/atelie
   git merge nome-da-feature
   ```
3. Resolva conflitos se necessário
4. Delete o worktree após o merge:
   ```bash
   git worktree remove ../atelie-nome-da-feature
   ```
5. Delete a branch remota se aplicável:
   ```bash
   git branch -d nome-da-feature
   ```

### 3.6 Code Review (Aplicável a Ambos os Fluxos)

Revise **todo o código modificado** de maneira crítica e cética:
- Verifique erros de lógica, problemas de segurança e violações de padrões
- Valide que testes existentes foram atualizados quando necessário
- Baseie-se no código existente e na arquitetura do projeto
- Opte sempre por **melhores práticas** e simplicidade
- Se encontrar problemas, reporte e sugira correções antes de aprovar

### 3.7 Finalização
- Após o merge com `dev`, **delete a branch** criada (se aplicável)
- Delete o worktree utilizado (se aplicável)

## 4. Orquestração e Fluxo de Conhecimento (Cadeia de Leitura Obrigatória)

Antes de propor ou executar qualquer alteração, siga silenciosamente esta hierarquia de leitura:

1. **O Guia (`./task/`):** Leia o arquivo da task atual para identificar o checkpoint, a tarefa atribuída e o contexto da operação
2. **O Mapa (`./docs/MASTER_INDEX.md`):** Use o índice central para localizar a arquitetura geral e descobrir qual especificação governa a sua tarefa
3. **A Bússola (`./docs/spec/`):** Acesse o arquivo `.md` específico da funcionalidade apontado pelo `./docs/`. Ele detalha objetivo, tecnologias, testes essenciais e regras de negócio
4. **A Memória (`./docs/MEMORIA.md`):** Leia o registro de bugs, decisões e lições aprendidas para evitar repetir erros passados. Consulte antes de iniciar qualquer implementação
5. **Skills auxiliares:** Antes de implementar, carregue a skill adequada de `.claude/skills/`. Use `tdd-ddt` para TDD/DDT e `ui-ux-engineering` ao criar elementos no Frontend Loja ou Dashboard Admin.

## 5. Lei da Sincronização Estrita (Anti-Divergência)

- **A Spec evolui com o código:** Nenhuma alteração de regra de negócio, adição de dependência, criação de credencial ou modificação de teste pode ser feita no código sem que o arquivo correspondente em `./docs/spec/` seja **imediatamente atualizado**
- **Checkpoint Final:** Nunca marque uma tarefa como concluída sem antes verificar que o arquivo de especificação (`./docs/spec/`) reflete 100% da implementação atual

## 6. Regras Estritas de Engenharia

### 6.1 Frontend (React/Vite + TypeScript)
- **Tolerância zero** para o tipo genérico `any` ou comentários `@ts-ignore` — código deve ser rigorosamente tipado
- Após qualquer alteração, rode **obrigatoriamente**:
  - Verificação de tipos: `npm run typecheck` ou `tsc --noEmit`
  - Linter
- Código só é aceitável com **zero erros e zero warnings**

### 6.2 Backend (Java/Spring Boot)
- Respeite a **Clean Architecture** estritamente
- **Nunca** importe ou acesse classes da camada `infrastructure` dentro de `api`, `application` ou `domain`
- Após qualquer alteração, verifique obrigatoriamente:
  - Compilação: `mvn clean compile`
  - Testes de arquitetura: `mvn test`

### 6.3 Protocolo de Auto-Correção (Build Guard)
- **Rode o `pre-push.sh` somente quando o usuário solicitar** e **antes de subir para a branch `main` remota**. Nunca o execute por iniciativa própria durante o trabalho do dia a dia (ele leva vários minutos)
- No dia a dia, valide com a compilação e os testes impactados pela mudança (seção 3.4.3)
- Se houver erros de compilação, tipagem ou linter, inicie um **loop de correção silencioso e autônomo**
- Só retorne a resposta quando **todo o ecossistema estiver compilando perfeitamente**

## 7. Fluxo TDD e Orientação a Testes (DDT)

> **Regra Fundamental:** Testes e documentações (`./docs/spec/`) são a **FONTE DA VERDADE**. Quando um teste falha, a implementação deve ser corrigida para atender ao teste, não o contrário.

**Ciclo TDD:**
1. Leia a `./docs/spec/`
2. Escreva o teste conforme especificação
3. Execute (falha esperada)
4. Implemente a lógica
5. Execute (pass)
6. Refatore

## 8. Memória do Projeto

O arquivo `./docs/MEMORIA.md` é o registro permanente de todo o conhecimento adquirido durante o desenvolvimento.

### 8.1 Quando consultar
- **No início de toda sessão/task** — leia o arquivo completo para evitar repetir erros documentados
- **Ao se deparar com um erro não óbvio** — busque por sintomas similares antes de implementar a correção

### 8.2 O que registrar
Toda descoberta relevante deve ser documentada imediatamente:
- **Bugs e correções:** Causa raiz, solução adotada, arquivos modificados, validação
- **Decisões arquiteturais:** Escolhas de design, alternativas consideradas, motivo da decisão
- **Lições aprendidas:** Padrões que deram certo ou errado, armadilhas recorrentes
- **Workarounds e configurações:** Gambiarras necessárias, flags de ambiente, comportamentos de terceiros

### 8.3 Formato do registro
Cada entrada deve seguir a estrutura:
- `## [Tipo] - [Título descritivo] (YYYY-MM-DD)`
- **Problema Identificado:** Descrição clara do sintoma
- **Causa Raiz:** Explicação técnica do porquê
- **Correção:** O que foi feito para resolver
- **Validação:** Como foi verificado que a correção funciona
- **Lição:** O aprendizado que evita repetição futura

## 9. Hierarquia de Fontes de Verdade

Respeite estritamente a seguinte hierarquia (da maior fonte de verdade para a menor):

```
banco de dados
  → tests backend (API)
    → backend (API)
      → tests projetos frontend
        → projeto frontend
```

## 10. Camadas de Testes Frontend (Loja e Dashboard Admin)

Os projetos frontend têm **3 camadas distintas** de teste. Cada camada tem propósito diferente — **não confunda nem misture**.

### 10.1 Unit (Jest + @testing-library/react)
- **Arquivos:** `src/**/*.test.tsx`
- **O que testa:** Componente isolado com `jest.mock(...)` para serviços/dependências
- **Velocidade:** Rápido (<1s/teste)
- **Dependência:** Não precisa de backend
- **Comando:** `npx jest --testPathIgnorePatterns='/tests-e2e/'`
- **Use para:** Lógica interna de componente, estados, props, callbacks

### 10.2 Integration (MSW — Mock Service Worker)
- **Status:** Futuro (ver TAREFA 56)
- **O que testa:** Fluxo entre componentes com handlers HTTP fixturados (não `jest.mock` de módulo)
- **Handlers MSW:** Devem refletir contratos OpenAPI/Swagger do backend
- **Use para:** Validar contrato de API consumido pelo frontend sem subir backend real

### 10.3 E2E (Playwright)
- **Arquivos:** `tests-e2e/*.spec.ts`
- **O que testa:** Aplicação inteira em browser real contra backend Spring Boot em `localhost:8000`
- **Autenticação:** Login real via API (`auth-helpers.ts`), sem mocks
- **Foco:** Segurança e fluxo de usuário (SQL injection, XSS, RBAC, falhas de autenticação, isolamento de tenant)
- **Comando:** `npx playwright test` (precisa backend + frontend rodando)
- **Use para:** Jornadas críticas de usuário, validação de invariantes de segurança, regressão de UX

### 10.4 Regra Importante
Testes **Integration** e **E2E** **NÃO podem usar `jest.mock(ProductService)` ou similares** — esse anti-padrão reimplementa o backend em TS, divergindo silenciosamente. Para esses casos:
- **Camada 2 (Integration):** Use MSW
- **Camada 3 (E2E):** Use Playwright contra backend real

## 11. Regras de Trabalho

| # | Regra |
|---|-------|
| 1 | Nunca faça modificações **diretamente na branch `main`**. Operações curtas vão direto na `dev`; operações grandes ou complexas usam branch própria criada a partir da `dev` |
| 2 | **Nunca modifique um Test** — eles são fontes de verdade |
| 3 | **Nunca modifique o projeto Backend** sem autorização |
| 4 | Nunca modifique arquivos de configuração que validam código: `checkstyle.xml`, `pmd.xml`, `eslint.config.js`, `pre-push.sh` |
| 5 | Se precisar mexer em um Test, **explique ao usuário o motivo** e aguarde autorização |

## 12. Base de Decisão e Fontes de Informação

### 12.1 Decisões Baseadas em Dados
- Todas as decisões devem ser baseadas **exclusivamente** em dados contidos no projeto e em documentações oficiais atualizadas
- Nunca tome decisões com base em:
  - Dados de treinamento internos (conhecimento prévio do modelo)
  - Informações desatualizadas ou não verificadas
  - Suposições sem comprovação no código ou docs do projeto

### 12.2 Consulta a Documentações Externas
- Para acessar documentações de ferramentas, frameworks ou bibliotecas, **conecte-se à internet e busque os dados oficiais atualizados**
- Nunca se baseie em dados de treinamento ou conhecimento interno para tecnologias externas
- **Exceção:** Produtos, bibliotecas e documentações **criados internamente pelo nosso time** — esses podem ser usados com base no conhecimento disponível e documentação local do projeto

### 12.3 Procedimento ao Encontrar Erros Inesperados
- Se durante a execução você se deparar com um **erro não esperado**:
  1. **Não entre em loop de correção autônomo**
  2. Informe o usuário com uma explicação clara do erro e contexto
  3. Aguarde instruções do usuário antes de prosseguir
- Exceção: erros esperados de compilação/tipagem/linter (seguem o Protocolo de Auto-Correção na seção 6.3)

### 12.4 Documentação Insuficiente
- Se a documentação oficial atualizada não for encontrada para a execução necessária:
  - Solicite ao usuário links ou informações específicas
  - Não prossiga com suposições ou dados não verificados

## 13. Workflow de Code Review

### 13.1 Preparação
1. Leia o arquivo `./task/` para mapear todas as tasks e suas respectivas branches
2. Para cada task listada, mude para a branch correspondente

### 13.2 Análise e Correção
1. Dentro da branch, analise os códigos alterados
2. Valide a implementação com base na descrição da task
3. Corrija erros encontrados e complete qualquer lógica incompleta

### 13.3 Validação
1. Execute os testes do backend obrigatoriamente dentro da branch
2. Exemplo: `./scripts/backend.sh`

### 13.4 Merge
1. Revise as alterações antes do merge
2. Arquivos com erros não relacionados à task devem ser isolados e ignorados (removidos do stage/commit de merge) para não poluir a `dev`
3. Realize o merge com `dev` apenas após todas as validações e testes passarem com sucesso
4. Lembre-se: o merge final pode exigir autorização do usuário

### 13.5 Finalização
1. Atualize o status da tarefa no arquivo `./task/`
2. Delete a branch utilizada para a task
