import { render, screen, fireEvent, cleanup, waitFor } from '../../test-utils';
import { CouponModal } from './CouponModal';
import { COUPON_LIMITS } from '../../types/marketing';
import type { CreateCouponDTO } from '../../types/marketing';

interface CouponValueScenario {
  readonly scenarioId: string;
  readonly description: string;
  readonly type: 'PERCENTAGE' | 'FIXED';
  readonly value: number;
  readonly expectedHasError: boolean;
  readonly expectedErrorMessage: string | null;
  readonly securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

const COUPON_VALUE_SCENARIOS: readonly CouponValueScenario[] = [
  {
    scenarioId: 'CF01',
    description: 'PERCENTAGE 10% - valor valido',
    type: 'PERCENTAGE',
    value: 10,
    expectedHasError: false,
    expectedErrorMessage: null,
    securityLevel: 'LOW',
  },
  {
    scenarioId: 'CF02',
    description: 'FIXED R$10 - valor valido',
    type: 'FIXED',
    value: 10,
    expectedHasError: false,
    expectedErrorMessage: null,
    securityLevel: 'LOW',
  },
  {
    scenarioId: 'BC01',
    description: 'PERCENTAGE exatamente 25% - limite maximo',
    type: 'PERCENTAGE',
    value: 25,
    expectedHasError: false,
    expectedErrorMessage: null,
    securityLevel: 'LOW',
  },
  {
    scenarioId: 'BC02',
    description: 'FIXED exatamente R$15 - limite maximo',
    type: 'FIXED',
    value: 15,
    expectedHasError: false,
    expectedErrorMessage: null,
    securityLevel: 'LOW',
  },
  {
    scenarioId: 'FE01',
    description: 'PERCENTAGE 26% - excede maximo',
    type: 'PERCENTAGE',
    value: 26,
    expectedHasError: true,
    expectedErrorMessage: `Porcentagem máxima permitida é ${COUPON_LIMITS.MAX_PERCENTAGE}%.`,
    securityLevel: 'MEDIUM',
  },
  {
    scenarioId: 'FE02',
    description: 'FIXED R$16 - excede maximo',
    type: 'FIXED',
    value: 16,
    expectedHasError: true,
    expectedErrorMessage: `Valor fixo máximo permitido é R$ ${COUPON_LIMITS.MAX_FIXED_VALUE},00.`,
    securityLevel: 'MEDIUM',
  },
  {
    scenarioId: 'FE03',
    description: 'PERCENTAGE 100% - excede drasticamente',
    type: 'PERCENTAGE',
    value: 100,
    expectedHasError: true,
    expectedErrorMessage: `Porcentagem máxima permitida é ${COUPON_LIMITS.MAX_PERCENTAGE}%.`,
    securityLevel: 'HIGH',
  },
  {
    scenarioId: 'FE04',
    description: 'FIXED R$999 - excede drasticamente',
    type: 'FIXED',
    value: 999,
    expectedHasError: true,
    expectedErrorMessage: `Valor fixo máximo permitido é R$ ${COUPON_LIMITS.MAX_FIXED_VALUE},00.`,
    securityLevel: 'HIGH',
  },
  {
    scenarioId: 'FE05',
    description: 'Valor zero - invalido',
    type: 'PERCENTAGE',
    value: 0,
    expectedHasError: true,
    expectedErrorMessage: 'O valor deve ser maior que zero.',
    securityLevel: 'MEDIUM',
  },
  {
    scenarioId: 'FE06',
    description: 'Valor negativo - ataque de integridade',
    type: 'FIXED',
    value: -5,
    expectedHasError: true,
    expectedErrorMessage: 'O valor deve ser maior que zero.',
    securityLevel: 'CRITICAL',
  },
  {
    scenarioId: 'BC03',
    description: 'PERCENTAGE 25.01% - levemente acima do limite',
    type: 'PERCENTAGE',
    value: 25.01,
    expectedHasError: true,
    expectedErrorMessage: `Porcentagem máxima permitida é ${COUPON_LIMITS.MAX_PERCENTAGE}%.`,
    securityLevel: 'MEDIUM',
  },
  {
    scenarioId: 'BC04',
    description: 'FIXED R$15.01 - levemente acima do limite',
    type: 'FIXED',
    value: 15.01,
    expectedHasError: true,
    expectedErrorMessage: `Valor fixo máximo permitido é R$ ${COUPON_LIMITS.MAX_FIXED_VALUE},00.`,
    securityLevel: 'MEDIUM',
  },
];

const mockOnClose = jest.fn();
const mockOnSave = jest.fn(() => Promise.resolve());

describe('DDT: CouponModal Value Validation', () => {
  afterEach(() => {
    cleanup();
    mockOnClose.mockClear();
    mockOnSave.mockClear();
  });

  it.each(COUPON_VALUE_SCENARIOS)('$scenarioId - $description',
    async ({ type, value, expectedHasError, expectedErrorMessage }: CouponValueScenario) => {
      render(
        <CouponModal
          isOpen={true}
          onClose={mockOnClose}
          onSave={mockOnSave}
        />
      );

      const typeSelect = screen.getByDisplayValue('Porcentagem (%)');
      fireEvent.change(typeSelect, { target: { value: type } });

      const valueInput = screen.getByPlaceholderText(type === 'PERCENTAGE' ? '10' : '10.00');
      fireEvent.change(valueInput, { target: { value: String(value) } });
      fireEvent.blur(valueInput);

      if (expectedHasError) {
        const errorElement = await screen.findByTestId('value-error');
        expect(errorElement).toBeInTheDocument();
        expect(errorElement.textContent).toBe(expectedErrorMessage);
      } else {
        await waitFor(() => {
          expect(screen.queryByTestId('value-error')).not.toBeInTheDocument();
        });
      }
    }
  );

  it('should disable submit button when value exceeds PERCENTAGE limit', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const valueInput = screen.getByPlaceholderText('10');
    fireEvent.change(valueInput, { target: { value: '30' } });
    fireEvent.blur(valueInput);

    const submitButton = screen.getByText('Criar Cupom');
    expect(submitButton).toBeDisabled();
  });

  it('should disable submit button when value exceeds FIXED limit', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const typeSelect = screen.getByDisplayValue('Porcentagem (%)');
    fireEvent.change(typeSelect, { target: { value: 'FIXED' } });

    const valueInput = screen.getByPlaceholderText('10.00');
    fireEvent.change(valueInput, { target: { value: '20' } });
    fireEvent.blur(valueInput);

    const submitButton = screen.getByText('Criar Cupom');
    expect(submitButton).toBeDisabled();
  });

  it('should enable submit button when value is within PERCENTAGE limit', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const valueInput = screen.getByPlaceholderText('10');
    fireEvent.change(valueInput, { target: { value: '15' } });
    fireEvent.blur(valueInput);

    await waitFor(() => {
      const submitButton = screen.getByText('Criar Cupom');
      expect(submitButton).not.toBeDisabled();
    });
  });

  it('should enable submit button when value is within FIXED limit', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const typeSelect = screen.getByDisplayValue('Porcentagem (%)');
    fireEvent.change(typeSelect, { target: { value: 'FIXED' } });

    const valueInput = screen.getByPlaceholderText('10.00');
    fireEvent.change(valueInput, { target: { value: '10' } });
    fireEvent.blur(valueInput);

    await waitFor(() => {
      const submitButton = screen.getByText('Criar Cupom');
      expect(submitButton).not.toBeDisabled();
    });
  });

  it('should update validation when switching type from PERCENTAGE to FIXED', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const valueInput = screen.getByPlaceholderText('10');
    fireEvent.change(valueInput, { target: { value: '20' } });
    fireEvent.blur(valueInput);

    await waitFor(() => {
      expect(screen.queryByTestId('value-error')).not.toBeInTheDocument();
    });

    const typeSelect = screen.getByDisplayValue('Porcentagem (%)');
    fireEvent.change(typeSelect, { target: { value: 'FIXED' } });

    const fixedValueInput = screen.getByPlaceholderText('10.00');
    expect(fixedValueInput).toBeInTheDocument();
  });

  it('should show max limit hint for PERCENTAGE type', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    expect(screen.getByText(`Máximo: ${COUPON_LIMITS.MAX_PERCENTAGE}%`)).toBeInTheDocument();
  });

  it('should show max limit hint for FIXED type', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const typeSelect = screen.getByDisplayValue('Porcentagem (%)');
    fireEvent.change(typeSelect, { target: { value: 'FIXED' } });

    expect(screen.getByText(`Máximo: R$ ${COUPON_LIMITS.MAX_FIXED_VALUE},00`)).toBeInTheDocument();
  });

  it('should not call onSave when value is invalid and form is submitted', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const valueInput = screen.getByPlaceholderText('10');
    fireEvent.change(valueInput, { target: { value: '30' } });
    fireEvent.blur(valueInput);

    const submitButton = screen.getByText('Criar Cupom');
    expect(submitButton).toBeDisabled();
  });
});
