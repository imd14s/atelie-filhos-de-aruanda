import { fireEvent, render, screen, waitFor } from '../../test-utils';
import { OutdoorBannerService } from '../../services/OutdoorBannerService';
import type { OutdoorBanner } from '../../types/outdoor';
import { OutdoorPage } from './OutdoorPage';

jest.mock('../../services/OutdoorBannerService', () => ({
  OutdoorBannerService: {
    getAll: jest.fn(),
    create: jest.fn(),
    update: jest.fn(),
    remove: jest.fn(),
    reorder: jest.fn(),
    getCandidates: jest.fn()
  }
}));

jest.mock('./outdoor/OutdoorBannerModal', () => ({
  OutdoorBannerModal: ({ isOpen }: { isOpen: boolean }) => (isOpen ? <div>Formulário do banner aberto</div> : null)
}));

const buildBanner = (index: number): OutdoorBanner => ({
  id: `banner-${index}`,
  title: `Banner ${index}`,
  altText: `Imagem do banner ${index}`,
  imageDesktopUrl: `/desktop-${index}.png`,
  imageMobileUrl: `/mobile-${index}.png`,
  linkType: 'CUSTOM_URL',
  linkUrl: `/blog/${index}`,
  externalLink: false,
  position: index
});

/**
 * Garante que a prévia, as setas, a lixeira, a edição e a reordenação do
 * outdoor funcionam para o administrador.
 */
describe('OutdoorPage', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    jest.spyOn(window, 'confirm').mockReturnValue(true);
  });

  afterEach(() => {
    jest.restoreAllMocks();
  });

  it('mostra estado vazio quando não há banners', async () => {
    jest.mocked(OutdoorBannerService.getAll).mockResolvedValue([]);

    render(<OutdoorPage />);

    expect(await screen.findByText('Nenhum banner cadastrado')).toBeInTheDocument();
    expect(screen.queryByTestId('outdoor-prev')).not.toBeInTheDocument();
  });

  it('navega entre banners na prévia com as setas', async () => {
    jest.mocked(OutdoorBannerService.getAll).mockResolvedValue([buildBanner(1), buildBanner(2)]);

    render(<OutdoorPage />);

    expect(await screen.findByAltText('Imagem do banner 1')).toBeInTheDocument();
    fireEvent.click(screen.getByLabelText('Próximo banner'));
    expect(screen.getByAltText('Imagem do banner 2')).toBeInTheDocument();
    fireEvent.click(screen.getByLabelText('Banner anterior'));
    expect(screen.getByAltText('Imagem do banner 1')).toBeInTheDocument();
  });

  it('abre o formulário para editar e exclui pelo ícone da lixeira', async () => {
    jest.mocked(OutdoorBannerService.getAll).mockResolvedValue([buildBanner(1)]);
    jest.mocked(OutdoorBannerService.remove).mockResolvedValue();

    render(<OutdoorPage />);

    fireEvent.click(await screen.findByTestId('outdoor-edit-0'));
    expect(screen.getByText('Formulário do banner aberto')).toBeInTheDocument();

    fireEvent.click(screen.getByTestId('outdoor-delete-0'));
    await waitFor(() => expect(OutdoorBannerService.remove).toHaveBeenCalledWith('banner-1'));
  });

  it('persiste a ordem ao mover um banner para baixo', async () => {
    const first = buildBanner(1);
    const second = buildBanner(2);
    jest.mocked(OutdoorBannerService.getAll).mockResolvedValue([first, second]);
    jest.mocked(OutdoorBannerService.reorder).mockResolvedValue([second, first]);

    render(<OutdoorPage />);

    fireEvent.click(await screen.findByLabelText('Subir banner Banner 1'));
    expect(OutdoorBannerService.reorder).not.toHaveBeenCalled();
    fireEvent.click(screen.getByLabelText('Descer banner Banner 1'));
    await waitFor(() =>
      expect(OutdoorBannerService.reorder).toHaveBeenCalledWith(['banner-2', 'banner-1'])
    );
  });

  const previewLinkScenarios = [
    { description: 'interno', linkUrl: '/blog/1', externalLink: false },
    { description: 'externo', linkUrl: 'https://example.com/velas', externalLink: true }
  ];

  it.each(previewLinkScenarios)(
    'leva ao destino na mesma aba na prévia para link $description',
    async ({ linkUrl, externalLink }) => {
      jest.mocked(OutdoorBannerService.getAll).mockResolvedValue([
        { ...buildBanner(1), linkUrl, externalLink }
      ]);

      render(<OutdoorPage />);

      const link = await screen.findByLabelText('Abrir destino do banner Banner 1');
      expect(link).toHaveAttribute('href', linkUrl);
      expect(link).not.toHaveAttribute('target');
      expect(link).not.toHaveAttribute('rel');
    }
  );
});
