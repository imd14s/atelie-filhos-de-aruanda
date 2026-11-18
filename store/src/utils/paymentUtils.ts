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
 * pt-BR message used when the system is unavailable, the response is 5xx,
 * the network failed, or no friendly message could be extracted. Customer-facing.
 */
export const MAINTENANCE_MESSAGE =
  'O sistema está temporariamente indisponível. Estamos passando por manutenção. ' +
  'Tente novamente em alguns instantes ou entre em contato com nosso suporte.';

/**
 * Extracts per-field validation messages returned by the backend on HTTP 422
 * (`response.data.errors`, a `field -> message` map). Lets the UI list exactly
 * what is missing/invalid instead of showing the generic RFC 7807 `detail`
 * ("One or more fields have invalid values").
 *
 * @param error - The thrown value (AxiosError-like, Error, or unknown).
 * @returns A map of backend field name to pt-BR message; empty when absent.
 */
export const extractFieldErrors = (error: unknown): Record<string, string> => {
  const response = (error as { response?: { data?: { errors?: unknown } } })?.response;
  const rawErrors = response?.data?.errors;

  if (!rawErrors || typeof rawErrors !== 'object' || Array.isArray(rawErrors)) {
    return {};
  }

  const fieldErrors: Record<string, string> = {};
  for (const [fieldName, rawMessage] of Object.entries(rawErrors as Record<string, unknown>)) {
    if (typeof rawMessage === 'string' && rawMessage.trim().length > 0) {
      fieldErrors[fieldName] = rawMessage;
    }
  }
  return fieldErrors;
};

/**
 * Extracts a customer-friendly pt-BR message from any error thrown during
 * checkout/payment flows. Never exposes raw axios messages
 * ("Request failed with status code X"), stack traces, exception class names
 * or any 5xx detail. RFC 7807 fields (response.data.detail / .message) coming
 * from the backend handlers are already friendly and are forwarded for 4xx.
 * When the backend returns per-field validation errors (HTTP 422), those
 * pt-BR messages take precedence over the generic `detail`.
 *
 * @param error - The thrown value (AxiosError, Error, or unknown).
 * @returns A pt-BR message safe to display to the end user.
 */
export const getFriendlyPaymentError = (error: unknown): string => {
  if (!error) return MAINTENANCE_MESSAGE;

  const axiosLike = error as {
    response?: { status?: number; data?: { detail?: string; message?: string } };
    message?: string;
  };
  const response = axiosLike.response;

  if (response) {
    const status = response.status ?? 0;
    if (status >= 500) return MAINTENANCE_MESSAGE;

    const fieldMessages = Object.values(extractFieldErrors(error));
    if (fieldMessages.length > 0) {
      return fieldMessages.join('; ');
    }

    const backendMessage = response.data?.detail || response.data?.message;
    if (backendMessage && typeof backendMessage === 'string' && backendMessage.trim().length > 0) {
      return backendMessage;
    }
    return MAINTENANCE_MESSAGE;
  }

  if (error instanceof Error && error.message) {
    const message = error.message;
    if (/^Request failed with status code/i.test(message)) return MAINTENANCE_MESSAGE;
    if (/^Network Error$/i.test(message)) return MAINTENANCE_MESSAGE;
    if (/timeout of \d+ms exceeded/i.test(message)) return MAINTENANCE_MESSAGE;
    return message;
  }

  return MAINTENANCE_MESSAGE;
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
