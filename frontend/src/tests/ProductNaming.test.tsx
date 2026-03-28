import { render, screen } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import ProductCard from '../components/ProductCard';
import { Product } from '../types';
import { flattenProducts } from '../utils/productUtils';
import '@testing-library/jest-dom';

// Mock do SEO para não quebrar ou tentar acessar document.title diretamente no teste de componente
jest.mock('../components/SEO', () => ({
    __esModule: true,
    default: ({ title }: { title: string }) => <div data-testid="seo-title">{title}</div>
}));

// Mock do imageUtils para evitar erros de split/configuração de ambiente no teste
jest.mock('../utils/imageUtils', () => ({
    getImageUrl: (url: string) => url || '/default.png',
    resolveMainMedia: () => '/media.png',
    getFirstImageFromList: (list: string[]) => list?.[0] || '/default.png',
    isVideoUrl: () => false
}));

// Mock dos contextos
jest.mock('../context/FavoritesContext', () => ({
    useFavorites: () => ({
        isFavorite: () => false,
        toggleFavorite: jest.fn(),
        loading: false
    })
}));

jest.mock('../context/ToastContext', () => ({
    useToast: () => ({
        addToast: jest.fn()
    })
}));

/**
 * 🕵️ Análise de Fronteiras e Mutações
 * Identificamos que a mutação de nomes via 'flattenProducts' é o ponto crítico.
 * Fronteiras: 
 * 1. Produto sem variantes (mantém nome pai)
 * 2. Produto com variante (sobrescreve nome pai com nome da variante)
 * 3. Fallback de SEO quando variante é indefinida.
 */

interface NamingTestCase {
    scenario: string;
    input: Product;
    expectedCardTitle: string;
}

describe('ProductNaming DDT - Integridade de Nomes e Variantes', () => {
    
    // 📦 Matriz de Dados (DDT)
    const cardNamingMatrix: NamingTestCase[] = [
        {
            scenario: 'Produto sem variantes deve manter nome original no card',
            input: {
                id: '1',
                name: 'Vela Branca',
                title: 'Título Ignorado', // Deve ser ignorado conforme refatoração
                description: 'Vela comum',
                price: 10,
                variants: [],
                slug: 'vela-branca',
                images: [],
                stockQuantity: 10,
                categoryId: 'cat1',
                averageRating: 0,
                totalReviews: 0
            } as any,
            expectedCardTitle: 'Vela Branca'
        },
        {
            scenario: 'Variante "Azul" de "Vela" deve exibir "Azul" no card',
            input: flattenProducts([{
                id: '2',
                name: 'Vela',
                description: 'Vela colorida',
                price: 15,
                variants: [
                    { id: 'v1', name: 'Azul', price: 15, stockQuantity: 5, images: [] } as any
                ],
                slug: 'vela',
                images: [],
                stockQuantity: 5,
                categoryId: 'cat1',
                averageRating: 0,
                totalReviews: 0
            } as any])[0], // Pegamos o primeiro item achatado
            expectedCardTitle: 'Azul'
        }
    ];

    it.each(cardNamingMatrix)('$scenario', ({ input, expectedCardTitle }) => {
        render(
            <MemoryRouter>
                <ProductCard product={input} />
            </MemoryRouter>
        );

        // O h3 deve conter o nome esperado
        const titleElement = screen.getByRole('heading', { level: 3 });
        expect(titleElement).toHaveTextContent(expectedCardTitle);
        
        // Verifica se 'title' (atributo HTML) também está correto
        expect(titleElement).toHaveAttribute('title', expectedCardTitle);
    });

    it('Garante que a propriedade "title" (legada) foi removida da lógica visual', () => {
        const productWithLegacyTitle = {
            id: '3',
            name: 'Nome Real',
            title: 'Título Fantasma',
            variants: []
        } as any;

        render(
            <MemoryRouter>
                <ProductCard product={productWithLegacyTitle} />
            </MemoryRouter>
        );

        // Não deve exibir "Título Fantasma"
        expect(screen.queryByText('Título Fantasma')).not.toBeInTheDocument();
        expect(screen.getByText('Nome Real')).toBeInTheDocument();
    });
});
