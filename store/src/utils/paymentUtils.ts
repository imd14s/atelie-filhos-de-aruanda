/**
 * Translates Mercado Pago error codes to user-friendly messages.
 * Follows the rule of not exposing direct API messages.
 */
export const translateMPError = (error: unknown): string => {
  // If it's a string (direct code or message)
  const errorInfo = error as { code?: string; cause?: { code: string }[]; id?: string };
  const rawCode = typeof error === 'string' ? error : (errorInfo?.code || errorInfo?.cause?.[0]?.code || errorInfo?.id);
  const code = (rawCode || 'default') as string;

  const errorMap: Record<string, string> = {
    // Card / Tokenization Errors
    '205': 'Invalid card number.',
    '208': 'Invalid expiration month.',
    '209': 'Invalid expiration year.',
    '211': 'Invalid document number.',
    '212': 'Invalid document type.',
    '213': 'Invalid document subtype.',
    '214': 'Invalid document number.',
    '220': 'Invalid issuing bank.',
    '221': 'Invalid cardholder name.',
    '224': 'Invalid security code.',
    'E301': 'Invalid card number.',
    'E302': 'Invalid security code.',
    '316': 'Invalid cardholder name.',
    '322': 'Invalid document type.',
    '323': 'Invalid document subtype.',
    '324': 'Invalid document number.',
    '325': 'Invalid expiration month.',
    '326': 'Invalid expiration year.',
    
    // Payment API Errors
    'cc_rejected_bad_filled_card_number': 'Incorrect card number. Verify and try again.',
    'cc_rejected_bad_filled_date': 'Incorrect expiration date.',
    'cc_rejected_bad_filled_other': 'Incorrect card details. Verify the fields.',
    'cc_rejected_bad_filled_security_code': 'Incorrect security code (CVV).',
    'cc_rejected_blacklist': 'Unable to process payment. Try another card.',
    'cc_rejected_call_for_authorize': 'Payment not authorized. Contact your bank.',
    'cc_rejected_card_disabled': 'This card is disabled. Contact your bank or use another.',
    'cc_rejected_card_error': 'Error processing card. Try again.',
    'cc_rejected_duplicated_payment': 'Duplicate payment detected. Try again in a few minutes.',
    'cc_rejected_high_risk': 'Payment declined for security. Try another method or card.',
    'cc_rejected_insufficient_amount': 'Insufficient balance on card.',
    'cc_rejected_invalid_installments': 'Invalid installments number for this card.',
    'cc_rejected_max_attempts': 'Attempts limit exceeded. Try again tomorrow or use another card.',
    'cc_rejected_other_reason': 'Payment declined by bank. Contact them.',
    
    // Generic Integration Errors
    'empty_token': 'Error processing card data. Try again.',
    'params_error': 'Incomplete or invalid payment data.',
    'default': 'Unable to process payment now. Verify data and try again.'
  };

  return errorMap[code] || errorMap['default'];
};

/**
 * Mapeia erros de validação do formulário (CardForm)
 */
export const mapCardFormErrors = (errors: unknown[]): string => {
  if (!errors || errors.length === 0) return '';
  
  // No CardForm v2, os erros podem vir em formatos variados dependendo do field
  // Tentamos pegar o primeiro erro relevante
  const firstError = errors[0] as { field?: string };
  const fieldName = (firstError && firstError.field) || '';
  
  const fieldMap: Record<string, string> = {
    'cardNumber': 'Card number',
    'securityCode': 'Security code',
    'expirationDate': 'Expiration date',
    'expirationMonth': 'Expiration month',
    'expirationYear': 'Expiration year',
    'cardholderName': 'Cardholder name',
    'identificationNumber': 'Document number',
    'installments': 'Installments'
  };

  const name = fieldMap[fieldName] || 'form field';
  return `Verify ${name.toLowerCase()} and try again.`;
};
