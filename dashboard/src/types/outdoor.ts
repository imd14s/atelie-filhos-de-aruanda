/** Tipos de destino do clique em um banner do outdoor. */
export type OutdoorLinkType = 'VARIANT' | 'CUSTOM_URL';

/** Banner do outdoor já com o link resolvido pelo backend. */
export interface OutdoorBanner {
  id: string;
  title: string;
  altText: string | null;
  imageDesktopUrl: string;
  imageMobileUrl: string;
  linkType: OutdoorLinkType;
  linkUrl: string;
  externalLink: boolean;
  position: number;
}

/** Variante do catálogo que pode virar destino de um banner. */
export interface OutdoorVariantCandidate {
  id: string;
  productId?: string;
  title?: string;
  slug?: string;
  sku?: string;
  color?: string;
  size?: string;
  imageUrl?: string;
  active?: boolean;
}

/** Dados editáveis do formulário de banner. */
export interface OutdoorBannerFormData {
  title: string;
  altText: string;
  imageDesktopUrl: string;
  imageMobileUrl: string;
  linkType: OutdoorLinkType;
  variantId: string | null;
  customUrl: string;
}

/** Payload enviado ao backend na criação e na edição. */
export interface OutdoorBannerPayload {
  title: string;
  altText: string | null;
  imageDesktopUrl: string;
  imageMobileUrl: string;
  linkType: OutdoorLinkType;
  variantId: string | null;
  customUrl: string | null;
}

/** Página de variantes candidatas a destino do banner. */
export interface PaginatedOutdoorCandidates {
  content: OutdoorVariantCandidate[];
  totalPages: number;
  totalElements: number;
}
