/** Tipos de imagem aceitos pelo servidor de mídia para o logo. */
export const LOGO_ACCEPTED_TYPES = ['image/png', 'image/jpeg', 'image/webp'];

/** Tamanho máximo do logo (2 MB): leve o bastante para o topo dos e-mails. */
export const LOGO_MAX_BYTES = 2 * 1024 * 1024;

/**
 * Confere tipo e tamanho do arquivo de logo antes de enviar.
 *
 * @param file arquivo escolhido
 * @returns mensagem de erro ou nulo quando o arquivo é válido
 */
export const validateLogoFile = (file: File): string | null => {
  if (!LOGO_ACCEPTED_TYPES.includes(file.type)) {
    return 'Envie uma imagem PNG, JPG ou WebP.';
  }
  if (file.size > LOGO_MAX_BYTES) {
    return 'A imagem deve ter no máximo 2 MB.';
  }
  return null;
};
