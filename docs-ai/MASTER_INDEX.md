# 🗺️ MASTER AI INDEX - Ateliê Filhos de Aruanda

## 🛑 Regras Globais de Engajamento (Leitura Obrigatória)
0. **Sempre Atualizar** Sempre mantenha os arquivos `DATABASE_SCHEMA.md`, `MAP_BACKEND.md`, `MAP_FRONTEND.md`, `MAP_DASHBOARD_ADMIN.md`, `REGRAS_DE_NEGOCIO.md` e `TESTES.md` atualizados com dados reais do projeto.
1. **Zero Suposição:** NUNCA adivinhe a estrutura de diretórios ou padrões arquiteturais. Você DEVE usar este índice para localizar os mapas específicos antes de propor qualquer mudança.
2. **Regras de Negócio:** Sempre Leia o arquivo `/docs-ai/REGRAS_DE_NEGOCIO.md` para entender as regras de negócio da aplicação.
3. **Proibido Novas Libs:** Não adicione dependências no `pom.xml` ou `package.json` sem aprovação prévia do usuário.
4. **Comandos Estritos:**
   - Se o usuário usar `/plano [feature]`, liste APENAS os arquivos que serão criados/modificados com base na arquitetura. Sem código.
   - Se o usuário usar `/codigo [arquivo]`, gere APENAS o código daquele arquivo.
5. **Testes:** Os testes são fonte de verdade é extritamente proibido modificar os testes sem aprovação prévia do usuário. Sempre leia o arquivo `/docs-ai/TESTES.md` e mantenha-o sempre atualizado.
6. **Proibido** Não usamos sistema de fallback usamos apenas uma linha de código para cada campo, unico lugar permitido fallback no projeto frontend loja com imagens defalt caso a imagem do produto quebre.
7.**database_schema** Sempre que precisa alterar o banco de dados, leia o arquivo `/docs-ai/DATABASE_SCHEMA.md` e mantenha-o sempre atualizado.

## 🧭 Roteamento de Módulos (Mapas)
Identifique em qual área o usuário quer trabalhar e leia o respectivo mapa ANTES de agir:

- **Backend (Java, Spring Boot, Clean Architecture):**
  - Diretório raiz: `/backend/`
  - Mapa Arquitetural: Leia `-> /docs-ai/MAP_BACKEND.md`
  - Schema do Banco de Dados: Leia `-> /docs-ai/DATABASE_SCHEMA.md`

- **Frontend (E-commerce Cliente - React/Vite):**
  - Diretório raiz: `/frontend/`
  - *Mapa em construção...*

- **Dashboard Admin (Painel de Gestão - React/Vite):**
  - Diretório raiz: `/dashboard-admin/`
  - *Mapa em construção...*
 