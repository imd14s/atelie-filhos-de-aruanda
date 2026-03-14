# Matriz de Testes DDT - Integridade e Interface de Variantes

## 1. Matriz de Cenários de UI (Início Limpo)

| Cenário | Entrada | Ação | Saída Esperada (UI) |
| :--- | :--- | :--- | :--- |
| **I1** | Modo Edição (Produto com 1+ var) | Abrir Página | Título, Preço, SKU vazios (pronto para nova var) |
| **I2** | Modo Edição | Clicar em "Editar" de uma var existente | Campos populados com dados dessa var |
| **I3** | Modo Edição | Clicar em "Novo" ou Limpar | Campos resetados para vazio |

## 2. Matriz de Integridade Referencial (Erro 400)

```typescript
const refIntegrityScenarios: readonly IntegrityScenario[] = [
    {
        description: "Adição de Var Nova (Pai): parentVariantId deve ser omitido e isMain=true enviado na var",
        payload: {
          parentVariantId: undefined,
          variants: [{ id: undefined, isMain: true }]
        },
        expectedBackendStatus: 200
    },
    {
        description: "Erro 400: parentVariantId aponta para UUID que frontend removeu ou não enviou",
        payload: {
          parentVariantId: "a0322bf4-62b7-4d7f-9543-278f991d03cd",
          variants: [{ id: "ef934e58-12c2-42f3-9853-0c8c38757b66", isMain: false }]
        },
        expectedBackendStatus: 400 // Variant not found!
    }
];
```

## 3. Prova Técnica de Cobertura
A inclusão do cenário **I1** garante que o requisito do usuário de "não pre-carregar" seja testado automaticamente. O cenário de Erro 400 prova que a integridade referencial depende da sincronia entre a lista de variantes e o identificador do pai. A correção exigirá que o frontend nunca envie um `parentVariantId` que não esteja presente no array `variants` do mesmo payload.
