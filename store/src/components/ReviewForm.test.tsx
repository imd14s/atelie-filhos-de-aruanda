import { render, screen, fireEvent, waitFor, within } from '../test-utils';
import ReviewForm from './ReviewForm';
import { productService } from '../services/productService';

jest.mock('../services/productService', () => ({
  productService: {
    createReview: jest.fn().mockResolvedValue(undefined),
    uploadMedia: jest.fn(),
  },
}));

const mockedCreateReview = productService.createReview as jest.MockedFunction<typeof productService.createReview>;
const mockedUploadMedia = productService.uploadMedia as jest.MockedFunction<typeof productService.uploadMedia>;

describe('ReviewForm (store) — sem upload de mídia', () => {
  beforeEach(() => jest.clearAllMocks());

  it('não exibe nenhum controle de upload de imagem/vídeo', () => {
    const { container } = render(<ReviewForm productId="p1" orderId="o1" />);

    expect(screen.queryByText(/Anexar Imagens/i)).toBeNull();
    expect(screen.queryByText(/Upload/i)).toBeNull();
    expect(container.querySelector('input[type="file"]')).toBeNull();
  });

  it('envia a avaliação com nota e texto, sem campo media', async () => {
    const { container } = render(<ReviewForm productId="p1" orderId="o1" />);

    // Escopa ao <form>: as 5 primeiras buttons são as estrelas; clica na 5ª (nota 5).
    const form = container.querySelector('form') as HTMLElement;
    const stars = within(form).getAllByRole('button').slice(0, 5);
    fireEvent.click(stars[4]);

    fireEvent.change(screen.getByPlaceholderText(/Conte-nos sua experiência/i), {
      target: { value: 'Produto excelente' },
    });

    fireEvent.submit(form);

    await waitFor(() => expect(mockedCreateReview).toHaveBeenCalledTimes(1));

    const payload = mockedCreateReview.mock.calls[0][0] as Record<string, unknown>;
    expect(payload).toMatchObject({ productId: 'p1', orderId: 'o1', rating: 5, comment: 'Produto excelente' });
    expect(payload).not.toHaveProperty('media');
    expect(mockedUploadMedia).not.toHaveBeenCalled();
  });
});
