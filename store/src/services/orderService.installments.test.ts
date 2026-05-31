import { configService } from './orderService';
import api from './api';

// Mock do módulo API (mesmo padrão de cartService.test.ts)
jest.mock('./api', () => ({
    default: {
        get: jest.fn(),
        post: jest.fn(),
        delete: jest.fn()
    }
}));

/**
 * Regressão: o backend (InstallmentsResponse.java) devolve { options: [...] } em
 * camelCase, mas o frontend consome um array em snake_case (payer_costs,
 * installment_amount, ...). Antes da correção, getInstallments retornava o objeto
 * cru, então CheckoutPage/ProductPage liam `.length`/`[0].payer_costs` como
 * undefined e o seletor de parcelas nunca habilitava ("API retornou vazio/null").
 */
describe('configService.getInstallments', () => {
    beforeEach(() => {
        jest.clearAllMocks();
    });

    const backendResponse = {
        options: [
            {
                paymentMethodId: 'elo',
                paymentTypeId: 'credit_card',
                issuer: { id: '687', name: 'Elo' },
                payerCosts: [
                    {
                        installments: 1,
                        installmentRate: 0,
                        discountRate: 0,
                        installmentAmount: 68.89,
                        totalAmount: 68.89,
                        recommendedMessage: '1 parcela de R$ 68,89 (R$ 68,89)'
                    },
                    {
                        installments: 2,
                        installmentRate: 9.64,
                        discountRate: 0,
                        installmentAmount: 37.77,
                        totalAmount: 75.53,
                        recommendedMessage: '2 parcelas de R$ 37,77 (R$ 75,53)'
                    }
                ]
            }
        ]
    };

    it('converte o envelope camelCase do backend em array snake_case', async () => {
        (api.get as jest.Mock).mockResolvedValue({ data: backendResponse });

        const result = await configService.getInstallments(68.89, '65048600');

        // Precisa ser um array de fato (não o objeto { options }).
        expect(Array.isArray(result)).toBe(true);
        expect(result).toHaveLength(1);

        const option = result![0];
        expect(option.payment_method_id).toBe('elo');
        expect(option.payment_type_id).toBe('credit_card');
        expect(option.payer_costs).toHaveLength(2);

        // Campos que CheckoutPage/ProductPage renderizam diretamente.
        const firstCost = option.payer_costs[0];
        expect(firstCost.installments).toBe(1);
        expect(firstCost.installment_amount).toBe(68.89);
        expect(firstCost.total_amount).toBe(68.89);
        expect(firstCost.recommended_message).toBe('1 parcela de R$ 68,89 (R$ 68,89)');
        expect(firstCost.installment_rate).toBe(0);

        const secondCost = option.payer_costs[1];
        expect(secondCost.installment_amount).toBe(37.77);
        expect(secondCost.installment_rate).toBe(9.64);
    });

    it('produz um array com .length consumível pelo seletor de parcelas', async () => {
        (api.get as jest.Mock).mockResolvedValue({ data: backendResponse });

        const result = await configService.getInstallments(68.89, '65048600');

        // Reproduz a guarda do CheckoutPage: antes da correção, .length era undefined.
        expect(result && result.length > 0).toBe(true);
        expect(result![0].payer_costs.length > 0).toBe(true);
    });

    it('retorna null quando a requisição falha', async () => {
        (api.get as jest.Mock).mockRejectedValue(new Error('network'));

        const result = await configService.getInstallments(68.89, '65048600');

        expect(result).toBeNull();
    });
});
