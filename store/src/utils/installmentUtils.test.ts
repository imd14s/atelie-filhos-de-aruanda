import { selectBestInstallment, resolveDefaultBin } from './installmentUtils';
import { InstallmentOption, Card } from '../types';

interface BestInstallmentScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: { installments: InstallmentOption[] };
  expectedInstallment: number | null;
  expectedRate: number | undefined;
}

interface DefaultBinScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: { savedCards: Card[] | null };
  expectedBin: string;
}

const bestInstallmentMatrix: readonly BestInstallmentScenario[] = [
  {
    scenarioId: 'CF01',
    description: 'MP returns recommended_message for 12x interest-free - should pick it',
    securityLevel: 'LOW',
    input: {
      installments: [
        { installments: 1, installment_amount: 100, total_amount: 100, recommended_message: '1x R$ 100,00', installment_rate: 0 },
        { installments: 3, installment_amount: 33.33, total_amount: 100, recommended_message: '3x R$ 33,33 sem juros', installment_rate: 0 },
        { installments: 6, installment_amount: 16.67, total_amount: 100, recommended_message: '6x R$ 16,67 sem juros', installment_rate: 0 },
        { installments: 12, installment_amount: 8.33, total_amount: 100, recommended_message: '12x R$ 8,33 sem juros', installment_rate: 0 },
      ],
    },
    expectedInstallment: 12,
    expectedRate: 0,
  },
  {
    scenarioId: 'CF02',
    description: 'MP returns max 6x (no 12x) - should pick the highest interest-free option',
    securityLevel: 'LOW',
    input: {
      installments: [
        { installments: 1, installment_amount: 100, total_amount: 100, recommended_message: '1x R$ 100,00', installment_rate: 0 },
        { installments: 3, installment_amount: 33.33, total_amount: 100, recommended_message: '3x R$ 33,33 sem juros', installment_rate: 0 },
        { installments: 6, installment_amount: 16.67, total_amount: 100, recommended_message: '6x R$ 16,67 sem juros', installment_rate: 0 },
      ],
    },
    expectedInstallment: 6,
    expectedRate: 0,
  },
  {
    scenarioId: 'CF03',
    description: 'MP returns options with interest after 3x - should pick highest interest-free',
    securityLevel: 'LOW',
    input: {
      installments: [
        { installments: 1, installment_amount: 100, total_amount: 100, recommended_message: '1x R$ 100,00', installment_rate: 0 },
        { installments: 3, installment_amount: 33.33, total_amount: 100, recommended_message: '3x R$ 33,33 sem juros', installment_rate: 0 },
        { installments: 6, installment_amount: 18.50, total_amount: 111, recommended_message: '6x R$ 18,50', installment_rate: 11 },
        { installments: 12, installment_amount: 10.50, total_amount: 126, recommended_message: '12x R$ 10,50', installment_rate: 26 },
      ],
    },
    expectedInstallment: 3,
    expectedRate: 0,
  },
  {
    scenarioId: 'CF04',
    description: 'All options have interest - should pick the one with lowest rate',
    securityLevel: 'LOW',
    input: {
      installments: [
        { installments: 1, installment_amount: 105, total_amount: 105, recommended_message: '1x R$ 105,00', installment_rate: 5 },
        { installments: 3, installment_amount: 36.67, total_amount: 110, recommended_message: '3x R$ 36,67', installment_rate: 10 },
        { installments: 6, installment_amount: 20, total_amount: 120, recommended_message: '6x R$ 20,00', installment_rate: 20 },
        { installments: 12, installment_amount: 11.25, total_amount: 135, recommended_message: '12x R$ 11,25', installment_rate: 35 },
      ],
    },
    expectedInstallment: 1,
    expectedRate: 5,
  },
  {
    scenarioId: 'BC01',
    description: 'Empty installments array - should return null',
    securityLevel: 'LOW',
    input: { installments: [] },
    expectedInstallment: null,
    expectedRate: undefined,
  },
  {
    scenarioId: 'BC02',
    description: 'Single installment option (1x only)',
    securityLevel: 'LOW',
    input: {
      installments: [
        { installments: 1, installment_amount: 50, total_amount: 50, recommended_message: '1x R$ 50,00', installment_rate: 0 },
      ],
    },
    expectedInstallment: 1,
    expectedRate: 0,
  },
  {
    scenarioId: 'BC03',
    description: 'Two interest-free options with same rate - should pick highest installments',
    securityLevel: 'LOW',
    input: {
      installments: [
        { installments: 1, installment_amount: 200, total_amount: 200, recommended_message: '1x R$ 200,00', installment_rate: 0 },
        { installments: 2, installment_amount: 100, total_amount: 200, recommended_message: '2x R$ 100,00 sem juros', installment_rate: 0 },
      ],
    },
    expectedInstallment: 2,
    expectedRate: 0,
  },
  {
    scenarioId: 'SI01',
    description: 'Installment with negative rate (data tampering) - should still pick lowest rate',
    securityLevel: 'HIGH',
    input: {
      installments: [
        { installments: 1, installment_amount: 100, total_amount: 100, recommended_message: '1x R$ 100,00', installment_rate: -1 },
        { installments: 3, installment_amount: 33.33, total_amount: 100, recommended_message: '3x R$ 33,33 sem juros', installment_rate: 0 },
      ],
    },
    expectedInstallment: 3,
    expectedRate: 0,
  },
];

const defaultBinMatrix: readonly DefaultBinScenario[] = [
  {
    scenarioId: 'CF01',
    description: 'User has saved card with first_six_digits - should use it',
    securityLevel: 'LOW',
    input: {
      savedCards: [{ id: 'c1', first_six_digits: '411111', last_four_digits: '1111', cardholder: { name: 'Test' } }],
    },
    expectedBin: '411111',
  },
  {
    scenarioId: 'CF02',
    description: 'User has no saved cards - should return empty string (no fake BIN)',
    securityLevel: 'LOW',
    input: { savedCards: [] },
    expectedBin: '',
  },
  {
    scenarioId: 'CF03',
    description: 'User has saved card without first_six_digits - should return empty string',
    securityLevel: 'LOW',
    input: {
      savedCards: [{ id: 'c1', last_four_digits: '1111', cardholder: { name: 'Test' } }],
    },
    expectedBin: '',
  },
  {
    scenarioId: 'BC01',
    description: 'Null saved cards - should return empty string',
    securityLevel: 'LOW',
    input: { savedCards: null },
    expectedBin: '',
  },
  {
    scenarioId: 'SI01',
    description: 'Saved card with suspicious BIN (non-numeric) - should return empty string',
    securityLevel: 'HIGH',
    input: {
      savedCards: [{ id: 'c1', first_six_digits: '<script>alert(1)</script>', last_four_digits: '1111', cardholder: { name: 'Test' } }],
    },
    expectedBin: '',
  },
];

describe('installmentUtils - selectBestInstallment', () => {
  for (const scenario of bestInstallmentMatrix) {
    it(`${scenario.scenarioId}: ${scenario.description}`, () => {
      const result = selectBestInstallment(scenario.input.installments);

      if (scenario.expectedInstallment === null) {
        expect(result).toBeNull();
      } else {
        expect(result).not.toBeNull();
        expect(result!.installments).toBe(scenario.expectedInstallment);
        if (scenario.expectedRate !== undefined) {
          expect(result!.installment_rate).toBe(scenario.expectedRate);
        }
      }
    });
  }
});

describe('installmentUtils - resolveDefaultBin', () => {
  for (const scenario of defaultBinMatrix) {
    it(`${scenario.scenarioId}: ${scenario.description}`, () => {
      const result = resolveDefaultBin(scenario.input.savedCards);
      expect(result).toBe(scenario.expectedBin);
    });
  }
});
