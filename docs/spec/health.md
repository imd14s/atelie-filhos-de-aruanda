# 🏥 Health & System - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Health & System** é responsável pelo monitoramento de saúde da aplicação, verificação de dependências (banco de dados), cache refresh, cleanup de mídia órfã e validação de documentos (CPF/CNPJ). Fornece endpoints de healthcheck para load balancers e ferramentas de monitoramento.

### Problemas Resolvidos

- Sem verificação de saúde da aplicação para load balancers
- Dificuldade em diagnosticar falhas em dependências
- Cache desatualizado sem mecanismo de refresh
- Mídia órfã acumulada sem cleanup
- Sem validação de documentos (CPF/CNPJ)

### Objetivos

1. Healthcheck público da aplicação
2. Verificação de dependências (database, serviços externos)
3. Cache refresh via endpoint ADMIN
4. Cleanup de mídia órfã via endpoint ADMIN
5. Validação de CPF/CNPJ (document validation)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant L as Load Balancer
    participant C as Cliente
    participant B as Backend API
    participant DB as Banco de Dados
    participant A as Admin Dashboard

    Note over L, B: Healthcheck
    L->>B: GET /api/health
    B->>DB: Ping database
    B-->>L: 200 OK (ou 503 DEGRADED)

    Note over A, B: Cache Refresh
    A->>B: POST /api/admin/cache/refresh
    B->>B: Limpa todos os caches
    B-->>A: 200 OK

    Note over A, B: Media Cleanup
    A->>B: POST /api/admin/media/cleanup-orphans
    B->>DB: Busca mídia sem referência
    B->>B: Remove arquivos órfãos
    B-->>A: 200 OK + contagem

    Note over C, B: Document Validation
    C->>B: POST /api/documents/validate
    B->>B: Valida CPF/CNPJ (módulo 11)
    B-->>C: { valid: true/false }
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | HealthService, CacheService, CleanupJob, DocumentValidationService |
| **dashboard (admin)** | Cache refresh, media cleanup triggers |

## APIs REST

### Health (`/api/health`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/health` | Healthcheck simples da aplicação |

### Cache Admin (`/api/admin/cache`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/admin/cache/refresh` | Refrescar todos os caches |

### Media Admin (`/api/admin/media`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/admin/media/cleanup-orphans` | Limpar mídia órfã (sem referência) |

### Document Validation (`/api/documents/validate`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/documents/validate` | Validar CPF ou CNPJ |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `HealthService` | Verificação de saúde (database ping) |
| `CacheService` | Gestão e refresh de cache |
| `CleanupJob` | Jobs de limpeza (mídia órfã) |
| `DocumentValidationService` | Validação de CPF/CNPJ |

## Regras de Negócio

### 1. Healthcheck

- Verifica conectividade com banco de dados (ping)
- Retorna HTTP 200 se OK, 503 se degradado
- Sem autenticação (público para load balancers)

### 2. Cache Refresh

- Limpa todos os caches do sistema (products, categories, config, sessions)
- Apenas ADMIN pode executar
- Usado após alterações em configurações ou dados mestres

### 3. Media Cleanup

- Remove arquivos de mídia que não possuem referência em produtos, blog, etc.
- Apenas ADMIN pode executar
- Retorna contagem de itens removidos

### 4. Document Validation

- CPF: validação por módulo 11
- CNPJ: validação por módulo 11
- Endpoint público, útil para formulários de cadastro

## Request / Response Examples

### GET /api/health
```
OK
```

### POST /api/documents/validate
```json
{
  "document": "12345678901",
  "type": "CPF"
}
```
```json
{
  "valid": true,
  "document": "12345678901",
  "type": "CPF"
}
```

## Frontend Components

### Dashboard Admin

- **SystemHealthPage**: Botões para cache refresh e media cleanup
- **DocumentValidationTool**: Utilitário de validação de documentos

## Security Considerations

- Healthcheck público (necessário para load balancers)
- Cache refresh e media cleanup protegidos por role ADMIN
- Document validation é público mas rate limited

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `HEALTH_CHECK_INTERVAL` | Intervalo de check (segundos) | Não |
| `CACHE_TTL_MINUTES` | TTL do cache (minutos) | Não |
| `CLEANUP_SCHEDULE` | Cron de cleanup automático | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🏥 Health & System
- **Arquivo:** `docs/spec/health.md`
- **Domínio:** Infrastructure
- **Descrição:** Healthcheck, cache refresh, media cleanup e validação de documentos
```
