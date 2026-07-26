import { Address } from './address';

export interface OrderItem {
  id?: string;
  productId: string;
  variantId: string | null;
  productSlug?: string;
  quantity: number;
  name?: string;
  productName?: string;
  productSku?: string;
  price?: number;
  unitPrice?: number;
  subtotal?: number;
  totalPrice?: number;
  discount?: number;
  image?: string;
  productImage?: string;
  color?: string;
  size?: string;
  product?: {
    id: string;
    name: string;
    title?: string;
    price: number;
    images?: string[];
  };
}

export interface CreateOrderData {
    customerName?: string;
    customerEmail?: string;
    email?: string;
    userId?: string;
    items: OrderItem[];
    shippingAddress: Address | string;
    paymentMethod: string;
    paymentToken?: string | null;
    cardId?: string | null;
    saveCard?: boolean;
    saveAddress?: boolean;
    couponCode?: string | null;
  shipping?: {
    serviceId?: string;
    providerCode?: string;
    price?: number;
    serviceName?: string;
    quoteId?: string;
  };
    documentType?: string;
    documentNumber?: string;
    installments?: number;
    issuerId?: string | null;
    discount?: number;
    utm_source?: string;
    utm_medium?: string;
    utm_campaign?: string;
    deviceId?: string;
    paymentMethodId?: string;
    customerPhone?: string;
    securityCode?: string;
}

export interface ShippingOption {
  id?: string;
  provider: string;
  price: number;
  days: number;
  originalPrice?: number;
  free?: boolean;
  providerCode?: string;
  name?: string;
  quoteId?: string;
}

export interface OrderStatusHistoryItem {
  status: string;
  description?: string;
  createdAt: string;
}

export interface Order {
  id: string;
  number?: string;
  orderNumber?: string;
  status: string;
  total: number;
  totalAmount?: number;
  shippingCost?: number;
  discount?: number;
  finalTotal?: number;
  estimatedDeliveryDate?: string;
  statusHistory?: OrderStatusHistoryItem[];
  createdAt: string;
  updatedAt?: string;
  items: OrderItem[];
  shippingAddress: Address | string;
  paymentMethod: string;
  paymentStatus?: string;
  trackingCode?: string;
  cancelReason?: string;
  reverseTrackingCode?: string;
  customerPhone?: string;
  customerEmail?: string;
  customerDocument?: string;
  customerName?: string;
  paymentId?: string;
  installments?: number;
  paidAmount?: number;
  shippingProvider?: string;
  shippingServiceName?: string;
}
