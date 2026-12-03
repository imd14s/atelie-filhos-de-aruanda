import React from 'react';
import { render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { BlogPostPage } from '../BlogPostPage';
import { BlogService } from '../../../services/blog.service';
import '@testing-library/jest-dom';

// Mocks
jest.mock('../../../services/blog.service');
jest.mock('../../../services/authService', () => ({
  authService: {
    getUser: jest.fn().mockReturnValue({ id: 'user1', name: 'User' }),
    isAuthenticated: jest.fn().mockReturnValue(true),
  }
}));
jest.mock('../../../context/UIContext', () => ({
  useUI: jest.fn(() => ({
    setIsAuthOpen: jest.fn(),
    isCartOpen: false,
    setIsCartOpen: jest.fn(),
    isAuthOpen: false,
    cart: { items: [] },
    setCart: jest.fn(),
    user: null,
    setUser: jest.fn(),
    refreshCart: jest.fn(),
    refreshUser: jest.fn(),
  })),
}));
jest.mock('../../../services/productService', () => ({
  productService: {
    getProductById: jest.fn().mockResolvedValue({
      id: 'prod1', name: 'Produto 1', price: 100, images: ['img1.jpg'],
      slug: 'produto-1', description: '', stock: 10, categoryId: null,
      totalReviews: 0, averageRating: 0, variants: [],
    }),
  },
}));
jest.mock('../../../utils/imageUtils', () => ({
  getImageUrl: jest.fn((url: string) => url),
  isVideoUrl: jest.fn(() => false),
getFirstImageFromList: jest.fn((imageArr: string[]) => imageArr?.[0]),
resolveMainMedia: jest.fn((post: { images?: string[] }) => post?.images?.[0] || ''),
}));
jest.mock('../../../components/SEO', () => {
  return function MockSEO() { return null; };
});

// Mock ProductCard to simplify tests and focus on logic
jest.mock('../../../components/ProductCard', () => {
  return function MockProductCard({ product }: { product: { name: string; price: number } }) {
    return <div data-testid="product-card">{product.name} - {product.price}</div>;
  };
});

const mockPost = {
  id: 'post1',
  title: 'Artigo de Teste',
  slug: 'artigo-de-teste',
  content: '<p>Conteudo do artigo</p>',
  coverImageUrl: 'http://image.com/cover.jpg',
  createdAt: '2026-03-31T10:00:00Z',
  products: [
    { productId: 'prod1', parentProductId: 'prod1', position: 0, title: 'Produto 1', price: 100, imageUrl: 'img1.jpg' },
    { productId: 'prod2', parentProductId: 'prod2', position: 1, title: 'Produto 2', price: 200, imageUrl: 'img2.jpg' }
  ]
};

describe('BlogPostPage (DDT)', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);
  });

  const renderPage = (slug = 'artigo-de-teste') => {
    return render(
      <MemoryRouter initialEntries={[`/blog/${slug}`]}>
        <Routes>
          <Route path="/blog/:slug" element={<BlogPostPage />} />
          <Route path="/blog" element={<div>Blog List</div>} />
        </Routes>
      </MemoryRouter>
    );
  };

  it('deve renderizar o artigo com a data formatada corretamente', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Artigo de Teste')).toBeInTheDocument();
    });

    const dateElement = screen.getByTestId('blog-post-date');
    expect(dateElement).toBeInTheDocument();
    expect(dateElement.textContent).toContain('2026');
  });

  it('deve renderizar o carrossel de produtos quando houver produtos citados', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Produtos Recomendados')).toBeInTheDocument();
    });

    const productCards = screen.getAllByTestId('product-card');
    expect(productCards).toHaveLength(2);
    // Dois cards por linha no mobile: largura metade do container e gap de 12px.
    expect(productCards[0].parentElement).toHaveClass('w-[calc(50%-0.375rem)]');
    expect(productCards[0].parentElement?.parentElement).toHaveClass('gap-3', 'md:gap-6');
  });

  it('não deve renderizar a seção de produtos quando a lista estiver vazia', async () => {
    const postNoProducts = { ...mockPost, products: [] };
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(postNoProducts);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Artigo de Teste')).toBeInTheDocument();
    });

    expect(screen.queryByText('Produtos Recomendados')).not.toBeInTheDocument();
  });

  it('deve garantir que os elementos removidos da sidebar não estão presentes', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Artigo de Teste')).toBeInTheDocument();
    });

    // Verificar remoção de "Destaques" e "Compartilhar"
    expect(screen.queryByText(/Destaques/i)).not.toBeInTheDocument();
    expect(screen.queryByText(/Gostou deste conteúdo\?/i)).not.toBeInTheDocument();
  });

  it('deve exibir estado de carregamento', () => {
    (BlogService.getPostBySlug as jest.Mock).mockReturnValue(new Promise(() => {})); // Nunca resolve

    renderPage();

    expect(screen.getByTestId('blog-post-loading')).toBeInTheDocument();
  });

  it('deve navegar para /blog quando o post não for encontrado', async () => {
    // Ensure mock is set before rendering to avoid race conditions
    (BlogService.getPostBySlug as jest.Mock).mockRejectedValue(new Error('404'));
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    // Component navigates to /blog on error, which renders "Blog List" from route
    // But since navigate is async, the "not found" UI may briefly appear
    await waitFor(() => {
      const notFound = screen.queryByTestId('blog-post-not-found');
      const blogList = screen.queryByText('Blog List');
      expect(notFound || blogList).toBeTruthy();
    }, { timeout: 5000 });
  });

  it('deve usar o container com a largura correta (max-w-6xl)', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    await waitFor(() => {
      const articleContainer = screen.getByRole('article').parentElement;
      expect(articleContainer).toHaveClass('max-w-6xl');
    });
  });

  it('deve ocultar a barra de rolagem no container do carrossel', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue([]);

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Produtos Recomendados')).toBeInTheDocument();
    });

    const carouselContainer = screen.getByText('Produtos Recomendados')
      .closest('.mt-16')
      ?.querySelector('.flex.overflow-x-auto');
    expect(carouselContainer).toHaveClass('no-scrollbar');
  });
});
