import { render, screen, fireEvent } from '@testing-library/react';
import ProductPaymentBox from './ProductPaymentBox';
import { InstallmentOption } from '../../types';

const installments: InstallmentOption[] = [
  { installments: 1, installment_amount: 99, total_amount: 99, recommended_message: '', installment_rate: 0 },
  { installments: 3, installment_amount: 33, total_amount: 99, recommended_message: '', installment_rate: 0 },
  { installments: 6, installment_amount: 18, total_amount: 108, recommended_message: '', installment_rate: 9 },
];

describe('ProductPaymentBox', () => {
  it('mostra o máximo de parcelas no rótulo do cartão', () => {
    render(<ProductPaymentBox installments={installments} loading={false} pixActive pixAmount={94.05} pixDiscountPercent={5} />);
    expect(screen.getByText('Cartão em até 6x')).toBeInTheDocument();
  });

  it('expande a lista de parcelas ao clicar em "Parcelas"', () => {
    render(<ProductPaymentBox installments={installments} loading={false} pixActive pixAmount={94.05} pixDiscountPercent={5} />);

    expect(screen.queryByTestId('installments-list')).not.toBeInTheDocument();

    fireEvent.click(screen.getByTestId('installments-toggle'));

    const list = screen.getByTestId('installments-list');
    expect(list).toBeInTheDocument();
    expect(list).toHaveTextContent('3x de R$ 33,00');
    expect(list).toHaveTextContent('sem juros');
    expect(list).toHaveTextContent('total R$ 108,00');
  });

  it('exibe o Pix à vista com valor e desconto', () => {
    render(<ProductPaymentBox installments={installments} loading={false} pixActive pixAmount={94.05} pixDiscountPercent={5} />);
    expect(screen.getByText('Pix à vista')).toBeInTheDocument();
    expect(screen.getByText('R$ 94,05')).toBeInTheDocument();
    expect(screen.getByText('-5%')).toBeInTheDocument();
  });

  it('oculta a linha de Pix quando inativo', () => {
    render(<ProductPaymentBox installments={installments} loading={false} pixActive={false} pixAmount={0} pixDiscountPercent={0} />);
    expect(screen.queryByText('Pix à vista')).not.toBeInTheDocument();
  });

  // Regressão: os ícones de pagamento são empacotados (import de asset), nunca
  // referenciados por /images/*.svg (que quebrava em prod via fallback SPA do Nginx).
  it('renderiza os ícones de pagamento com src empacotado, não /images/*.svg', () => {
    render(<ProductPaymentBox installments={installments} loading={false} pixActive pixAmount={94.05} pixDiscountPercent={5} />);
    const icons = [screen.getByAltText('Visa'), screen.getByAltText('Mastercard'), screen.getByAltText('Pix')];
    for (const icon of icons) {
      const src = icon.getAttribute('src') || '';
      expect(src).not.toBe('');
      expect(src.startsWith('/images/')).toBe(false);
    }
  });

  it('não permite expandir quando não há parcelas', () => {
    render(<ProductPaymentBox installments={[]} loading={false} pixActive pixAmount={0} pixDiscountPercent={0} />);
    expect(screen.getByText('Cartão de crédito')).toBeInTheDocument();
    expect(screen.queryByText('Parcelas')).not.toBeInTheDocument();
  });
});
