import { render, screen } from '../test-utils';
import FreeShippingProgress from './FreeShippingProgress';
import { ShippingOption } from '../types';

describe('FreeShippingProgress', () => {
  it('mostra quanto falta + barra de progresso quando o subtotal está abaixo do limite', () => {
    const { container } = render(<FreeShippingProgress subtotal={150} freeShippingThreshold={250} />);

    expect(screen.getByText(/Faltam apenas/)).toBeInTheDocument();
    expect(screen.getByText('R$ 100,00')).toBeInTheDocument();

    // Barra preenchida proporcionalmente (150/250 = 60%)
    const progressBar = container.querySelector('[style*="width: 60%"]');
    expect(progressBar).not.toBeNull();
  });

  it('mostra mensagem de conquista quando o subtotal atinge o limite', () => {
    render(<FreeShippingProgress subtotal={250} freeShippingThreshold={250} />);
    expect(screen.getByText(/garantiu frete grátis/)).toBeInTheDocument();
    expect(screen.queryByText(/Faltam apenas/)).toBeNull();
  });

  it('não renderiza nada quando não há limite de frete grátis (sem promo)', () => {
    render(<FreeShippingProgress subtotal={150} freeShippingThreshold={null} />);
    // Antes exibia "Adicione mais produtos..." sem barra; agora não promete frete grátis inexistente
    expect(screen.queryByText(/Adicione mais produtos/)).toBeNull();
    expect(screen.queryByText(/Faltam apenas/)).toBeNull();
    expect(screen.queryByText(/garantiu frete grátis/)).toBeNull();
  });

  it('mostra conquista quando J3 Flex selecionado já está grátis, mesmo sem threshold', () => {
    const j3flexFree: ShippingOption = { provider: 'J3 Flex', price: 0, days: 3, providerCode: 'J3_FLEX', free: true };
    render(<FreeShippingProgress subtotal={50} freeShippingThreshold={null} currentShipping={j3flexFree} />);
    expect(screen.getByText(/garantiu frete grátis/)).toBeInTheDocument();
  });
});
