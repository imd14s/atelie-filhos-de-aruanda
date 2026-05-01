 
export interface CardFormInstance {
  getCardFormData(): {
    token?: string,
    installments?: string,
    issuer?: string,
    payment_method_id?: string
  };
  submit(): void;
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
    }): Promise<any[]>;
  }

  interface Window {
    MercadoPago: new (publicKey: string, options?: { locale?: string }) => MercadoPagoInstance;
    MP_DEVICE_SESSION_ID?: string;
  }
}
