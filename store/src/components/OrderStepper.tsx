import React from 'react';
import { Clock, CreditCard, Truck, CheckCircle, XCircle } from 'lucide-react';

interface Step {
  key: string;
  label: string;
  description: string;
  icon: React.ElementType;
}

interface OrderStepperProps {
  currentStatus: string;
}

/** Sequência linear de etapas de progresso do pedido. */
const steps: Step[] = [
  { key: 'PENDING',          label: 'Recebido',   description: 'Aguardando confirmação do pagamento',  icon: Clock },
  { key: 'PAID',             label: 'Confirmado', description: 'Pagamento aprovado! Preparando envio', icon: CreditCard },
  { key: 'SHIPPED',          label: 'Enviado',    description: 'Seu pedido saiu para entrega',         icon: Truck },
  { key: 'OUT_FOR_DELIVERY', label: 'A Caminho',  description: 'Pedido a caminho da sua casa',         icon: Truck },
  { key: 'DELIVERED',        label: 'Entregue',   description: 'Recebido com sucesso!',                icon: CheckCircle },
];

const cancelledStep: Step = {
  key: 'CANCELED',
  label: 'Cancelado',
  description: 'Pedido cancelado',
  icon: XCircle,
};

/**
 * Retorna o índice da etapa correspondente ao status informado.
 * Retorna -1 se o status não for encontrado na lista.
 */
const getStepIndex = (status: string): number =>
  steps.findIndex((step) => step.key === status);

/**
 * Stepper visual de progresso do pedido.
 * - Mobile: layout vertical
 * - Desktop (md+): layout horizontal
 * - Etapas concluídas: círculo verde
 * - Etapa atual: círculo azul pulsante
 * - Etapas futuras: círculo cinza + conector tracejado
 * - Cancelado: banner vermelho
 */
const OrderStepper: React.FC<OrderStepperProps> = ({ currentStatus }) => {
  if (currentStatus === 'CANCELED') {
    return (
      <div
        className="flex items-center gap-3 p-4 bg-red-50 border border-red-100 rounded-md"
        role="list"
        aria-label="Progresso do pedido"
      >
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
    /* Mobile: flex-col | Desktop md+: flex-row */
    <div
      className="flex flex-col md:flex-row md:items-start md:justify-between gap-0 md:gap-0"
      role="list"
      aria-label="Progresso do pedido"
    >
      {steps.map((step, index) => {
        const isCompleted = index < currentIndex;
        const isCurrent  = index === currentIndex;
        const isFuture   = index > currentIndex;
        const isLast     = index === steps.length - 1;
        const StepIcon   = step.icon;

        return (
          <div
            key={step.key}
            className="flex md:flex-col md:items-center md:flex-1"
            role="listitem"
            aria-label={`${step.label}: ${isCompleted ? 'concluído' : isCurrent ? 'etapa atual' : 'pendente'}`}
          >
            {/* Ícone + conector vertical (mobile) / conector horizontal (desktop) */}
            <div className="flex flex-col items-center md:flex-row md:w-full md:items-center">
              {/* Círculo do ícone */}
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

              {/* Conector — vertical em mobile, horizontal em md+ */}
              {!isLast && (
                <>
                  {/* Mobile: linha vertical */}
                  <div
                    className={`md:hidden w-0.5 h-6 ${
                      isCompleted
                        ? 'bg-green-300'
                        : isFuture
                        ? 'border-l-2 border-dashed border-gray-300 bg-transparent w-0'
                        : 'bg-blue-200'
                    }`}
                  />
                  {/* Desktop: linha horizontal */}
                  <div
                    className={`hidden md:block flex-1 h-0.5 mx-2 ${
                      isCompleted
                        ? 'bg-green-300'
                        : isFuture
                        ? 'border-t-2 border-dashed border-gray-300 bg-transparent h-0'
                        : 'bg-blue-200'
                    }`}
                  />
                </>
              )}
            </div>

            {/* Texto da etapa */}
            <div className="pt-1 pb-3 md:pb-0 md:pt-2 md:text-center pl-3 md:pl-0">
              <p
                className={`text-xs font-bold ${
                  isCurrent
                    ? 'text-blue-800'
                    : isCompleted
                    ? 'text-green-700'
                    : 'text-gray-400'
                }`}
              >
                {step.label}
              </p>
              {(isCurrent || isCompleted) && (
                <p
                  className={`text-[10px] leading-tight mt-0.5 ${
                    isCurrent ? 'text-blue-500' : 'text-green-600'
                  }`}
                >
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
