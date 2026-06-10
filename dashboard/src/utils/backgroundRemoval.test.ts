import { clampDimensions } from './backgroundRemoval';

describe('backgroundRemoval/clampDimensions', () => {
    it('mantém as dimensões quando já cabem no limite', () => {
        expect(clampDimensions(800, 600, 1600)).toEqual({ width: 800, height: 600 });
        expect(clampDimensions(1600, 1200, 1600)).toEqual({ width: 1600, height: 1200 });
    });

    it('reduz preservando a proporção quando o maior lado excede', () => {
        // 3200x2400, maxSide 1600 → escala 0.5 → 1600x1200
        expect(clampDimensions(3200, 2400, 1600)).toEqual({ width: 1600, height: 1200 });
        // retrato: 2000x4000, maxSide 1600 → escala 0.4 → 800x1600
        expect(clampDimensions(2000, 4000, 1600)).toEqual({ width: 800, height: 1600 });
    });

    it('o maior lado resultante nunca ultrapassa o limite', () => {
        const { width, height } = clampDimensions(5000, 1000, 1600);
        expect(Math.max(width, height)).toBeLessThanOrEqual(1600);
    });

    it('trata dimensão zero sem dividir por zero', () => {
        expect(clampDimensions(0, 0, 1600)).toEqual({ width: 0, height: 0 });
    });
});
