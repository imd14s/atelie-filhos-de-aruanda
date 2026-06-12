import { render, screen, fireEvent, waitFor, cleanup } from '@testing-library/react';
import React from 'react';
import { BlogPostForm } from '../BlogPostForm';
import { BlogService } from '../../../services/api/blog.service';
import { ProductService } from '../../../services/ProductService';
import { MemoryRouter } from 'react-router-dom';
import { ToastProvider } from '../../../context/ToastContext';

jest.mock('../../../utils/imageUtils', () => ({
  getImageUrl: (url: string) => url || 'placeholder.jpg'
}));

jest.mock('../../../services/api/blog.service', () => ({
  BlogService: {
    getCategories: jest.fn(),
    getPosts: jest.fn(),
    createPost: jest.fn(),
    updatePost: jest.fn(),
    generateContent: jest.fn(),
    generateCover: jest.fn()
  }
}));

jest.mock('../../../services/MediaService', () => ({
  MediaService: { upload: jest.fn() }
}));

jest.mock('../../../services/ProductService', () => ({
  ProductService: { getAll: jest.fn(), getById: jest.fn() }
}));

jest.mock('../../../components/common/RichTextEditor', () => ({
  RichTextEditor: ({ value, onChange }: { value: string; onChange: (_v: string) => void }) => (
    <textarea data-testid="rich-editor" value={value} onChange={(event) => onChange(event.target.value)} />
  )
}));

const mockNavigate = jest.fn();
jest.mock('react-router-dom', () => ({
  ...jest.requireActual('react-router-dom'),
  useNavigate: () => mockNavigate,
  useParams: () => ({ id: undefined }),
}));

const renderForm = () => render(
  <MemoryRouter>
    <ToastProvider>
      <BlogPostForm />
    </ToastProvider>
  </MemoryRouter>
);

describe('BlogPostForm: geração por IA (título+artigo e capa)', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    (BlogService.getCategories as jest.Mock).mockResolvedValue([{ id: 'cat-1', name: 'Axé', active: true, slug: 'axe' }]);
    (BlogService.getPosts as jest.Mock).mockResolvedValue([]);
    (ProductService.getAll as jest.Mock).mockResolvedValue({ content: [] });
    (ProductService.getById as jest.Mock).mockResolvedValue({ id: 'p', title: 'P' });
  });

  afterEach(cleanup);

  it('não chama a IA de conteúdo quando o título está vazio', async () => {
    renderForm();
    await screen.findByText('Novo Artigo');

    fireEvent.click(screen.getByText('Gerar via IA'));

    expect(BlogService.generateContent).not.toHaveBeenCalled();
  });

  it('gera título+artigo a partir do título e permite desfazer', async () => {
    (BlogService.generateContent as jest.Mock).mockResolvedValue({
      title: 'Saia de Cetim para Umbanda',
      content: '<p>Artigo gerado com axé</p>'
    });

    renderForm();
    await screen.findByText('Novo Artigo');

    const titleInput = screen.getByPlaceholderText(/Ex: Como usar/i) as HTMLInputElement;
    fireEvent.change(titleInput, { target: { value: 'Saia de Cetim' } });

    fireEvent.click(screen.getByText('Gerar via IA'));

    await waitFor(() => {
      expect(BlogService.generateContent).toHaveBeenCalledWith('Saia de Cetim', undefined);
    });

    // Aplica o resultado no título e no editor.
    await waitFor(() => {
      expect((screen.getByPlaceholderText(/Ex: Como usar/i) as HTMLInputElement).value)
        .toBe('Saia de Cetim para Umbanda');
      expect((screen.getByTestId('rich-editor') as HTMLTextAreaElement).value)
        .toBe('<p>Artigo gerado com axé</p>');
    });

    // Desfazer restaura os valores anteriores.
    fireEvent.click(screen.getByText('Desfazer'));
    expect((screen.getByPlaceholderText(/Ex: Como usar/i) as HTMLInputElement).value).toBe('Saia de Cetim');
    expect((screen.getByTestId('rich-editor') as HTMLTextAreaElement).value).toBe('');
  });

  it('gera a capa a partir do título e exibe a imagem retornada', async () => {
    (BlogService.generateCover as jest.Mock).mockResolvedValue('http://cdn/cover-axe.png');

    renderForm();
    await screen.findByText('Novo Artigo');

    fireEvent.change(screen.getByPlaceholderText(/Ex: Como usar/i), { target: { value: 'Saia de Cetim' } });
    // O conteúdo do artigo também é enviado para a geração da capa.
    fireEvent.change(screen.getByTestId('rich-editor'), { target: { value: '<p>Artigo sobre axé</p>' } });

    fireEvent.click(screen.getByText('Gerar capa via IA'));

    await waitFor(() => {
      expect(BlogService.generateCover).toHaveBeenCalledWith('Saia de Cetim', '<p>Artigo sobre axé</p>');
    });

    await waitFor(() => {
      const cover = screen.getByAltText('Capa do artigo') as HTMLImageElement;
      expect(cover.src).toContain('http://cdn/cover-axe.png');
    });
  });

  it('não chama a IA de capa quando o título está vazio', async () => {
    renderForm();
    await screen.findByText('Novo Artigo');

    fireEvent.click(screen.getByText('Gerar capa via IA'));

    expect(BlogService.generateCover).not.toHaveBeenCalled();
  });
});
