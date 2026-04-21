/**
 * Regular expression pattern to detect SQL injection attempts
 * Matches common SQL keywords and syntax
 */
const SQL_INJECTION_PATTERN = /('|\-\-|;|\bdrop\b|\bdelete\b|\binsert\b|\bupdate\b|\bexec\b|\bexecute\b|\bselect\b|\bunion\b|\bcreate\b|\balter\b|\btruncate\b)/i;

/**
 * Regular expression pattern to detect XSS (Cross-Site Scripting) attacks
 * Matches script tags, event handlers, and javascript: protocols
 */
const XSS_PATTERN = /(<\s*script|<\s*img[^>]+onerror|<\s*iframe|javascript:|on(load|error|click|mouse)\s*=|<\s*body[^>]+onload|<\s*input[^>]+onfocus|expression\s*\(|<link[^>]+href\s*=\s*['"]?javascript)/i;

/**
 * Regular expression pattern to detect HTML injection attempts
 * Matches potentially dangerous HTML tags
 */
const HTML_INJECTION_PATTERN = /<\s*\/?\s*(script|iframe|object|embed|applet|meta|link|style|base|form|input|button|textarea|select)(\s|>|\/>)/i;

/**
 * Validation result interface
 * @property isValid - Whether the validation passed
 * @property message - Optional error message if validation failed
 */
export interface ValidationResult {
  isValid: boolean;
  message?: string;
}

export function validateName(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: false, message: 'Store name is required' };
  }

  if (value.trim().length < 2) {
    return { isValid: false, message: 'Name must have at least 2 characters' };
  }

  if (value.length > 100) {
    return { isValid: false, message: 'Name cannot exceed 100 characters' };
  }

  if (SQL_INJECTION_PATTERN.test(value)) {
    return { isValid: false, message: 'Name contains invalid characters' };
  }

  if (XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Name contains disallowed code' };
  }

  return { isValid: true };
}

export function validateDescription(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: true };
  }

  if (value.length > 500) {
    return { isValid: false, message: 'Description cannot exceed 500 characters' };
  }

  if (XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Description contains disallowed code' };
  }

  if (HTML_INJECTION_PATTERN.test(value)) {
    return { isValid: false, message: 'HTML not allowed in this field' };
  }

  return { isValid: true };
}

export function validateAddress(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: true };
  }

  if (value.length > 255) {
    return { isValid: false, message: 'Address cannot exceed 255 characters' };
  }

  if (SQL_INJECTION_PATTERN.test(value) || XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Address contains invalid characters' };
  }

  return { isValid: true };
}

export function validateCity(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: false, message: 'City is required' };
  }

  if (value.length > 100) {
    return { isValid: false, message: 'City cannot exceed 100 characters' };
  }

  if (SQL_INJECTION_PATTERN.test(value) || XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'City contains invalid characters' };
  }

  return { isValid: true };
}

export function validatePhone(value: string): ValidationResult {
  if (!value || value.trim().length === 0) {
    return { isValid: true };
  }

  if (value.length > 20) {
    return { isValid: false, message: 'Phone cannot exceed 20 characters' };
  }

  if (SQL_INJECTION_PATTERN.test(value) || XSS_PATTERN.test(value)) {
    return { isValid: false, message: 'Phone contains invalid characters' };
  }

  return { isValid: true };
}

/**
 * Validates step 1 fields: name and description
 * @param name - The name to validate
 * @param description - The description to validate
 * @returns Object containing validation errors for name and description
 */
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

/**
 * Validates step 2 fields: address, city, and phone
 * @param address - The address to validate
 * @param city - The city to validate
 * @param phone - The phone to validate
 * @returns Object containing validation errors for address, city, and phone
 */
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

/**
 * Formats a phone number string to Brazilian format
 * @param cellphone - The phone number to format
 * @returns Formatted phone number or '-' if empty
 */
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