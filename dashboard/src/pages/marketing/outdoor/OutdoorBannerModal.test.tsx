import { fireEvent, render, screen, waitFor } from '../../../test-utils';
import { MediaService } from '../../../services/MediaService';
import { OutdoorBannerService } from '../../../services/OutdoorBannerService';
import { OutdoorBannerModal } from './OutdoorBannerModal';

jest.mock('../../../services/MediaService', () => ({ MediaService: { upload: jest.fn() } }));

jest.mock('../../../services/OutdoorBannerService', () => ({
  OutdoorBannerService: {
    getAll: jest.fn(),
    create: jest.fn(),
    update: jest.fn(),
    remove: jest.fn(),
    reorder: jest.fn(),
    getCandidates: jest.fn(() => Promise.resolve({ content: [], totalPages: 1, totalElements: 0 }))
  }
}));

jest.mock('./OutdoorCropModal', () => ({
  OutdoorCropModal: ({ isOpen, onConfirm }: { isOpen: boolean; onConfirm: (_file: File) => void }) =>
    isOpen ? (
      <button type="button" onClick={() => onConfirm(new File(['recortado'], 'arte.jpg', { type: 'image/jpeg' }))}>
        Aplicar recorte
      </button>
    ) : null
}));

/**
 * Garante que as artes são enviadas sem logo e que o payload usa a URL
 * personalizada quando o administrador escolhe esse destino.
 */
describe('OutdoorBannerModal', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    jest.mocked(MediaService.upload).mockResolvedValue({ id: 'asset', url: '/uploads/arte-sem-logo.jpg' });
    jest.mocked(OutdoorBannerService.create).mockResolvedValue({
      id: 'banner-1',
      title: 'Velas',
      altText: null,
      imageDesktopUrl: '/uploads/arte-sem-logo.jpg',
      imageMobileUrl: '/uploads/arte-sem-logo.jpg',
      linkType: 'CUSTOM_URL',
      linkUrl: '/blog/velas',
      externalLink: false,
      position: 0
    });
  });

  it('envia as duas artes sem logo e salva a URL digitada', async () => {
    const onSaved = jest.fn();
    const onClose = jest.fn();
    render(<OutdoorBannerModal isOpen onClose={onClose} onSaved={onSaved} />);

    fireEvent.change(screen.getByTestId('outdoor-desktop-input'), {
      target: { files: [new File(['desktop'], 'desktop.png', { type: 'image/png' })] }
    });
    fireEvent.click(await screen.findByText('Aplicar recorte'));
    await waitFor(() => expect(screen.getByTestId('outdoor-desktop-preview')).toBeInTheDocument());

    fireEvent.change(screen.getByTestId('outdoor-mobile-input'), {
      target: { files: [new File(['mobile'], 'mobile.png', { type: 'image/png' })] }
    });
    fireEvent.click(await screen.findByText('Aplicar recorte'));
    await waitFor(() => expect(screen.getByTestId('outdoor-mobile-preview')).toBeInTheDocument());

    fireEvent.change(screen.getByLabelText('Nome do banner'), { target: { value: 'Velas' } });
    fireEvent.click(screen.getByLabelText('URL personalizada'));
    fireEvent.change(screen.getByTestId('outdoor-custom-url'), { target: { value: '/blog/velas' } });

    const submitButton = screen.getByRole('button', { name: 'Adicionar banner' });
    await waitFor(() => expect(submitButton).not.toBeDisabled());
    fireEvent.click(submitButton);

    await waitFor(() =>
      expect(OutdoorBannerService.create).toHaveBeenCalledWith({
        title: 'Velas',
        altText: null,
        imageDesktopUrl: '/uploads/arte-sem-logo.jpg',
        imageMobileUrl: '/uploads/arte-sem-logo.jpg',
        linkType: 'CUSTOM_URL',
        variantId: null,
        customUrl: '/blog/velas'
      })
    );
    expect(MediaService.upload).toHaveBeenCalledTimes(2);
    expect(onSaved).toHaveBeenCalled();
    expect(onClose).toHaveBeenCalled();
  });
});
