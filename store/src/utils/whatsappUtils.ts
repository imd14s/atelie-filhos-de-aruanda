/**
 * Sanitizes a phone number by removing all non-digit characters.
 * @param phone - Raw phone string possibly containing masks (+, -, (), spaces)
 * @returns String containing only digits
 */
export function sanitizePhoneNumber(phone: string): string {
  return phone.replace(/\D/g, '');
}

/**
 * Builds a WhatsApp order URL that opens a chat with a pre-filled message.
 * @param phone - Phone number (with or without formatting masks)
 * @param productName - Name of the product to be ordered
 * @param productUrl - URL of the product page
 * @returns Full WhatsApp URL (wa.me) with encoded text parameter
 */
export function buildWhatsAppOrderUrl(
  phone: string,
  productName: string,
  productUrl: string
): string {
  const cleanPhone = sanitizePhoneNumber(phone);
  const message = `Olá! Gostaria de fazer uma encomenda do produto: ${productName} — ${productUrl}`;
  const encodedMessage = encodeURIComponent(message);
  return `https://wa.me/${cleanPhone}?text=${encodedMessage}`;
}
