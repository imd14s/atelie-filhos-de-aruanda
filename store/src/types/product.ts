export interface Category {
    id: string;
    name: string;
    // slug é garantido pelo backend (CategoryResponse + SlugUtil: gerado do nome,
    // não-nulo e único). URLs de categoria devem ser montadas com slug, nunca id.
    slug: string;
    description?: string;
    active?: boolean;
    imageUrl?: string;
    media?: {
        mainMedia?: {
            image?: {
                url?: string;
            };
        };
    };
}

export interface Variant {
    id: string;
    name: string;
    slug?: string;
    price: number;
    originalPrice?: number;
    stock: number;
    sku?: string;
    color?: string;
    size?: string;
    active?: boolean;
    description?: string;
    weight?: number;
    height?: number;
    width?: number;
    length?: number;
    isMain?: boolean;
    images: string[];
    imageUrl?: string;
    media?: { 
        url: string;
        type: 'IMAGE' | 'VIDEO';
        isMain: boolean;
    }[];
}

export interface Review {
    id: string;
    productId: string;
    productSlug?: string;
    orderId?: string;
    userId?: string;
    userName?: string;
    productName?: string;
    productImage?: string;
    user?: {
        name: string;
    };
    rating: number;
    comment: string;
    createdAt: string;
    images?: string[];
    mediaUrls?: string[];
    status?: string;
    product?: Partial<Product>;
    reply?: string;
    userPhotoUrl?: string;
}

export interface CreateReviewData {
    productId: string;
    orderId: string;
    rating: number;
    comment: string;
    media?: {
        url: string;
        type: 'IMAGE' | 'VIDEO';
    }[];
}

export interface Product {
  id: string;
  name: string;
  title?: string;
  slug?: string;
  description: string;
  price: number;
  originalPrice?: number;
  discountPercentage?: number;
  images: string[];
  imageUrl?: string;
  media?: {
    url: string;
    type: 'IMAGE' | 'VIDEO';
    isMain: boolean;
  }[];
  stock: number;
  categoryId: string | null;
  category?: Category | string;
  averageRating?: number | null;
  totalReviews?: number;
  variants: Variant[];
  parentVariantId?: string;
  active?: boolean;
  variantId?: string;
  alertEnabled?: boolean;
  weight?: number;
  height?: number;
  width?: number;
  length?: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface ProductQuestion {
    id: string;
    productId: string;
    userId: string;
    question: string;
    answer?: string;
    status: 'ANSWERED' | 'WAITING' | 'PENDING';
    createdAt: string;
    answeredAt?: string;
    product?: Partial<Product>;
}
