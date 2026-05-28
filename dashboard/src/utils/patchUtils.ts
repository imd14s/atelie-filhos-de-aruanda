/**
 * Converte um objeto de dados em um payload para PATCH.
 * - Strings vazias em campos opcionais tornam-se null.
 * - Valores undefined são removidos (não alteram o campo).
 * - Garante que IDs temporários do frontend não sejam enviados.
 */
export function toPatchPayload<T extends object>(
  data: T,
  optionalFields: string[] = []
): Partial<T> {
  const payload: Record<string, unknown> = {};

  Object.entries(data).forEach(([key, value]) => {
    // Ignorar campos que não devem ser enviados via PATCH por padrão (metadados do frontend)
    if (key.startsWith('_') || key === 'tempId') return;

    // Se o valor for uma string vazia e estiver na lista de opcionais, torna-se null
    if (typeof value === 'string' && value.trim() === '') {
      if (optionalFields.includes(key)) {
        payload[key] = null;
      }
      return;
    }

    // Se for undefined, ignoramos (não altera o campo no backend via PATCH)
    if (value === undefined) return;

    // Caso contrário, enviamos o valor como está
    payload[key] = value;
  });

  return payload as Partial<T>;
}
