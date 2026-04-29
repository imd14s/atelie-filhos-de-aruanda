export interface ProductMedia {
    id?: string;
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
    isCover: boolean;
    file?: File; // Para upload diferido
}

export interface ProductVariant {
  id?: string;
  sku: string;
  gtin?: string;
  title: string;
  slug?: string;
  description?: string;
  price: number;
  originalPrice?: number;
  lastNotifiedPrice?: number;
  stock: number;
  weight?: number;
  height?: number;
  width?: number;
  length?: number;
  color?: string;
  size?: string;
  imageUrl?: string;
  isMain?: boolean;
  active?: boolean;
  media?: ProductMedia[];
  createdAt?: string;
  updatedAt?: string;
}

export interface ProductSEO {
    slug: string;
    title?: string;
    description?: string;
    tags: string[];
}

export interface ProductDimensions {
    weight: number;
    width: number;
    height: number;
    length: number;
}

export interface Product {
  id: string;
  productId?: string;
  active: boolean;
  alertEnabled?: boolean;
  category: string;
  variants: ProductVariant[];
  parentVariantId?: string;
  stock: number; // Calculado: soma do estoque de todas as variantes ativas
  tenantId: string;
  createdAt: string;
  updatedAt: string;
  media?: ProductMedia[];
}

export type CreateProductDTO = Omit<Product, 'id' | 'createdAt' | 'updatedAt' | 'active'> & {
  active?: boolean;
  parentVariantId?: string;
  marketplaceIds?: string[];
};

export interface Review {
  id: string;
  productId: string;
  orderId?: string;
  userId?: string;
  userName?: string;
  rating: number;
  comment: string;
  createdAt: string;
  images?: string[];
  mediaUrls?: string[];
  status?: string;
  user?: {
    name: string;
  };
  product?: Partial<Product>;
  productName?: string;
  productImage?: string;
  approved?: boolean;
  reply?: string;
  userPhotoUrl?: string;
}
