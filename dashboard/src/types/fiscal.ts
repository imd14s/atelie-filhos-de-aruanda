/** Ambiente da Sefaz: homologação (testes, sem valor fiscal) ou produção. */
export type FiscalEnvironment = 'HOMOLOGATION' | 'PRODUCTION';

/** Origem da nota: pedido da loja ou venda manual. */
export type FiscalInvoiceSource = 'ORDER' | 'MANUAL_SALE';

/** Situação da nota na Sefaz. */
export type FiscalInvoiceStatus = 'PROCESSING' | 'AUTHORIZED' | 'REJECTED' | 'FAILED' | 'CANCELED';

/** Forma de pagamento informada na nota. */
export type InvoicePaymentMethod = 'CASH' | 'CREDIT_CARD' | 'DEBIT_CARD' | 'BANK_SLIP' | 'PIX' | 'OTHER';

/** Endereço do emitente ou do destinatário. */
export interface FiscalAddress {
  street: string | null;
  streetNumber: string | null;
  complement: string | null;
  district: string | null;
  cityName: string | null;
  cityIbgeCode: string | null;
  stateCode: string | null;
  zipCode: string | null;
}

/** Dado obrigatório que ainda falta. */
export interface MissingFiscalField {
  field: string;
  message: string;
}

/** Campos editáveis da configuração da NF-e (o emitente fica no cadastro da empresa). */
export interface FiscalSettingsPayload {
  automaticEmission: boolean;
  environment: FiscalEnvironment;
  invoiceSeries: number;
  nextInvoiceNumber: number;
  defaultNcm: string | null;
  operationNature: string | null;
  additionalInfo: string | null;
}

/** Configuração da NF-e devolvida pela API, com o emitente lido do cadastro da empresa. */
export interface FiscalSettings extends FiscalSettingsPayload {
  legalName: string | null;
  tradeName: string | null;
  companyDocument: string | null;
  stateRegistration: string | null;
  address: FiscalAddress;
  phone: string | null;
  certificateConfigured: boolean;
  certificateHolder: string | null;
  certificateExpiresAt: string | null;
  ready: boolean;
  missing: MissingFiscalField[];
}

/** Destinatário da nota. */
export interface InvoiceRecipient {
  name: string | null;
  document: string | null;
  email: string | null;
  phone: string | null;
  address: FiscalAddress;
}

/** Item da nota. */
export interface InvoiceItem {
  variantId: string | null;
  code: string | null;
  description: string | null;
  gtin: string | null;
  ncmCode: string | null;
  quantity: number | null;
  unitPrice: number | null;
}

/** Dados da nota a emitir. */
export interface InvoiceDraft {
  sourceType: FiscalInvoiceSource;
  sourceId: string;
  sourceLabel: string | null;
  recipient: InvoiceRecipient;
  items: InvoiceItem[];
  shippingAmount: number | null;
  discountAmount: number | null;
  paymentMethod: InvoicePaymentMethod | null;
  inPerson: boolean;
  additionalInfo: string | null;
}

/** Nota emitida (ou tentativa). */
export interface FiscalInvoice {
  id: string;
  sourceType: FiscalInvoiceSource;
  sourceId: string;
  sourceLabel: string | null;
  environment: FiscalEnvironment;
  invoiceSeries: number;
  invoiceNumber: number;
  accessKey: string | null;
  protocolNumber: string | null;
  status: FiscalInvoiceStatus;
  statusCode: string | null;
  statusMessage: string | null;
  recipientName: string | null;
  recipientDocument: string | null;
  totalAmount: number;
  issuedAt: string | null;
  canceledAt: string | null;
  cancelReason: string | null;
  createdBy: string | null;
  canRetry: boolean;
}

/** Rascunho pré-preenchido com pendências. */
export interface InvoicePreparation {
  draft: InvoiceDraft;
  missingFields: MissingFiscalField[];
  settingsMissing: MissingFiscalField[];
  existingInvoices: FiscalInvoice[];
}

/** Página de notas. */
export interface FiscalInvoicePage {
  content: FiscalInvoice[];
  totalElements: number;
  totalPages: number;
  number: number;
  last: boolean;
}
