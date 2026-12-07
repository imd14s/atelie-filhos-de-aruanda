import { validateInvoiceDraft } from './fiscalValidation';
import type { InvoiceDraft } from '../types/fiscal';

/**
 * Monta um rascunho válido para os testes.
 *
 * @returns rascunho completo
 */
const buildDraft = (): InvoiceDraft => ({
  sourceType: 'MANUAL_SALE',
  sourceId: '11111111-1111-1111-1111-111111111111',
  sourceLabel: 'Venda manual - Vela',
  recipient: {
    name: 'Maria Souza',
    document: '529.982.247-25',
    email: null,
    phone: null,
    address: {
      street: 'Rua A',
      streetNumber: '10',
      complement: null,
      district: 'Centro',
      cityName: 'São Paulo',
      cityIbgeCode: '3550308',
      stateCode: 'SP',
      zipCode: '01001-000'
    }
  },
  items: [{ variantId: null, code: 'VELA', description: 'Vela', gtin: null, ncmCode: '34060000', quantity: 1, unitPrice: 10 }],
  shippingAmount: 0,
  discountAmount: 0,
  paymentMethod: 'PIX',
  inPerson: true,
  additionalInfo: null
});

describe('validateInvoiceDraft', () => {
  it.each([
    ['rascunho completo', (draft: InvoiceDraft) => draft, []],
    ['sem CPF/CNPJ', (draft: InvoiceDraft) => ({ ...draft, recipient: { ...draft.recipient, document: '123' } }), ['recipient.document']],
    ['NCM com 7 dígitos', (draft: InvoiceDraft) => ({ ...draft, items: [{ ...draft.items[0], ncmCode: '3406000' }] }), ['items[0].ncmCode']],
    ['sem forma de pagamento', (draft: InvoiceDraft) => ({ ...draft, paymentMethod: null }), ['paymentMethod']],
    [
      'endereço vazio',
      (draft: InvoiceDraft) => ({
        ...draft,
        recipient: {
          ...draft.recipient,
          address: { street: null, streetNumber: null, complement: null, district: null, cityName: null, cityIbgeCode: null, stateCode: null, zipCode: null }
        }
      }),
      [
        'recipient.address.zipCode',
        'recipient.address.street',
        'recipient.address.streetNumber',
        'recipient.address.district',
        'recipient.address.cityName',
        'recipient.address.stateCode'
      ]
    ]
  ])('%s', (_scenario, change, expectedFields) => {
    expect(Object.keys(validateInvoiceDraft(change(buildDraft())))).toEqual(expectedFields);
  });
});
