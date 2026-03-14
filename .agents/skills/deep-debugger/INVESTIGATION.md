# Investigação Profunda (Deep Debugger) - Erro 400 e UI Indesejada

## 🔬 Painel de Hipóteses
1.  **Hipótese A: Pre-carregamento Indesejado (UI):** O `useEffect` de `loadProduct` estava populando os campos de input da variante com os dados da primeira variante encontrada, impedindo que o usuário iniciasse a edição adicionando uma variante do zero sem limpar os campos manualmente.
2.  **Hipótese B: Referência Órfã no parentVariantId (Erro 400):** O backend reportou `Variant not found: [UUID]`. Isso ocorre porque o payload enviado no `update` define um `parentVariantId` que o backend não consegue localizar na lista de variantes atual, ou a lógica de sanitização do frontend excluiu um ID que o backend considera essencial para a integridade do produto.
3.  **Hipótese C: Conflito de IDs Temporários vs Persistidos:** Ao marcar uma variante nova (ID `temp-`) como principal, o `parentVariantId` era enviado como `undefined`. O backend pode estar falhando ao tentar processar o update sem uma definição clara de qual variante existente (ou nova com `isMain: true`) deve assumir a liderança.

## 🕵️‍♂️ Investigação e Causa Raiz
**Causa Raiz UI:** Existia uma instrução explícita no `loadProduct` para rodar `setVariantInput` com a primeira variante do carregamento. Isso foi removido para garantir o "Início Limpo".
**Causa Raiz Erro 400:** O erro `Variant not found` sugere um descompasso referencial. No payload analisado, estávamos enviando o `parentVariantId` apenas se ele não fosse `temp-`. Se o usuário selecionasse a nova variante como pai, o campo ia vazio. Se o backend for rígido, ele quebra. Além disso, a mensagem cita um UUID específico que não estava no payload, indicando que o frontend pode estar omitindo variantes que o backend espera encontrar por já estarem persistidas.

## 🛠️ Plano de Correção (Código Refatorado)
1.  **UI:** Manter a remoção do pre-carregamento no `loadProduct`.
2.  **Integridade Referencial:** No `onSubmit`, garantir que as variantes que possuem `id` real sejam preservadas integralmente no array enviado.
3.  **Sanitização Inteligente:** Ajustar a sanitização para que o `id` seja removido apenas se for estritamente um ID gerado localmente (`temp-`), garantindo que o `isMain` dentro do array de variantes seja o "Sinal de Ouro" para o backend, em vez de depender exclusivamente do `parentVariantId` no topo do objeto.

## 🛡️ Estratégia de Prevenção
Atualizar os testes de simulação para usar a matriz DDT, validando cenários onde o formulário DEVE estar vazio ao carregar e cenários onde a troca de pai envolve variantes novas e existentes simultaneamente.
