export interface Order {
id: string;
customerName: string;
total?: number;
totalAmount: number;
finalTotal?: number;
shippingCost: number;
status: 'PENDING' | 'PAID' | 'SHIPPED' | 'DELIVERED' | 'CANCELED' | 'OUT_FOR_DELIVERY';
createdAt: string;
labelUrlMe?: string;
labelUrlCustom?: string;
invoiceUrl?: string;
trackingCode?: string;
shippingIdExternal?: string;
paymentMethod?: string;
discount?: number;
couponCode?: string;
/** Valor efetivamente cobrado pelo provedor (com juros de parcelamento). Null em pagamentos não liquidados (ex.: PIX pendente). */
paidAmount?: number;
items?: OrderItem[];
cancelReason?: string;
reverseTrackingCode?: string;
refundId?: string;
paymentIdExternal?: string;
customerEmail?: string;
customerDocument?: string;
customerPhone?: string;
installments?: number;
shippingAddress?: string;
  shippingProvider?: string;
  shippingServiceName?: string;
  orderNumber?: string;
}

export interface OrderItem {
  productId: string;
  productName: string;
  quantity: number;
  unitPrice: number;
  totalPrice: number;
  productImage: string;
  variantId?: string;
  sku: string;
  color?: string;
  size?: string;
}

export interface CancelOrderDTO {
  reason: string;
}
