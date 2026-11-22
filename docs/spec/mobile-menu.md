# Menu Mobile da Loja

**Status:** Comportamento obrigatório da Store  
**Domínio:** UI / Navegação  
**Componente de referência:** `store/src/components/Header.tsx`  
**Hook de referência:** `store/src/hooks/useSwipeToDismiss.ts`

## 1. Objetivo

Padronizar a abertura e o fechamento do menu lateral no mobile. O visitante precisa poder dispensar
o menu **sem trocar de página**, usando um gesto natural de arraste.

## 2. Formas de abrir e fechar

### Abrir
- Toque no ícone de hambúrguer no cabeçalho (`Abrir Menu`).
- O painel desliza da esquerda e o conteúdo da página fica com rolagem bloqueada.

### Fechar
- Toque no “X” do cabeçalho (`Fechar Menu`).
- Toque em qualquer link do menu (comportamento existente, que navega para a rota escolhida).
- **Arraste horizontal para a esquerda** sobre o painel (sem mudar de rota).

## 3. Regra do arraste

- O painel acompanha o dedo enquanto o gesto for horizontal.
- Um arraste com deslocamento de **80 px ou mais para a esquerda** fecha o menu ao soltar.
- Um arraste mais curto faz o painel voltar à posição original.
- Arrastes para a direita e gestos predominantemente verticais são ignorados — a rolagem vertical
  do conteúdo do menu continua funcionando (`touch-pan-y`).
- Toques com mais de um dedo são ignorados.
- Nenhuma navegação é disparada pelo gesto: o único efeito é trocar `isMenuOpen` para `false`.

## 4. Detalhes de implementação

- O hook `useSwipeToDismiss` centraliza a detecção do gesto e devolve `dragOffset`, `isDragging` e
  os handlers de toque.
- A decisão final de direção reaproveita `swipeDirection` de `Carousel.utils.ts`, evitando regras
  duplicadas de limiar.
- Durante o arraste, o `transform` é aplicado via estilo dinâmico e a transição CSS é desligada;
  ao soltar, o estilo é removido e a classe `transition-transform duration-300` reassume.
- Com o menu fechado, o painel recebe `aria-hidden`, `pointer-events-none` e fica fora da área de
  toque (`-translate-x-full`).

## 5. Acessibilidade

- O botão do cabeçalho mantém os rótulos `Abrir Menu` / `Fechar Menu`.
- O painel aberto continua navegável por teclado; o painel fechado é marcado como escondido.
- O gesto é uma forma adicional de fechar, nunca a única — o botão “X” permanece disponível.

## 6. Validação

- `useSwipeToDismiss.test.tsx`: matriz DDT com arraste esquerda longo/curto, arraste vertical,
  arraste direita, multi-toque e acompanhamento do dedo.
- `Header.swipe.test.tsx`: integração com rota sentinela provando que o fechamento não altera a
  rota atual.
- `npm run typecheck`, `npm run lint` e suíte completa da Store.
