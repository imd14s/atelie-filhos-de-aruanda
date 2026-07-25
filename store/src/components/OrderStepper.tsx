import React from 'react';
import { Clock, CreditCard, Truck, CheckCircle, Package, XCircle } from 'lucide-react';

interface Step {
  key: string;
  label: string;
  description: string;
  icon: React.ElementType;
}

interface OrderStepperProps {
  currentStatus: string;
}

const steps: Step[] = [
  { key: 'PENDING', label: 'Recebido', description: 'Aguardando confirmação do pagamento', icon: Clock },
  { key: 'PAID', label: 'Confirmado', description: 'Pagamento aprovado! Preparando envio', icon: CreditCard },
  { key: 'SHIPPED', label: 'Enviado', description: 'Seu pedido saiu para entrega', icon: Truck },
  { key: 'OUT_FOR_DELIVERY', label: 'A Caminho', description: 'Pedido a caminho da sua casa', icon: Package },
  { key: 'DELIVERED', label: 'Entregue', description: 'Recebido com sucesso!', icon: CheckCircle },
];

const cancelledStep: Step = { key: 'CANCELED', label: 'Cancelado', description: 'Pedido cancelado', icon: XCircle };

const getStepIndex = (status: string): number => {
  const index = steps.findIndex((step) => step.key === status);
  return index >= 0 ? index : -1;
};

const OrderStepper: React.FC<OrderStepperProps> = ({ currentStatus }) => {
  if (currentStatus === 'CANCELED') {
    return (
      <div className="flex items-center gap-3 p-4 bg-red-50 border border-red-100 rounded-md" role="list" aria-label="Progresso do pedido">
        <div className="w-10 h-10 rounded-full bg-red-100 flex items-center justify-center shrink-0">
          <XCircle size={20} className="text-red-600" />
        </div>
        <div>
          <p className="text-sm font-bold text-red-800">{cancelledStep.label}</p>
          <p className="text-xs text-red-600">{cancelledStep.description}</p>
        </div>
      </div>
    );
  }

  const currentIndex = getStepIndex(currentStatus);

  return (
    <div className="space-y-0" role="list" aria-label="Progresso do pedido">
      {steps.map((step, index) => {
        const isCompleted = index < currentIndex;
        const isCurrent = index === currentIndex;
        const StepIcon = step.icon;

        return (
          <div key={step.key} className="flex gap-3" role="listitem" aria-label={`${step.label}: ${isCompleted ? 'concluído' : isCurrent ? 'etapa atual' : 'pendente'}`}>
            <div className="flex flex-col items-center">
              <div
                className={`w-8 h-8 rounded-full flex items-center justify-center shrink-0 transition-all ${
                  isCompleted
                    ? 'bg-green-500 text-white'
                    : isCurrent
                    ? 'bg-blue-500 text-white animate-pulse'
                    : 'bg-gray-200 text-gray-400'
                }`}
              >
                <StepIcon size={14} />
              </div>
              {index < steps.length - 1 && (
                <div className={`w-0.5 h-6 ${isCompleted ? 'bg-green-300' : 'bg-gray-200'}`} />
              )}
            </div>
            <div className="pt-1 pb-2">
              <p className={`text-sm font-bold ${isCurrent ? 'text-blue-800' : isCompleted ? 'text-green-700' : 'text-gray-400'}`}>
                {step.label}
              </p>
              {(isCurrent || isCompleted) && (
                <p className={`text-xs ${isCurrent ? 'text-blue-600' : 'text-green-600'}`}>
                  {step.description}
                </p>
              )}
            </div>
          </div>
        );
      })}
    </div>
  );
};

export default OrderStepper;
