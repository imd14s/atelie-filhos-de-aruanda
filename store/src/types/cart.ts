export interface CartItem {
    id: string;
    name: string;
    slug?: string;
    price: number;
    images: string[];
    quantity: number;
    variantId: string;
    color?: string;
    size?: string;
}

export interface Cart {
    items: CartItem[];
    total?: number;
}
