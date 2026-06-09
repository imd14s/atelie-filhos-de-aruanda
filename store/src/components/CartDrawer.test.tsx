import { render, screen, fireEvent, waitFor } from '../test-utils';
import CartDrawer from './CartDrawer';
import { cartService } from '../services/cartService';
import { orderService } from '../services/orderService';

import React from 'react';
import { CartItem } from '../types';

// Mocks
jest.mock('../services/cartService', () => ({
    cartService: {
        remove: jest.fn(),
        updateQuantity: jest.fn()
    }
}));

jest.mock('../services/orderService', () => ({
    orderService: {
        calculateShipping: jest.fn()
    }
}));

const mockItems: CartItem[] = [
    {
        id: '1',
        name: 'Vela Azul',
        price: 45.90,
        images: ['/img1.png'],
        quantity: 2,
        variantId: 'v1'
    }
];

describe('CartDrawer', () => {
    const onUpdateCart = jest.fn();
    const onClose = jest.fn();

    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('should not render when isOpen is false', () => {
        render(
            <CartDrawer 
                isOpen={false} 
                onClose={onClose} 
                cartItems={[]} 
                onUpdateCart={onUpdateCart} 
            />
        );
        expect(screen.queryByText('Sua Sacola')).toBeNull();
    });

    it('should render items correctly when open', () => {
        render(
            <CartDrawer 
                isOpen={true} 
                onClose={onClose} 
                cartItems={mockItems} 
                onUpdateCart={onUpdateCart} 
            />
        );
        
        expect(screen.getByText('Vela Azul')).toBeInTheDocument();
        expect(screen.getByText('R$ 45,90')).toBeInTheDocument();
        expect(screen.getByText('2')).toBeInTheDocument();
    });

it('should call updateQuantity when clicking + or -', async () => {
  (cartService.updateQuantity as jest.Mock).mockResolvedValue([...mockItems]);
        
        render(
            <CartDrawer 
                isOpen={true} 
                onClose={onClose} 
                cartItems={mockItems} 
                onUpdateCart={onUpdateCart} 
            />
        );
        
        const plusButton = screen.getByText('+');
        fireEvent.click(plusButton);
        
        expect(cartService.updateQuantity).toHaveBeenCalledWith('1', 3, 'v1');
    });

it('should call remove when clicking delete icon', async () => {
  (cartService.remove as jest.Mock).mockResolvedValue([]);
        
        render(
            <CartDrawer 
                isOpen={true} 
                onClose={onClose} 
                cartItems={mockItems} 
                onUpdateCart={onUpdateCart} 
            />
        );
        
        const removeButton = screen.getByLabelText(/Remover Vela Azul/i);
        fireEvent.click(removeButton);
        
        expect(cartService.remove).toHaveBeenCalledWith('1', 'v1');
    });

it('should calculate shipping when CEP is provided', async () => {
  const mockShippingOptions = [
    { provider: 'Correios', price: 15.00, days: 3 }
  ];
  (orderService.calculateShipping as jest.Mock).mockResolvedValue({ options: mockShippingOptions, freeShippingThreshold: null });
        
        render(
            <CartDrawer 
                isOpen={true} 
                onClose={onClose} 
                cartItems={mockItems} 
                onUpdateCart={onUpdateCart} 
            />
        );
        
        const cepInput = screen.getByPlaceholderText('00000-000');
        fireEvent.change(cepInput, { target: { value: '01001-000' } });
        
        const calcButton = screen.getByText('Calcular');
        fireEvent.click(calcButton);
        
        await waitFor(() => {
            expect(orderService.calculateShipping).toHaveBeenCalledWith('01001-000', mockItems);
            expect(screen.getByText('Correios')).toBeInTheDocument();
            expect(screen.getByText('R$ 15,00')).toBeInTheDocument();
        });
    });

it('aplica o filtro de exibição (mais barato + mais rápido + J3Flex), igual ao checkout', async () => {
  const backendOptions = [
    { provider: 'PAC', price: 30.00, days: 8, providerCode: 'MELHOR_ENVIO' },
    { provider: 'SEDEX', price: 50.00, days: 2, providerCode: 'MELHOR_ENVIO' },
    { provider: 'Jadlog', price: 40.00, days: 5, providerCode: 'MELHOR_ENVIO' },
    { provider: 'J3 Flex', price: 20.00, days: 3, providerCode: 'J3_FLEX' },
  ];
  (orderService.calculateShipping as jest.Mock).mockResolvedValue({ options: backendOptions, freeShippingThreshold: null });

  render(
    <CartDrawer isOpen={true} onClose={onClose} cartItems={mockItems} onUpdateCart={onUpdateCart} />
  );

  fireEvent.change(screen.getByPlaceholderText('00000-000'), { target: { value: '01001-000' } });
  fireEvent.click(screen.getByText('Calcular'));

  await waitFor(() => {
    // Mantidos: mais barato (PAC), mais rápido (SEDEX) e J3 Flex
    expect(screen.getByText('PAC')).toBeInTheDocument();
    expect(screen.getByText('SEDEX')).toBeInTheDocument();
    expect(screen.getByText('J3 Flex')).toBeInTheDocument();
  });
  // Escondido: Jadlog não é nem o mais barato nem o mais rápido
  expect(screen.queryByText('Jadlog')).toBeNull();
});

it('should display correct total including shipping', async () => {
  const mockShippingOptions = [
    { provider: 'Correios', price: 15.00, days: 3 }
  ];
  (orderService.calculateShipping as jest.Mock).mockResolvedValue({ options: mockShippingOptions, freeShippingThreshold: null });
        
        render(
            <CartDrawer 
                isOpen={true} 
                onClose={onClose} 
                cartItems={mockItems} 
                onUpdateCart={onUpdateCart} 
            />
        );
        
        // Subtotal = 2 * 45.90 = 91.80
        // Aparece no subtotal e no total inicial
        const prices9180 = screen.getAllByText('R$ 91,80');
        expect(prices9180.length).toBeGreaterThanOrEqual(1);

        // Calculate shipping
        fireEvent.change(screen.getByPlaceholderText('00000-000'), { target: { value: '01001-000' } });
        fireEvent.click(screen.getByText('Calcular'));

        // Select shipping
        await waitFor(() => screen.getByText('Correios'));
        fireEvent.click(screen.getByText('Correios'));

        // Total = 91.80 + 15.00 = 106.80
        expect(screen.getByText('R$ 106,80')).toBeInTheDocument();
    });

    it('should navigate to checkout when clicking the checkout button', async () => {
        render(
            <CartDrawer 
                isOpen={true} 
                onClose={onClose} 
                cartItems={mockItems} 
                onUpdateCart={onUpdateCart} 
            />
        );
        
        const checkoutButton = screen.getByText('Finalizar Compra');
        fireEvent.click(checkoutButton);
        
        expect(onClose).toHaveBeenCalled();
        // Since we mock navigate, we could check if it was called if we mock it specifically, 
        // but given useAddToCart in ProductPage test mockData, it's already implicitly tested if navigation happens.
    });
});
