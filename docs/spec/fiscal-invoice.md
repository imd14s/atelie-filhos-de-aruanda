# 🧾 Fiscal & Invoice - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Fiscal & Invoice** é responsável pela emissão de notas fiscais eletrônicas (NF-e/NFC-e) para pedidos pagos. Suporta múltiplos provedores fiscais (Tiny, Bling, ENotas) com arquitetura baseada em strategy pattern, integração automática com o fluxo de checkout e validação de documentos (CPF/CNPJ).

### Problemas Resolvidos

- Processo manual na emissão de notas fiscais
- Dificuldade em trocar de provedor fiscal sem alterar código
- Falta de rastreabilidade das notas emitidas
- Integração complexa com múltiplos ERPs
- Sem validação de CPF/CNPJ antes da emissão

### Objetivos

1. Emitir notas fiscais automaticamente após pagamento aprovado
2. Suportar múltiplos provedores (Tiny, Bling, ENotas) via Factory Pattern
3. CRUD de configurações fiscais via endpoints ADMIN
4. Document validation (CPF/CNPJ) antes da emissão
5. URL do PDF/XML da NF armazenada no pedido

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant A as Admin Dashboard
    participant B as Backend API
    participant DB as Banco de Dados
    participant FP as Provedor Fiscal
    participant W as Webhook

    Note over A, B: Fluxo 1: Configuração
    A->>B: POST /api/fiscal-integrations
    B->>DB: Salva config do provedor
    A->>B: GET /api/fiscal-integrations
    B-->>A: Lista de integrações ativas

    Note over W, B: Fluxo 2: Emissão Automática
    W->>B: Webhook payment.approved
    B->>DB: Busca Order + dados do cliente
    B->>B: Valida documento (CPF/CNPJ)
    B->>FP: Envia dados para NF
    FP-->>B: URL da NF (PDF/XML)
    B->>DB: Salva invoiceUrl na Order

    Note over A, B: Fluxo 3: Gestão
    A->>B: PUT /api/fiscal-integrations/{id}
    B->>DB: Atualiza configuração
    A->>B: DELETE /api/fiscal-integrations/{id}
    B->>DB: Remove configuração
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | InvoiceService, FiscalIntegrationService, FiscalProviderFactory, strategies |
| **dashboard (admin)** | Gestão de integrações fiscais |

## APIs REST

### Fiscal Integrations (`/api/fiscal-integrations`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/fiscal-integrations` | Listar integrações fiscais |
| POST | `/api/fiscal-integrations` | Criar integração fiscal |
| PUT | `/api/fiscal-integrations/{id}` | Atualizar integração |
| DELETE | `/api/fiscal-integrations/{id}` | Remover integração |

### Document Validation (`/api/documents/validate`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/documents/validate` | Validar CPF ou CNPJ |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `InvoiceService` | Orquestra emissão de notas fiscais pós-pagamento |
| `FiscalIntegrationService` | CRUD de configurações fiscais |
| `FiscalProviderFactory` | Factory para provedores (Tiny, Bling, ENotas) |
| `TinyFiscalStrategy` | Integração Tiny |
| `BlingFiscalStrategy` | Integração Bling |
| `ENotasFiscalStrategy` | Integração ENotas |
| `DocumentValidationService` | Validação de CPF/CNPJ |

## Provedores Suportados

| Provider | API Key Needed | Tipo |
|----------|---------------|------|
| Tiny | Sim | ERP |
| Bling | Sim | ERP |
| ENotas | Sim | API Fiscal |

## Regras de Negócio

### 1. Emissão Automática

- Nota fiscal emitida automaticamente quando webhook de pagamento aprovado é recebido
- Apenas uma NF por pedido
- NF emitida apenas se Order status = PAID
- Documento do cliente validado antes da emissão via DocumentValidationService

### 2. Document Validation

- CPF: validação por módulo 11
- CNPJ: validação por módulo 11
- Retorna `valid: true/false` com tipo do documento

### 3. Dados da NF

- Razão social da loja (configurada no provedor)
- CPF/CNPJ do cliente (validado)
- Endereço de entrega
- Itens do pedido com SKU, quantidade, valor unitário
- CFOP configurável

### 4. Cancelamento

- Apenas notas com status "autorizada" podem ser canceladas
- Cancelamento requer justificativa
- Estorno automático se pagamento estornado

### 5. Armazenamento

- URL do PDF da NF armazenada na Order
- URL do XML disponível para download
- Retenção configurável (padrão: 5 anos)

## Request / Response Examples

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

- **FiscalIntegrationsPage**: CRUD de configurações fiscais (seleção de provedor, inserção de API Key)
- **DocumentValidation**: Utilitário de validação de CPF/CNPJ

## Security Considerations

- Endpoints de integração protegidos por role ADMIN
- API Keys de provedores armazenadas com criptografia
- Document validation é público mas rate limited
- Logs de emissão registrados para auditoria fiscal

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `FISCAL_PROVIDER` | Provider ativo (tiny, bling, enotas) | Sim |
| `TINY_API_KEY` | API Key Tiny | Condicional |
| `BLING_API_KEY` | API Key Bling | Condicional |
| `ENOTAS_API_KEY` | API Key ENotas | Condicional |
| `FISCAL_DEFAULT_CFOP` | CFOP padrão para operações | Não |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🧾 Fiscal & Invoice
- **Arquivo:** `docs/spec/fiscal-invoice.md`
- **Domínio:** Fiscal
- **Descrição:** Emissão de notas fiscais, gestão de integrações (Tiny, Bling, ENotas) e validação de documentos
```
