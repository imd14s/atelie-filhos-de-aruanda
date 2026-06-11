import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import ShippingCalculator from './ShippingCalculator';
import { orderService } from '../../services/orderService';
import { ShippingOption } from '../../types';

jest.mock('../../services/orderService', () => ({
  orderService: { calculateShipping: jest.fn() },
}));

const mockCalculate = orderService.calculateShipping as jest.Mock;

const renderCalculator = () => render(<ShippingCalculator productId="prod-1" price={90} />);

describe('ShippingCalculator', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('mostra erro e não consulta a API com CEP inválido', async () => {
    renderCalculator();
    fireEvent.change(screen.getByLabelText(/CEP/i), { target: { value: '123' } });
    fireEvent.click(screen.getByTestId('shipping-submit'));

    expect(await screen.findByRole('alert')).toHaveTextContent(/CEP válido/i);
    expect(mockCalculate).not.toHaveBeenCalled();
  });

  it('lista as opções de frete retornadas para um CEP válido', async () => {
    const options: ShippingOption[] = [
      { provider: 'PAC', price: 19.9, days: 5, free: false },
      { provider: 'SEDEX', price: 32.5, days: 2, free: false },
    ];
    mockCalculate.mockResolvedValue({ options, freeShippingThreshold: null });

    renderCalculator();
    fireEvent.change(screen.getByLabelText(/CEP/i), { target: { value: '12345678' } });
    fireEvent.click(screen.getByTestId('shipping-submit'));

    const list = await screen.findByTestId('shipping-options');
    expect(list).toHaveTextContent('PAC');
    expect(list).toHaveTextContent('R$ 19,90');
    expect(list).toHaveTextContent('5 dias úteis');
    expect(list).toHaveTextContent('SEDEX');
    expect(mockCalculate).toHaveBeenCalledWith('12345-678', [
      { id: 'prod-1', name: '', price: 90, images: [], quantity: 1, variantId: '' },
    ]);
  });

  it('mostra mensagem de vazio quando não há opções', async () => {
    mockCalculate.mockResolvedValue({ options: [], freeShippingThreshold: null });
    renderCalculator();
    fireEvent.change(screen.getByLabelText(/CEP/i), { target: { value: '12345678' } });
    fireEvent.click(screen.getByTestId('shipping-submit'));

    expect(await screen.findByText(/Nenhuma opção de frete/i)).toBeInTheDocument();
  });

  it('trata o sentinela CONFIG_MISSING como frete indisponível', async () => {
    mockCalculate.mockResolvedValue({ options: [{ provider: 'CONFIG_MISSING', price: 0, days: 0 }], freeShippingThreshold: null });
    renderCalculator();
    fireEvent.change(screen.getByLabelText(/CEP/i), { target: { value: '12345678' } });
    fireEvent.click(screen.getByTestId('shipping-submit'));

    expect(await screen.findByText(/indisponível no momento/i)).toBeInTheDocument();
    expect(screen.queryByTestId('shipping-options')).not.toBeInTheDocument();
  });

  it('exibe "Grátis" para frete gratuito', async () => {
    mockCalculate.mockResolvedValue({ options: [{ provider: 'PAC', price: 0, days: 4, free: true }], freeShippingThreshold: null });
    renderCalculator();
    fireEvent.change(screen.getByLabelText(/CEP/i), { target: { value: '12345678' } });
    fireEvent.click(screen.getByTestId('shipping-submit'));

    await waitFor(() => expect(screen.getByTestId('shipping-options')).toHaveTextContent('Grátis'));
  });
});
