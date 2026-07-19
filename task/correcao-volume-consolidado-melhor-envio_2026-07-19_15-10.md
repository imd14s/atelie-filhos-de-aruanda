# Correção: Consolidação de Volumes + Remoção de Pisos Inúteis

**Data de Criação:** 2026-07-19 15:10
**Agente:** OpenCode
**Data de Revisão:** 2026-07-19

## Objetivo

Corrigir dois problemas relacionados no fluxo de geração de etiquetas Melhor Envio:

### Problema 1: Volumes particionados por unidade (regressão no commit `25f8a90d`)

O método `buildVolumes()` foi alterado no commit `25f8a90d` (item A4: "volume partitioning per item") para criar **um volume por unidade de produto**. Ex: pedido com 3 camisas gerava 3 volumes separados, cada um com peso/dimensões de 1 camisa. O correto para e-commerce é consolidar todo o carrinho em **um único volume** com:
- Peso total = Σ (quantidade × peso unitário) em kg
- Altura = maior altura entre todos os produtos
- Largura = maior largura entre todos os produtos
- Comprimento = maior comprimento entre todos os produtos

Isso afeta também o `MelhorEnvioDriver.executeCreateShipment()` que particiona múltiplos volumes recebidos.

### Problema 2: Pisos mínimos de dimensão arbitrários e inconsistentes

Código atual aplica `Math.max(valor, 2)` (altura), `Math.max(valor, 11)` (largura), `Math.max(valor, 16)` (comprimento) em `buildVolumes()` e `Math.max(valor, 16.0)` para todas as dimensões em `executeCreateShipment()` e `executeCreateReverseLabel()`. Como a consolidação pega as **maiores dimensões reais** dos produtos do catálogo (que são sempre maiores), esses pisos **nunca são atingidos** — são código morto que polui a lógica.

## Arquivos a Modificar

1. `backend/.../infrastructure/shipping/melhorenvio/adapter/MelhorEnvioPayloadBuilder.java` — método `buildVolumes()`
2. `backend/.../infrastructure/service/shipping/MelhorEnvioDriver.java` — métodos `executeCreateShipment()` (volumes) e `executeCreateReverseLabel()` (package)
3. `backend/.../test/.../MelhorEnvioPayloadBuilderDDTTest.java` — seção `buildVolumes` (volume count, min floors)
4. `backend/.../test/.../MelhorEnvioGatewayAdapterDDTTest.java` — verificar se há testes de volume count
5. `backend/.../test/.../MelhorEnvioDriverDDTTest.java` — verificar se há testes de CREATE_SHIPMENT com volumes

## Especificação Técnica

### 1. `MelhorEnvioPayloadBuilder.buildVolumes()`

**Comportamento atual:**
```java
for (int unitIndex = 0; unitIndex < quantity; unitIndex++) {
    volumes.add(Map.of(
        "weight", Math.max(itemWeight / 1000.0, 0.1),
        "height", Math.max(itemHeight, 2),
        "width", Math.max(itemWidth, 11),
        "length", Math.max(itemLength, 16)
    ));
}
```

**Comportamento desejado:**
```java
double totalWeight = 0;
double maxHeight = 0;
double maxWidth = 0;
double maxLength = 0;

for (cada item com produto no banco e dimensões > 0) {
    totalWeight += quantity * productWeight;  // em gramas
    maxHeight = Math.max(maxHeight, productHeight);
    maxWidth = Math.max(maxWidth, productWidth);
    maxLength = Math.max(maxLength, productLength);
}

// Converter gramas → kg, mínimo 0.1 (peso mínimo realista)
double weightKg = Math.max(totalWeight / 1000.0, 0.1);

return List.of(Map.of(
    "weight", weightKg,
    "height", maxHeight,
    "width", maxWidth,
    "length", maxLength
));
```

Sem pisos de dimensão (2, 11, 16 removidos).

### 2. `MelhorEnvioDriver.executeCreateShipment()` (linhas 113-130)

**Antes:** itera volumes recebidos, aplica pisos 16.0 em cada, mantém múltiplos volumes.

**Depois:** consolida todos os volumes recebidos em 1:
- Soma todos os weights
- Pega o maior de height, width, length
- Remove pisos 16.0 (código morto)

### 3. `MelhorEnvioDriver.executeCreateReverseLabel()` (linhas 203-217)

**Antes:** `Math.max(..., 16.0)` em height/width/length.

**Depois:** remove os `Math.max(..., 16.0)` — dimensões reais do volume são sempre maiores.

## Critérios de Aceitação

- Pedido com 3 camisas → 1 volume com peso = 3×pesoUnitário, dim = maior das 3
- Pedido com 2 produtos diferentes → 1 volume com peso = Σ pesos, dim = max entre ambos
- Sem pisos artificiais de dimensão (2cm, 11cm, 16cm removidos)
- Piso de 0.1kg mantido (peso mínimo realista)
- `executeCreateShipment` também consolida em 1 volume
- `executeCreateReverseLabel` sem pisos de dimensão
- Testes atualizados: `expectedVolumeCount` = 1 (em vez de = quantity)
- `./scripts/backend.sh` passa com zero falhas

## Histórico

- 2026-07-18: Commit `25f8a90d` introduziu volume partitioning (A4) com pisos inconsistentes
- 2026-07-19: Auditoria identificou regressão; task criada para correção
