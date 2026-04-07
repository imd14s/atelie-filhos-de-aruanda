/**
 * Traduz códigos de erro do Mercado Pago para mensagens amigáveis ao usuário.
 * Segue a regra de não exibir mensagens diretas da API (MAP_FRONTEND / MAP_DASHBOARD).
 */
export const translateMPError = (error: unknown): string => {
  // Se for uma string (código direto ou mensagem)
  const err = error as { code?: string; cause?: { code: string }[]; id?: string };
  const rawCode = typeof error === 'string' ? error : (err?.code || err?.cause?.[0]?.code || err?.id);
  const code = (rawCode || 'default') as string;

  const errorMap: Record<string, string> = {
    // Erros de Cartão / Tokenização
    '205': 'Número do cartão inválido.',
    '208': 'Mês de expiração inválido.',
    '209': 'Ano de expiração inválido.',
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
    '325': 'Mês de expiração inválido.',
    '326': 'Ano de expiração inválido.',
    
    // Erros de Pagamento (API)
    'cc_rejected_bad_filled_card_number': 'Número do cartão incorreto. Verifique e tente novamente.',
    'cc_rejected_bad_filled_date': 'Data de expiração incorreta.',
    'cc_rejected_bad_filled_other': 'Dados do cartão incorretos. Verifique os campos.',
    'cc_rejected_bad_filled_security_code': 'Código de segurança (CVV) incorreto.',
    'cc_rejected_blacklist': 'Não conseguimos processar seu pagamento. Tente outro cartão.',
    'cc_rejected_call_for_authorize': 'O pagamento não foi autorizado. Entre em contato com seu banco.',
    'cc_rejected_card_disabled': 'Este cartão está desativado. Entre em contato com seu banco ou use outro.',
    'cc_rejected_card_error': 'Ocorreu um erro ao processar o cartão. Tente novamente.',
    'cc_rejected_duplicated_payment': 'Pagamento duplicado detectado. Tente novamente em alguns minutos.',
    'cc_rejected_high_risk': 'Pagamento recusado por segurança. Tente outro método ou cartão.',
    'cc_rejected_insufficient_amount': 'Saldo insuficiente no cartão.',
    'cc_rejected_invalid_installments': 'O número de parcelas selecionado não é permitido para este cartão.',
    'cc_rejected_max_attempts': 'Limite de tentativas excedido. Tente novamente amanhã ou use outro cartão.',
    'cc_rejected_other_reason': 'O pagamento foi recusado pelo banco. Entre em contato com eles.',
    
    // Erros Genéricos de Integração
    'empty_token': 'Erro ao processar os dados do cartão. Tente novamente.',
    'params_error': 'Dados de pagamento incompletos ou inválidos.',
    'default': 'Não foi possível processar seu pagamento agora. Verifique os dados e tente novamente.'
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
    'cardNumber': 'Número do cartão',
    'securityCode': 'Código de segurança',
    'expirationDate': 'Data de validade',
    'expirationMonth': 'Mês de expiração',
    'expirationYear': 'Ano de expiração',
    'cardholderName': 'Nome do titular',
    'identificationNumber': 'Número do documento',
    'installments': 'Parcelas'
  };

  const name = fieldMap[fieldName] || 'campo do formulário';
  return `Verifique o ${name.toLowerCase()} e tente novamente.`;
};
