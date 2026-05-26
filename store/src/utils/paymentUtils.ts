/**
 * Translates Mercado Pago error codes into friendly pt-BR messages.
 * Never expose raw API messages to the end user.
 * @param error - Mercado Pago error (code string, error object with `code`, or `cause[].code`)
 * @returns Friendly pt-BR message; falls back to a generic message when the code is unknown
 */
export const translateMPError = (error: unknown): string => {
  const errorInfo = error as { code?: string; cause?: { code: string }[]; id?: string };
  const rawCode = typeof error === 'string' ? error : (errorInfo?.code || errorInfo?.cause?.[0]?.code || errorInfo?.id);
  const code = (rawCode || 'default') as string;

  const errorMap: Record<string, string> = {
    // Erros de cartão / tokenização
    '205': 'Número do cartão inválido.',
    '208': 'Mês de validade inválido.',
    '209': 'Ano de validade inválido.',
    '211': 'Número do documento inválido.',
    '212': 'Tipo de documento inválido.',
    '213': 'Subtipo de documento inválido.',
    '214': 'Número do documento inválido.',
    '220': 'Banco emissor inválido.',
    '221': 'Nome do titular inválido.',
    '224': 'Código de segurança inválido.',
    'E301': 'Número do cartão inválido.',
    'E302': 'Código de segurança inválido.',
    '316': 'Nome do titular inválido.',
    '322': 'Tipo de documento inválido.',
    '323': 'Subtipo de documento inválido.',
    '324': 'Número do documento inválido.',
    '325': 'Mês de validade inválido.',
    '326': 'Ano de validade inválido.',

    // Erros da API de pagamento
    'cc_rejected_bad_filled_card_number': 'Número do cartão incorreto. Verifique e tente novamente.',
    'cc_rejected_bad_filled_date': 'Data de validade incorreta.',
    'cc_rejected_bad_filled_other': 'Dados do cartão incorretos. Confira os campos.',
    'cc_rejected_bad_filled_security_code': 'Código de segurança (CVV) incorreto.',
    'cc_rejected_blacklist': 'Não foi possível processar o pagamento. Use outro cartão.',
    'cc_rejected_call_for_authorize': 'Pagamento não autorizado. Entre em contato com seu banco.',
    'cc_rejected_card_disabled': 'Este cartão está desativado. Contate seu banco ou use outro.',
    'cc_rejected_card_error': 'Erro ao processar o cartão. Tente novamente.',
    'cc_rejected_duplicated_payment': 'Pagamento duplicado detectado. Aguarde alguns minutos e tente novamente.',
    'cc_rejected_high_risk': 'Pagamento recusado por segurança. Use outro método ou cartão.',
    'cc_rejected_insufficient_amount': 'Saldo insuficiente no cartão.',
    'cc_rejected_invalid_installments': 'Número de parcelas inválido para este cartão.',
    'cc_rejected_max_attempts': 'Limite de tentativas atingido. Tente novamente amanhã ou use outro cartão.',
    'cc_rejected_other_reason': 'Pagamento recusado pelo banco. Entre em contato com ele.',

    // Erros gerais de integração
    'empty_token': 'Erro ao processar os dados do cartão. Tente novamente.',
    'params_error': 'Dados de pagamento incompletos ou inválidos.',
    'default': 'Não foi possível processar o pagamento agora. Verifique os dados e tente novamente.'
  };

  return errorMap[code] || errorMap['default'];
};

/**
 * Maps CardForm validation errors into a friendly pt-BR message.
 * @param errors - Array of CardForm field errors (each may carry a `field` name)
 * @returns Friendly pt-BR message pointing to the first invalid field, or empty string
 */
export const mapCardFormErrors = (errors: unknown[]): string => {
  if (!errors || errors.length === 0) return '';

  const firstError = errors[0] as { field?: string };
  const fieldName = (firstError && firstError.field) || '';

  const fieldMap: Record<string, string> = {
    'cardNumber': 'número do cartão',
    'securityCode': 'código de segurança',
    'expirationDate': 'data de validade',
    'expirationMonth': 'mês de validade',
    'expirationYear': 'ano de validade',
    'cardholderName': 'nome do titular',
    'identificationNumber': 'número do documento',
    'installments': 'parcelas'
  };

  const name = fieldMap[fieldName] || 'os dados do cartão';
  return `Verifique ${name} e tente novamente.`;
};
