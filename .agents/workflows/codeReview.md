---
description: 
---

leia ./.agents/workflows/pre.md inicie lendo os arquivos ./.agents/tasks/** para mapear todas as tasks e suas respectivas branches.
Para cada task listada, o agente deve acessar o worktree isolado correspondente (ex: cd ../nome-da-task). Se o worktree ainda não existir localmente, o agente deve criá-lo a partir da branch correspondente (git worktree add ../nome-da-task nome-da-task).
Dentro do worktree isolado, analise os códigos alterados, valide a implementação com base na descrição da task, corrija os erros encontrados e complete qualquer lógica que estiver incompleta.
Para validar a estabilidade do código, execute os testes do backend (ex: rodar ./scripts/backend.sh) obrigatoriamente dentro do diretório do worktree da task.
Ao preparar o merge da branch da task com a branch dev, revise as alterações. Caso existam arquivos com erros que não estão relacionados à task em questão, esses arquivos devem ser isolados e ignorados (removidos do stage/commit de merge) para não poluir a branch dev.
Realize o merge com a branch dev apenas após todas as validações e testes passarem com sucesso (lembrando que, de acordo com as regras globais, o merge final pode exigir a autorização do usuário).
Ao finalizar o merge com sucesso, atualize o status da tarefa no arquivo ./task.md, remova o ambiente descartável (git worktree remove ../nome-da-task) e delete a branch utilizada para a task.