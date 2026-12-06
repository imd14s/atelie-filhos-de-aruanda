import type { InvoiceDraft } from '../types/fiscal';
import { digitsOnly, STATE_CODES } from './fiscalFormat';

/**
 * Confere localmente os mesmos dados obrigatórios que o servidor valida, para dar retorno imediato.
 *
 * @param draft dados da nota
 * @returns pendências por campo
 */
export function validateInvoiceDraft(draft: InvoiceDraft): Record<string, string> {
  const errors: Record<string, string> = {};
  const recipient = draft.recipient;
  if ((recipient.name ?? '').trim().length < 2) {
    errors['recipient.name'] = 'Informe o nome completo do cliente.';
  }
  const documentDigits = digitsOnly(recipient.document);
  if (documentDigits.length !== 11 && documentDigits.length !== 14) {
    errors['recipient.document'] = 'Informe um CPF (11 dígitos) ou CNPJ (14 dígitos).';
  }
  const address = recipient.address;
  if (digitsOnly(address.zipCode).length !== 8) {
    errors['recipient.address.zipCode'] = 'Informe o CEP com 8 dígitos.';
  }
  if ((address.street ?? '').trim().length < 2) {
    errors['recipient.address.street'] = 'Informe a rua.';
  }
  if ((address.streetNumber ?? '').trim().length < 1) {
    errors['recipient.address.streetNumber'] = 'Informe o número (ou "SN").';
  }
  if ((address.district ?? '').trim().length < 2) {
    errors['recipient.address.district'] = 'Informe o bairro.';
  }
  if ((address.cityName ?? '').trim().length < 2) {
    errors['recipient.address.cityName'] = 'Informe a cidade.';
  }
  if (!STATE_CODES.includes((address.stateCode ?? '').toUpperCase())) {
    errors['recipient.address.stateCode'] = 'Escolha a UF.';
  }
  draft.items.forEach((item, index) => {
    if ((item.description ?? '').trim().length < 1) {
      errors[`items[${index}].description`] = 'Informe a descrição.';
    }
    if (digitsOnly(item.ncmCode).length !== 8) {
      errors[`items[${index}].ncmCode`] = 'Informe o NCM com 8 dígitos.';
    }
  });
  if (!draft.paymentMethod) {
    errors.paymentMethod = 'Escolha a forma de pagamento.';
  }
  return errors;
}
