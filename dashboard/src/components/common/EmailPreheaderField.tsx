import { PREHEADER_MAX_LENGTH } from '../../utils/emailPreheader';

interface EmailPreheaderFieldProps {
    /** Unique id linking the label, the input and the hint. */
    id: string;
    /** Current inbox preview text (may contain {{placeholders}}). */
    value: string;
    /** Called with the new text on every edit. */
    onChange: (value: string) => void;
}

/**
 * Optional "inbox preview text" (preheader) field shown under the e-mail subject.
 * Displays a character counter and explains that leaving it blank keeps the automatic text.
 * @param props field id, value and change callback
 * @returns labeled input with hint and counter
 */
export function EmailPreheaderField({ id, value, onChange }: EmailPreheaderFieldProps) {
    const hintId = `${id}-hint`;
    return (
        <div>
            <div className="mb-2 flex items-center justify-between gap-2">
                <label htmlFor={id} className="block text-[10px] font-bold uppercase text-gray-500">
                    Texto de prévia (opcional)
                </label>
                <span className="text-[10px] text-gray-500" aria-hidden="true">
                    {value.length}/{PREHEADER_MAX_LENGTH}
                </span>
            </div>
            <input
                id={id}
                type="text"
                value={value}
                maxLength={PREHEADER_MAX_LENGTH}
                onChange={(event) => onChange(event.target.value)}
                aria-describedby={hintId}
                placeholder="Ex: Seu código vale por 15 minutos"
                className="w-full rounded-xl border p-4 text-base outline-none focus:ring-2 focus:ring-indigo-500"
            />
            <p id={hintId} className="mt-1 text-xs text-gray-500">
                Aparece ao lado do assunto na caixa de entrada. Deixe vazio para usar o começo do e-mail.
                Aceita variáveis como {'{{customer_name}}'}. Ideal: 40 a 100 caracteres.
            </p>
        </div>
    );
}
