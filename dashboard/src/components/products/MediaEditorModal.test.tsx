import { render, screen, fireEvent, waitFor, cleanup } from '../../test-utils';
import MediaEditorModal from './MediaEditorModal';
import type { ProductMedia } from '../../types/product';

// A lib de IA (WASM) e as operações de canvas são pesadas/indisponíveis no jsdom:
// mockamos o util para validar o FLUXO (fases, botões, callbacks), não a inferência real.
jest.mock('../../utils/backgroundRemoval', () => ({
    removeImageBackground: jest.fn().mockResolvedValue(new Blob(['png'], { type: 'image/png' })),
    resolveSourceBlob: jest.fn().mockResolvedValue(new Blob(['src'], { type: 'image/jpeg' })),
    compositeOnWhite: jest.fn().mockResolvedValue(document.createElement('canvas')),
    canvasToFile: jest.fn().mockResolvedValue(new File(['out'], 'out.png', { type: 'image/png' })),
    clampDimensions: jest.fn().mockReturnValue({ width: 100, height: 100 }),
}));

import * as bgUtil from '../../utils/backgroundRemoval';

const imageItem: ProductMedia = { id: 'img-1', url: 'foto.webp', type: 'IMAGE', isMain: false, isCover: false };
const videoItem: ProductMedia = { id: 'vid-1', url: 'clip.mp4', type: 'VIDEO', isMain: false, isCover: false };

beforeAll(() => {
    // jsdom não implementa createImageBitmap; o util já é mockado, mas o componente o usa direto.
    (global as unknown as { createImageBitmap: unknown }).createImageBitmap = jest
        .fn()
        .mockResolvedValue({ width: 100, height: 100, close: jest.fn() });
});

afterEach(cleanup);

describe('MediaEditorModal', () => {
    const baseProps = { onClose: jest.fn(), onSetMain: jest.fn(), onReplace: jest.fn() };

    it('vídeo: reproduz e não oferece remoção de fundo', () => {
        // BaseModal renderiza via portal em document.body, fora do container retornado.
        render(<MediaEditorModal item={videoItem} {...baseProps} />);
        expect(document.body.querySelector('video')).toBeInTheDocument();
        expect(screen.queryByRole('button', { name: /remover o fundo/i })).not.toBeInTheDocument();
    });

    it('imagem: mostra ações e "Definir Capa" chama onSetMain', () => {
        const onSetMain = jest.fn();
        render(<MediaEditorModal item={imageItem} {...baseProps} onSetMain={onSetMain} />);
        expect(screen.getByRole('button', { name: /remover o fundo/i })).toBeInTheDocument();
        fireEvent.click(screen.getByRole('button', { name: /definir esta imagem como capa/i }));
        expect(onSetMain).toHaveBeenCalledWith('img-1');
    });

    it('remover fundo: processa e entra no editor de pincel', async () => {
        render(<MediaEditorModal item={imageItem} {...baseProps} />);
        fireEvent.click(screen.getByRole('button', { name: /remover o fundo/i }));

        expect(await screen.findByRole('button', { name: /aprovar e aplicar/i })).toBeInTheDocument();
        expect(bgUtil.removeImageBackground).toHaveBeenCalled();
        // ferramentas de refino + mover (zoom/pan) disponíveis
        expect(screen.getByRole('button', { name: /pincel para apagar/i })).toBeInTheDocument();
        expect(screen.getByRole('button', { name: /pincel para restaurar/i })).toBeInTheDocument();
        expect(screen.getByRole('button', { name: /mover a imagem/i })).toBeInTheDocument();
    });

    it('aprovar: gera o arquivo e chama onReplace com o resultado', async () => {
        const onReplace = jest.fn();
        const onClose = jest.fn();
        render(<MediaEditorModal item={imageItem} {...baseProps} onReplace={onReplace} onClose={onClose} />);
        fireEvent.click(screen.getByRole('button', { name: /remover o fundo/i }));

        const approve = await screen.findByRole('button', { name: /aprovar e aplicar/i });
        fireEvent.click(approve);

        await waitFor(() => expect(onReplace).toHaveBeenCalledTimes(1));
        expect(bgUtil.canvasToFile).toHaveBeenCalled();
        const [id, file] = onReplace.mock.calls[0];
        expect(id).toBe('img-1');
        expect(file).toBeInstanceOf(File);
        expect(onClose).toHaveBeenCalled();
    });
});
