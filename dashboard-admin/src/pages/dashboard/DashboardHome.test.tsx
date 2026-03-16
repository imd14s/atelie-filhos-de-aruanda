import { describe, it, expect } from 'vitest';

// Simulações das funções internas para teste unitário das mesmas
// Se fossem exportadas, poderíamos importar diretamente
const fmt = (value: number) =>
    new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

const fmtNum = (value: number) =>
    new Intl.NumberFormat('pt-BR').format(value);

interface FormattingScenario {
    readonly input: number;
    readonly expectedFmt: string;
    readonly expectedNum: string;
    readonly description: string;
}

describe('DashboardHome Logic - Formatting', () => {
    const scenarios: readonly FormattingScenario[] = [
        { input: 1500.5, expectedFmt: 'R$\u00a01.500,50', expectedNum: '1.500,5', description: 'Moeda e número com decimal' },
        { input: 0, expectedFmt: 'R$\u00a00,00', expectedNum: '0', description: 'Zero' },
        { input: 1000000, expectedFmt: 'R$\u00a01.000.000,00', expectedNum: '1.000.000', description: 'Grande volume' },
    ];

    it.each(scenarios)('Should format correctly for $description', ({ input, expectedFmt, expectedNum }) => {
        // Nota: Intl usa caracteres de espaço inquebrável em algumas versões
        // Substituindo \u00a0 por espaço normal se necessário para comparação ou usando \u00a0 no expected
        expect(fmt(input).replace(/\s/g, ' ')).toBe(expectedFmt.replace(/\s/g, ' '));
        expect(fmtNum(input).replace(/\s/g, ' ')).toBe(expectedNum.replace(/\s/g, ' '));
    });
});
