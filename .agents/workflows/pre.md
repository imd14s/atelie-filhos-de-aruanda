---
description: 
---

# Padrão de Código
- Todo codigo devem ser escritos em inglês
- Usando o padrão camelCase para renomear variáveis e funções.
- Nomes devem ter no mínimo 4 caracteres (exceções: sku, url, cep, api, cpf, cnpj, gtin).
- Nunca deve usar apenas uma letra para renomear, sempre um use nomes descritivos.
- Sempre comentar cada função explicando o que ela faz oque ela espera e oque ele retorna.

# workflow de imprementação e correções.
- sempre crie um branch a partir da branch `dev`.
- As branch criadas devem conter o nome da task ou nome descritivo da ação.
- as branch so podem ser mergiadas com a brach `dev`quando autorizado pelo usuario.
- nunca modifique ou trabalhe na branch `main`ou mergie outra branch com ela sem autorização do usuario.
- sempre trabalhamos na branch `dev`e ramificações dela.
- Para Validar as Task voce deve execulta os tests individualmente da task, apois todos os Testes das Task passarem voce ira roda o script referente ao projeto, ex: `./scripts/backend.sh` para o projeto backend, para garantir que as mudanças não quebraram outra parte do codigo.
- Ao final do merger com a branch dev a branch criada para imprementar a task deve ser deletada.

# workflow de contexto 
 - sempre Leia ./docs/MASTER_INDEX.md
 - Antes de imprementar uma funcionalidade leia ./agents/skills/data-driven-testing.md/ddt.md.
 - Sempre que for criar um novo elemento nos projetos Frontend Loja e Dashboard Admin leia .agents/skills/ui-ux.md.
 - mantenha atualizado as docs referente.

# debugs
- ao se deparar com erro, leia ./docs/MEMORIA.md.
- sempre que se depara com um erro, bugs, informações que for inportante para evitar erros futuros, relate o erro e a solução no ./docs/MEMORIA.md.

# hierarquia
- respeite a hierarquia banco de dados > tests backend(API) > backend(API) > tests projetos frontend > projeto frontend. essa é a hierarquia de fonte de verdade.

# Regras de trabalho
- Nunca crie codigo ou faça modificações direto nas branchs dev e main.
- Nunca modifique um Test eles são fontes de verdade.
- Nunca modifique o projeto Backend sem autorização.
- Nunca modifique arquivos de configuração que validão codigos como `checkstyle.xml`, `pmd.xml`, `eslint.config.js`, `pre-push.sh`.
- Sempre que tiver que mexe em um Test explique para ao usuario porque precisa modificar e aguarde autorização.