export interface Card {
    id: string;
    payment_method?: {
        id: string;
    };
    last_four_digits?: string;
    cardholder?: {
        name: string;
    };
    expiration_month?: number;
    expiration_year?: number;
}

export interface PaymentInfo {
    status: string;
    provider: string;
    amount: number;
    sandbox: boolean;
    metadata: {
        qr_code?: string;
        qr_code_base64?: string;
        external_id?: string;
        status_detail?: string;
        [key: string]: any;
    };
}

export interface CheckoutResponse {
    orderId: string;
    status: string;
    payment: PaymentInfo;
}

export interface MercadoPagoConfig {
    publicKey: string;
    pixActive: boolean;
    cardActive: boolean;
    maxInstallments: number;
    interestFree: number;
    pixDiscountPercent: number;
}
