import api from './api';
import { CreateOrderData, ShippingOption, CartItem, Order, Product, MercadoPagoConfig, CheckoutResponse, PaymentInstallmentsResponse } from '../types';
import { TENANT_HEADER } from './productService';

/**
 * Ateliê Filhos de Aruanda - Order & Shipping Service
 * Criação de pedidos, histórico e cálculo de frete.
 */

export const orderService = {
    createOrder: async (orderData: CreateOrderData): Promise<CheckoutResponse> => {
        try {
            const payload = {
                customerName: orderData.customerName || `${orderData.nome || ''} ${orderData.sobrenome || ''}`.trim(),
                customerEmail: orderData.customerEmail || orderData.email,
                items: (orderData.items || []).map(i => ({
                    productId: i.productId,
                    variantId: i.variantId || null,
                    quantity: i.quantity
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
                installments: orderData.installments || 1,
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
            console.error("[orderService] Erro ao criar pedido:", error);
            throw error;
        }
    },

    getMyOrders: async (): Promise<Order[]> => {
        try {
            const response = await api.get('/orders/me', {
                headers: TENANT_HEADER
            });
            // O backend retorna Page<OrderResponse>, então extraímos content
            return response.data.content || [];
        } catch (error) {
            console.error("[orderService] Erro ao buscar meus pedidos:", error);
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
            console.error("[orderService] Erro ao buscar pedido:", error);
            throw error;
        }
    },

    cancelOrder: async (orderId: string, reason: string): Promise<void> => {
        try {
            await api.put(`/orders/${orderId}/cancel`, reason, {
                headers: {
                    ...TENANT_HEADER,
                    'Content-Type': 'text/plain'
                }
            });
        } catch (error) {
            console.error("[orderService] Erro ao cancelar pedido:", error);
            throw error;
        }
    },

    markAsDelivered: async (orderId: string): Promise<void> => {
        try {
            await api.put(`/orders/${orderId}/delivered`, {}, {
                headers: TENANT_HEADER
            });
        } catch (error) {
            console.error("[orderService] Erro ao marcar como entregue:", error);
            throw error;
        }
    },

    calculateShipping: async (cep: string, items: CartItem[] = []): Promise<ShippingOption[]> => {
        try {
            const subtotal = items.reduce((acc, item) => acc + (item.price * item.quantity), 0);
            const payload = {
                cep,
                subtotal,
                items: items.map(i => ({ productId: i.id, quantity: i.quantity }))
            };

            const response = await api.post('/shipping/quotes', payload, {
                headers: TENANT_HEADER
            });

            if (response.data?.options) {
                return response.data.options.map((opt: { name: string; price: number; delivery_time: number; original_price?: number; free_shipping?: boolean }) => ({
                    provider: opt.name,
                    price: opt.price,
                    days: opt.delivery_time,
                    originalPrice: opt.original_price,
                    free: opt.free_shipping
                }));
            }

            return [{
                provider: response.data.provider,
                price: response.data.cost,
                days: response.data.estimatedDays || 5,
                free: response.data.free_shipping
            }];
        } catch (error) {
            console.error("[orderService] Erro ao calcular frete:", error);
            return [];
        }
    },

    // --- HISTÓRICO ---
    history: {
        get: async (): Promise<Product[]> => {
            try {
                const response = await api.get('/history/my', {
                    headers: TENANT_HEADER
                });
                return (response.data.content || [])
                    .map((h: { product: Product }) => h?.product)
                    .filter((p: Product | undefined) => p !== null && p !== undefined);
            } catch (e) {
                console.error("[orderService] Erro ao buscar histórico da API", e);
                return [];
            }
        },
        add: async (productId: string): Promise<void> => {
            if (!productId) return;
            try {
                // O backend identifica o usuário pelo token JWT
                await api.post('/history', { productId }, {
                    headers: TENANT_HEADER
                });
            } catch (e) {
                console.error("[orderService] Erro ao salvar histórico na API", e);
            }
        },
  clear: async (): Promise<void> => {
    try {
      await api.delete('/history/my', {
        headers: TENANT_HEADER
      });
    } catch (e) {
      console.error("[orderService] Erro ao limpar histórico na API", e);
    }
  }
},
  validateDocument: async (document: string, documentType: 'CPF' | 'CNPJ'): Promise<void> => {
  try {
    await api.post('/documents/validate', { document, documentType }, {
      headers: TENANT_HEADER
    });
  } catch (error: unknown) {
    const err = error as { response?: { data?: { message?: string } } };
    throw new Error(err.response?.data?.message || 'Documento inválido');
  }
}
};

export const configService = {
    getMercadoPagoPublicKey: async (): Promise<MercadoPagoConfig | null> => {
        try {
            const response = await api.get('/config/public/mercado-pago/public-key', {
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error) {
            console.error("[configService] Erro ao buscar chave pública do Mercado Pago:", error);
            return null;
        }
    },

    getInstallments: async (amount: number, bin?: string, paymentMethodId?: string): Promise<PaymentInstallmentsResponse[] | null> => {
        try {
            const response = await api.get(`/config/public/mercado-pago/installments`, {
                params: { amount, bin, paymentMethodId },
                headers: TENANT_HEADER
            });
            return response.data;
        } catch (error) {
            console.error("[configService] Erro ao buscar parcelamento dinâmico:", error);
            return null;
        }
    }
};
