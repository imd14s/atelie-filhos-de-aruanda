export {};

declare global {
  interface CardFormInstance {
    getCardFormData(): { 
      token?: string, 
      installments?: string, 
      issuer?: string,
      payment_method_id?: string 
    };
    submit(): void;
    unmount(): void;
    update(field: string, value: any): void;
    validate(): { field: string, error: string }[];
  }

  interface MercadoPagoInstance {
    cardForm(options: Record<string, unknown>): CardFormInstance;
  }

  interface Window {
    MercadoPago: new (publicKey: string, options?: { locale?: string }) => MercadoPagoInstance;
    MP_DEVICE_SESSION_ID?: string;
  }
}
