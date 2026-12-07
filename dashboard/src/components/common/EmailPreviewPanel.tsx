import { useCallback, useEffect, useRef, useState } from 'react';
import axios from 'axios';
import { AlertTriangle, Eye, Monitor, Send, Smartphone, X } from 'lucide-react';
import { api } from '../../api/axios';
import { toPreheaderPayload } from '../../utils/emailPreheader';

/** Simulated-data scenario offered by the backend for an automation type. */
interface PreviewScenario {
    id: string;
    label: string;
}

/** Faithful preview returned by POST /marketing/email-preview/render. */
interface RenderedPreview {
    subject: string;
    html: string;
    preheader: string;
    unfilledPlaceholders: string[];
    sizeBytes: number;
}

/** Result of POST /marketing/email-preview/send-test. */
interface TestSendResult {
    recipient: string;
    subject: string;
}

type DeviceMode = 'desktop' | 'mobile';

interface EmailPreviewPanelProps {
    /** Automation type of the template (null for generic e-mails such as campaigns). */
    automationType: string | null;
    /** Subject being edited (with placeholders). */
    subject: string;
    /** Body HTML being edited (with placeholders). */
    content: string;
    /** Selected signature, if any. */
    signatureId: string | null;
    /** Inbox preview text being edited (blank = extracted from the body). */
    preheader?: string;
    onClose: () => void;
    /** Delay before re-rendering after an edit (ms). */
    debounceMs?: number;
}

const DEFAULT_SCENARIOS: PreviewScenario[] = [{ id: 'default', label: 'Padrão' }];
// Desktop is wider than 600px so the e-mail's own mobile @media rules (max-width:600px) stay off.
const DEVICE_WIDTH: Record<DeviceMode, number> = { desktop: 700, mobile: 375 };
const GMAIL_CLIP_BYTES = 102 * 1024;

/**
 * Extracts a readable message from an API error (ErrorResponse.detail or message).
 * @param error error thrown by the API client
 * @param fallback message used when nothing useful is found
 * @returns message to show to the admin
 */
function extractErrorMessage(error: unknown, fallback: string): string {
    if (axios.isAxiosError(error)) {
        const data: unknown = error.response?.data;
        if (data && typeof data === 'object') {
            const record = data as { detail?: unknown; message?: unknown };
            if (typeof record.detail === 'string' && record.detail) return record.detail;
            if (typeof record.message === 'string' && record.message) return record.message;
        }
    }
    return fallback;
}

/**
 * Faithful e-mail preview for the template editor.
 * Renders the template being edited (not the saved one) through the same backend path
 * as the real delivery, filled with simulated data scenarios. Lets the admin switch
 * desktop/mobile width, see the final subject and inbox preview text, spot unfilled
 * placeholders and send a test e-mail to their own inbox.
 *
 * @param props template being edited and callbacks
 * @returns preview panel
 */
export function EmailPreviewPanel({
    automationType,
    subject,
    content,
    signatureId,
    preheader,
    onClose,
    debounceMs = 800,
}: EmailPreviewPanelProps) {
    const [scenarios, setScenarios] = useState<PreviewScenario[]>(DEFAULT_SCENARIOS);
    const [scenarioId, setScenarioId] = useState<string>('default');
    const [device, setDevice] = useState<DeviceMode>('desktop');
    const [preview, setPreview] = useState<RenderedPreview | null>(null);
    const [isRendering, setIsRendering] = useState(false);
    const [renderError, setRenderError] = useState<string | null>(null);
    const [isSendingTest, setIsSendingTest] = useState(false);
    const [testFeedback, setTestFeedback] = useState<{ success: boolean; message: string } | null>(null);
    const [frameHeight, setFrameHeight] = useState(500);
    const requestSequence = useRef(0);
    const frameRef = useRef<HTMLIFrameElement>(null);

    // Scenarios depend only on the automation type.
    useEffect(() => {
        let cancelled = false;
        setScenarioId('default');
        if (!automationType) {
            setScenarios(DEFAULT_SCENARIOS);
            return undefined;
        }
        api.get<PreviewScenario[]>(`/marketing/email-preview/scenarios/${automationType}`)
            .then(response => {
                if (!cancelled && Array.isArray(response.data) && response.data.length > 0) {
                    setScenarios(response.data);
                }
            })
            .catch(() => {
                if (!cancelled) setScenarios(DEFAULT_SCENARIOS);
            });
        return () => {
            cancelled = true;
        };
    }, [automationType]);

    const buildPayload = useCallback(() => ({
        automationType: automationType || null,
        subject,
        content,
        signatureId: signatureId || null,
        scenarioId,
        // Omitted (undefined) when blank: the backend keeps the automatic text.
        preheader: toPreheaderPayload(preheader) ?? undefined,
    }), [automationType, subject, content, signatureId, scenarioId, preheader]);

    // Live re-render (debounced) whenever the edited template or the scenario changes.
    useEffect(() => {
        const sequence = ++requestSequence.current;
        const timer = setTimeout(() => {
            setIsRendering(true);
            api.post<RenderedPreview>('/marketing/email-preview/render', buildPayload(), { backgroundRequest: true })
                .then(response => {
                    if (sequence !== requestSequence.current) return;
                    setPreview(response.data);
                    setRenderError(null);
                })
                .catch((error: unknown) => {
                    if (sequence !== requestSequence.current) return;
                    setRenderError(extractErrorMessage(error, 'Não foi possível gerar a prévia.'));
                })
                .finally(() => {
                    if (sequence === requestSequence.current) setIsRendering(false);
                });
        }, debounceMs);
        return () => clearTimeout(timer);
    }, [buildPayload, debounceMs]);

    /** Adjusts the iframe height to the e-mail content (no inner scrollbar). */
    const handleFrameLoad = () => {
        const documentHeight = frameRef.current?.contentDocument?.body?.scrollHeight;
        if (documentHeight && documentHeight > 0) {
            setFrameHeight(documentHeight + 24);
        }
    };

    /** Sends the current preview to the logged-in admin's own inbox. */
    const handleSendTest = async () => {
        setIsSendingTest(true);
        setTestFeedback(null);
        try {
            const response = await api.post<TestSendResult>('/marketing/email-preview/send-test', buildPayload());
            setTestFeedback({ success: true, message: `E-mail de teste enviado para ${response.data.recipient}.` });
        } catch (error: unknown) {
            setTestFeedback({
                success: false,
                message: extractErrorMessage(error, 'Não foi possível enviar o e-mail de teste.'),
            });
        } finally {
            setIsSendingTest(false);
        }
    };

    const isTooLarge = (preview?.sizeBytes ?? 0) > GMAIL_CLIP_BYTES;
    const unfilled = preview?.unfilledPlaceholders ?? [];

    return (
        <div className="border-2 border-indigo-200 rounded-2xl overflow-hidden bg-gray-50">
            <div className="px-4 py-2 bg-indigo-50 border-b border-indigo-200 flex flex-wrap gap-2 justify-between items-center">
                <div className="flex items-center gap-2">
                    <Eye size={16} className="text-indigo-600" />
                    <span className="text-xs font-bold text-indigo-700 uppercase">Prévia fiel com dados simulados</span>
                    {isRendering && (
                        <div className="w-3 h-3 border border-indigo-300 border-t-indigo-600 rounded-full animate-spin" />
                    )}
                </div>
                <div className="flex flex-wrap items-center gap-2">
                    <label className="flex items-center gap-1 text-[10px] font-bold text-indigo-700 uppercase">
                        <span>Cenário</span>
                        <select
                            aria-label="Cenário de dados"
                            value={scenarioId}
                            onChange={event => setScenarioId(event.target.value)}
                            className="text-xs font-medium normal-case border border-indigo-200 rounded-lg px-2 py-1 bg-white"
                        >
                            {scenarios.map(scenario => (
                                <option key={scenario.id} value={scenario.id}>{scenario.label}</option>
                            ))}
                        </select>
                    </label>
                    <div className="flex rounded-lg border border-indigo-200 overflow-hidden" role="group" aria-label="Largura da prévia">
                        <button
                            type="button"
                            onClick={() => setDevice('desktop')}
                            aria-pressed={device === 'desktop'}
                            className={`px-2 py-1 text-xs flex items-center gap-1 ${device === 'desktop' ? 'bg-indigo-600 text-white' : 'bg-white text-indigo-600'}`}
                        >
                            <Monitor size={12} aria-hidden="true" />
                            Computador
                        </button>
                        <button
                            type="button"
                            onClick={() => setDevice('mobile')}
                            aria-pressed={device === 'mobile'}
                            className={`px-2 py-1 text-xs flex items-center gap-1 ${device === 'mobile' ? 'bg-indigo-600 text-white' : 'bg-white text-indigo-600'}`}
                        >
                            <Smartphone size={12} aria-hidden="true" />
                            Celular
                        </button>
                    </div>
                    <button
                        type="button"
                        onClick={handleSendTest}
                        disabled={isSendingTest || !content}
                        className="px-2 py-1 text-xs font-medium text-white bg-emerald-600 hover:bg-emerald-700 rounded-lg flex items-center gap-1 disabled:opacity-50"
                    >
                        <Send size={12} aria-hidden="true" />
                        {isSendingTest ? 'Enviando…' : 'Enviar teste para meu e-mail'}
                    </button>
                    <button
                        type="button"
                        onClick={onClose}
                        className="text-gray-400 hover:text-gray-600 p-1"
                        title="Fechar prévia"
                        aria-label="Fechar prévia"
                    >
                        <X size={14} />
                    </button>
                </div>
            </div>

            {testFeedback && (
                <p
                    role="status"
                    className={`px-4 py-2 text-xs border-b ${testFeedback.success ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-red-50 text-red-700 border-red-200'}`}
                >
                    {testFeedback.message}
                </p>
            )}

            {preview && (
                <div className="px-4 py-3 bg-white border-b border-gray-200">
                    <p className="text-[10px] font-bold text-gray-400 uppercase">Como aparece na caixa de entrada</p>
                    <p className="text-sm font-semibold text-gray-900 truncate">{preview.subject}</p>
                    <p className="text-xs text-gray-500 truncate">{preview.preheader}</p>
                </div>
            )}

            {(unfilled.length > 0 || isTooLarge) && (
                <div className="px-4 py-2 bg-amber-50 border-b border-amber-200 text-xs text-amber-800 space-y-1">
                    {unfilled.length > 0 && (
                        <p className="flex items-start gap-1">
                            <AlertTriangle size={12} className="mt-0.5 shrink-0" aria-hidden="true" />
                            <span>
                                Campos sem valor neste tipo de e-mail (aparecerão assim para o cliente):{' '}
                                {unfilled.map(name => `{{{${name}}}}`).join(', ')}
                            </span>
                        </p>
                    )}
                    {isTooLarge && (
                        <p className="flex items-start gap-1">
                            <AlertTriangle size={12} className="mt-0.5 shrink-0" aria-hidden="true" />
                            <span>
                                E-mail com {Math.round((preview?.sizeBytes ?? 0) / 1024)}KB: o Gmail corta mensagens acima de 102KB.
                            </span>
                        </p>
                    )}
                </div>
            )}

            <div className="overflow-x-auto bg-gray-100 p-4">
                {renderError ? (
                    <p className="text-sm text-red-600 text-center py-10">{renderError}</p>
                ) : !preview ? (
                    <div className="flex items-center justify-center h-[300px]">
                        <div className="w-6 h-6 border-2 border-indigo-300 border-t-indigo-600 rounded-full animate-spin" />
                    </div>
                ) : (
                    <iframe
                        ref={frameRef}
                        srcDoc={preview.html}
                        title="Prévia do e-mail"
                        onLoad={handleFrameLoad}
                        style={{ width: `${DEVICE_WIDTH[device]}px`, height: `${frameHeight}px` }}
                        className="block mx-auto border-0 bg-white shadow-sm"
                        sandbox="allow-same-origin"
                    />
                )}
            </div>
        </div>
    );
}
