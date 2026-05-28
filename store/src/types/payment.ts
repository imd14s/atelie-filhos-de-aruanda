export interface Card {
    id: string;
    payment_method?: {
        id: string;
        payment_type_id?: string;
        thumbnail?: string;
    };
    first_six_digits?: string;
    last_four_digits?: string;
    cardholder?: {
        name: string;
        identification?: {
            type: string;
            number: string;
        };
    };
    expiration_month?: number;
    expiration_year?: number;
    issuer?: {
        id: string;
        name: string;
    };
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
        [key: string]: unknown;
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

export interface InstallmentOption {
    installments: number;
    installment_amount: number;
    total_amount: number;
    recommended_message: string;
    installment_rate?: number;
}

export interface PaymentInstallmentsResponse {
    payment_method_id: string;
    payment_type_id: string;
    issuer: {
        id: string;
        name: string;
    };
    processing_mode: string;
    merchant_account_id?: string;
    payer_costs: InstallmentOption[];
}
