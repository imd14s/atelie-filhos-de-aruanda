import { render, screen, waitFor } from '../test-utils';
import PublicCouponBanner from './PublicCouponBanner';
import marketingService from '../services/marketingService';
import type { CouponStrip } from '../types/marketing';

jest.mock('../services/marketingService', () => ({
    __esModule: true,
    default: {
        getCouponStrip: jest.fn()
    }
}));

const mockGetCouponStrip = marketingService.getCouponStrip as jest.Mock;

const stripWithPercentage: CouponStrip = {
    enabled: true,
    coupon: {
        id: 'coupon-1',
        code: 'VERAS10',
        discountType: 'PERCENTAGE',
        discountValue: 10,
        minPurchaseValue: 0
    }
};

describe('PublicCouponBanner - faixa de cupom da loja', () => {
    beforeEach(() => {
        jest.clearAllMocks();
    });

    it('nao renderiza nada quando a faixa esta desligada', async () => {
        mockGetCouponStrip.mockResolvedValue({ enabled: false, coupon: null });

        render(<PublicCouponBanner />);

        await waitFor(() => {
            expect(mockGetCouponStrip).toHaveBeenCalled();
        });
        expect(screen.queryByTestId('public-coupon-banner')).not.toBeInTheDocument();
    });

    it('nao renderiza nada quando a faixa nao tem cupom selecionado', async () => {
        mockGetCouponStrip.mockResolvedValue({ enabled: true, coupon: null });

        render(<PublicCouponBanner />);

        await waitFor(() => {
            expect(mockGetCouponStrip).toHaveBeenCalled();
        });
        expect(screen.queryByTestId('public-coupon-banner')).not.toBeInTheDocument();
    });

    it('exibe o codigo do cupom escolhido pelo administrador', async () => {
        mockGetCouponStrip.mockResolvedValue(stripWithPercentage);

        render(<PublicCouponBanner />);

        await waitFor(() => {
            expect(screen.getByTestId('public-coupon-banner')).toBeInTheDocument();
        });
        expect(screen.getAllByText('VERAS10').length).toBeGreaterThan(0);
        expect(screen.getAllByText('10%').length).toBeGreaterThan(0);
    });

    it('exibe o valor em reais para cupom de valor fixo', async () => {
        mockGetCouponStrip.mockResolvedValue({
            enabled: true,
            coupon: {
                id: 'coupon-2',
                code: 'FIXO15',
                discountType: 'FIXED',
                discountValue: 15,
                minPurchaseValue: 0
            }
        });

        render(<PublicCouponBanner />);

        await waitFor(() => {
            expect(screen.getByTestId('public-coupon-banner')).toBeInTheDocument();
        });
        expect(screen.getAllByText('R$ 15,00').length).toBeGreaterThan(0);
    });

    it('mostra o valor minimo de compra quando o cupom exige', async () => {
        mockGetCouponStrip.mockResolvedValue({
            enabled: true,
            coupon: {
                id: 'coupon-3',
                code: 'MIN200',
                discountType: 'PERCENTAGE',
                discountValue: 10,
                minPurchaseValue: 200
            }
        });

        render(<PublicCouponBanner />);

        await waitFor(() => {
            expect(screen.getByTestId('public-coupon-banner')).toBeInTheDocument();
        });
        expect(screen.getAllByText(/em compras acima de R\$ 200,00/).length).toBeGreaterThan(0);
    });
});
