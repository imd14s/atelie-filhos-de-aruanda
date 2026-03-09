export {};

declare global {
  interface CardFormInstance {
    getCardFormData(): { token?: string, installments?: string, issuer?: string };
    submit(): void;
  }

  interface MercadoPagoInstance {
    cardForm(options: Record<string, unknown>): CardFormInstance;
  }

  interface Window {
    MercadoPago: new (publicKey: string, options?: { locale?: string }) => MercadoPagoInstance;
  }
}
