import { fireEvent, render, screen, waitFor, within } from '../../test-utils';
import { CouponList } from './CouponList';
import { MarketingService } from '../../services/MarketingService';
import type { Coupon, CouponStrip } from '../../types/marketing';

jest.mock('../../services/MarketingService', () => ({
  MarketingService: {
    getCoupons: jest.fn(),
    createCoupon: jest.fn(),
    updateCoupon: jest.fn(),
    toggleCoupon: jest.fn(),
    deleteCoupon: jest.fn(),
    getCouponStrip: jest.fn(),
    updateCouponStrip: jest.fn()
  }
}));

const mockedService = MarketingService as jest.Mocked<typeof MarketingService>;

const coupons: Coupon[] = [
  {
    id: 'coupon-1',
    code: 'VERAS10',
    discountType: 'PERCENTAGE',
    discountValue: 10,
    usageCount: 3,
    usageLimit: 100,
    usageLimitPerUser: 1,
    minPurchaseAmount: 0,
    active: true
  },
  {
    id: 'coupon-2',
    code: 'FIXO15',
    discountType: 'FIXED',
    discountValue: 15,
    usageCount: 0,
    usageLimit: null,
    usageLimitPerUser: 1,
    minPurchaseAmount: 0,
    active: true
  }
];

const disabledStrip: CouponStrip = { enabled: false, coupon: null };

const enabledStrip: CouponStrip = {
  enabled: true,
  coupon: {
    id: 'coupon-1',
    code: 'VERAS10',
    discountType: 'PERCENTAGE',
    discountValue: 10,
    minPurchaseValue: 0
  }
};

describe('CouponList - faixa de cupom da loja', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockedService.getCoupons.mockResolvedValue(coupons);
    mockedService.getCouponStrip.mockResolvedValue(disabledStrip);
    mockedService.updateCouponStrip.mockResolvedValue(disabledStrip);
  });

  /**
   * Aguarda a carga inicial da tela (cupons e faixa).
   */
  const waitForLoad = async () => {
    await waitFor(() => {
      expect(screen.getAllByTestId('coupon-row')).toHaveLength(2);
    });
  };

  it('R01: com a faixa desligada o espaço da faixa não aparece e não há botão + nas ações', async () => {
    render(<CouponList />);
    await waitForLoad();

    expect(screen.queryByTestId('coupon-strip-section')).not.toBeInTheDocument();
    expect(screen.queryAllByTestId('coupon-add-to-strip')).toHaveLength(0);
  });

  it('R02: o toggle liga a faixa e abre o espaço da faixa com estado vazio', async () => {
    mockedService.getCouponStrip.mockResolvedValue(disabledStrip);
    mockedService.updateCouponStrip.mockImplementation(async (enabled: boolean) => ({ enabled, coupon: null }));

    render(<CouponList />);
    await waitForLoad();

    fireEvent.click(screen.getByTestId('strip-toggle'));

    await waitFor(() => {
      expect(mockedService.updateCouponStrip).toHaveBeenCalledWith(true, null);
    });
    await waitFor(() => {
      expect(screen.getByTestId('coupon-strip-section')).toBeInTheDocument();
    });
    expect(screen.getByTestId('coupon-strip-empty')).toBeInTheDocument();
  });

  it('R03: com a faixa ligada o espaço da faixa mostra o cupom selecionado', async () => {
    mockedService.getCouponStrip.mockResolvedValue(enabledStrip);

    render(<CouponList />);
    await waitForLoad();

    await waitFor(() => {
      expect(screen.getByTestId('coupon-strip-row')).toBeInTheDocument();
    });
    expect(within(screen.getByTestId('coupon-strip-row')).getByText('VERAS10')).toBeInTheDocument();
  });

  it('R04: o botão + adiciona o cupom à faixa', async () => {
    mockedService.getCouponStrip.mockResolvedValue(enabledStrip);
    mockedService.updateCouponStrip.mockResolvedValue(enabledStrip);

    render(<CouponList />);
    await waitForLoad();

    const addButtons = screen.getAllByTestId('coupon-add-to-strip');
    expect(addButtons).toHaveLength(2);
    fireEvent.click(addButtons[1]);

    await waitFor(() => {
      expect(mockedService.updateCouponStrip).toHaveBeenCalledWith(true, 'coupon-2');
    });
  });

  it('R05: a lixeira remove o cupom da faixa', async () => {
    mockedService.getCouponStrip.mockResolvedValue(enabledStrip);
    mockedService.updateCouponStrip.mockResolvedValue({ enabled: true, coupon: null });

    render(<CouponList />);
    await waitForLoad();

    await waitFor(() => {
      expect(screen.getByTestId('coupon-strip-remove')).toBeInTheDocument();
    });
    fireEvent.click(screen.getByTestId('coupon-strip-remove'));

    await waitFor(() => {
      expect(mockedService.updateCouponStrip).toHaveBeenCalledWith(true, null);
    });
  });

  it('R06: arrastar um cupom da listagem para a faixa adiciona o cupom', async () => {
    mockedService.getCouponStrip.mockResolvedValue(enabledStrip);
    mockedService.updateCouponStrip.mockResolvedValue(enabledStrip);

    render(<CouponList />);
    await waitForLoad();

    const rows = screen.getAllByTestId('coupon-row');
    fireEvent.dragStart(rows[1]);
    fireEvent.dragOver(screen.getByTestId('coupon-strip-section'));
    fireEvent.drop(screen.getByTestId('coupon-strip-section'));

    await waitFor(() => {
      expect(mockedService.updateCouponStrip).toHaveBeenCalledWith(true, 'coupon-2');
    });
  });

  it('R07: arrastar o cupom da faixa de volta para a listagem remove o cupom', async () => {
    mockedService.getCouponStrip.mockResolvedValue(enabledStrip);
    mockedService.updateCouponStrip.mockResolvedValue({ enabled: true, coupon: null });

    render(<CouponList />);
    await waitForLoad();

    await waitFor(() => {
      expect(screen.getByTestId('coupon-strip-row')).toBeInTheDocument();
    });
    fireEvent.dragStart(screen.getByTestId('coupon-strip-row'));
    fireEvent.dragOver(screen.getByTestId('coupon-table-body'));
    fireEvent.drop(screen.getByTestId('coupon-table-body'));

    await waitFor(() => {
      expect(mockedService.updateCouponStrip).toHaveBeenCalledWith(true, null);
    });
  });

  it('R08: a coluna de usos mostra "ilimitado" quando o cupom não tem limite total', async () => {
    render(<CouponList />);
    await waitForLoad();

    expect(screen.getByText('3 / 100')).toBeInTheDocument();
    expect(screen.getByText('0 / ilimitado')).toBeInTheDocument();
  });
});
