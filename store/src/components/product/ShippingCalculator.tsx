import React, { useState } from 'react';
import { Truck } from 'lucide-react';
import { orderService } from '../../services/orderService';
import { ShippingOption, CartItem } from '../../types';
import { maskCep, isValidCep } from '../../utils/cepUtils';
import { filterShippingOptions } from '../../utils/shippingUtils';
import Spinner from '../ui/Spinner';

interface ShippingCalculatorProps {
  /** ID do produto atual (usado como item único na cotação). */
  productId: string;
  /** Preço atual do produto (compõe o subtotal da cotação). */
  price: number;
}

/**
 * Formata um valor numérico como moeda BRL.
 * @param value valor em reais.
 * @returns string no formato "R$ 0,00".
 */
const formatBRL = (value: number): string =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

/**
 * Calculadora de frete por CEP na página do produto. Reusa
 * orderService.calculateShipping (POST /shipping/quotes) com o produto atual
 * como item único. Cobre os estados de carregando, CEP inválido, sem opções e
 * configuração de frete ausente (sentinela CONFIG_MISSING).
 * @returns o bloco "Calcule o frete e prazo" estilizado com a identidade do site.
 */
const ShippingCalculator: React.FC<ShippingCalculatorProps> = ({ productId, price }) => {
  const [cepValue, setCepValue] = useState('');
  const [options, setOptions] = useState<ShippingOption[] | null>(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [configMissing, setConfigMissing] = useState(false);

  /**
   * Valida o CEP e dispara a cotação de frete para o produto atual.
   * Atualiza os estados de carregamento, erro e opções conforme o resultado.
   */
  const handleCalculate = async (): Promise<void> => {
    if (!isValidCep(cepValue)) {
      setError('Digite um CEP válido (8 dígitos).');
      setOptions(null);
      setConfigMissing(false);
      return;
    }

    setError(null);
    setConfigMissing(false);
    setLoading(true);

    try {
      const item: CartItem = { id: productId, name: '', price, images: [], quantity: 1, variantId: '' };
      const { options: result } = await orderService.calculateShipping(cepValue, [item]);

      if (result.some(option => option.provider === 'CONFIG_MISSING')) {
        setConfigMissing(true);
        setOptions(null);
      } else {
        // Filtro de exibição: J3Flex sempre; das demais (Melhor Envio),
        // apenas a mais barata e a mais rápida.
        setOptions(filterShippingOptions(result));
      }
    } catch {
      setError('Não foi possível calcular o frete agora. Tente novamente.');
      setOptions(null);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div data-testid="shipping-calculator" className="rounded-sm border border-gray-100 bg-white p-4">
      <div className="mb-3 flex items-center gap-2">
        <Truck size={18} className="text-[var(--dourado-suave)]" />
        <span className="font-lato text-sm font-bold uppercase tracking-wider text-[var(--azul-profundo)]">
          Calcule o frete e prazo
        </span>
      </div>

      <form
        onSubmit={event => { event.preventDefault(); handleCalculate(); }}
        className="flex items-stretch gap-2"
      >
        <input
          type="text"
          inputMode="numeric"
          value={cepValue}
          onChange={event => setCepValue(maskCep(event.target.value))}
          placeholder="00000-000"
          aria-label="CEP para cálculo de frete"
          className="flex-1 rounded-sm border border-gray-200 px-3 py-2 font-lato text-sm text-[var(--azul-profundo)] focus:border-[var(--dourado-suave)] focus:outline-none"
        />
        <button
          type="submit"
          disabled={loading}
          data-testid="shipping-submit"
          aria-label="Calcular frete"
          className="flex items-center justify-center rounded-sm bg-[var(--azul-profundo)] px-5 font-lato text-sm font-bold uppercase tracking-wider text-white transition-opacity hover:opacity-90 disabled:opacity-60"
        >
          {loading ? <Spinner size={16} className="text-white" /> : 'OK'}
        </button>
      </form>

      <a
        href="https://buscacepinter.correios.com.br/app/endereco/index.php"
        target="_blank"
        rel="noopener noreferrer"
        className="mt-2 inline-block font-lato text-xs text-[#3483fa] hover:underline"
      >
        Não sei meu CEP
      </a>

      {error && (
        <p role="alert" className="mt-3 font-lato text-xs text-red-600">{error}</p>
      )}

      {configMissing && (
        <p role="alert" className="mt-3 font-lato text-xs text-amber-600">
          Cálculo de frete indisponível no momento.
        </p>
      )}

      {options && options.length === 0 && !error && (
        <p className="mt-3 font-lato text-xs text-gray-500">Nenhuma opção de frete para este CEP.</p>
      )}

      {options && options.length > 0 && (
        <ul data-testid="shipping-options" className="mt-3 divide-y divide-gray-50">
          {options.map((option, index) => (
            <li key={option.id ?? index} className="flex items-center justify-between py-2">
              <span className="font-lato text-sm text-[var(--azul-profundo)]">
                {option.provider}
                <span className="ml-2 text-xs text-gray-400">
                  {option.days} {option.days === 1 ? 'dia útil' : 'dias úteis'}
                </span>
              </span>
              <span className="font-lato text-sm font-bold text-[var(--azul-profundo)]">
                {option.free ? 'Grátis' : formatBRL(option.price)}
              </span>
            </li>
          ))}
        </ul>
      )}
    </div>
  );
};

export default ShippingCalculator;
