# 🛡️ Auditoria Técnica Exaustiva: Refatoração de Configurações

Este documento detalha as inconsistências encontradas entre a interface (Dashboard), a persistência (JPA) e o schema real do Banco de Dados após a migração **V45**.

## 1. Mapeamento de Campos e Tabelas (Banco de Dados)

Os campos abaixo foram **DELETADOS** do banco (`V45`), mas permanecem no código:

| Domínio | Tabela | Campo Apagado | Status no Código (Dashboard/Backend) |
| :--- | :--- | :--- | :--- |
| **IA** | `configuracoes_ia` | `api_key` | **Zumbi:** Campo `apiKey` ainda existe na UI e na JPA Entity. |
| **Frete** | `service_provider_configs` | `secrets_ref` | **Zumbi:** O Dashboard ainda tenta enviar tokens via JSON. |
| **Pagamento** | `payment_providers` | `config` | **Zumbi:** Removido do DB, mas a UI ainda tenta persistir JSON complexo. |
| **E-mail** | `email_configs` | `mail_password` | **Zumbi:** Campo `password` ainda existe na UI e na JPA Entity. |
| **Fiscal** | `fiscal_integrations` | `api_key` | **Zumbi:** JPA Entity ainda tenta mapear esta coluna. |
| **Marketplace**| `marketplace_integrations` | **Tabela Inteira** | **Removido:** Tabelas e lógicas de integração ML/Shopee foram extintas. |

## 2. Diagnóstico por Módulo de Configuração

### 🚚 Frete e Logística (Omissão Anterior)
*   **Melhor Envio (`MelhorEnvioConfig.tsx`)**: O campo `Token de API` (linha 132) ainda está presente na UI como um input de senha. **Não será salvo**, pois a chave agora deve vir de `MELHORENVIO_API_KEY` no `.env` do backend.
*   **J3 Flex (`J3FlexConfig.tsx`)**: Permanece estável, pois utiliza validação baseada em arquivo CSV local no servidor, sem exposição de chaves na UI.
*   **Manda Bem**: Segue o mesmo padrão de "zumbi" do Melhor Envio (campos de token inúteis no form).

### 💳 Pagamentos (Mercado Pago)
*   **Formulário (`MercadoPagoForm.tsx`)**: Os campos `Public Key`, `Access Token` e `Webhook Secret` permanecem na interface, mas o backend agora prioriza as variáveis `${MERCADOPAGO_...}` definidas no `application.yml`. **Qualquer alteração via Dashboard será ignorada pelo motor de pagamentos.**

### 🤖 Inteligência Artificial (Gemini)
*   **Formulário (`AiConfigPage.tsx`)**: O campo `API Key` é obrigatório na UI (linha 123). Se o usuário tentar salvar, a operação falhará silenciosamente ou causará erro de persistência, pois a coluna `api_key` não existe mais na tabela `configuracoes_ia`.

## 3. O que DEIXOU de ser salvo (Configurações Perdidas)

As seguintes configurações **não são mais persistidas no Banco de Dados** e qualquer tentativa de salvá-las via Dashboard é inútil:
1.  `apiKey` de qualquer provedor (IA, Fiscal, Frete).
2.  `token` de acesso de transportadoras.
3.  `password` de servidores SMTP.
4.  `client_secret` de integrações OAuth.

## 4. O que PERMANECE sendo salvo (Dados Voláteis)

As configurações abaixo continuam sendo salvas no Banco de Dados:
*   **IA**: O campo `pre_prompt` (instruções da IA).
*   **Frete**: `zipCode` (origem), `allowedCarriers` (lista de IDs) e `rules` (regras de frete grátis em SPEL).
*   **Pagamento**: Status `enabled`, `priority` e métodos ativos (PIX, Cartão).
*   **E-mail**: `host`, `port`, `username` e `senderName`.

---

> [!CAUTION]
> **ESTADO DE ERRO:** O backend (`AiConfigEntity.java`, `EmailConfigEntity.java`, `ServiceProviderConfigEntity.java`) ainda possui anotações `@Column` para os campos deletados. Isso causará um `Column 'api_key' not found` ao iniciar ou salvar dados.
