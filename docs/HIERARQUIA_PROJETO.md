# Hierarquia do Projeto - Fonte de Verdade

## Visão Geral
Este documento define a hierarquia de dependência e fontes de verdade do projeto Ateliê Filhos de Aruanda. Todo o desenvolvimento deve respeitar esta ordem de prioridade.

## Hierarquia (Ordem de Prioridade)

```
┌─────────────────────────────────────────────────────────────────────────────┐
│  🏛️ HIERARQUIA DO PROJETO (Fonte de Verdade)                               │
├─────────────────────────────────────────────────────────────────────────────┤
│                                                                             │
│  1º BANCO DE DADOS (db)                                                    │
│     └─> Estrutura, migrations, schemas, constraints                        │
│     └─> Nunca alterado sem justificativa técnica documentada               │
│     └─> Local: backend/src/main/resources/db/migration/                   │
│                                                                             │
│  2º TESTES DO PROJETO BACKEND (backend tests)                              │
│     └─> Testes unitários, integração, DDT (Data-Driven Testing)          │
│     └─> Definem comportamento esperado da API                             │
│     └─> Local: backend/src/test/java/                                     │
│                                                                             │
│  3º PROJETO BACKEND (Java 21 / Spring Boot)                               │
│     └─> API REST, serviços, entidades, repositorios                      │
│     └─> Implementação de regras de negócio                                 │
│     └─> Local: backend/src/main/java/                                     │
│                                                                             │
│  4º TESTES DOS PROJETOS FRONTEND (frontend tests)                         │
│     └─> Testes de componentes, integração, E2E                          │
│     └─> Validam UI/UX e interações                                        │
│     └─> Local: store/src/, dashboard/src/ (testes)                        │
│                                                                             │
│  5º PROJETOS FRONTEND (React / TypeScript)                                │
│     └─> Dashboard (dashboard/)                                              │
│     └─> Store (store/)                                                      │
│     └─> Devem refletir comportamento do backend                          │
│                                                                             │
└─────────────────────────────────────────────────────────────────────────────┘
```

## Regras de Ouro

### 1. Banco de Dados é Fonte de Verdade
- Qualquer alteração no schema deve ser justifica e documentada
- Migrations devem ser versionadas e nunca removidas
- Constraints (unique, foreign key, check) são invioláveis

### 2. Backend Define a Contrato
- Frontend NÃO pode assumir comportamento diferente do backend
- API REST é a única comunicação válida entre frontend e backend
- Nunca criar "atalhos" no frontend que contornem a API

### 3. TestesBackend São Autoridade
- Testes DDT definem comportamento esperado
- Se teste falha, implementação está errada (não o teste)
- Antes de implementar, consulte os testes existentes

### 4. Fluxo TDD Obrigatório
1. Consultar testes existentes para entender comportamento
2. Se não existe teste, criar teste PRIMEIRO
3. Implementar até teste passar
4. Executar toda a suite de testes
5. Validar no pre-push.sh

## Executando Testes

### Backend
```bash
cd backend
mvn test                    # Executa todos os testes
mvn test -Dtest=ClassName  # Executa classe específica
```

### Store
```bash
cd store
npm test                    # Executa testes

cd dashboard
npm test                    # Executa testes
```

## Pipeline de Validação (pre-push.sh)

O script `pre-push.sh` garante a ordem de validação:

1. ✅ Backend (compile) - Garante que Java compila
2. ✅ Store (typecheck + lint + build)
3. ✅ Dashboard (typecheck + lint + build)

> ⚠️ **IMPORTANTE**: O pre-push.sh NUNCA deve ser modificado sem autorização explícita do proprietário do projeto.

## Estrutura de Diretórios

```
AtelieFilhosDeAruanda-/
├── .agents/                    # Skills e configurações de IA
├── docs/                       # Documentação do projeto
│   ├── MAP_BACKEND.md         # Mapa do backend
│   ├── MAP_DASHBOARD.md       # Mapa do dashboard
│   ├── MAP_STORE.md           # Mapa da store
│   ├── MAP_SCHEMA.md          # Schema do banco
│   └── MASTER_INDEX.md        # Índice principal
├── backend/                    # Projeto Backend (Java 21)
│   └── src/
│       ├── main/              # Código fonte
│       │   ├── java/          # API, Services, Entities
│       │   └── resources/     # application.yml, db/migration
│       └── test/              # Testes (fonte de verdade)
│           └── java/          # Testes DDT, integração
├── dashboard/                  # Dashboard (React)
│   └── src/
│       ├── pages/            # Páginas
│       ├── components/       # Componentes
│       └── services/         # Serviços API
├── store/                      # Store (React)
│   └── src/
├── scripts/                    # Scripts de automação
│   └── pre-push.sh            # Pipeline de validação
└── README.md                  # Ponto de entrada
```

## Padrões de Código

- **Idioma**: Todo código em **inglês**
- **Naming**: camelCase para variáveis e funções
- **Nomes**: Sempre descritivos (nunca usar apenas uma letra)
- **Comentários**: Explique cada função (o que faz, o que espera, o que retorna)
- **UI/UX**: Siga regras em `.agents/skills/ui-ux.md`
- **Testes**: Siga fluxo TDD em `.agents/skills/ddt.md`