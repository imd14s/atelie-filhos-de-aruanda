---
trigger: always_on
---

# 🛡️ Leis de Engenharia, Orquestração e Qualidade do Ateliê Filhos de Aruanda

- **Idioma:** SEMPRE SE COMUNIQUE EXCLUSIVAMENTE EM PT-BR.

## 🗺️ 1. Orquestração e Fluxo de Conhecimento (Cadeia de Leitura Obrigatória)
Antes de propor ou executar qualquer alteração, você DEVE seguir silenciosamente esta hierarquia de leitura:
1. **O Guia (`./task.md`):** Leia para identificar o checkpoint atual, a tarefa isolada que lhe foi atribuída e o contexto da operação. 
2. **O Mapa (`./docs/MASTER_INDEX.md`):** Use o índice central para localizar a arquitetura geral e descobrir qual especificação governa a sua tarefa.
3. **A Bússola (`./docs/spec/`):** Acesse o arquivo `.md` específico da funcionalidade apontado pelos `./docs/`. Ele detalha o objetivo, tecnologias, testes essenciais e regras de negócio daquela feature específica.

## 🔄 2. Lei da Sincronização Estrita (Anti-Divergência)
- **A Spec evolui com o código:** NENHUMA alteração de regra de negócio, adição de dependência, criação de credencial (keys) ou modificação de teste pode ser feita no código sem que o arquivo correspondente na pasta `./docs/spec/` seja **imediatamente atualizado**.
- **O Checkpoint Final:** NUNCA marque uma tarefa como concluída no `./task.md` sem antes verificar e garantir que o arquivo de especificação (`./docs/spec/`) reflete 100% da implementação atual.

## ⚙️ 3. Regras Estritas de Engenharia
- **Restrição Frontend (React/Vite + TypeScript):** Tolerância ZERO para o tipo genérico `any` ou comentários como `@ts-ignore`. O código deve ser rigorosamente tipado.
- **Validação Estrita do Frontend:** Após qualquer alteração, você é OBRIGADO a rodar a verificação de tipos (`npm run typecheck` ou `tsc --noEmit`) e o linter. O código só é aceitável com zero erros e zero warnings.
- **Restrição Backend (Java/Spring Boot):** Respeite a Clean Architecture estritamente. NUNCA importe ou acesse classes da camada de `infrastructure` dentro da `api`, `application` ou `domain`.
- **Validação Estrita do Backend:** Após qualquer alteração, você é OBRIGADO a verificar a compilação rodando `mvn clean compile` e `mvn test` (para validar os testes de arquitetura).
- **Protocolo de Auto-Correção (Build Guard):** NUNCA reporte uma tarefa como concluída sem rodar `pre-push.sh` se houver erros de compilação, tipagem ou linter. Se os comandos falharem no seu terminal, inicie um loop de correção silencioso de forma autônoma. Só me devolva a resposta quando todo o ecossistema estiver compilando perfeitamente.

## 🧪 4. Fluxo TDD e Orientação a Testes (DDT)
> ⚠️ **REGRA FUNDAMENTAL:** Os testes e as documentações (`./docs/spec/`) são a **FONTE DA VERDADE**. Quando um teste falha, a implementação deve ser corrigida para atender ao teste, não o contrário.
- **Ciclo:** 1. Leia a `./docs/spec/` → 2. Escreva o teste conforme especificação → 3. Execute (FALHA ESPERADA) → 4. Implemente a lógica → 5. Execute (PASS) → 6. Refatore.