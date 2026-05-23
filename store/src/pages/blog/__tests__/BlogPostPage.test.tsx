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
  });

  const renderPage = (slug = 'artigo-de-teste') => {
    return render(
      <MemoryRouter initialEntries={[`/blog/${slug}`]}>
        <Routes>
          <Route path="/blog/:slug" element={<BlogPostPage />} />
        </Routes>
      </MemoryRouter>
    );
  };

  it('deve renderizar o artigo com a data formatada corretamente', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue({ content: [], totalElements: 0 });

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Artigo de Teste')).toBeInTheDocument();
    });

    // Validar formato da data: 31 de março de 2026
    // O toLocaleDateString pode variar levemente dependendo do locale do ambiente de teste,
    // mas esperamos "31 de março de 2026"
    expect(screen.getByText(/31 de março de 2026/i)).toBeInTheDocument();
  });

  it('deve renderizar o carrossel de produtos quando houver produtos citados', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue({ content: [], totalElements: 0 });

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Produtos Citados')).toBeInTheDocument();
    });

    const productCards = screen.getAllByTestId('product-card');
    expect(productCards).toHaveLength(2);
    expect(screen.getByText(/Produto 1 - 100/)).toBeInTheDocument();
    expect(screen.getByText(/Produto 2 - 200/)).toBeInTheDocument();
  });

  it('não deve renderizar a seção de produtos quando a lista estiver vazia', async () => {
    const postNoProducts = { ...mockPost, products: [] };
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(postNoProducts);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue({ content: [], totalElements: 0 });

    renderPage();

    await waitFor(() => {
      expect(screen.getByText('Artigo de Teste')).toBeInTheDocument();
    });

    expect(screen.queryByText('Produtos Citados')).not.toBeInTheDocument();
  });

  it('deve garantir que os elementos removidos da sidebar não estão presentes', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue({ content: [], totalElements: 0 });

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

    // Verificamos se há algum sinal de loading (o componente usa um div de loading no início)
    // Procuramos o container de animação ou o texto se existir
    expect(screen.getByRole('status', { hidden: true })).toBeInTheDocument(); // Tailwind animate-spin costuma ter role status ou ser capturável
  });

  it('deve exibir erro quando o post não for encontrado', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockRejectedValue(new Error('404'));

    renderPage();

    await waitFor(() => {
      expect(screen.getByText(/Artigo não encontrado/i)).toBeInTheDocument();
    });
  });

  it('deve usar o container com a largura correta (max-w-5xl)', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue({ content: [], totalElements: 0 });

    renderPage();

    await waitFor(() => {
      const articleContainer = screen.getByRole('article').parentElement;
      expect(articleContainer).toHaveClass('max-w-5xl');
    });
  });

  it('deve ocultar a barra de rolagem no container do carrossel', async () => {
    (BlogService.getPostBySlug as jest.Mock).mockResolvedValue(mockPost);
    (BlogService.getPostComments as jest.Mock).mockResolvedValue({ content: [], totalElements: 0 });

    renderPage();

    await waitFor(() => {
      const carouselContainer = screen.getByText('Produtos Recomendados').nextElementSibling?.querySelector('.flex');
      expect(carouselContainer).toHaveClass('no-scrollbar');
    });
  });
});
