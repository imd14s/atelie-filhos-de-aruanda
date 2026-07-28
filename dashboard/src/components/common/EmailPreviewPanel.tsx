import { Eye, X, RefreshCcw } from 'lucide-react';

interface EmailPreviewPanelProps {
    html: string;
    isLoading: boolean;
    onClose: () => void;
    onRefresh?: () => void;
}

/**
 * Renders a preview panel with an iframe showing the rendered email HTML.
 * Includes a header bar with a label, refresh button, and close button.
 */
export function EmailPreviewPanel({ html, isLoading, onClose, onRefresh }: EmailPreviewPanelProps) {
    return (
        <div className="border-2 border-indigo-200 rounded-2xl overflow-hidden bg-gray-50">
            <div className="px-4 py-2 bg-indigo-50 border-b border-indigo-200 flex justify-between items-center">
                <div className="flex items-center gap-2">
                    <Eye size={16} className="text-indigo-600" />
                    <span className="text-xs font-bold text-indigo-700 uppercase">
                        Preview com dados de exemplo
                    </span>
                </div>
                <div className="flex gap-2">
                    {onRefresh && (
                        <button
                            type="button"
                            onClick={onRefresh}
                            className="text-indigo-600 hover:text-indigo-800 p-1"
                            title="Atualizar preview"
                        >
                            <RefreshCcw size={14} />
                        </button>
                    )}
                    <button
                        type="button"
                        onClick={onClose}
                        className="text-gray-400 hover:text-gray-600 p-1"
                        title="Fechar preview"
                    >
                        <X size={14} />
                    </button>
                </div>
            </div>
            <div className="max-h-[500px] overflow-auto bg-white">
                {isLoading ? (
                    <div className="flex items-center justify-center h-[300px]">
                        <div className="w-6 h-6 border-2 border-indigo-300 border-t-indigo-600 rounded-full animate-spin" />
                    </div>
                ) : (
                    <iframe
                        srcDoc={html}
                        title="Email Preview"
                        className="w-full min-h-[500px] border-0"
                        sandbox="allow-same-origin allow-scripts"
                    />
                )}
            </div>
        </div>
    );
}
