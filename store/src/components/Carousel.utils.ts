/** Itens visíveis por vez conforme a largura (2 no mobile/tablet, 4 no desktop). */
export const itemsForWidth = (width: number): number =>
  width >= 1024 ? 4 : 2;

/** Gap aplicado entre slides, espelhando as classes `gap-3 sm:gap-4`. */
export const carouselGapFor = (width: number): number =>
  width >= 640 ? 16 : 12;

/**
 * Calcula a largura de cada slide já descontando os espaçamentos entre eles.
 * @param viewportWidth largura útil da janela do carrossel em px
 * @param itemsPerView quantidade de cards visíveis por vez
 * @param gapPx espaço entre cards em px
 * @returns largura por slide, ou 0 enquanto a viewport não foi medida
 */
export const slideWidthFor = (
  viewportWidth: number,
  itemsPerView: number,
  gapPx: number,
): number =>
  viewportWidth > 0
    ? (viewportWidth - gapPx * (itemsPerView - 1)) / itemsPerView
    : 0;

/**
 * Converte um gesto horizontal em direção de navegação do carrossel.
 * @param startX posição inicial do toque
 * @param endX posição final do toque
 * @param threshold deslocamento mínimo em px para considerar o gesto
 * @returns 1 para avançar, -1 para voltar ou null quando o gesto é ignorado
 */
export const swipeDirection = (
  startX: number,
  endX: number,
  threshold = 40,
): 1 | -1 | null => {
  const deltaX = endX - startX;
  if (Math.abs(deltaX) < threshold) return null;
  return deltaX < 0 ? 1 : -1;
};

/**
 * Carrossel infinito por clones: a trilha é
 *   [clones do fim] + [reais] + [clones do início]
 * e começa no primeiro item real (offset = itemsPerView). Ao passar dos reais
 * para a região de clones, damos um "salto" sem animação para o item real
 * equivalente — como o conteúdo é idêntico, a emenda é invisível e o loop
 * parece infinito. Esta função devolve o índice de destino do salto, ou null
 * quando ainda estamos na região real (sem salto).
 */
export const wrapIndex = (
  index: number,
  length: number,
  itemsPerView: number,
): number | null => {
  if (index >= length + itemsPerView) return index - length;
  if (index < itemsPerView) return index + length;
  return null;
};
