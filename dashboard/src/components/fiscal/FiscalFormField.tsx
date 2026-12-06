import React from 'react';
import { AlertCircle } from 'lucide-react';

interface FiscalFormFieldProps {
  /** Identificador do campo (liga rótulo, campo e erro). */
  id: string;
  /** Rótulo exibido acima do campo. */
  label: string;
  /** Mensagem de erro/pendência. */
  error?: string;
  /** Dica exibida abaixo do campo. */
  hint?: string;
  /** Campo (input, select ou textarea). */
  children: React.ReactElement<{ id?: string; 'aria-invalid'?: boolean; 'aria-describedby'?: string }>;
  /** Classes extras do contêiner (ex.: largura no grid). */
  className?: string;
}

/** Classes base dos campos: fonte de 16px (evita zoom no iOS) e área de toque de 44px. */
export const FISCAL_INPUT_CLASSES =
  'block w-full min-h-[44px] rounded-lg border border-gray-300 bg-white px-3 py-2 text-base text-gray-900 shadow-sm focus:border-indigo-500 focus:outline-none focus:ring-2 focus:ring-indigo-500 aria-[invalid=true]:border-red-500 aria-[invalid=true]:ring-red-200';

/**
 * Campo de formulário fiscal com rótulo acima, dica e erro acessível (borda, ícone e texto).
 *
 * @param props propriedades do campo
 * @returns campo envolvido com rótulo e mensagens
 */
export function FiscalFormField({ id, label, error, hint, children, className = '' }: FiscalFormFieldProps) {
  const describedBy = error ? `${id}-error` : hint ? `${id}-hint` : undefined;
  return (
    <div className={className}>
      <label htmlFor={id} className="mb-1 block text-sm font-medium text-gray-700">
        {label}
      </label>
      {React.cloneElement(children, { id, 'aria-invalid': Boolean(error), 'aria-describedby': describedBy })}
      {error ? (
        <p id={`${id}-error`} className="mt-1 flex items-start gap-1 text-sm text-red-700">
          <AlertCircle className="mt-0.5 h-4 w-4 shrink-0" aria-hidden="true" />
          {error}
        </p>
      ) : hint ? (
        <p id={`${id}-hint`} className="mt-1 text-xs text-gray-500">
          {hint}
        </p>
      ) : null}
    </div>
  );
}
