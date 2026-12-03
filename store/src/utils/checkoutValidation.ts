/**
 * Client-side validation of the checkout form.
 *
 * Mirrors the required fields enforced by the backend
 * (`CheckoutProcessRequest` + `CheckoutShippingRequest`) so the visitor gets
 * immediate, friendly pt-BR feedback before the API call — instead of the
 * generic RFC 7807 message ("One or more fields have invalid values").
 */

/** Minimal shape of the checkout form values needed to validate the order. */
export interface CheckoutValidationInput {
  /** Contact e-mail used for order tracking. */
  email: string;
  /** Customer full name. */
  customerName: string;
  /** Phone / WhatsApp (masked or digits). */
  phone: string;
  /** CPF/CNPJ (masked or digits). */
  document: string;
  /** Delivery ZIP code (masked or digits). */
  zipCode: string;
  /** Delivery street. */
  street: string;
  /** Delivery street number. */
  number: string;
  /** Delivery neighborhood. */
  neighborhood: string;
  /** Delivery city. */
  city: string;
  /** Delivery state (UF). */
  state: string;
  /** Whether a shipping option is currently selected. */
  hasShipping: boolean;
  /** Whether the user is typing a brand-new address (vs. a saved one). */
  isAddingNewAddress: boolean;
}

/** Simple e-mail format check (presence is validated separately). */
const EMAIL_PATTERN = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;

/**
 * Validates the checkout form and returns the pt-BR message for every missing
 * or invalid required field, in the same order the fields appear on screen.
 *
 * @param input - Current form values plus the new-address/shipping flags.
 * @returns Ordered list of pt-BR error messages; empty when the form is valid.
 */
export const validateCheckoutForm = (input: CheckoutValidationInput): string[] => {
  const messages: string[] = [];

  // 1. Informações de Contato (ordem da tela: e-mail, telefone, nome, documento).
  if (!input.email.trim()) {
    messages.push('E-mail é obrigatório');
  } else if (!EMAIL_PATTERN.test(input.email.trim())) {
    messages.push('E-mail inválido');
  }

  const phoneDigits = input.phone.replace(/\D/g, '');
  if (!phoneDigits) {
    messages.push('Telefone é obrigatório');
  } else if (phoneDigits.length < 10 || phoneDigits.length > 11) {
    messages.push('Telefone inválido');
  }

  const trimmedName = input.customerName.trim();
  if (!trimmedName) {
    messages.push('Nome é obrigatório');
  } else if (trimmedName.length < 2 || trimmedName.length > 100) {
    messages.push('O nome deve ter entre 2 e 100 caracteres');
  }

  if (!input.document.trim()) {
    messages.push('Documento é obrigatório');
  }

  // 2. Endereço de Entrega (somente quando um endereço novo está sendo digitado).
  if (input.isAddingNewAddress) {
    const zipDigits = input.zipCode.replace(/\D/g, '');
    if (!zipDigits) {
      messages.push('CEP é obrigatório');
    } else if (zipDigits.length !== 8) {
      messages.push('CEP inválido');
    }

    if (!input.street.trim()) messages.push('Rua é obrigatória');
    if (!input.number.trim()) messages.push('Número é obrigatório');
    if (!input.neighborhood.trim()) messages.push('Bairro é obrigatório');
    if (!input.city.trim()) messages.push('Cidade é obrigatória');

    const trimmedState = input.state.trim();
    if (!trimmedState) {
      messages.push('Estado é obrigatório');
    } else if (trimmedState.length !== 2) {
      messages.push('UF deve ter 2 letras');
    }
  }

  // 3. Frete.
  if (!input.hasShipping) {
    messages.push('Selecione uma opção de entrega');
  }

  return messages;
};
