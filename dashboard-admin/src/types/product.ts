export interface ProductMedia {
    id: string;
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
    isCover: boolean;
    file?: File; // Para upload diferido
}

export interface ProductVariant {
    id: string;
    sku: string;
    title?: string;
    description?: string;
    price: number;
    promotionalPrice?: number;
    originalPrice?: number;
    stock: number;
    weight?: number;
    height?: number;
    width?: number;
    length?: number;
    color?: string;
    size?: string;
    imageUrl?: string;
    isMain?: boolean;
    media?: ProductMedia[];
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
    title: string;
    description: string;
    active: boolean;
    alertEnabled?: boolean;
    category: string;
    price: number;
    promotionalPrice?: number;
    originalPrice?: number;
    stock: number;
    variants: ProductVariant[];
    imageUrl?: string;
    media: ProductMedia[];
    marketplaceIds?: string[];
    dimensions?: ProductDimensions;
    seo?: ProductSEO;
    parentVariantId?: string;
    tenantId: string;
    createdAt: string;
    updatedAt: string;
}

export type CreateProductDTO = Omit<Product, 'id' | 'createdAt' | 'updatedAt' | 'active'> & {
    active?: boolean;
    imageUrl?: string;
    parentVariantId?: string;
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
