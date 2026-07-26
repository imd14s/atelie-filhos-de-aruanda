import api from './api';
import { CreateOrderData, ShippingOption, CartItem, Order, Product, MercadoPagoConfig, CheckoutResponse, PaymentInstallmentsResponse } from '../types';
import { normalizeProduct, RawProduct, TENANT_HEADER } from './productService';

/**
 * Ateliê Filhos de Aruanda - Order & Shipping Service
 * Order creation, history and shipping calculation.
 */

let cachedThreshold: number | null = null;
let thresholdPromise: Promise<number | null> | null = null;

export const orderService = {
    createOrder: async (orderData: CreateOrderData): Promise<CheckoutResponse> => {
        try {
            const payload = {
                customerName: orderData.customerName || '',
                customerEmail: orderData.customerEmail || orderData.email,
                items: (orderData.items || []).map(orderItem => ({
                    productId: orderItem.productId,
                    variantId: orderItem.variantId || null,
                    quantity: orderItem.quantity
                })),
                shipping: {
                    ...(typeof orderData.shippingAddress === 'object' ? orderData.shippingAddress : {}),
                    ...(orderData.shipping || {})
                },
                paymentMethod: orderData.paymentMethod || 'pix',
                paymentToken: orderData.paymentToken || null,
                cardId: orderData.cardId || null,
                saveCard: orderData.saveCard || false,
                saveAddress: orderData.saveAddress || false,
                couponCode: orderData.couponCode || null,
                discount: orderData.discount || 0,
                customerDocument: orderData.documentNumber || null,
                customerDocumentType: orderData.documentType || null,
                customerPhone: orderData.customerPhone || null,
                installments: orderData.installments ?? 1,
                issuerId: orderData.issuerId || null,
                utm_source: orderData.utm_source || null,
                utm_medium: orderData.utm_medium || null,
                utm_campaign: orderData.utm_campaign || null,
                deviceId: orderData.deviceId || null,
                paymentMethodId: orderData.paymentMethodId || null,
                securityCode: orderData.securityCode || null
            };

            const response = await api.post('/checkout', payload, {
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error) {
  console.error("[orderService] Error creating order:", error);
            throw error;
        }
    },

    getMyOrders: async (): Promise<Order[]> => {
        try {
            const response = await api.get('/orders/me', {
                headers: TENANT_HEADER
            });
            // Backend returns Page<OrderResponse>, so extract content
            return response.data.content || [];
        } catch (error) {
  console.error("[orderService] Error fetching my orders:", error);
            throw error;
        }
    },

    getOrderById: async (orderId: string): Promise<Order> => {
        try {
            const response = await api.get(`/orders/${orderId}`, {
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error) {
  console.error("[orderService] Error fetching order:", error);
            throw error;
        }
    },

    cancelOrder: async (orderId: string, reason: string): Promise<void> => {
        try {
            await api.patch(`/orders/${orderId}/status`, { status: 'CANCELED', reason }, {
                headers: TENANT_HEADER
            });
        } catch (error) {
  console.error("[orderService] Error canceling order:", error);
            throw error;
        }
    },

    markAsDelivered: async (orderId: string): Promise<void> => {
        try {
            await api.patch(`/orders/${orderId}/status`, { status: 'DELIVERED' }, {
                headers: TENANT_HEADER
            });
        } catch (error) {
  console.error("[orderService] Error marking as delivered:", error);
            throw error;
        }
    },

    calculateShipping: async (cepCode: string, items: CartItem[] = []): Promise<{ options: ShippingOption[]; freeShippingThreshold: number | null }> => {
        try {
            const subtotal = items.reduce((accumulated, item) => accumulated + (item.price * item.quantity), 0);
      const payload = {
        cep: cepCode,
        subtotal,
                items: items.map(cartItem => ({ productId: cartItem.id, quantity: cartItem.quantity }))
            };

            const response = await api.post('/shipping/quotes', payload, {
                headers: TENANT_HEADER
            });

            const freeShippingThreshold: number | null = response.data.freeShippingThreshold != null
                ? Number(response.data.freeShippingThreshold)
                : null;

            const quoteId: string | undefined = response.data.quoteId;

      if (response.data?.options) {
		return {
          freeShippingThreshold,
          options: response.data.options.map((shippingOption: { id?: string; name: string; price: number; deliveryTime: number; freeShipping?: boolean; originalPrice?: number; providerCode?: string }) => ({
            id: shippingOption.id,
            provider: shippingOption.name,
            price: shippingOption.price,
            days: shippingOption.deliveryTime,
            originalPrice: shippingOption.originalPrice,
            free: shippingOption.freeShipping,
            providerCode: shippingOption.providerCode,
            name: shippingOption.name,
            quoteId
          }))
        };
      }

      return {
        freeShippingThreshold,
        options: [{
          provider: response.data.provider,
          price: response.data.shippingCost,
          days: response.data.estimatedDays || 5,
          free: response.data.freeShipping,
          quoteId
        }]
      };
        } catch (error) {
  console.error("[orderService] Error calculating shipping:", error);
            return { options: [], freeShippingThreshold: null };
        }
    },

    /**
     * Retorna o threshold de frete grátis com cache em módulo.
     * Evita request repetido a cada renderização do FreeShippingBanner.
     */
    getFreeShippingThreshold: async (): Promise<number | null> => {
        if (cachedThreshold !== null) return cachedThreshold;
        if (thresholdPromise) return thresholdPromise;

        thresholdPromise = orderService.calculateShipping('01001000', [])
            .then(result => {
                cachedThreshold = result.freeShippingThreshold;
                return cachedThreshold;
            })
            .catch(() => null)
            .finally(() => { thresholdPromise = null; });

        return thresholdPromise;
    },

    // --- HISTORY ---
    history: {
        get: async (): Promise<Product[]> => {
            try {
                const response = await api.get('/history/my', {
                    headers: TENANT_HEADER
                });
                return (response.data.content || [])
                    .map((historyItem: { product: RawProduct }) =>
                        historyItem?.product ? normalizeProduct(historyItem.product) : null,
                    )
                    .filter((productItem: Product | null): productItem is Product => productItem !== null);
            } catch (error) {
  console.error("[orderService] Error fetching history from API", error);
                return [];
            }
        },
        add: async (productId: string): Promise<void> => {
            if (!productId) return;
            try {
                // Backend identifies user by JWT token
                await api.post('/history', { productId }, {
                    headers: TENANT_HEADER
                });
            } catch (error) {
  console.error("[orderService] Error saving history to API", error);
            }
        },
  clear: async (): Promise<void> => {
    try {
      await api.delete('/history/my', {
        headers: TENANT_HEADER
      });
    } catch (error) {
  console.error("[orderService] Error clearing history from API", error);
    }
  }
},
  validateDocument: async (document: string, documentType: 'CPF' | 'CNPJ'): Promise<void> => {
    try {
      await api.post('/documents/validate', { document, documentType }, {
        headers: TENANT_HEADER
      });
    } catch (error: unknown) {
      console.error('[orderService] Error validating document:', error);
      const axiosError = error as { response?: { data?: { detail?: string; title?: string } } };
      throw new Error(axiosError.response?.data?.detail || axiosError.response?.data?.title || 'Documento inválido');
    }
  }
};

/**
 * Shape cru devolvido por InstallmentsResponse.java (camelCase, envelopado em `options`).
 * Convertido em PaymentInstallmentsResponse[] por configService.getInstallments.
 */
interface BackendInstallmentsResponse {
    options: Array<{
        paymentMethodId: string;
        paymentTypeId: string;
        issuer: { id: string; name: string } | null;
        payerCosts: Array<{
            installments: number;
            installmentRate: number;
            discountRate: number;
            installmentAmount: number;
            totalAmount: number;
            recommendedMessage: string;
        }>;
    }>;
}

export const configService = {
    getMercadoPagoPublicKey: async (): Promise<MercadoPagoConfig | null> => {
        try {
            const response = await api.get('/config/public/mercado-pago/public-key', {
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error) {
  console.error("[configService] Error fetching Mercado Pago public key:", error);
            return null;
        }
    },

    getInstallments: async (amount: number, bin?: string, paymentMethodId?: string): Promise<PaymentInstallmentsResponse[] | null> => {
        try {
            const response = await api.get<BackendInstallmentsResponse>(`/config/public/mercado-pago/installments`, {
                params: { amount, bin, paymentMethodId },
                headers: TENANT_HEADER
            });
            // O backend devolve { options: [...] } em camelCase (InstallmentsResponse.java).
            // O restante do frontend (tipos, utils, componentes) consome o shape nativo do
            // Mercado Pago: array de payment_methods em snake_case. Adaptamos aqui na borda.
            return response.data.options.map(option => ({
                payment_method_id: option.paymentMethodId,
                payment_type_id: option.paymentTypeId,
                issuer: option.issuer,
                payer_costs: option.payerCosts.map(cost => ({
                    installments: cost.installments,
                    installment_amount: cost.installmentAmount,
                    total_amount: cost.totalAmount,
                    recommended_message: cost.recommendedMessage,
                    installment_rate: cost.installmentRate
                }))
            }));
        } catch (error) {
  console.error("[configService] Error fetching dynamic installments:", error);
            return null;
        }
    }
};
