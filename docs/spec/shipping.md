# 🚚 Shipping - Visão Global

## Visão Geral e Objetivo de Negócio

O sistema de **Shipping** gerencia a cotação de frete com múltiplos provedores (Melhor Envio, J3Flex) usando o padrão Service Engine com providers configuráveis, regras de roteamento dinâmicas (SpEL), cálculo de frete grátis e geração de etiquetas. A arquitetura permite adicionar novos provedores sem alterar o fluxo principal.

### Problemas Resolvidos

- Dependência de um único provedor de frete
- Dificuldade em adicionar novas transportadoras
- Regras de frete grátis fixas no código
- Sem cotação unificada com múltiplas opções
- Configuração de provedores sem interface administrativa
- Limitações de peso/dimensões por provedor não validadas

### Objetivos

1. Cotação de frete com múltiplos provedores simultaneamente
2. Provider management com configuração dinâmica via admin
3. Service Routing Rules com SpEL para frete grátis e seleção
4. Integração Melhor Envio (cotações, etiquetas, tracking, balance)
5. Integração J3Flex (cotações com limites de peso/dimensão)
6. Ordenação de resultados por menor preço + menor prazo
7. Cálculo de frete grátis baseado em regras (valor mínimo, CEP, etc.)

## Arquitetura / Fluxo

```mermaid
sequenceDiagram
    participant S as Store Frontend
    participant B as Backend API
    participant ME as Melhor Envio API
    participant J3 as J3Flex API
    participant DB as Banco de Dados

    Note over S, B: Fluxo 1: Cotação
    S->>B: POST /api/shipping/quotes (items, destination, origin)
    B->>DB: Busca origin CEP (MELHOR_ENVIO_SELLER config)
    B->>B: Aplica ServiceRoutingRules
    B->>ME: POST /api/shipping/quotes (se provider ativo)
    B->>J3: POST /api/shipping/quotes (se provider ativo)
    ME-->>B: Lista de opções
    J3-->>B: Lista de opções
    B->>B: Ordena (menor preço → menor prazo)
    B-->>S: Lista de ShippingOption (carrier, service, price, estimate)

    Note over S, B: Fluxo 2: Frete Grátis (exclusivo J3Flex)
    B->>B: Compara cartTotal com free_shipping_min (J3Flex)
    B-->>S: Opção frete grátis se atingir o mínimo

    Note over A, B: Fluxo 3: Admin - Providers
    A->>B: GET /api/admin/providers
    B-->>A: Lista de provedores
    A->>B: POST /api/admin/providers
    B->>DB: Cria provedor

    Note over A, B: Fluxo 4: Admin - Configs
    A->>B: GET /api/admin/provider-configs
    B-->>A: Configurações
    A->>B: PUT /api/admin/provider-configs
    B->>DB: Atualiza config

    Note over A, B: Fluxo 5: Admin - Routing Rules
    A->>B: GET /api/admin/rules
    B-->>A: Regras de roteamento
    A->>B: POST /api/admin/rules
    B->>DB: Cria regra (ServiceType + SpEL condition)
```

## Projetos Envolvidos

| Projeto | Responsabilidade |
|---------|------------------|
| **backend** | ShippingService, ServiceProvider, ServiceProviderConfig, ServiceRoutingRule, MelhorEnvioClient, J3FlexClient |
| **store (frontend)** | ShippingCalculator (ProductPage), seleção de frete no checkout |
| **dashboard (admin)** | MelhorEnvioConfig, J3FlexConfig, MandaBemConfig, AdminProviderService |

## APIs REST

### Shipping Quotes (`/api/shipping/quotes`) - Público

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| POST | `/api/shipping/quotes` | Calcular frete (items, destination, origin) |

### Admin Providers (`/api/admin/providers`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/providers` | Listar provedores |
| POST | `/api/admin/providers` | Criar provedor |
| PUT | `/api/admin/providers/{id}` | Atualizar provedor |
| DELETE | `/api/admin/providers/{id}` | Remover provedor |

### Admin Provider Configs (`/api/admin/provider-configs`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/provider-configs` | Listar configurações |
| PUT | `/api/admin/provider-configs` | Atualizar configuração |

### Admin Routing Rules (`/api/admin/rules`) - ADMIN

| Método | Endpoint | Descrição |
|--------|----------|-----------|
| GET | `/api/admin/rules` | Listar regras de roteamento |
| POST | `/api/admin/rules` | Criar regra |
| PUT | `/api/admin/rules/{id}` | Atualizar regra |
| DELETE | `/api/admin/rules/{id}` | Remover regra |

## Services

| Service | Responsabilidade |
|---------|------------------|
| `ShippingService` | Orquestração de cotação, aplicação de regras, ordenação |
| `ServiceProvider` | Interface abstrata para provedores de frete |
| `ServiceProviderConfig` | Configuração por provedor (API keys, endpoints) |
| `ServiceRoutingRule` | Regras de roteamento com SpEL (ServiceType + condition) |
| `MelhorEnvioClient` | Integração API Melhor Envio (quotes, labels, tracking, balance) |
| `J3FlexClient` | Integração API J3Flex (quotes com validação de limites) |

## Regras de Negócio

### 1. Provedores

| Provedor | Integração | Limites |
|----------|-----------|---------|
| **Melhor Envio** | Quotes, labels, tracking, balance, carrier selection | Max 30kg por volume |
| **J3Flex** | Quotes | Max 15kg por volume, constraints de dimensão |

### 2. Cotação

1. Origin CEP vem da configuração do provedor de frete (`zipCode`); o **remetente da etiqueta** é montado
   com o registro de envio (`MELHOR_ENVIO_SELLER`, só dados de envio) + os dados de **Configurações › Empresa**
   (ver `company-profile.md`)
2. Destination CEP enviado pelo client
3. Items com dimensions (altura, largura, comprimento) e weight
4. Múltiplos providers consultados em paralelo
5. Resultados ordenados por: menor preço → menor prazo

### 3. Service Routing Rules

1. Regras com `ServiceType` enum e `condition` SpEL
2. Condition avalia variáveis do contexto (total, cep, weight, etc.)
3. Exemplo: `#total > 200` → frete grátis
4. Regras avaliadas em ordem de prioridade
5. Primeira regra que match é aplicada

### 4. Frete Grátis

1. Exclusivo do provedor **J3Flex**, configurado via `free_shipping_min` no config do provider
2. `free_shipping_min = 0` (ou ausente) **desativa** o frete grátis
3. Exibido na cotação como opção com price = 0
4. O **Melhor Envio não oferece frete grátis** — a regra por UF/valor será re-implementada em outra task (ver TODO no `MelhorEnvioDriver` e no `MelhorEnvioConfig`)

### 5. Melhor Envio

1. Requer token de acesso configurado no provider config
2. Geração de etiquetas e logística reversa
3. Consulta de saldo (balance) antes de gerar etiquetas
4. Seleção de transportadora disponível no momento
5. **Webhooks:** eventos usam prefixo `order.*` (`order.delivered`, `order.cancelled`, `order.posted`, `order.generated`, etc). Assinatura HMAC-SHA256 em **base64** no header `X-ME-Signature`
6. **Base URL produção:** `https://melhorenvio.com.br` (sem `www.`)
7. **Cancelamento:** `reason_id` sempre `2`, independente da descrição
8. **Cotação:** enviar `products` como itens individuais com dimensões unitárias (modo "Cotação por Produtos"). Não consolidar em volumes

### 6. J3Flex

1. Limite de 15kg por volume
2. Dimensões máximas configuradas no provedor
3. Parsing de resposta: DTO primário, fallback para Map com reflection

## Request / Response Examples

### POST /api/shipping/quotes
```json
{
  "items": [
    {
      "height": 10,
      "width": 20,
      "length": 30,
      "weight": 0.5,
      "quantity": 1
    }
  ],
  "destination": {
    "postalCode": "01310-100"
  }
}
```

### Response
```json
{
  "options": [
    {
      "carrier": "Correios",
      "service": "PAC",
      "price": 25.90,
      "estimate": "5-10 dias úteis",
      "deliveryDays": 10
    },
    {
      "carrier": "Correios",
      "service": "SEDEX",
      "price": 45.90,
      "estimate": "1-3 dias úteis",
      "deliveryDays": 3
    }
  ]
}
```

## Frontend Components

### Store (Frontend)

- **ShippingCalculator**: Componente na ProductPage que calcula frete para o CEP informado
- **ShippingSelection**: Seleção de opção de frete no checkout

### Dashboard Admin

- **MelhorEnvioConfig**: Configuração do provedor Melhor Envio (token, seller CEP)
- **J3FlexConfig**: Configuração do provedor J3Flex
- **MandaBemConfig**: Configuração do provedor MandaBem
- **AdminProviderService**: Serviço para gestão de provedores/configs/rules

## Security Considerations

- Cotação de frete é pública (não requer autenticação)
- Admin endpoints de provider/config/rules protegidos por role ADMIN
- Tokens de API de provedores armazenados com segurança (variáveis de ambiente ou config criptografada)
- Validação de CEP no backend (formato, existência)
- Rate limiting em cotações para evitar abuso
- **Zero Trust no frete:** `shippingServiceId`, `shippingServiceName` e `shippingCost` são **sempre recalculados** no servidor no momento da criação do pedido — valores enviados pelo frontend são ignorados. Se o recálculo falhar, o pedido é rejeitado (500).
- **Validação de serviceId no Melhor Envio:** `shippingServiceId` é validado como numérico (`\\d+`) antes do `Integer.parseInt` na geração de etiquetas, prevenindo `NumberFormatException`.

## Environment Variables

| Variável | Descrição | Obrigatório |
|----------|-----------|-------------|
| `MELHOR_ENVIO_TOKEN` | Token API Melhor Envio | Condicional |
| `MELHOR_ENVIO_ENVIRONMENT` | Ambiente (production/sandbox) | Não |
| `J3FLEX_API_KEY` | API Key J3Flex | Condicional |
| `J3FLEX_ENDPOINT` | Endpoint API J3Flex | Condicional |
| `SHIPPING_ORIGIN_CEP` | CEP de origem padrão | Sim |

## Known Issues (Documentadas)

| Issue | Status | Descrição |
|-------|--------|-----------|
| CEP divergence | Fixed | Divergência entre CEPs de origem |
| Carrier hardcode | Fixed | Transportadoras codificadas (agora dinâmico) |
| J3Flex DTO vs Map | Fixed | Fallback com reflection para parsing |
| CEP perdido CartDrawer → Checkout | Fixed | Chave alinhada: `cepCode` → `cep` no navigate |
| ID de frete perdido no MelhorEnvioDriver | Fixed | `id` adicionado ao map de opções filtradas |
| Fallback de frete sem validação | Fixed | Exceção no recálculo impede pedido |
| parseInt em serviceId não numérico | Fixed | Validação `\\d+` antes do parse |
| serviceId/name não recalculados | Fixed | Recálculo atualiza id, name e cost |
| Matching de seleção por nome | Fixed | `id` substitui `provider` no matching |

## Test DDT Scenarios

| Cenário | Pré-condição | Ação | Resultado Esperado |
|---------|-------------|------|-------------------|
| Cotação com sucesso | Providers configurados | POST /api/shipping/quotes | 200 + lista de opções |
| Cotação sem providers | Nenhum provider ativo | POST /api/shipping/quotes | 200 + lista vazia |
| Frete grátis por regra | Regra SpEL: total > 200 | Cotação com total 250 | Opção frete grátis |
| Excede limite Melhor Envio | Item 35kg | POST /api/shipping/quotes | Melhor Envio excluído |
| Excede limite J3Flex | Item 20kg | POST /api/shipping/quotes | J3Flex excluído |
| Admin cria provider | Role ADMIN | POST /api/admin/providers | 201 + provider criado |
| Admin cria regra | Role ADMIN | POST /api/admin/rules | 201 + regra criada |

---

## Bloco para MASTER_INDEX.md

```markdown
### 🚚 Shipping
- **Arquivo:** `docs/spec/shipping.md`
- **Domínio:** Logistics / Shipping
- **Descrição:** Cotação de frete multi-provedor (Melhor Envio, J3Flex), Service Engine com regras SpEL, frete grátis dinâmico e gestão de providers
```
