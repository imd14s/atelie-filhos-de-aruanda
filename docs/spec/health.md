# 🏥 Health & System - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Health & System** é responsável pelo monitoramento de saúde da aplicação, verification de dependências externas (banco, serviços), caching e cleanup de dados. Fornece endpoints de healthcheck para load balancers e监控系统.

### Problemas Resolvidos

- Sem verificação de saúde da aplicação
- Dificuldade em diagnosticar falhas
- Cache não gerenciado
- Dados temporários não removidos
- Sem status de dependências

### Objetivos

1. Healthcheck da aplicação
2. Verificação de dependências
3. Gestão de cache
4. Jobs de cleanup
5. Métricas do sistema

## APIs REST

### Health (`/api/health`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/health` | Healthcheck simples |
| GET | `/api/health/detailed` | Healthcheck detalhado |

### Cache (`/api/admin/cache`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/cache` | Listar caches |
| DELETE | `/api/admin/cache/{name}` | Limpar cache específico |
| DELETE | `/api/admin/cache` | Limpar todos os caches |

### Document Validation (`/api/documents`) - RBAC: PUBLIC

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/documents/validate` | Validar CPF/CNPJ |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `HealthService` | Verificação de saúde |
| `CleanupJob` | Jobs de limpeza |
| `CacheService` | Gestão de cache |

## Regras de Negócio

### 1. Healthcheck

- Verifica banco de dados
- Verifica serviços externos
- Retorna status: OK, DEGRADED, DOWN

### 2. Detailed Health

```json
{
  "status": "OK",
  "timestamp": "2026-04-16T10:00:00Z",
  "uptime": "24h 30m",
  "dependencies": {
    "database": "OK",
    "redis": "OK",
    "externalApi": "OK"
  },
  "metrics": {
    "memory": "45%",
    "cpu": "12%"
  }
}
```

### 3. Cache

| Cache | Descrição |
|-------|-----------|
| `products` | Cache de produtos |
| `categories` | Cache de categorias |
| `config` | Cache de configurações |
| `user_sessions` | Sessions de usuário |

### 4. Cleanup Jobs

- Remove dados temporários
- Limpa logs antigos
- Remove sessões expiradas
- Executado diariamente

### 5. Document Validation

- Validação de CPF (módulos 11)
- Validação de CNPJ (módulos 11)
- Retorna se válido/inválido

## Request/Response Examples

### GET /api/health
```
OK
```

### GET /api/health/detailed
```json
{
  "status": "OK",
  "version": "1.0.0",
  "environment": "production",
  "database": {
    "status": "OK",
    "latency": "15ms"
  },
  "memory": {
    "used": "512MB",
    "total": "1024MB",
    "percentage": 50
  }
}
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

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `HEALTH_CHECK_INTERVAL` | Intervalo de check (segundos) | Não |
| `CACHE_TTL_MINUTES` | TTL do cache (minutos) | Não |
| `CLEANUP_SCHEDULE` | Cron de cleanup | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Healthcheck retorna OK
- [CF] Database OK
- [CF] Limpar cache específico

### Cenários de Falha
- [FI] Database indisponível → DEGRADED
- [FI] Serviço externo falhou → DEGRADED

---

## Bloco para MASTER_INDEX.md

```markdown
### 🏥 Health & System
- **Arquivo:** `docs/spec/health.md`
- **Domínio:** Infrastructure
- **Descrição:** Healthcheck, cache, cleanup e validação de documentos
```
