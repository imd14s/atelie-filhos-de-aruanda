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

export interface MercadoPagoConfig {
    publicKey: string;
    pixActive: boolean;
    cardActive: boolean;
    maxInstallments: number;
    interestFree: number;
    pixDiscountPercent: number;
}
