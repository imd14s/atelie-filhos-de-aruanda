# Shipping Quote Cache + Checkout Simplificado

**Data de Criação:** 2026-07-21 17:25
**Agente:** OpenCode Claude

---

## Contexto

O checkout recalcula o frete chamando a API Melhor Envio novamente (Zero Trust), ignorando o valor que o frontend já calculou. Isso causa:
1. Latência desnecessária (2 chamadas à API: cotação + recálculo)
2. Divergência de valor entre tela e cobrança
3. Falha total quando o recálculo quebra (itens não parseados → frete zero)

## Solução

Criar cache de cotação no banco PostgreSQL. O checkout referencia a cotação por ID, eliminando o recálculo. Se o cache falhar, aceita o valor do frontend com validação mínima.

## O que NÃO muda (já seguro)
- Preço do produto: busca `variant.getPrice()` do DB ✅
- Cupom: `CouponService.validate()` com subtotal real ✅
- PIX: 5% sobre subtotal do DB ✅
- Cap de desconto: 30% com PIX, 25% sem ✅
- Estoque: verificado no DB ✅

## O que muda

### 1. Migration V7__shipping_quotes.sql
Tabela compartilhada entre instâncias com TTL de 15 minutos.

### 2. Camada de Cache (domain + infrastructure)
- Interface `ShippingQuoteCache` no domínio
- Implementação `JpaShippingQuoteCache` na infrastructure
- Entidade `ShippingQuoteEntity` + `ShippingQuoteRepository`

### 3. ShippingService.quote()
- Salvar cotação no cache após calcular
- Retornar `quoteId` junto com as opções

### 4. OrderService.createOrder()
- REMOVER chamada a `shippingService.quote()`
- Buscar cotação do cache pelo `quoteId`
- Se encontrou → usar preço armazenado
- Se não encontrou (cache miss) → aceitar valor do frontend

### 5. Fluxo de Pagamento
- `getFinalTotal()` continua sendo usado como hoje
- A diferença é que `shippingCost` agora vem do cache ou do frontend

## Arquivos

### Novos
| Arquivo | Descrição |
|---------|-----------|
| `V7__shipping_quotes.sql` | Migration |
| `ShippingQuoteEntity.java` | Entidade JPA |
| `ShippingQuoteRepository.java` | Repositório |
| `ShippingQuoteCache.java` (domain) | Interface |
| `JpaShippingQuoteCache.java` (infrastructure) | Implementação |

### Modificados
| Arquivo | Ação |
|---------|------|
| `ShippingQuoteResponse.java` | Adicionar campo `quoteId` |
| `ShippingService.java` | Salvar no cache após quote + retornar quoteId |
| `OrderService.java` | Substituir recálculo por busca no cache + fallback |
| `ShippingController.java` | Propagar quoteId na resposta |

## Testes
- Rodar `mvn test` no backend
- Ajustar testes existentes que dependem do recálculo de frete no OrderService
- Verificar compilação: `mvn clean compile`
