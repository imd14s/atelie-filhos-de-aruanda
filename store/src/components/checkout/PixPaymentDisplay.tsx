import React, { useState, useEffect, useCallback } from 'react';
import { Copy, CheckCircle2, Clock, Smartphone, QrCode, AlertTriangle } from 'lucide-react';
import Button from '../ui/Button';
import { PaymentInfo } from '../../types/payment';

interface PixPaymentDisplayProps {
    payment: PaymentInfo;
}

function formatTimeLeft(ms: number): string {
    const totalSeconds = Math.max(0, Math.floor(ms / 1000));
    const minutes = Math.floor(totalSeconds / 60);
    const seconds = totalSeconds % 60;
    return `${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`;
}

const PixPaymentDisplay: React.FC<PixPaymentDisplayProps> = ({ payment }) => {
    const [copied, setCopied] = useState(false);
    const [timeLeft, setTimeLeft] = useState<number>(() => {
        const expiresAt = payment.metadata.date_of_expiration;
        if (!expiresAt) return 0;
        return new Date(expiresAt).getTime() - Date.now();
    });
    const pixCode = payment.metadata.qr_code || '';
    const qrCodeBase64 = payment.metadata.qr_code_base64 || '';
    const isExpired = timeLeft <= 0;

    useEffect(() => {
        const expiresAt = payment.metadata.date_of_expiration;
        if (!expiresAt) return;

        const interval = setInterval(() => {
            const remaining = new Date(expiresAt).getTime() - Date.now();
            setTimeLeft(remaining <= 0 ? 0 : remaining);
        }, 1000);

        setTimeLeft(new Date(expiresAt).getTime() - Date.now());

        return () => clearInterval(interval);
    }, [payment.metadata.date_of_expiration]);

    const handleCopyCode = useCallback(async () => {
        try {
            await navigator.clipboard.writeText(pixCode);
            setCopied(true);
            setTimeout(() => setCopied(false), 2000);
        } catch (error) {
            console.error('Failed to copy PIX code:', error);
        }
    }, [pixCode]);

    if (!pixCode && !qrCodeBase64) {
        return (
            <div className="bg-red-50 border border-red-200 p-4 rounded-md text-red-700 text-sm font-lato">
                Erro ao gerar dados do PIX. Entre em contato com o suporte.
            </div>
        );
    }

    return (
        <div className={`flex flex-col items-center gap-6 w-full max-w-md mx-auto p-6 bg-white border rounded-lg shadow-sm transition-colors ${
            isExpired ? 'border-red-300 opacity-70' : 'border-[#E5D5B3]'
        }`}>
            {/* Header */}
            <div className="text-center space-y-2">
                <h3 className="font-playfair text-2xl text-[#0f2A44]">Pagamento via PIX</h3>
                <div className={`flex items-center justify-center gap-2 font-lato text-xs uppercase tracking-widest ${
                    isExpired ? 'text-red-500' : 'text-[#C9A24D]'
                }`}>
                    {isExpired ? (
                        <>
                            <AlertTriangle size={14} />
                            <span>PIX Expirado</span>
                        </>
                    ) : (
                        <>
                            <Clock size={14} />
                            <span>Expira em {formatTimeLeft(timeLeft)}</span>
                        </>
                    )}
                </div>
            </div>

            {/* QR Code Container */}
            <div className="relative group p-4 bg-white border-2 border-[#C9A24D] rounded-xl overflow-hidden shadow-inner">
                {qrCodeBase64 ? (
                    <img 
                        src={`data:image/png;base64,${qrCodeBase64}`} 
                        alt="QR Code PIX" 
                        className="w-48 h-48 md:w-64 md:h-64 object-contain"
                    />
                ) : (
                    <div className="w-48 h-48 md:w-64 md:h-64 flex flex-col items-center justify-center text-gray-400 bg-gray-50 border border-dashed border-gray-200">
                        <QrCode size={48} className="mb-2 opacity-50" />
                        <span className="text-[10px] uppercase font-lato">QR Code não disponível</span>
                    </div>
                )}
            </div>

            {/* Copia e Cola Container */}
            <div className="w-full space-y-3">
                <div className="flex items-center gap-2 text-[#0f2A44] font-lato text-sm font-semibold mb-1">
                    <Smartphone size={16} />
                    <span>PIX Copia e Cola</span>
                </div>
                
                <div className="relative w-full group">
                    <div className="w-full bg-gray-50 border border-[#E5D5B3] p-3 text-[10px] font-mono break-all text-gray-600 rounded-md max-h-24 overflow-y-auto leading-relaxed">
                        {pixCode}
                    </div>
                    
                    <div className="mt-4">
                        <Button 
                            onClick={handleCopyCode}
                            variant={copied ? "gold" : "primary"}
                            className="w-full py-4 text-[11px]"
                        >
                            {copied ? (
                                <>
                                    <CheckCircle2 size={16} />
                                    <span>Copiado para a área de transferência!</span>
                                </>
                            ) : (
                                <>
                                    <Copy size={16} />
                                    <span>Copiar Código PIX</span>
                                </>
                            )}
                        </Button>
                    </div>
                </div>
            </div>

            {/* Instructions */}
            <div className="w-full pt-4 border-t border-gray-100 italic text-[11px] text-gray-500 font-lato leading-relaxed">
                <p className="flex items-start gap-2">
                    <span className="font-bold text-[#C9A24D]">1.</span>
                    Acesse o app do seu banco ou instituição financeira.
                </p>
                <p className="flex items-start gap-2 mt-2">
                    <span className="font-bold text-[#C9A24D]">2.</span>
                    Escolha a opção de pagar via PIX (QR Code ou Copia e Cola).
                </p>
                <p className="flex items-start gap-2 mt-2">
                    <span className="font-bold text-[#C9A24D]">3.</span>
                    Seu pedido será confirmado instantaneamente após o pagamento.
                </p>
            </div>
        </div>
    );
};

export default PixPaymentDisplay;
