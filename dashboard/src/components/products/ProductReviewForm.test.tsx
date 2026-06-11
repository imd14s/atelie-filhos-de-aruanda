import { render, screen, fireEvent } from '../../test-utils';
import { ProductReviewForm } from './ProductReviewForm';

describe('ProductReviewForm (dashboard) — sem upload de mídia', () => {
  it('não exibe controle de seleção de imagens', () => {
    const { container } = render(<ProductReviewForm onSubmit={jest.fn()} />);

    expect(screen.queryByText(/Selecionar imagens/i)).toBeNull();
    expect(screen.queryByText(/Imagens \(máx/i)).toBeNull();
    expect(container.querySelector('input[type="file"]')).toBeNull();
  });

  it('envia o payload sem campo media', () => {
    const onSubmit = jest.fn();
    render(<ProductReviewForm onSubmit={onSubmit} />);

    fireEvent.change(screen.getByPlaceholderText(/Ex: Maria Silva/i), { target: { value: 'Maria' } });
    fireEvent.click(screen.getByRole('radio', { name: '5 estrelas' }));
    fireEvent.change(screen.getByPlaceholderText(/Escreva o comentário/i), { target: { value: 'Ótimo' } });

    fireEvent.click(screen.getByTestId('save-review-btn'));

    expect(onSubmit).toHaveBeenCalledTimes(1);
    const payload = onSubmit.mock.calls[0][0] as Record<string, unknown>;
    expect(payload).toMatchObject({ userName: 'Maria', rating: 5, comment: 'Ótimo' });
    expect(payload).not.toHaveProperty('media');
  });
});
