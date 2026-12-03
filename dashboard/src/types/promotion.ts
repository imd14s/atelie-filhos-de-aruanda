/**
 * Tipos da funcionalidade "Promoções".
 *
 * Uma promoção é um carrossel nomeado da Home. Cada item do carrossel é uma
 * VARIANTE de produto (cor/tamanho específicos), não o produto pai.
 */

/** Mídia associada a uma variante do catálogo. */
export interface PromotionMedia {
  url: string;
  type: 'IMAGE' | 'VIDEO';
  isMain: boolean;
}

/** Variante já escolhida para uma promoção. */
export interface PromotionItem {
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
  media?: PromotionMedia[];
  stock?: number;
  active?: boolean;
  position: number;
}

/** Promoção salva no painel, com suas variantes ordenadas. */
export interface Promotion {
  id: string;
  name: string;
  slug: string;
  position: number;
  items: PromotionItem[];
}

/** Variante do catálogo disponível para entrar em uma promoção. */
export interface PromotionCandidate {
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
  media?: PromotionMedia[];
  stock?: number;
  active?: boolean;
}

/** Resposta paginada da busca de variantes candidatas. */
export interface PaginatedPromotionCandidates {
  content: PromotionCandidate[];
  totalPages: number;
  totalElements: number;
}

/** Parâmetros da busca de variantes candidatas. */
export interface PromotionCandidateQuery {
  page?: number;
  size?: number;
  q?: string;
}
