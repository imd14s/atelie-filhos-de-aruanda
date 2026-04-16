const SQL_INJECTION_PATTERN = /('|\-\-|;|\bdrop\b|\bdelete\b|\binsert\b|\bupdate\b|\bexec\b|\bexecute\b|\bselect\b|\bunion\b|\bcreate\b|\balter\b|\btruncate\b)/i;

const XSS_PATTERN = /(<\s*script|<\s*img[^>]+onerror|<\s*iframe|javascript:|on(load|error|click|mouse)\s*=|<\s*body[^>]+onload|<\s*input[^>]+onfocus|expression\s*\(|<link[^>]+href\s*=\s*['"]?javascript)/i;

const HTML_INJECTION_PATTERN = /<\s*\/?\s*(script|iframe|object|embed|applet|meta|link|style|base|form|input|button|textarea|select)(\s|>|\/>)/i;

export interface ValidationResult {
  isValid: boolean;
  message?: string;
}

export function validateName(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: false, message: 'Nome da loja é obrigatório' };
  }

  if (value.trim().length < 2) {
    return { isValid: false, message: 'Nome deve ter pelo menos 2 caracteres' };
  }

  if (value.length > 100) {
    return { isValid: false, message: 'Nome não pode exceder 100 caracteres' };
  }

  if (SQL_INJECTION_PATTERN.test(value)) {
    return { isValid: false, message: 'Nome contém caracteres inválidos' };
  }

  if (XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Nome contém código não permitido' };
  }

  return { isValid: true };
}

export function validateDescription(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: true };
  }

  if (value.length > 500) {
    return { isValid: false, message: 'Descrição não pode exceder 500 caracteres' };
  }

  if (XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Descrição contém código não permitido' };
  }

  if (HTML_INJECTION_PATTERN.test(value)) {
    return { isValid: false, message: 'HTML não permitido neste campo' };
  }

  return { isValid: true };
}

export function validateAddress(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: true };
  }

  if (value.length > 255) {
    return { isValid: false, message: 'Endereço não pode exceder 255 caracteres' };
  }

  if (SQL_INJECTION_PATTERN.test(value) || XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Endereço contém caracteres inválidos' };
  }

  return { isValid: true };
}

export function validateCity(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: false, message: 'Cidade é obrigatória' };
  }

  if (value.length > 100) {
    return { isValid: false, message: 'Cidade não pode exceder 100 caracteres' };
  }

  if (SQL_INJECTION_PATTERN.test(value) || XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Cidade contém caracteres inválidos' };
  }

  return { isValid: true };
}

export function validatePhone(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: true };
  }

  if (value.length > 20) {
    return { isValid: false, message: 'Telefone não pode exceder 20 caracteres' };
  }

  if (SQL_INJECTION_PATTERN.test(value) || XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Telefone contém caracteres inválidos' };
  }

  return { isValid: true };
}

export function validateStep1(name: string, description: string): { name?: string; description?: string } {
  const errors: { name?: string; description?: string } = {};

  const nameResult = validateName(name);
  if (!nameResult.isValid) {
    errors.name = nameResult.message;
  }

  const descResult = validateDescription(description);
  if (!descResult.isValid) {
    errors.description = descResult.message;
  }

  return errors;
}

export function validateStep2(address: string, city: string, phone: string): { address?: string; city?: string; phone?: string } {
  const errors: { address?: string; city?: string; phone?: string } = {};

  const addressResult = validateAddress(address);
  if (!addressResult.isValid) {
    errors.address = addressResult.message;
  }

  const cityResult = validateCity(city);
  if (!cityResult.isValid) {
    errors.city = cityResult.message;
  }

const phoneResult = validatePhone(phone);
if (!phoneResult.isValid) {
errors.phone = phoneResult.message;
}

return errors;
}

export function formatPhone(cellphone?: string): string {
if (!cellphone) return '-';
const clean = cellphone.replace(/\D/g, '');
if (clean.length === 11) {
return clean.replace(/(\d{2})(\d{5})(\d{4})/, '($1) $2-$3');
}
if (clean.length === 10) {
return clean.replace(/(\d{2})(\d{4})(\d{4})/, '($1) $2-$3');
}
return cellphone;
}