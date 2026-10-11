# Fix: Toggle de Geração Automática de Etiqueta + Tracking Manual Universal

**Data de Criação:** 2026-07-16 16:43
**Agente:** OpenCode (Claude)

---

## Objetivo

Corrigir a desconexão entre o toggle "Gerar Etiquetas Automaticamente" do dashboard e o backend, e melhorar o suporte a tracking manual para labels geradas externamente.

## Problemas Identificados

1. **Toggle não funciona:** O dashboard salva `autoGenerateLabel` na `service_provider_configs.config_json`, mas o `ShippingAutomationService` lê `MELHOR_ENVIO_AUTOMATION_ENABLED` da `system_config` — são lugares diferentes
2. **`system_config` residual:** `MELHOR_ENVIO_AUTOMATION_ENABLED` é lixo no banco, nunca veio de migration
3. **"Etiqueta ME não gerada" é estático:** Deveria ser um botão para gerar etiqueta
4. **Tracking manual preso no bloco Melhor Envio:** Input de tracking só aparece se for Melhor Envio, mas J3Flex e outros provedores também precisam atrelar tracking

## Arquivos a Modificar

| Arquivo | Ação |
|---------|------|
| `backend/src/main/java/.../service/order/ShippingAutomationService.java` | Modificar — injetar `ServiceProviderConfigGateway`, ler `autoGenerateLabel` do provider config, remover leitura de `MELHOR_ENVIO_AUTOMATION_ENABLED` |
| `backend/src/test/.../order/ShippingAutomationServiceDDTTest.java` | Modificar — substituir mock de `configService.getBoolean()` por mock de `ServiceProviderConfigGateway` |
| `dashboard/src/pages/orders/OrderDetailModal.tsx` | Modificar — botão "Etiqueta ME não gerada", inline edit tracking, tracking manual fora do bloco ME |

## Especificação Técnica

### 1. ShippingAutomationService.java

Injetar `ServiceProviderConfigGateway` e substituir:

```java
// ANTES
boolean automationEnabled = configService.getBoolean("MELHOR_ENVIO_AUTOMATION_ENABLED", false);
if (!automationEnabled) {
    log.info("Automação de frete desativada...");
    return;
}

// DEPOIS
Optional<String> configJson = serviceProviderConfigGateway.findConfigJson("MELHOR_ENVIO", "PRODUCTION");
boolean autoGenerateLabel = configJson
    .map(json -> { /* parse e extrai autoGenerateLabel */ })
    .orElse(false);
if (!autoGenerateLabel) {
    log.info("Automação de frete desativada...");
    return;
}
```

### 2. OrderDetailModal.tsx

**a) Botão "Etiqueta ME não gerada"** (linha 548-552):
- Se `isMelhorEnvio && !order.labelUrlMe && !order.trackingCode` → renderizar `<button>` que chama `handleGenerateLabel()`
- Texto: "Gerar Etiqueta ME" com ícone `Download`

**b) Código de Rastreamento** (linha 554-562):
- Ao clicar em "AGUARDANDO ENVIO" ou no ícone de lápis, transformar em `<input>` inline
- Salvar via `handleSaveTracking()` ao pressionar Enter ou perder foco
- Se `order.trackingCode` já existe, mostrar o código e um ícone de editar

**c) Bloqueio de nova geração** (dentro da seção Melhor Envio):
- Se `order.labelUrlMe` existe, exibir aviso: "Cancele a etiqueta atual para gerar outra"
- Desabilitar botão "Gerar Etiqueta"

**d) Tracking manual universal**:
- Mover input de tracking manual para FORA do `{isMelhorEnvio && ...}`
- Colocar na seção "Logística e Documentação", disponível para qualquer pedido

### 3. system_config

Remover linha `MELHOR_ENVIO_AUTOMATION_ENABLED` via comando SQL direto (sem migration, pois nunca veio de migration).

## Critérios de Aceitação

1. Toggle OFF → pipeline automático bloqueado; Toggle ON → pipeline executa
2. "Etiqueta ME não gerada" vira botão clicável que gera etiqueta
3. Tracking code editável inline para qualquer pedido (não só Melhor Envio)
4. Se etiqueta ME já gerada, mostra aviso e bloqueia nova geração
5. Testes `ShippingAutomationServiceDDTTest` e `MelhorEnvioGatewayAdapterDDTTest` passam
