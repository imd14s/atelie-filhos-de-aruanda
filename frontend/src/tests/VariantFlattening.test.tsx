import { flattenProducts } from '../utils/productUtils';
import { Product } from '../types';

describe('flattenProducts', () => {
    const mockProducts: Product[] = [
        {
            id: 'p1',
            name: 'Produto 1',
            slug: 'p1',
            description: 'Descrição do P1',
            price: 10,
            images: [],
            stockQuantity: 10,
            categoryId: null,
            averageRating: 0,
            totalReviews: 0,
            variants: [
                { id: 'v1', name: 'Vermelho', price: 12, stockQuantity: 5, images: [] },
                { id: 'v2', name: 'Azul', price: 15, stockQuantity: 2, images: [] }
            ]
        },
        {
            id: 'p2',
            name: 'Produto Simples',
            slug: 'p2',
            description: 'Sem variantes',
            price: 20,
            images: [],
            stockQuantity: 20,
            categoryId: null,
            averageRating: 0,
            totalReviews: 0,
            variants: []
        }
    ];

    it('deve expandir variantes corretamente quando não há query', () => {
        const result = flattenProducts(mockProducts);
        // P1 tem 2 variantes, P2 tem 0. Total esperado: 3
        expect(result).toHaveLength(3);
        
        // Verifica se cada item de P1 tem o parentVariantId correto
        const p1Items = result.filter(item => item.id === 'p1');
        expect(p1Items).toHaveLength(2);
        expect(p1Items[0].parentVariantId).toBe('v1');
        expect(p1Items[1].parentVariantId).toBe('v2');
        
        // Verifica se P2 continua como um item simples
        const p2Items = result.filter(item => item.id === 'p2');
        expect(p2Items).toHaveLength(1);
        expect(p2Items[0].parentVariantId).toBeUndefined();
    });

    it('deve filtrar variantes corretamente por query no nome da variante', () => {
        const result = flattenProducts(mockProducts, 'Vermelho');
        expect(result).toHaveLength(1);
        expect(result[0].id).toBe('p1');
        expect(result[0].parentVariantId).toBe('v1');
    });

    it('deve exibir todas as variantes se a query bater com o nome do produto pai', () => {
        const result = flattenProducts(mockProducts, 'Produto 1');
        expect(result).toHaveLength(2);
        expect(result[0].parentVariantId).toBe('v1');
        expect(result[1].parentVariantId).toBe('v2');
    });

    it('deve filtrar produtos simples por query', () => {
        const result = flattenProducts(mockProducts, 'Simples');
        expect(result).toHaveLength(1);
        expect(result[0].id).toBe('p2');
    });

    it('não deve retornar nada se a query não bater com nada', () => {
        const result = flattenProducts(mockProducts, 'Inexistente');
        expect(result).toHaveLength(0);
    });

    it('deve ser case-insensitive e ignorar espaços extras', () => {
        const result = flattenProducts(mockProducts, '  veRmElHo  ');
        expect(result).toHaveLength(1);
        expect(result[0].parentVariantId).toBe('v1');
    });
});
