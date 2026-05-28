# 🧾 Fiscal & Invoice - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Fiscal & Invoice** é responsável pela emissão de notas fiscais eletrônicas (NF-e/NFC-e) para pedidos pagos. Suporta múltiplos provedores fiscais (Tiny, Bling, ENotas) e integração automática com o fluxo de checkout.

### Problemas Resolvidos

- Manual na emissão de notas fiscais
- Dificuldade em trocar de provedor fiscal
- Falta de rastreabilidade das Notas Fiscais
- Integração complexa com múltiplos ERPs

### Objetivos

1. Emitir notas fiscais automaticamente após pagamento aprovado
2. Suportar múltiplos provedores (Tiny, Bling, ENotas)
3. Permitir cancelamento de notas fiscais
4. Armazenar URLs das notas emitidas
5. Gestão de configurações fiscais via Admin

## Fluxo de Integração

```mermaid
sequenceDiagram
    participant B as Backend API
    participant FP as Provedor Fiscal
    participant DB as Banco de Dados
    participant A as Admin Dashboard

    Note over B, DB: Fluxo 1: Configuração
    A->>B: POST /api/fiscal-integrations
    B->>DB: Salva configuração do provedor

    Note over B, B: Fluxo 2: Emissão Automática
    B->>B: Webhook payment.approved
    B->>DB: Busca Order + dados itens
    B->>FP: Envia dados NF
    FP-->>B: URL da NF (PDF/XML)
    B->>DB: Salva invoiceUrl

    Note over A, B: Fluxo 3: Gestão Admin
    A->>B: GET /api/fiscal-integrations
    B-->>A: Lista de integrações
    A->>B: DELETE /api/fiscal-integrations/{id}
    B->>DB: Remove configuração
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | InvoiceService, FiscalProviderFactory, FiscalController |
| **dashboard-admin** | Gestão de integrações fiscais |

## APIs REST

### Fiscal Integration (`/api/fiscal-integrations`) - RBAC: ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/fiscal-integrations` | Listar integrações |
| POST | `/api/fiscal-integrations` | Criar integração |
| PUT | `/api/fiscal-integrations/{id}` | Atualizar integração |
| DELETE | `/api/fiscal-integrations/{id}` | Remover integração |

### Invoice (Automático)

- **Emissão**: Automática via webhook de pagamento aprovado
- **Cancelamento**: Via OrderService ou Admin

## Services

| Service | Responsabilidade |
|---------|------------------|
| `InvoiceService` | Orquestra emissão de notas fiscais |
| `FiscalIntegrationService` | Gestão de configurações fiscais |
| `FiscalProviderFactory` | Factory para provedores (Tiny, Bling, ENotas) |
| `TinyFiscalStrategy` | Integração Tiny |
| `BlingFiscalStrategy` | Integração Bling |
| `ENotasFiscalStrategy` | Integração ENotas |

## Provedores Suportados

| Provider | API Key Needed | Endpoint |
|----------|---------------|----------|
| Tiny | ✅ | https://api.tiny.com.br |
| Bling | ✅ | https://api.bling.com.br |
| ENotas | ✅ | https://api.enotas.com.br |

## Regras de Negócio

### 1. Emissão Automática

- Nota fiscal emitida automaticamente quando webhook de pagamento aprovado é recebido
- Apenas uma NF por pedido
- NF emitida apenas se Order status = PAID

### 2. Dados da NF

- Razão social da loja (configurado no provedor)
- CPF/CNPJ do cliente
- Endereço de entrega
- Itens do pedido com SKU, quantidade, valor

### 3. Cancelamento

- Apenas notas com status "autorizada" podem ser canceladas
- Cancelamento requer justificativa
- Estorno automático se pagamento estornado

### 4. Armazenamento

- URL do PDF da NF armazenada na Order
- URL do XML disponível para download
- Retenção configurável (padrão: 5 anos)

## Variáveis de Ambiente

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `FISCAL_PROVIDER` | Provider ativo (tiny, bling, enotas) | Sim |
| `TINY_API_KEY` | API Key Tiny | Condicional |
| `BLING_API_KEY` | API Key Bling | Condicional |
| `ENOTAS_API_KEY` | API Key ENotas | Condicional |
| `FISCAL_DEFAULT_CFOP` | CFOP padrão para operações | Não |

## Testes DDT

### Cenários de Sucesso
- [CF] Emissão de NF com dados válidos
- [CF] Troca de provedor fiscal
- [CF] Cancelamento de NF

### Cenários de Falha
- [FE] Dados fiscais inválidos
- [FI] Provedor indisponível
- [FE] NF já cancelada

---

## Bloco para MASTER_INDEX.md

```markdown
### 🧾 Fiscal & Invoice
- **Arquivo:** `docs/spec/fiscal-invoice.md`
- **Domínio:** Fiscal
- **Descrição:** Emissão de notas fiscais, gestão de integrações fiscais (Tiny, Bling, ENotas)
```
