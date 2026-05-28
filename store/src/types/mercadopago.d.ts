
export interface PayerCost {
  installments: number;
  installment_rate: number;
  installment_amount: number;
  total_amount: number;
  recommended_message: string;
  labels: string[];
  payment_method_option_id: string;
}

export interface InstallmentResult {
  payment_method_id: string;
  payment_type_id: string;
  issuer: { id: string; name: string };
  payer_costs: PayerCost[];
  agreements: unknown;
}

export interface CardFormInstance {
  getCardFormData(): {
    token?: string,
    installments?: string,
    issuer?: string,
    payment_method_id?: string
  };
  submit(): void;
  mount(): void;
  unmount(): void;
  update(field: string, value: unknown): void;
}

declare global {
  interface MercadoPagoInstance {
    cardForm(options: Record<string, unknown>): CardFormInstance;
    getInstallments(options: {
      amount: string,
      bin?: string,
      paymentTypeId?: string,
      paymentMethodId?: string
    }): Promise<InstallmentResult[]>;
  }

  interface Window {
    MercadoPago: new (publicKey: string, options?: { locale?: string }) => MercadoPagoInstance;
    MP_DEVICE_SESSION_ID?: string;
  }
}
