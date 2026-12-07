/** Maximum length accepted by the backend for the inbox preview text (preheader). */
export const PREHEADER_MAX_LENGTH = 150;

/**
 * Converts the edited inbox preview text into the API value: blank becomes null so the
 * backend keeps extracting the text automatically from the e-mail body.
 * @param value text typed by the admin (may be null)
 * @returns trimmed text, or null when blank
 */
export function toPreheaderPayload(value: string | null | undefined): string | null {
    const trimmed = value?.trim() ?? '';
    return trimmed ? trimmed : null;
}
