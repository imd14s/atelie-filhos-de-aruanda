/**
 * Tipos da funcionalidade "Destaques da Home".
 *
 * Um destaque é sempre uma VARIANTE de produto (não o produto pai), para que o
 * admin possa destacar apenas uma cor/tamanho específico.
 */
export interface HomeHighlight {
  variantId: string;
  productId: string;
  title: string;
  slug?: string;
  sku?: string;
  color?: string;
  size?: string;
  price?: number;
  originalPrice?: number;
  imageUrl?: string;
  images?: string[];
  media?: {
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
  }[];
  stock?: number;
  active?: boolean;
  position: number;
}

/**
 * Variante do catálogo que ainda pode ser marcada como destaque da Home.
 */
export interface HighlightCandidate {
  id: string;
  productId?: string;
  title: string;
  slug?: string;
  sku?: string;
  color?: string;
  size?: string;
  price?: number;
  originalPrice?: number;
  imageUrl?: string;
  images?: string[];
  media?: {
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
  }[];
  stock?: number;
  active?: boolean;
}
