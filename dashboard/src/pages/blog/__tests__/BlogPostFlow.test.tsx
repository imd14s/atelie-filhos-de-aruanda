import { render, screen, fireEvent, waitFor, cleanup } from '@testing-library/react';
import React from 'react';
import { BlogPostForm } from '../BlogPostForm';
import { BlogService } from '../../../services/api/blog.service';
import { ProductService } from '../../../services/ProductService';
import { MemoryRouter } from 'react-router-dom';
import { ToastProvider } from '../../../context/ToastContext';

// Mocks de Arquivos
jest.mock('../../../utils/imageUtils', () => ({
  getImageUrl: (url: string) => url || 'placeholder.jpg'
}));

jest.mock('../../../services/api/blog.service', () => ({
  BlogService: {
    getCategories: jest.fn(),
    createCategory: jest.fn(),
    updateCategory: jest.fn(),
    getPosts: jest.fn(),
    createPost: jest.fn(),
    updatePost: jest.fn()
  }
}));

jest.mock('../../../services/MediaService', () => ({
  MediaService: {
    upload: jest.fn()
  }
}));

jest.mock('../../../services/ProductService', () => ({
  ProductService: {
    getAll: jest.fn(),
    getById: jest.fn()
  }
}));

jest.mock('../../../components/common/RichTextEditor', () => ({
  RichTextEditor: ({ value, onChange }: { value: string; onChange: (_v: string) => void }) => (
    <textarea 
      data-testid="rich-editor" 
      value={value} 
      onChange={(event) => onChange(event.target.value)}
    />
  )
}));

const mockNavigate = jest.fn();
jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useNavigate: () => mockNavigate,
  useParams: () => ({ id: undefined }),
}));

describe('BlogPostFlow: Gestão Profissional de Artigos', () => {
  const mockCategories = [
    { id: 'cat-1', name: 'Artesanato', active: true, slug: 'artesanato' }
  ];

  const mockProducts = {
    content: [
      { id: 'prod-1', title: 'Vaso de Cerâmica', price: 150, variants: [] },
      { id: 'prod-2', title: 'Filtro de Barro', price: 200, variants: [] }
    ]
  };

  beforeEach(() => {
    jest.clearAllMocks();
    (BlogService.getCategories as jest.Mock).mockResolvedValue(mockCategories);
    (BlogService.getPosts as jest.Mock).mockResolvedValue([]);
    (ProductService.getAll as jest.Mock).mockResolvedValue(mockProducts);
    (ProductService.getById as jest.Mock).mockImplementation((id: string) => Promise.resolve({ id, title: 'Product ' + id }));
  });

  afterEach(cleanup);

  it('deve validar campos obrigatórios e exibir o preview na ordem correta', async () => {
    render(
      <MemoryRouter>
        <ToastProvider>
          <BlogPostForm />
        </ToastProvider>
      </MemoryRouter>
    );

    // Esperar o carregamento inicial (Novo Artigo aparecer)
    await waitFor(() => {
      expect(screen.getByText('Novo Artigo')).toBeDefined();
    }, { timeout: 3000 });

    // 1. Tentar salvar vazio -> Deve mostrar erros
    // Usamos submit direto no form para garantir o disparo do handleSubmit
    const form = screen.getByPlaceholderText(/Ex: Como usar/i).closest('form')!;
    fireEvent.submit(form);

    await waitFor(() => {
      expect(screen.getByText('O título do artigo é obrigatório.')).toBeDefined();
      expect(screen.getByText('Selecione ou crie uma categoria')).toBeDefined();
      expect(screen.getByText('A imagem de capa é obrigatória.')).toBeDefined();
    });

    // 2. Preencher dados básicos
    const titleInput = screen.getByPlaceholderText(/Ex: Como usar/i);
    fireEvent.change(titleInput, { target: { value: 'Título Teste' } });
    
    // 3. Abrir Preview e Validar Ordem (Capa -> Título -> Conteúdo)
    const editor = screen.getByTestId('rich-editor');
    fireEvent.change(editor, { target: { value: 'Conteúdo do Artigo' } });
    
    const previewButton = screen.getByText('Visualizar');
    fireEvent.click(previewButton);

    await waitFor(() => {
      expect(screen.getByText('Pré-visualização do Artigo')).toBeDefined();
    });

    const modalContent = screen.getByText('Pré-visualização do Artigo').parentElement?.parentElement;
    const html = modalContent?.innerHTML || '';
    
    const idxTitle = html.indexOf('Título Teste');
    const idxContent = html.indexOf('Conteúdo do Artigo');
    
    expect(idxTitle).toBeLessThan(idxContent);
  });
});
