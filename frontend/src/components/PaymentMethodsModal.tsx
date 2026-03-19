import React from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { X, CreditCard, QrCode, Receipt, ShieldCheck, CheckCircle2 } from 'lucide-react';

interface PayerCost {
  installments: number;
  installment_rate: number;
  installment_amount: number;
  total_amount: number;
  recommended_message: string;
}

interface PaymentMethodsModalProps {
  isOpen: boolean;
  onClose: () => void;
  installments: any[];
  isLoading: boolean;
  pixDiscount?: number;
}

const PaymentMethodsModal: React.FC<PaymentMethodsModalProps> = ({
  isOpen,
  onClose,
  installments,
  isLoading,
  pixDiscount = 0
}) => {
  // Extrai as opções de parcelamento do primeiro método de pagamento retornado (geralmente o principal)
  const payerCosts: PayerCost[] = React.useMemo(() => {
    if (!installments || installments.length === 0) return [];
    return installments[0]?.payer_costs || [];
  }, [installments]);

  if (!isOpen) return null;

  return (
    <AnimatePresence>
      <div className="fixed inset-0 z-[100] flex items-center justify-center p-4">
        {/* Backdrop glassmorphism */}
        <motion.div
          initial={{ opacity: 0 }}
          animate={{ opacity: 1 }}
          exit={{ opacity: 0 }}
          onClick={onClose}
          className="absolute inset-0 bg-black/40 backdrop-blur-sm"
        />

        {/* Modal Content */}
        <motion.div
          initial={{ opacity: 0, scale: 0.9, y: 20 }}
          animate={{ opacity: 1, scale: 1, y: 0 }}
          exit={{ opacity: 0, scale: 0.9, y: 20 }}
          className="relative w-full max-w-lg overflow-hidden rounded-3xl border border-white/20 bg-white/80 shadow-2xl backdrop-blur-md"
        >
          {/* Header */}
          <div className="flex items-center justify-between border-b border-gray-100 p-6">
            <h3 className="text-xl font-bold text-gray-800">Meios de Pagamento</h3>
            <button
              onClick={onClose}
              className="rounded-full p-2 text-gray-400 transition-colors hover:bg-gray-100 hover:text-gray-600"
            >
              <X className="h-6 w-6" />
            </button>
          </div>

          <div className="max-h-[70vh] overflow-y-auto p-6 space-y-8">
            {/* Cartão de Crédito */}
            <section className="space-y-4">
              <div className="flex items-center gap-2 text-amber-700">
                <CreditCard className="h-5 w-5" />
                <h4 className="font-semibold uppercase tracking-wider text-sm">Cartão de Crédito</h4>
              </div>
              
              {isLoading ? (
                <div className="flex justify-center py-8">
                  <div className="h-8 w-8 animate-spin rounded-full border-4 border-amber-600 border-t-transparent"></div>
                </div>
              ) : payerCosts.length > 0 ? (
                <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
                  {payerCosts.map((option, idx) => {
                    const isInterestFree = option.installment_rate === 0;
                    return (
                      <div 
                        key={idx}
                        className={`flex flex-col rounded-2xl border p-4 transition-all hover:shadow-md ${
                          isInterestFree 
                          ? 'border-emerald-100 bg-emerald-50/50' 
                          : 'border-gray-100 bg-gray-50/50'
                        }`}
                      >
                        <span className="text-sm font-medium text-gray-600">
                          {option.installments}x de
                        </span>
                        <div className="flex items-baseline gap-1">
                          <span className="text-lg font-bold text-gray-900">
                            R$ {option.installment_amount.toLocaleString('pt-BR', { minimumFractionDigits: 2 })}
                          </span>
                        </div>
                        {isInterestFree && (
                          <span className="mt-1 inline-flex w-fit items-center rounded-full bg-emerald-100 px-2 py-0.5 text-[10px] font-bold uppercase text-emerald-700">
                            Sem Juros
                          </span>
                        )}
                        {!isInterestFree && (
                          <span className="mt-1 text-[10px] text-gray-400">Total: R$ {option.total_amount.toLocaleString('pt-BR', { minimumFractionDigits: 2 })}</span>
                        )}
                      </div>
                    );
                  })}
                </div>
              ) : (
                <p className="text-sm text-gray-500 italic">Consulte as opções no checkout.</p>
              )}
            </section>

            {/* PIX */}
            <section className="space-y-4">
              <div className="flex items-center gap-2 text-emerald-700">
                <QrCode className="h-5 w-5" />
                <h4 className="font-semibold uppercase tracking-wider text-sm">PIX</h4>
              </div>
              <div className="rounded-2xl border border-emerald-100 bg-emerald-50/50 p-4">
                <div className="flex items-start justify-between">
                  <div>
                    <p className="font-bold text-gray-900">À vista no PIX</p>
                    <p className="text-xs text-gray-500">Aprovação imediata</p>
                  </div>
                  {pixDiscount > 0 && (
                    <span className="inline-flex items-center rounded-full bg-emerald-600 px-2 py-1 text-[10px] font-bold text-white uppercase">
                      -{pixDiscount}% OFF
                    </span>
                  )}
                </div>
              </div>
            </section>

            {/* Boleto */}
            <section className="space-y-4">
              <div className="flex items-center gap-2 text-blue-700">
                <Receipt className="h-5 w-5" />
                <h4 className="font-semibold uppercase tracking-wider text-sm">Boleto Bancário</h4>
              </div>
              <div className="rounded-2xl border border-blue-50 bg-blue-50/50 p-4">
                <p className="font-bold text-gray-900">Pagamento via Boleto</p>
                <p className="text-xs text-gray-500">Compensação em até 48h úteis</p>
              </div>
            </section>

            {/* Selo de Segurança */}
            <div className="flex items-center justify-center gap-2 border-t border-gray-100 pt-6 text-gray-400">
              <ShieldCheck className="h-4 w-4" />
              <span className="text-[10px] font-medium uppercase tracking-widest">Pagamento 100% Seguro Mercado Pago</span>
            </div>
          </div>
        </motion.div>
      </div>
    </AnimatePresence>
  );
};

export default PaymentMethodsModal;
