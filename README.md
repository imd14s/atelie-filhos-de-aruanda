# Ateliê Filhos de Aruanda — E-commerce

## Versão Atual: `aruanda_versão_0.4.3`

---

## 📋 Índice

1. [Visão Geral do Projeto](#visão-geral-do-projeto)
2. [Stack Tecnológica](#stack-tecnológica)
3. [Estrutura do Repositório](#estrutura-do-repositório)
4. [Histórico de Versões](#histórico-de-versões)
5. [Branches](#branches)
6. [Configuração do Ambiente](#configuração-do-ambiente)
7. [Scripts de Validação e Testes](#scripts-de-validação-e-testes)
8. [Pipeline de Validação Pré-Push](#pipeline-de-validação-pré-push)
9. [Comandos Rápidos](#comandos-rápidos)
10. [Regras de Branch](#regras-de-branch)

---

## Visão Geral do Projeto

Projeto de e-commerce completo composto por três módulos principais:

| Módulo | Descrição | Stack |
|--------|-----------|-------|
| **Backend** | API REST (Clean Architecture / Hexagonal) | Java 21 + Spring Boot 3.2.1 + Maven |
| **Store** | Frontend da loja (consumidor final) | React + Vite + TypeScript |
| **Dashboard** | Painel administrativo | React + Vite + TypeScript + Tailwind CSS |

---

## Stack Tecnológica

| Tecnologia | Versão | Uso |
|------------|--------|-----|
| Java | 21 (LTS) | Backend |
| Spring Boot | 3.2.1 | Backend |
| Maven | 3.9.6 | Build backend |
| PostgreSQL | 16 | Banco de dados (Docker) |
| Docker Engine | 29.1.5 | Containers |
| Docker Compose | v2 plugin | Orquestração |
| Node.js | LTS | Frontend |
| React | - | Store + Dashboard |
| TypeScript | - | Store + Dashboard |
| Vite | - | Build frontend |
| Tailwind CSS | - | Estilização (Dashboard) |

---

## Estrutura do Repositório

```
AtelieFilhosDeAruanda-/
├── backend/          # API REST (Java/Spring Boot)
├── store/            # Frontend da loja (React/Vite)
├── dashboard/        # Painel administrativo (React/Vite/Tailwind)
├── scripts/          # Scripts de validação automática
├── docs/             # Documentação técnica
├── task/             # Tasks e tarefas de desenvolvimento
├── docker-compose.yml # Orquestração de produção (DB + Backend)
├── docker-compose.local.yml # Stack local isolada (DB + Backend, sem Traefik)
├── .env              # Variáveis de ambiente
└── CLAUDE.md         # Regras do agente de IA
```

---

## Histórico de Versões

| Branch | Versão | Status |
|--------|--------|--------|
| `aruanda_versão_0.1` | 0.1 | Finalizada |
| `aruanda_versão_0.2` | 0.2 | Finalizada |
| `aruanda_versão_0.3` | 0.3 | Finalizada |
| `aruanda_versão_0.3.1` | 0.3.1 | Finalizada |
| `aruanda_versão_0.3.2` | 0.3.2 | Finalizada |
| `aruanda_versão_0.3.3` | 0.3.3 | Finalizada |
| `aruanda_versão_0.4` | 0.4 | Finalizada |
| `aruanda_versão_0.4.1` | 0.4.1 | Finalizada |
| `aruanda_versão_0.4.2` | 0.4.2 | Finalizada |
| **`aruanda_versão_0.4.3`** | **0.4.3** | **Atual (dev)** |
| `fix/label-generation-flow` | - | Bugfix |
| `fix/affiliate-coupon-self-contained` | - | Bugfix |

---

## Branches

| Branch | Propósito | Regras de Merge |
|--------|-----------|-----------------|
| **`dev`** | Desenvolvimento ativo — implementação de novas funcionalidades, testes e ajustes | Merge via PR aprovado |
| **`main`** | **Produção** — código estável e deployado | **NUNCA** merge sem todos os testes passando 100% |
| `aruanda_versão_*` | Snapshot de cada versão entregue (preservação histórica) | Somente leitura |
| `fix/*` | Branches de correção de bugs específicos | Merge com `dev` após validação |

> ⚠️ **REGRA ABSOLUTA:** Nunca faça merge direto na `main` sem executar todos os testes e todos passarem verdes.

---

## Configuração do Ambiente

### 1. Banco de Dados (Docker)

O banco PostgreSQL roda via Docker Compose em modo dev:

```bash
# Subir apenas o banco de dados
docker compose up -d db

# Verificar status
docker compose ps

# Logs do banco
docker compose logs db
```

O banco expõe a porta `5432` apenas no loopback (`127.0.0.1`).

Para subir **banco + backend localmente** sem Traefik, use o compose local isolado. O comando abaixo derruba e sobe tudo de novo, já rebuildando a imagem do backend:

```bash
docker compose -f docker-compose.local.yml down && docker compose -f docker-compose.local.yml up -d --build
```

> No PowerShell 5.1, troque `&&` por `;`. Para apagar também o banco local, use `down -v` no primeiro comando. A stack local usa o projeto `atelie-local` e não interfere nos containers de produção.

### 2. Variáveis de Ambiente (.env)

O arquivo `.env` na raiz do projeto é lido pelos arquivos compose (`docker-compose.yml` e `docker-compose.local.yml`) e injetado nos containers. **NÃO crie `.env` dentro de `backend/`** — o container Spring lê variáveis de ambiente injetadas pelo compose.

```bash
# Copie o .env existente ou crie um novo com as variáveis abaixo
cp .env .env.backup  # (se já existir)
```

#### Variáveis obrigatórias para dev

| Variável | Descrição | Valor padrão (dev) |
|----------|-----------|---------------------|
| `SPRING_PROFILES_ACTIVE` | Perfil do Spring Boot | `dev` |
| `DB_USER` | Usuário do PostgreSQL | `atelie_user` |
| `DB_PASSWORD` | Senha do PostgreSQL | `<senha-forte>` |
| `DB_NAME` | Nome do banco de dados | `atelie_db` |
| `DB_URL` | JDBC URL (host `db` = nome do serviço compose) | `jdbc:postgresql://db:5432/atelie_db` para backend `jdbc:postgresql://localhost:5432/atelie_db`|
| `FRONTEND_URL` | URL da store (para CORS) | `http://localhost:5173` |
| `BACKEND_URL` | URL da API | `http://localhost:8000` |
| `CORS_ALLOWED_ORIGINS` | Origens permitidas (CORS) | `http://localhost:5173,http://localhost:3000` |
| `GOOGLE_SHOPPING_BASE_URL` | Base URL do feed Google Shopping | `http://localhost:5173` |
| `STORAGE_LOCAL_BASE_URL` | URL base do storage local | `http://localhost:8000/api/local-media` |
| `ADMIN_EMAIL` | E-mail do usuário administrador inicial | `<email-do-admin>` |
| `ADMIN_PASSWORD` | Senha do usuário administrador inicial | `<defina-uma-senha-forte>` |
| `JWT_SECRET` | Chave de assinatura JWT (256-bit hex) | *(gerar nova para prod)* |
| `ENCRYPTION_KEY` | Chave de criptografia AES (base64) | *(gerar nova para prod)* |
| `SPRING_DOC_ENABLED` | Habilitar Swagger (dev) | `true` |

#### Variáveis de serviços externos (dev/sandbox)

| Variável | Descrição |
|----------|-----------|
| `MELHORENVIO_MODE` | Modo da Melhor Envio (`prod` ou `sandbox`) |
| `MELHORENVIO_API_KEY` | Token de autenticação da Melhor Envio |
| `MERCADOPAGO_MODE` | Modo do Mercado Pago (`prod` ou `sandbox`) |
| `MP_API_URL` | URL base da API Mercado Pago |
| `MERCADOPAGO_SANDBOX_ACCESS_TOKEN` | Token sandbox (testes) |
| `MERCADOPAGO_SANDBOX_PUBLIC_KEY` | Chave pública sandbox |
| `MERCADOPAGO_PRODUCTION_ACCESS_TOKEN` | Token produção |
| `MERCADOPAGO_PRODUCTION_PUBLIC_KEY` | Chave pública produção |
| `MERCADOPAGO_WEBHOOK_SECRET` | Segredo do webhook Mercado Pago |
| `MAIL_USERNAME` | Usuário SMTP (e-mail transacional) |
| `MAIL_PASSWORD` | Senha SMTP |
| `GOOGLE_CLIENT_ID` | Client ID do Google OAuth |
| `GEMINI_API_KEY` | Chave da API Gemini |
| `FISCAL_API_KEY` | Chave da API fiscal (NF-e) |

> ⚠️ **Segurança:** Nunca commite o `.env` real. O `.gitignore` já exclui este arquivo.

### 3. Backend (Java/Spring Boot)

```bash
cd backend

# Compilar
mvn clean compile

# Rodar localmente (precisa do DB rodando via Docker)
mvn spring-boot:run

# A API estará disponível em: http://localhost:8000
```

### 4. Store (Frontend da Loja)

```bash
cd store

# Instalar dependências
npm ci

# Rodar em modo dev
npm run dev

# A loja estará disponível em: http://localhost:5173
```

### 5. Dashboard (Painel Administrativo)

```bash
cd dashboard

# Instalar dependências
npm ci

# Rodar em modo dev
npm run dev

# O dashboard estará disponível em: http://localhost:3000
```

---

## Scripts de Validação e Testes

Todos os scripts ficam na pasta `scripts/` e são executados da raiz do projeto.

### Script de Validação do Backend

```bash
./scripts/backend.sh
```

Executa em sequência:
1. Compilação limpa (`mvn clean compile`)
2. Suíte de testes com fail-fast (`mvn test -ff -Dspring.profiles.active=test`)
3. Verificação estática — Checkstyle e PMD

### Script de Validação da Store

```bash
./scripts/store.sh
```

Executa em sequência:
1. Instalação de dependências (se necessário)
2. Typecheck TypeScript
3. Linter (ESLint)
4. Testes unitários
5. Build de produção

### Script de Validação do Dashboard

```bash
./scripts/dashboard.sh
```

Executa em sequência:
1. Instalação de dependências (se necessário)
2. Typecheck TypeScript
3. Linter (ESLint)
4. Testes unitários (exceto E2E)
5. Build de produção

### Script de Limpeza

```bash
./scripts/cleanup.sh
```

Remove arquivos temporários (`.log`, `debug-*.png`, diretórios vazios).

---

## Pipeline de Validação Pré-Push

O `pre-push.sh` é o guardião central — orquestra a validação de todos os módulos antes de cada push.

### Configuração

```bash
# Após clonar o repositório (Git Bash/WSL)
chmod +x scripts/pre-push.sh
```

### O que é verificado

| Passo | Módulo | Verificações |
|-------|--------|--------------|
| 0 | Geral | Limpeza de temporários |
| 1 | Backend | Compilação + Testes + Checkstyle + PMD |
| 2 | Store | Typecheck + Lint + Testes + Build |
| 3 | Dashboard | Typecheck + Lint + Testes + Build |
| 4 | Git | Arquivos não commitados |

### Execução manual

```bash
# Validação completa (todos os módulos)
./scripts/pre-push.sh

# Validação individual
./scripts/backend.sh
./scripts/store.sh
./scripts/dashboard.sh
```

> Se qualquer verificação falhar, o push é **bloqueado automaticamente**.

---

## Comandos Rápidos

| Ação | Comando |
|------|---------|
| Subir banco de dados | `docker compose up -d db` |
| Derrubar e subir compose local (DB + backend) | `docker compose -f docker-compose.local.yml down && docker compose -f docker-compose.local.yml up --build` |
| Subir backend (dev) | `cd backend && mvn spring-boot:run` |
| Subir store (dev) | `cd store && npm run dev` |
| Subir dashboard (dev) | `cd dashboard && npm run dev` |
| Rodar todos os testes | `./scripts/pre-push.sh` |
| Testar backend | `./scripts/backend.sh` |
| Testar store | `./scripts/store.sh` |
| Testar dashboard | `./scripts/dashboard.sh` |
| Typecheck store | `cd store && npm run typecheck` |
| Typecheck dashboard | `cd dashboard && npm run typecheck` |
| Lint store | `cd store && npm run lint` |
| Lint dashboard | `cd dashboard && npm run lint` |
| Build store | `cd store && npm run build` |
| Build dashboard | `cd dashboard && npm run build` |
| Testar Google Shopping feed | `curl -i 'http://localhost:8000/api/products/feed/google-shopping'` |
| Sitemap | `https://mundodearuanda.com.br/sitemap.xml` |

---

## Regras de Branch

1. **`dev`** — Branch de desenvolvimento. Todas as novas funcionalidades e correções devem ser implementadas aqui.
2. **`main`** — Branch de produção. **Nunca** faça merge sem executar todos os testes e todos passarem verdes.
3. **`aruanda_versão_*`** — Snapshot histórico. São preservadas como registro de versões entregues.
4. **`fix/*`** — Branches de correção. Merge com `dev` após validação.
5. Nunca crie commits diretamente na `main`.
6. Toda task deve ter sua própria branch derivada de `dev`.

---

## 📚 Documentação Adicional

- [AGENTS.md](./AGENTS.md) — Regras do agente de IA
- [CLAUDE.md](./CLAUDE.md) — Regras do agente de IA via CLI
- [scripts/pre-push.sh](./scripts/pre-push.sh) — Pipeline de validação pré-push
- [docs/](./docs/) — Documentação técnica do projeto
