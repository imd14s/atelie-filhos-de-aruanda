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
            stock: 10,
            categoryId: null,
            averageRating: 0,
            totalReviews: 0,
            variants: [
                { id: 'v1', name: 'Vermelho', price: 12, stock: 5, images: [] },
                { id: 'v2', name: 'Azul', price: 15, stock: 2, images: [] }
            ]
        },
        {
            id: 'p2',
            name: 'Produto Simples',
            slug: 'p2',
            description: 'Sem variantes',
            price: 20,
            images: [],
            stock: 20,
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

    it('não deve mais buscar por nome do produto pai após escopo reduzido', () => {
        const result = flattenProducts(mockProducts, 'Produto 1');
        expect(result).toHaveLength(0);
    });

    it('não deve mais incluir produtos simples quando há query (sem título/cor/tamanho de variante para buscar)', () => {
        const result = flattenProducts(mockProducts, 'Simples');
        expect(result).toHaveLength(0);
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

    it('deve buscar por variante que contenha a query, inclusive queries curtas', () => {
        const result1 = flattenProducts(mockProducts, 'a');
        // "Azul" contém "a"
        expect(result1).toHaveLength(1);
        expect(result1[0].parentVariantId).toBe('v2');

        const result2 = flattenProducts(mockProducts, 'ab');
        expect(result2).toHaveLength(0);
    });
});

describe('flattenProducts - busca tokenizada (regressão dado real "Saia Em Cetim")', () => {
    // Reproduz o produto real reportado: o nome descritivo vive no título da
    // variante e cada cor é uma variante. O filtro client-side antes usava um
    // includes() contíguo da query inteira, então "saia cetim"/"saias"/"saia
    // preta" eram descartados mesmo o backend tendo casado. Estes testes travam
    // a tokenização (split por espaço, AND entre tokens, acento e plural).
    const SAIA = 'Saia Em Cetim Com 3 M De Roda Umbanda Candomblé';

    const variant = (id: string, color: string) => ({
        id, name: SAIA, color, size: 'Único', price: 300, stock: 10, images: [] as string[]
    });

    const products: Product[] = [
        {
            id: 'saia', name: SAIA, slug: 'saia-preta', description: '', price: 300,
            images: [], stock: 40, categoryId: null, averageRating: 0, totalReviews: 0,
            variants: [
                variant('v-preta', 'Preta'),
                variant('v-roxa', 'Roxa'),
                variant('v-verm', 'Vermelha'),
                variant('v-dour', 'Dourada')
            ]
        },
        {
            id: 'chapeu', name: 'Chapel', slug: 'chapel', description: '', price: 60,
            images: [], stock: 5, categoryId: null, averageRating: 0, totalReviews: 0,
            variants: [{ id: 'c-marrom', name: 'Chapel', color: 'Marron', size: 'Único', price: 60, stock: 5, images: [] }]
        }
    ];

    const variantIds = (term: string) => flattenProducts(products, term).map(item => item.parentVariantId).sort();

    it('"saia cetim": tokens não-contíguos no nome casam todas as variantes da saia', () => {
        expect(variantIds('saia cetim')).toEqual(['v-dour', 'v-preta', 'v-roxa', 'v-verm']);
    });

    it('"saias" (plural) encontra "saia"', () => {
        expect(variantIds('saias')).toEqual(['v-dour', 'v-preta', 'v-roxa', 'v-verm']);
    });

    it('"saias cetim" (plural + token) casa', () => {
        expect(variantIds('saias cetim')).toEqual(['v-dour', 'v-preta', 'v-roxa', 'v-verm']);
    });

    it('"saia preta": conjunção título(nome) + cor mantém só a variante Preta', () => {
        expect(variantIds('saia preta')).toEqual(['v-preta']);
    });

    it('"saia roxa": conjunção mantém só a variante Roxa', () => {
        expect(variantIds('saia roxa')).toEqual(['v-roxa']);
    });

    it('"umbanda candomble" (sem acento) casa o nome acentuado "Candomblé"', () => {
        expect(variantIds('umbanda candomble')).toEqual(['v-dour', 'v-preta', 'v-roxa', 'v-verm']);
    });

    it('"preta" (cor isolada) mantém só a variante Preta', () => {
        expect(variantIds('preta')).toEqual(['v-preta']);
    });

    it('"vestido" (inexistente) não retorna nada', () => {
        expect(flattenProducts(products, 'vestido')).toHaveLength(0);
    });

    it('não vaza produto não relacionado (Chapel) ao buscar "saia"', () => {
        const result = flattenProducts(products, 'saia');
        expect(result.every(item => item.id === 'saia')).toBe(true);
    });
});
