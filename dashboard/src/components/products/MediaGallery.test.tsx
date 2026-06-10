import { render, screen, fireEvent, cleanup } from '../../test-utils';
import { MediaGallery } from './MediaGallery';
import type { ProductMedia } from '../../types/product';

// Substitui o editor pesado por um stub que apenas expõe o item recebido.
jest.mock('./MediaEditorModal', () => ({
    __esModule: true,
    default: ({ item }: { item: ProductMedia | null }) =>
        item ? <div data-testid="editor-open">{item.url}</div> : null,
}));

const imageItem: ProductMedia = { id: 'img-1', url: 'foto.webp', type: 'IMAGE', isMain: true, isCover: true };

afterEach(cleanup);

describe('MediaGallery', () => {
    it('clicar na miniatura abre o editor com a mídia correta', () => {
        render(<MediaGallery media={[imageItem]} onChange={jest.fn()} />);
        expect(screen.queryByTestId('editor-open')).not.toBeInTheDocument();
        fireEvent.click(screen.getByRole('button', { name: /abrir mídia para visualizar e editar/i }));
        expect(screen.getByTestId('editor-open')).toHaveTextContent('foto.webp');
    });

    it('clicar em "Definir Capa" não abre o editor (clique não vaza) e dispara onChange', () => {
        const onChange = jest.fn();
        // item não-capa para o botão "Definir Capa" aparecer
        render(<MediaGallery media={[{ ...imageItem, isMain: false }]} onChange={onChange} />);
        fireEvent.click(screen.getByText(/Definir Capa/i));
        expect(onChange).toHaveBeenCalledTimes(1);
        expect(screen.queryByTestId('editor-open')).not.toBeInTheDocument();
    });

    it('clicar em remover (X) não abre o editor', () => {
        const onChange = jest.fn();
        render(<MediaGallery media={[imageItem]} onChange={onChange} />);
        fireEvent.click(screen.getByTitle('Remover'));
        expect(onChange).toHaveBeenCalledTimes(1);
        expect(screen.queryByTestId('editor-open')).not.toBeInTheDocument();
    });
});
