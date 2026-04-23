/* eslint-disable react-refresh/only-export-components */
import React, { createContext, useContext, useState, useCallback, ReactNode } from 'react';
import { X, CheckCircle, AlertCircle, Info } from 'lucide-react';

interface Toast {
    id: string;
    message: string;
    type: 'success' | 'error' | 'info';
}

interface ToastContextType {
    addToast: (_message: string, _type?: 'success' | 'error' | 'info') => void;
}

const ToastContext = createContext<ToastContextType | null>(null);

interface ToastProviderProps {
    children: ReactNode;
}

export const ToastProvider: React.FC<ToastProviderProps> = ({ children }) => {
    const [toasts, setToasts] = useState<Toast[]>([]);

    const addToast = useCallback((message: string, type: 'success' | 'error' | 'info' = 'info') => {
        const id = Math.random().toString(36).substring(2, 9);
        setToasts((prev) => [...prev, { id, message, type }]);

        setTimeout(() => {
            setToasts((prev) => prev.filter((t) => t.id !== id));
        }, 5000);
    }, []);

    const removeToast = useCallback((id: string) => {
        setToasts((prev) => prev.filter((t) => t.id !== id));
    }, []);

    return (
        <ToastContext.Provider value={{ addToast }}>
            {children}
            <div className="fixed top-4 left-1/2 -translate-x-1/2 z-[10000] flex flex-col gap-2 max-w-md w-[calc(100%-2rem)] sm:w-auto">
                {toasts.map((toast) => (
                    <div
                        key={toast.id}
                        data-testid="toast-notification"
                        data-testtype={toast.type}
                        className={`flex items-center gap-3 p-4 rounded-sm shadow-xl animate-fade-in-down transition-all ${toast.type === 'success' ? 'bg-[#0f2A44] text-white' :
                                toast.type === 'error' ? 'bg-red-600 text-white' :
                                    'bg-white text-[#0f2A44] border border-gray-200'
                            }`}
                    >
                        {toast.type === 'success' && <CheckCircle size={18} className="text-[#C9A24D]" />}
                        {toast.type === 'error' && <AlertCircle size={18} />}
                        {toast.type === 'info' && <Info size={18} className="text-[#C9A24D]" />}

                        <p data-testid="toast-message" className="font-lato text-xs uppercase tracking-wider flex-grow">{toast.message}</p>

                        <button onClick={() => removeToast(toast.id)} className="opacity-60 hover:opacity-100">
                            <X size={16} />
                        </button>
                    </div>
                ))}
            </div>
        </ToastContext.Provider>
    );
};

export const useToast = (): ToastContextType => {
    const context = useContext(ToastContext);
    if (!context) throw new Error('useToast must be used within a ToastProvider');
    return context;
};
