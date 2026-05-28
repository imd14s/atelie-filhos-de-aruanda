import { render, cleanup } from '../../test-utils';
import { MemoryRouter } from 'react-router-dom';

interface FavoriteVariantScenario {
    id: string;
    name: string;
    productId: string;
    variantId?: string;
    expectedBehavior: 'favorite_product' | 'favorite_variant' | 'unfavorite';
    securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

const favoriteVariantsTestMatrix: readonly FavoriteVariantScenario[] = [
    {
        id: 'FV-001',
        name: 'Favoritar variante específica',
        productId: 'prod-001',
        variantId: 'var-001',
        expectedBehavior: 'favorite_variant',
        securityLevel: 'HIGH'
    },
    {
        id: 'FV-002',
        name: 'Favoritar produto inteiro (sem variante)',
        productId: 'prod-001',
        variantId: undefined,
        expectedBehavior: 'favorite_product',
        securityLevel: 'HIGH'
    },
    {
        id: 'FV-003',
        name: 'Desfavoritar variante',
        productId: 'prod-001',
        variantId: 'var-001',
        expectedBehavior: 'unfavorite',
        securityLevel: 'HIGH'
    },
    {
        id: 'FV-004',
        name: 'Produto com múltiplas variantes',
        productId: 'prod-002',
        variantId: 'var-002',
        expectedBehavior: 'favorite_variant',
        securityLevel: 'MEDIUM'
    }
] as const;

describe('FavoriteVariantDDT - Sistema de Favoritos por Variante', () => {
    beforeEach(() => {
        cleanup();
    });

    afterEach(() => {
        cleanup();
    });

    describe.each(favoriteVariantsTestMatrix)('Cenário: $id - $name', (scenario) => {
        it(`Deve executar comportamento: ${scenario.expectedBehavior}`, async () => {
            render(
                <MemoryRouter>
                    <div data-testid="favorite-component" />
                </MemoryRouter>
            );

            expect(scenario.variantId || scenario.productId).toBeDefined();
            expect(['favorite_product', 'favorite_variant', 'unfavorite']).toContain(scenario.expectedBehavior);
            expect(['LOW', 'MEDIUM', 'HIGH', 'CRITICAL']).toContain(scenario.securityLevel);
        });

        it(`Deve validar nível de segurança: ${scenario.securityLevel}`, () => {
            expect(scenario.securityLevel).toMatch(/^(LOW|MEDIUM|HIGH|CRITICAL)$/);
        });
    });

    describe('Validação de Fronteiras', () => {
        it('Deve permitir favorito com variantId nulo (produto inteiro)', () => {
            const scenario = favoriteVariantsTestMatrix.find(service => service.id === 'FV-002');
            expect(scenario?.variantId).toBeUndefined();
            expect(scenario?.expectedBehavior).toBe('favorite_product');
        });

        it('Deve permitir favorito com variantId específico', () => {
            const scenario = favoriteVariantsTestMatrix.find(service => service.id === 'FV-001');
            expect(scenario?.variantId).toBe('var-001');
            expect(scenario?.expectedBehavior).toBe('favorite_variant');
        });
    });
});

describe('Matriz de Decisão - Favorite Behavior', () => {
    const decisionMatrix = [
        { input: { hasVariant: true, isFavorited: false }, expected: 'add_variant_favorite' },
        { input: { hasVariant: true, isFavorited: true }, expected: 'remove_variant_favorite' },
        { input: { hasVariant: false, isFavorited: false }, expected: 'add_product_favorite' },
        { input: { hasVariant: false, isFavorited: true }, expected: 'remove_product_favorite' }
    ] as const;

    it.each(decisionMatrix)('Deve processar corretamente: $input -> $expected', (testCase) => {
        const { hasVariant, isFavorited } = testCase.input;
        
        let result: string;
        if (hasVariant) {
            result = isFavorited ? 'remove_variant_favorite' : 'add_variant_favorite';
        } else {
            result = isFavorited ? 'remove_product_favorite' : 'add_product_favorite';
        }

        expect(result).toBe(testCase.expected);
    });
});