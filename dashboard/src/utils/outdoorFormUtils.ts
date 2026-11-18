import type { OutdoorBannerFormData, OutdoorBannerPayload } from '../types/outdoor';

/** Dimensões oficiais das artes exibidas ao administrador. */
export const OUTDOOR_IMAGE_SIZES = {
  desktop: { width: 1920, height: 600 },
  mobile: { width: 800, height: 600 }
} as const;

/**
 * Valida uma URL de destino: apenas caminhos internos ( iniciando com / ) ou
 * links http(s) são aceitos. Bloqueia esquemas como javascript: e data:.
 *
 * @param url - URL digitada pelo administrador.
 * @returns Verdadeiro quando a URL pode ser usada como destino.
 */
export function isValidOutdoorUrl(url: string): boolean {
  const trimmed = url.trim();
  return /^(\/|https?:\/\/)\S+$/i.test(trimmed);
}

/**
 * Monta o payload da API a partir do formulário, garantindo que apenas um
 * destino (variante ou URL) seja enviado.
 *
 * @param form - Dados atuais do formulário.
 * @param imageUrls - URLs finais das artes já enviadas.
 * @returns Payload pronto para criação/edição.
 */
export function buildOutdoorPayload(
  form: OutdoorBannerFormData,
  imageUrls: { desktop: string; mobile: string }
): OutdoorBannerPayload {
  return {
    title: form.title.trim(),
    altText: form.altText.trim() || null,
    imageDesktopUrl: imageUrls.desktop,
    imageMobileUrl: imageUrls.mobile,
    linkType: form.linkType,
    variantId: form.linkType === 'VARIANT' ? form.variantId : null,
    customUrl: form.linkType === 'CUSTOM_URL' ? form.customUrl.trim() : null
  };
}

/**
 * Indica se o formulário pode ser enviado.
 *
 * @param form - Dados atuais do formulário.
 * @param imageUrls - URLs finais das artes já enviadas.
 * @returns Verdadeiro quando título, artes e destino estão preenchidos.
 */
export function isOutdoorFormValid(
  form: OutdoorBannerFormData,
  imageUrls: { desktop: string; mobile: string }
): boolean {
  if (!form.title.trim() || !imageUrls.desktop || !imageUrls.mobile) {
    return false;
  }
  if (form.linkType === 'VARIANT') {
    return Boolean(form.variantId);
  }
  return isValidOutdoorUrl(form.customUrl);
}
