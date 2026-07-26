# Configuração do Remetente e Modelo Fiscal do Melhor Envio

**Data de Criação:** 2026-07-16 18:47
**Agente:** opencode

## Objetivo

Permitir que o admin configure os dados do remetente (loja/Ateliê) usados na criação de etiquetas do Melhor Envio, com opção de buscar automaticamente da API do Melhor Envio ou digitar manualmente. Também permitir escolher o modelo fiscal (Declaração de Conteúdo ou NF-e).

## Problemas Atuais

1. **Fallback de volumes com dados errados** — se o produto não está no banco, o adapter usa 100g/16cm (esconde bug)
2. **Payload do carrinho incompleto** — faltam `options.insurance_value`, `from.company_document`, `from.state_register`, `to.state_register`, `to.country_id`
3. **Configuração duplicada** — dashboard salva num lugar, automação lê de outro
4. **Página fiscal vazia** — `/settings/fiscal` é placeholder
5. **Telefone do destinatário** — envia UUID em vez do telefone real

## Arquivos a Modificar

### Backend
- `MelhorEnvioClient.java` — adicionar `getUserInfo()` e `getUserAddresses()`
- `MelhorEnvioAdminService.java` — adicionar `getSellerInfo()` que retorna dados do usuário + endereços
- `AdminOrderController.java` — adicionar `GET /api/admin/melhor-envio/seller-info`
- `MelhorEnvioGatewayAdapter.java` — remover fallback de volumes, adicionar campos faltantes no payload
- `ShippingAutomationService.java` — expandir default seller com novos campos

### Frontend
- `FiscalSettings.tsx` — substituir placeholder pela tela de configuração
- `OrderService.ts` — adicionar `getSellerInfo()` e `saveSellerConfig()`
- `MelhorEnvioConfig.tsx` — remover campos que migraram para FiscalSettings (CEP de origem, etc — se aplicável)

## Especificação Técnica

### 1. Backend — MelhorEnvioClient

Adicionar dois métodos:
- `getUserInfo(baseUrl, token)` → `GET /api/v2/me` — retorna Map com nome, email, documento, telefone
- `getUserAddresses(baseUrl, token)` → `GET /api/v2/me/addresses` — retorna List<Map> com endereços

### 2. Backend — MelhorEnvioAdminService

Adicionar método `getSellerInfo()` que:
- Chama `getUserInfo()` e `getUserAddresses()`
- Retorna 结构 consolidada: dados do usuário + lista de endereços

### 3. Backend — AdminOrderController

Adicionar endpoint:
- `GET /api/admin/melhor-envio/seller-info` — retorna dados do usuário + endereços da API
- `POST /api/admin/melhor-envio/seller-config` — salva config do remetente no `MELHOR_ENVIO_SELLER`

### 4. Backend — MelhorEnvioGatewayAdapter.prepareCartPayload

- Remover fallback de volumes: se produto não encontrado → `IllegalStateException`
- Adicionar `options.insurance_value`: soma de `quantity * unitary_value` dos itens
- Adicionar `from.company_document`: ler do seller config
- Adicionar `from.state_register`: ler do seller config (default "ISENTO")
- Adicionar `to.state_register`: "ISENTO"
- Adicionar `to.country_id`: "BR"
- Lógica NF-e vs DCe: se `shippingModel == "NFE"` → enviar `options.invoice.key`; senão não enviar `options.invoice`

### 5. Frontend — FiscalSettings

- Ao abrir: buscar dados da API (`GET /api/admin/melhor-envio/seller-info`)
- Pré-preencher campos com dados retornados
- Permitir edição manual de todos os campos
- Seção "Dados do Remetente": nome, email, telefone, CPF/CNPJ (radio PF/PJ), Inscrição Estadual
- Seção "Endereço do Remetente": selecionar endereço da lista OU digitar manualmente
- Seção "Modelo de Envio": radio Declaração de Conteúdo (default) ou NF-e
- Botão "Buscar da API" — re-busca dados do Melhor Envio
- Botão "Salvar" — salva no config

### 6. Frontend — OrderService

- `getSellerInfo()` → `GET /api/admin/melhor-envio/seller-info`
- `saveSellerConfig(config)` → `POST /api/admin/melhor-envio/seller-config`

## Status

✅ **Concluído e mesclado com `dev`** (commit `d51a1b76` em 2026-07-16)

---

## Critérios de Aceitação

1. Admin pode buscar dados do remetente da API do Melhor Envio com 1 clique
2. Admin pode editar manualmente qualquer campo
3. Admin pode escolher entre Declaração de Conteúdo e NF-e
4. Payload do carrinho envia todos os campos obrigatórios da API
5. Se produto não existe no banco, gera erro (sem fallback)
6. Testes frontend passam
7. Compila sem erros
