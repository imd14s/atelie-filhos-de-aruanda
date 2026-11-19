/** Itens visíveis por vez conforme a largura (2 no mobile/tablet, 4 no desktop). */
export const itemsForWidth = (width: number): number =>
  width >= 1024 ? 4 : 2;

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
