import { render, screen, fireEvent } from '@testing-library/react';
import React from 'react';
import CheckoutCardForm from './CheckoutCardForm';

const cardNumberStyles: unknown[] = [];

jest.mock('@mercadopago/sdk-react', () => ({
  createCardToken: jest.fn().mockResolvedValue({ id: 'tok_test123', payment_method_id: 'visa' }),
  CardNumber: (props: { style?: unknown; onFocus?: () => void; onBlur?: () => void; onBinChange?: (data: { bin?: string }) => void }) => {
    cardNumberStyles.push(props.style);
    return (
      <input
        data-testid="mp-card-number"
        readOnly
        onFocus={props.onFocus}
        onBlur={props.onBlur}
        onChange={(changeEvent: React.ChangeEvent<HTMLInputElement>) => {
          if (props.onBinChange && changeEvent.target.value.length >= 6) {
            props.onBinChange({ bin: changeEvent.target.value.slice(0, 6) });
          }
        }}
      />
    );
  },
  ExpirationDate: (_props: { style?: unknown }) => <div data-testid="mp-expiration" />,
  SecurityCode: () => <div data-testid="mp-security" />,
}));

describe('CheckoutCardForm', () => {
  beforeEach(() => {
    cardNumberStyles.length = 0;
  });

  describe('estabilidade do style dos SecureFields (useMemo)', () => {
    it('mantém a MESMA referência de style entre renders disparados por digitação no Titular', () => {
      render(<CheckoutCardForm onBinChange={() => {}} />);
      const holderInput = screen.getByPlaceholderText('COMO IMPRESSO NO CARTÃO');
      fireEvent.change(holderInput, { target: { value: 'J' } });
      fireEvent.change(holderInput, { target: { value: 'JO' } });
      fireEvent.change(holderInput, { target: { value: 'JOAO' } });

      expect(cardNumberStyles.length).toBeGreaterThan(1);
      const first = cardNumberStyles[0];
      for (const style of cardNumberStyles) {
        expect(style).toBe(first);
      }
    });

    it('não passa text-transform e mantém placeholderColor', () => {
      render(<CheckoutCardForm />);
      const style = cardNumberStyles[0] as Record<string, unknown>;
      expect(style).not.toHaveProperty('text-transform');
      expect(style).toHaveProperty('placeholderColor', '#9ca3af');
    });
  });

  describe('uppercase no campo Titular', () => {
    it('força uppercase no input do titular', () => {
      render(<CheckoutCardForm />);
      const holderInput = screen.getByPlaceholderText('COMO IMPRESSO NO CARTÃO');
      expect(holderInput).toHaveClass('uppercase');
    });
  });

  describe('borda dourada ao focar (onFocus/onBlur)', () => {
    it('aplica borda dourada ao focar o campo número e volta ao repouso ao desfocar', () => {
      const { container } = render(<CheckoutCardForm />);
      const numberBox = container.querySelector('#checkoutCardNumber') as HTMLElement;
      const numberField = screen.getByTestId('mp-card-number');

      expect(numberBox.className).toContain('border-[var(--azul-profundo)]/10');
      expect(numberBox.className).not.toContain('border-[var(--dourado-suave)]');

      fireEvent.focus(numberField);
      expect(numberBox.className).toContain('border-[var(--dourado-suave)]');
      expect(numberBox.className).toContain('ring-[var(--dourado-suave)]/20');

      fireEvent.blur(numberField);
      expect(numberBox.className).toContain('border-[var(--azul-profundo)]/10');
      expect(numberBox.className).not.toContain('border-[var(--dourado-suave)]');
    });
  });

  describe('checkbox "Salvar cartão"', () => {
    it('exibe o checkbox quando showSaveCardCheckbox=true e onSaveCardChange é fornecido', () => {
      render(<CheckoutCardForm showSaveCardCheckbox={true} saveCard={false} onSaveCardChange={() => {}} />);
      expect(screen.getByText('Salvar este cartão para futuras compras')).toBeInTheDocument();
    });

    it('não exibe o checkbox quando onSaveCardChange não é fornecido', () => {
      render(<CheckoutCardForm showSaveCardCheckbox={true} />);
      expect(screen.queryByText('Salvar este cartão para futuras compras')).not.toBeInTheDocument();
    });

    it('emite onSaveCardChange quando o checkbox é clicado', () => {
      const handleChange = jest.fn();
      render(<CheckoutCardForm showSaveCardCheckbox={true} saveCard={false} onSaveCardChange={handleChange} />);
      const checkbox = screen.getByRole('checkbox');
      fireEvent.click(checkbox);
      expect(handleChange).toHaveBeenCalledWith(true);
    });
  });

  describe('onBinChange', () => {
    it('emite onBinChange quando o BIN tem 6+ dígitos', () => {
      const handleBinChange = jest.fn();
      render(<CheckoutCardForm onBinChange={handleBinChange} />);
      const cardNumberField = screen.getByTestId('mp-card-number');
      fireEvent.change(cardNumberField, { target: { value: '4111111145678901' } });
      expect(handleBinChange).toHaveBeenCalledWith('411111');
    });

    it('não emite onBinChange para BINs menores que 6 dígitos', () => {
      const handleBinChange = jest.fn();
      render(<CheckoutCardForm onBinChange={handleBinChange} />);
      const cardNumberField = screen.getByTestId('mp-card-number');
      fireEvent.change(cardNumberField, { target: { value: '4111' } });
      expect(handleBinChange).not.toHaveBeenCalled();
    });
  });

  describe('sem botão de submit', () => {
    it('não renderiza botão de submit (o checkout tem seu próprio botão)', () => {
      const { container } = render(<CheckoutCardForm />);
      const submitButtons = container.querySelectorAll('button[type="submit"]');
      expect(submitButtons).toHaveLength(0);
    });
  });
});
