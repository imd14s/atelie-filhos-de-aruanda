# Preparar ambiente de desenvolvimento (Node, Java, Maven, Docker, .envs)

**Data de Criação:** 2026-10-11 16:10
**Agente:** opencode
**Status:** concluída

## Objetivo
Deixar a máquina (WSL — Ubuntu 26.04 LTS) pronta para iniciar as correções do projeto: todas as ferramentas instaladas, dependências baixadas e banco PostgreSQL rodando via Docker.

## Diagnóstico Inicial (verificado em 2026-10-11)

| Ferramenta | Status | Observação |
|-------------|--------|------------|
| Node.js / npm | ❌ Ausente | Sem nvm/fnm/volta; sem node no PATH |
| Docker CLI | ❌ Ausente no WSL | Docker Desktop existe no Windows (`/mnt/c/Program Files/Docker`), mas integração WSL2 **não ativada** |
| Java 21 | ❌ Ausente | Backend exige Java 21 (Spring Boot 3.2.1) |
| Maven | ❌ Ausente | Sem `mvnw` no backend; `scripts/backend.sh` espera Maven em `/tmp/apache-maven-3.9.9` |
| Git | ✅ OK | Branch `dev` ativa, working tree limpa |
| `node_modules/` | ❌ Vazio | `store/` e `dashboard/` sem dependências instaladas |
| Arquivos `.env` | ❌ Ausentes | Raiz, `store/` e `dashboard/` (bug documentado na MEMORIA de 2026-06-18: tela branca sem `VITE_API_URL`) |

### Versões oficiais do projeto (`.tool-versions.md`)
- Docker Engine: 29.1.5 (Docker Compose: v2 plugin)
- Java: 21 (LTS) / Maven: 3.9.6 (o `scripts/backend.sh` referencia 3.9.9 em `/tmp`)
- Spring Boot: 3.2.1 / PostgreSQL: 16 (imagem `postgres:16-alpine`)
- Node.js: LTS

## Decisões do Usuário (2026-10-11)
1. **Docker:** ativar integração WSL2 do Docker Desktop (ação manual do usuário no Windows)
2. **Java/Maven:** instalar tudo (backend entra no ambiente)
3. **Node.js:** LTS atual via nvm

## Etapas de Execução

### Etapa 0 — Docker (depende de ação manual do usuário)
- [x] Usuário abre Docker Desktop → Settings → Resources → WSL Integration → ativa para a distro **Ubuntu**
- [x] Validar com `docker info` e `docker compose version` dentro do WSL
- [x] Integração ativa; grupo `docker` adicionado ao usuário `dias`

### Etapa 1 — Node.js LTS via nvm
- [x] Instalar nvm (script oficial de instalação)
- [x] `nvm install --lts` → `nvm use --lts` → `nvm alias default lts/*`
- [x] Validar: `node --version` (v24.21.0) e `npm --version` (11.19.0)

### Etapa 2 — Java 21 + Maven
- [x] `sudo apt-get update && sudo apt-get install -y openjdk-21-jdk-headless` (OpenJDK 21.0.12, executado pelo usuário)
- [x] Baixar Apache Maven 3.9.9 para `/tmp/apache-maven-3.9.9` (caminho exato esperado por `scripts/backend.sh`)
- [x] Adicionar ao PATH no `~/.bashrc`:
      `export PATH=/tmp/apache-maven-3.9.9/bin:$PATH`
- [x] Validar: `java -version` (21) e `mvn --version` (3.9.9)

### Etapa 3 — Criar os 3 arquivos `.env`
Baseado em `docs/MEMORIA.md` e `docker-compose.yml` (que lê `${SPRING_PROFILES_ACTIVE}` e `${STORAGE_LOCAL_BASE_URL}` SEM default):

- [x] `.env` (raiz) — criado (DB_USER, DB_PASSWORD, DB_NAME, SPRING_PROFILES_ACTIVE=dev, STORAGE_LOCAL_BASE_URL)
      ⚠️ NÃO criar `.env` dentro de `backend/` (container Spring lê as vars injetadas pelo compose)
- [x] `store/.env` — criado (`VITE_API_URL=http://localhost:8000`)
- [x] `dashboard/.env` — criado (`VITE_API_URL=http://localhost:8000`)

### Etapa 4 — Instalar dependências dos frontends
- [x] `cd store && npm install`
- [x] `cd dashboard && npm install`
- [x] Validar que `node_modules/.bin/vite` existe em ambos

### Etapa 5 — Subir banco e validar
- [x] `docker compose up -d db` — executado pelo usuário (permissão Docker restrita à sessão do terminal do usuário)
- [x] `docker compose ps` → serviço `db` **healthy** (`atelie_db`, postgres:16-alpine, porta 5432)
- [x] `docker compose logs db` → sem erros
- [x] `npm run typecheck` em `store/` e `dashboard/` → exit 0
- [x] `npm run lint` em `store/` e `dashboard/` → exit 0

## Resultado Final (2026-10-11)

Ambiente de desenvolvimento 100% funcional:
- Docker: CLI 29.8.2 + Compose v5.5.1 (integração WSL2 ativa)
- Node.js v24.21.0 (LTS) + npm 11.19.0 (nvm, alias default)
- OpenJDK 21.0.12 + Apache Maven 3.9.9 (`/tmp/apache-maven-3.9.9`)
- 3 arquivos `.env` criados (raiz, store, dashboard)
- `store` e `dashboard` com dependências instaladas, typecheck e lint verdes
- PostgreSQL 16 rodando via Docker (`docker compose up -d db`), serviço `db` healthy

## Arquivos a Criar/Modificar
- `~/.bashrc` (apenas adicionar PATH do Maven)
- `.env` (raiz) — NOVO
- `store/.env` — NOVO
- `dashboard/.env` — NOVO
- NÃO modificar: `docker-compose.yml`, `scripts/*`, configs de lint, backend, testes

## Restrições
- Branch `dev` (já ativa)
- Tolerância zero a `any`/`@ts-ignore` (não se aplica aqui, mas regra vigente)
- NÃO modificar testes nem configs (`eslint`, `checkstyle`, `pmd`, `pre-push`)
- Commits atômicos (se houver commit — arquivos `.env` provavelmente são `.gitignore`d; verificar antes)
- Se Docker não subir, não prosseguir com validação de banco

## Critérios de Aceitação
- `docker info` e `docker compose version` funcionam no WSL
- `node --version` (LTS), `npm --version`, `java -version` (21), `mvn --version` (3.9.9)
- Os 3 arquivos `.env` existem com os valores acima
- `docker compose ps` mostra `db` healthy
- `store` e `dashboard` têm `node_modules` completo e `typecheck`/`lint` verdes

## Lições/Referências
- **MEMORIA 2026-06-18:** sem `.env` com `VITE_API_URL` → tela branca em store/dashboard (`axios.create({ baseURL: undefined + '/api' })`)
- **MEMORIA:** `docker compose restart` NÃO recarrega `.env`; usar `up -d`
- **docker-compose.yml:** `STORAGE_LOCAL_PATH` é hardcoded `/uploads` no container (não derivar do `.env`)
