import { render, screen, fireEvent, waitFor } from '../../test-utils';
import { CouponModal } from './CouponModal';
import type { CreateCouponDTO } from '../../types/marketing';

const mockOnClose = jest.fn();
const mockOnSave = jest.fn().mockResolvedValue(undefined);

describe('CouponModal - limite total ilimitado', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('U01: o campo de limite total aparece e o toggle nasce desligado', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    expect(screen.getByTestId('coupon-usage-limit-input')).toBeInTheDocument();
    expect(screen.getByTestId('coupon-unlimited-toggle')).toHaveAttribute('aria-checked', 'false');
  });

  it('U02: ligando o toggle o campo de limite total some', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    fireEvent.click(screen.getByTestId('coupon-unlimited-toggle'));

    expect(screen.queryByTestId('coupon-usage-limit-input')).not.toBeInTheDocument();
    expect(screen.getByTestId('coupon-unlimited-toggle')).toHaveAttribute('aria-checked', 'true');
  });

  it('U03: desligando o toggle o campo de limite total volta', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    fireEvent.click(screen.getByTestId('coupon-unlimited-toggle'));
    fireEvent.click(screen.getByTestId('coupon-unlimited-toggle'));

    expect(screen.getByTestId('coupon-usage-limit-input')).toBeInTheDocument();
    expect(screen.getByTestId('coupon-unlimited-toggle')).toHaveAttribute('aria-checked', 'false');
  });

  it('U04: ao salvar com o toggle ligado o limite total vai como nulo', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    fireEvent.change(screen.getByPlaceholderText('Ex: VERAS25'), { target: { value: 'ILIMITADO10' } });
    fireEvent.change(screen.getByPlaceholderText('10'), { target: { value: '10' } });
    fireEvent.click(screen.getByTestId('coupon-unlimited-toggle'));

    fireEvent.click(screen.getByText('Criar Cupom'));

    await waitFor(() => {
      expect(mockOnSave).toHaveBeenCalledTimes(1);
    });

    const saved = mockOnSave.mock.calls[0][0] as CreateCouponDTO;
    expect(saved.maxUsage).toBeNull();
    expect(saved.usageLimit).toBeNull();
  });

  it('U05: ao salvar com o toggle desligado o limite total vai preenchido', async () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    fireEvent.change(screen.getByPlaceholderText('Ex: VERAS25'), { target: { value: 'LIMITADO10' } });
    fireEvent.change(screen.getByPlaceholderText('10'), { target: { value: '10' } });
    fireEvent.change(screen.getByTestId('coupon-usage-limit-input'), { target: { value: '50' } });

    fireEvent.click(screen.getByText('Criar Cupom'));

    await waitFor(() => {
      expect(mockOnSave).toHaveBeenCalledTimes(1);
    });

    const saved = mockOnSave.mock.calls[0][0] as CreateCouponDTO;
    expect(saved.maxUsage).toBe(50);
  });

  it('U06: editar um cupom ilimitado abre o toggle ligado e sem campo de limite', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
        initialData={{
          code: 'ILIMITADO10',
          type: 'PERCENTAGE',
          value: 10,
          maxUsage: null,
          usageLimit: null,
          usageLimitPerUser: 1
        }}
      />
    );

    expect(screen.getByTestId('coupon-unlimited-toggle')).toHaveAttribute('aria-checked', 'true');
    expect(screen.queryByTestId('coupon-usage-limit-input')).not.toBeInTheDocument();
  });

  it('U07: editar um cupom com limite abre o toggle desligado com o valor atual', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
        initialData={{
          code: 'LIMITADO10',
          type: 'PERCENTAGE',
          value: 10,
          maxUsage: 25,
          usageLimit: 25,
          usageLimitPerUser: 1
        }}
      />
    );

    expect(screen.getByTestId('coupon-unlimited-toggle')).toHaveAttribute('aria-checked', 'false');
    expect(screen.getByTestId('coupon-usage-limit-input')).toHaveValue(25);
  });

  it('U08: o limite por usuário permanece editável e inalterado', () => {
    render(
      <CouponModal
        isOpen={true}
        onClose={mockOnClose}
        onSave={mockOnSave}
      />
    );

    const perUserInput = screen.getByPlaceholderText('1');
    expect(perUserInput).toHaveValue(1);

    fireEvent.click(screen.getByTestId('coupon-unlimited-toggle'));

    expect(screen.getByPlaceholderText('1')).toHaveValue(1);
  });
});
