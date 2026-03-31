import React from 'react';
import { render, screen, fireEvent, waitFor } from '@testing-library/react';
import { MemoryRouter, useSearchParams } from 'react-router-dom';
import { BlogListPage } from '../BlogListPage';
import { BlogService } from '../../../services/blog.service';
import '@testing-library/jest-dom';

// Mocks
jest.mock('../../../services/blog.service');

// Mock useSearchParams to track calls
const mockSetSearchParams = jest.fn();
jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useSearchParams: () => [new URLSearchParams(), mockSetSearchParams],
}));

const mockCategories = [
  { id: 'cat1', name: 'Espiritualidade', slug: 'espiritualidade', active: true, createdAt: '', updatedAt: '' },
  { id: 'cat2', name: 'Curiosidades', slug: 'curiosidades', active: true, createdAt: '', updatedAt: '' }
];

const mockPosts = [
  {
    id: 'post1',
    title: 'Artigo 1',
    slug: 'artigo-1',
    content: '<p>Conteudo 1</p>',
    categoryId: 'cat1',
    categoryName: 'Espiritualidade',
    createdAt: '2026-03-30T10:00:00Z',
    active: true
  }
];

describe('BlogListPage - DDT', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mockSetSearchParams.mockClear();
    (BlogService.getPosts as jest.Mock).mockResolvedValue({ content: mockPosts, totalElements: 1 });
    (BlogService.getCategories as jest.Mock).mockResolvedValue(mockCategories);
    
    // Mock window.scrollTo
    window.scrollTo = jest.fn();
  });

  it('should display the correct category name and long formatted date in the card', async () => {
    render(
      <MemoryRouter>
        <BlogListPage />
      </MemoryRouter>
    );

    // Validar nome da categoria (badge no card) usando data-testid
    const categoryBadge = await screen.findByTestId('category-badge-post1');
    expect(categoryBadge).toHaveTextContent('Espiritualidade');

    // Validar data formatada: 30 de março de 2026
    const dateText = await screen.findByText(/30 de março de 2026/i);
    expect(dateText).toBeInTheDocument();
  });

  it('should allow filtering categories in the sidebar list', async () => {
    render(
      <MemoryRouter>
        <BlogListPage />
      </MemoryRouter>
    );

    const searchInput = await screen.findByPlaceholderText(/Filtrar categorias/i);
    
    // Filtrar por "Curio"
    fireEvent.change(searchInput, { target: { value: 'Curio' } });

    // Na sidebar, deve aparecer Curiosidades e sumir Espiritualidade (usando data-testid)
    expect(screen.getByTestId('sidebar-category-curiosidades')).toBeInTheDocument();
    expect(screen.queryByTestId('sidebar-category-espiritualidade')).not.toBeInTheDocument();
  });

  it('should update search params when clicking on a category badge in a card', async () => {
    render(
      <MemoryRouter>
        <BlogListPage />
      </MemoryRouter>
    );

    const categoryBadge = await screen.findByTestId('category-badge-post1');
    fireEvent.click(categoryBadge);

    // Verificar se setSearchParams foi chamado com o slug correto
    expect(mockSetSearchParams).toHaveBeenCalledWith({ category: 'espiritualidade' });
    expect(window.scrollTo).toHaveBeenCalledWith({ top: 0, behavior: 'smooth' });
  });

  it('should display empty message when filter search has no results', async () => {
     render(
      <MemoryRouter>
        <BlogListPage />
      </MemoryRouter>
    );

    const searchInput = await screen.findByPlaceholderText(/Filtrar categorias/i);
    fireEvent.change(searchInput, { target: { value: 'Inexistente' } });

    expect(screen.getByText(/Nenhuma categoria encontrada/i)).toBeInTheDocument();
  });
});
