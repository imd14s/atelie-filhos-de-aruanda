import { buildProductPath, flattenProducts, toRecommendationCard } from './productUtils';
import { Product } from '../types';

describe('buildProductPath', () => {
    it('monta o caminho a partir do slug da variante (sem IDs)', () => {
        expect(buildProductPath('saia-em-cetim-roxa')).toBe('/produto/saia-em-cetim-roxa');
    });

    it('cai para /produto quando não há slug', () => {
        expect(buildProductPath(undefined)).toBe('/produto');
        expect(buildProductPath(null)).toBe('/produto');
        expect(buildProductPath('')).toBe('/produto');
    });
});

describe('flattenProducts', () => {
    const product = {
        id: 'p1',
        name: 'Saia',
        description: '',
        price: 10,
        images: [],
        stock: 5,
        categoryId: 'c1',
        variants: [
            { id: 'v1', name: 'Saia Roxa', slug: 'saia-roxa', price: 10, stock: 5, images: [] },
            { id: 'v2', name: 'Saia Azul', slug: 'saia-azul', price: 12, stock: 3, images: [] },
        ],
    } as unknown as Product;

    it('propaga o slug da variante para cada item achatado', () => {
        const flattened = flattenProducts([product]);
        expect(flattened).toHaveLength(2);
        expect(flattened[0].slug).toBe('saia-roxa');
        expect(flattened[0].parentVariantId).toBe('v1');
        expect(flattened[1].slug).toBe('saia-azul');
        expect(flattened[1].parentVariantId).toBe('v2');
    });
});

describe('toRecommendationCard', () => {
    const parentProduct = {
        id: 'p1',
        name: 'Saia',
        description: '',
        price: 10,
        images: [],
        stock: 5,
        categoryId: 'c1',
        // O pai não tem slug — quem carrega o slug público é a variante.
        variants: [
            { id: 'v1', name: 'Saia Roxa', slug: 'saia-roxa', price: 10, stock: 5, images: [] },
            { id: 'v2', name: 'Saia Azul', slug: 'saia-azul', price: 12, stock: 3, images: [], isMain: true },
        ],
    } as unknown as Product;

    it('referencia a variante de capa (isMain), não o produto-pai', () => {
        const card = toRecommendationCard(parentProduct);
        expect(card.slug).toBe('saia-azul');
        expect(card.parentVariantId).toBe('v2');
        expect(card.name).toBe('Saia Azul');
    });

    it('usa a primeira variante quando nenhuma é marcada como capa', () => {
        const semCapa = {
            ...parentProduct,
            variants: [
                { id: 'v1', name: 'Saia Roxa', slug: 'saia-roxa', price: 10, stock: 5, images: [] },
                { id: 'v2', name: 'Saia Azul', slug: 'saia-azul', price: 12, stock: 3, images: [] },
            ],
        } as unknown as Product;
        const card = toRecommendationCard(semCapa);
        expect(card.slug).toBe('saia-roxa');
        expect(card.parentVariantId).toBe('v1');
    });

    it('devolve o produto inalterado quando não há variantes', () => {
        const semVariantes = { ...parentProduct, variants: [] } as unknown as Product;
        const card = toRecommendationCard(semVariantes);
        expect(card.slug).toBeUndefined();
        expect(card.parentVariantId).toBeUndefined();
    });
});
