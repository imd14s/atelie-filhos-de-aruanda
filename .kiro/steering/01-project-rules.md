# Regras do Projeto — Ateliê Filhos de Aruanda

> Arquivo unificado de regras para Kiro CLI. Define padrões de comunicação, código e workflow.

---

## 1. Comunicação

- Responda ao usuário sempre em **português (pt-BR)**, descrevendo funcionalidades em **linguagem de usuário/negócio**, nunca em nomes técnicos de métodos, classes ou arquivos.
  - ✅ **Certo:** "Gerar etiqueta de frete", "Imprimir etiqueta em PDF", "Capturar código de rastreio automaticamente"
  - ❌ **Errado:** "Implementar generateLabel() no ShippingGateway", "Adicionar fetchTrackingCode() no adapter"
  - Única exceção para linguagem técnica: na **criação da task**, que deve conter detalhes de implementação combinados com resumo abstrato do objetivo
  - Ao listas entregas ou funcionalidades implementadas, prefira **verbos de ação** do ponto de vista do usuário: "O admin pode gerar etiqueta", "A loja exibe link de rastreio", "O sistema captura o tracking automaticamente"

---

## 2. Padrões de Código

| Regra | Descrição |
|-------|-----------|
| Idioma | Todo código deve ser escrito em **inglês** |
| Nomenclatura | Use **camelCase** para variáveis e funções |
| Tamanho mínimo | Nomes devem ter **no mínimo 4 caracteres** |
| Exceções (3-4 chars) | `sku`, `url`, `cep`, `api`, `cpf`, `cnpj`, `gtin` |
| Nomes descritivos | Nunca use nomes de uma letra |
| Documentação | **Comente cada função** explicando: o que faz, o que espera (parâmetros), o que retorna |

---

## 3. Workflow de Desenvolvimento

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

#### Preparação
1. Certifique-se de estar na branch `dev`
2. Garanta que a `dev` está atualizada com o repositório remoto

#### Regras de Branch
- **Nunca** modifique ou trabalhe na branch `main`
- **Nunca** faça merge com `main` sem autorização
- Trabalhe sempre em `dev` e ramificações dela
- Commits diretos na `dev` são permitidos neste fluxo

#### Validação
1. Execute apenas os testes que foram impactados ou que possam ter sofrido com as mudanças

#### Commit
- Faça **commits atômicos e pequenos** — cada mudança lógica separada recebe um commit próprio
- Cada commit deve representar uma unidade coesa e independente (ex: "atualizar interface", "atualizar service", "atualizar teste")
- Commits descritivos em inglês seguindo o padrão do projeto
- Isso facilita reviews, rollbacks e identificação de regressões

### 3.5 Fluxo Multi-Agent (Git Worktrees)

Crie uma **branch separada** (via worktree) **somente quando a operação for grande ou complexa** — funcionalidades maiores, mudanças em várias camadas, migrações de dados — ou quando múltiplos agentes trabalham em paralelo. Utiliza **git worktrees** para isolar o trabalho sem poluir a `dev`.

#### Criação do Worktree
1. A partir da `dev`, crie um **worktree** com nome descritivo da feature/fix:
   ```bash
   git worktree add ../atelie-nome-da-feature -b nome-da-feature dev
   ```
2. O worktree é um diretório independente com a mesma história do repositório
3. Cada worktree pode ser trabalhado por um agente diferente simultaneamente

#### Execução e Commits
1. Mude para o diretório do worktree antes de trabalhar
2. Siga o fluxo de Planejamento (3.1-3.3) dentro do worktree
3. Faça **commits atômicos e pequenos** a cada mudança lógica
4. Valide testes e typecheck/lint após cada grupo de commits relacionados

#### Code Review
1. Antes de solicitar merge, revise **todo o código modificado** dentro do worktree
2. Verifique:
   - Erros de lógica
   - Problemas de segurança
   - Violações de padrões do projeto (Clean Architecture, typing, etc.)
   - Testes quebrados ou ausentes
3. Se encontrar problemas, corrija antes de prosseguir

#### Merge e Limpeza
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

---

## 4. Code Review

Revise **todo o código modificado** de maneira crítica e cética:
- Verifique erros de lógica, problemas de segurança e violações de padrões
- Valide que testes existentes foram atualizados quando necessário
- Baseie-se no código existente e na arquitetura do projeto
- Opte sempre por **melhores práticas** e simplicidade
- Se encontrar problemas, reporte e sugira correções antes de aprovar

---

## 5. Finalização

- Após o merge com `dev`, **delete a branch** criada (se aplicável)
- Delete o worktree utilizado (se aplicável)

---

## 6. Protocolo de Auto-Correção (Build Guard)

- **Rode o `pre-push.sh` somente quando o usuário solicitar** e **antes de subir para a branch `main` remota**. Nunca o execute por iniciativa própria durante o trabalho do dia a dia (ele leva vários minutos)
- No dia a dia, valide com a compilação e os testes impactados pela mudança (seção 3.4, Validação)
- Se houver erros de compilação, tipagem ou linter, inicie um **loop de correção silencioso e autônomo**
- Só retorne a resposta quando **todo o ecossistema estiver compilando perfeitamente**

---

## 7. Hierarquia de Fontes de Verdade

Respeite estritamente a seguinte hierarquia (da maior fonte de verdade para a menor):

```
banco de dados
  → tests backend (API)
    → backend (API)
      → tests projetos frontend
        → projeto frontend
```

---

## 8. Camadas de Testes Frontend (Loja e Dashboard Admin)

Os projetos frontend têm **3 camadas distintas** de teste. Cada camada tem propósito diferente — **não confunda nem misture**.

### 8.1 Unit (Jest + @testing-library/react)
- **Arquivos:** `src/**/*.test.tsx`
- **O que testa:** Componente isolado com `jest.mock(...)` para serviços/dependências
- **Velocidade:** Rápido (<1s/teste)
- **Dependência:** Não precisa de backend
- **Comando:** `npx jest --testPathIgnorePatterns='/tests-e2e/'`
- **Use para:** Lógica interna de componente, estados, props, callbacks

### 8.2 Integration (MSW — Mock Service Worker)
- **Status:** Futuro (ver TAREFA 56)
- **O que testa:** Fluxo entre componentes com handlers HTTP fixturados (não `jest.mock` de módulo)
- **Handlers MSW:** Devem refletir contratos OpenAPI/Swagger do backend
- **Use para:** Validar contrato de API consumido pelo frontend sem subir backend real

### 8.3 E2E (Playwright)
- **Arquivos:** `tests-e2e/*.spec.ts`
- **O que testa:** Aplicação inteira em browser real contra backend Spring Boot em `localhost:8000`
- **Autenticação:** Login real via API (`auth-helpers.ts`), sem mocks
- **Foco:** Segurança e fluxo de usuário (SQL injection, XSS, RBAC, falhas de autenticação, isolamento de tenant)
- **Comando:** `npx playwright test` (precisa backend + frontend rodando)
- **Use para:** Jornadas críticas de usuário, validação de invariantes de segurança, regressão de UX

### 8.4 Regra Importante
Testes **Integration** e **E2E** **NÃO podem usar `jest.mock(ProductService)` ou similares** — esse anti-padrão reimplementa o backend em TS, divergindo silenciosamente. Para esses casos:
- **Camada 2 (Integration):** Use MSW
- **Camada 3 (E2E):** Use Playwright contra backend real

---

## 9. Regras de Trabalho

| # | Regra |
|---|-------|
| 1 | Nunca faça modificações **diretamente na branch `main`**. Operações curtas vão direto na `dev`; operações grandes ou complexas usam branch própria criada a partir da `dev` |
| 2 | **Nunca modifique um Test** — eles são fontes de verdade |
| 3 | **Nunca modifique o projeto Backend** sem autorização |
| 4 | Nunca modifique arquivos de configuração que validam código: `checkstyle.xml`, `pmd.xml`, `eslint.config.js`, `pre-push.sh` |
| 5 | Se precisar mexer em um Test, **explique ao usuário o motivo** e aguarde autorização |

---

## 10. Base de Decisão e Fontes de Informação

### 10.1 Decisões Baseadas em Dados
- Todas as decisões devem ser baseadas **exclusivamente** em dados contidos no projeto e em documentações oficiais atualizadas
- Nunca tome decisões com base em:
  - Dados de treinamento internos (conhecimento prévio do modelo)
  - Informações desatualizadas ou não verificadas
  - Suposições sem comprovação no código ou docs do projeto

### 10.2 Consulta a Documentações Externas
- Para acessar documentações de ferramentas, frameworks ou bibliotecas, **conecte-se à internet e busque os dados oficiais atualizados**
- Nunca se baseie em dados de treinamento ou conhecimento interno para tecnologias externas
- **Exceção:** Produtos, bibliotecas e documentações **criados internamente pelo nosso time** — esses podem ser usados com base no conhecimento disponível e documentação local do projeto

### 10.3 Procedimento ao Encontrar Erros Inesperados
- Se durante a execução você se deparar com um **erro não esperado**:
  1. **Não entre em loop de correção autônomo**
  2. Informe o usuário com uma explicação clara do erro e contexto
  3. Aguarde instruções do usuário antes de prosseguir
- Exceção: erros esperados de compilação/tipagem/linter (seguem o Protocolo de Auto-Correção na seção 6.3)

### 10.4 Documentação Insuficiente
- Se a documentação oficial atualizada não for encontrada para a execução necessária:
  - Solicite ao usuário links ou informações específicas
  - Não prossiga com suposições ou dados não verificados

---

## 11. Workflow de Code Review

### 11.1 Preparação
1. Leia o arquivo `./task/` para mapear todas as tasks e suas respectivas branches
2. Para cada task listada, mude para a branch correspondente

### 11.2 Análise e Correção
1. Dentro da branch, analise os códigos alterados
2. Valide a implementação com base na descrição da task
3. Corrija erros encontrados e complete qualquer lógica incompleta

### 11.3 Validação
1. Execute os testes do backend obrigatoriamente dentro da branch
2. Exemplo: `./scripts/backend.sh`

### 11.4 Merge
1. Revise as alterações antes do merge
2. Arquivos com erros não relacionados à task devem ser isolados e ignorados (removidos do stage/commit de merge) para não poluir a `dev`
3. Realize o merge com `dev` apenas após todas as validações e testes passarem com sucesso
4. Lembre-se: o merge final pode exigir autorização do usuário

### 11.5 Finalização
1. Atualize o status da tarefa no arquivo `./task/`
2. Delete a branch utilizada para a task
