import { fireEvent, render, screen } from '../test-utils';
import OutdoorCarousel from './OutdoorCarousel';
import type { OutdoorBanner } from '../types/marketing';

jest.mock('../utils/imageUtils', () => ({ getImageUrl: jest.fn((url: string) => url) }));

const buildBanner = (index: number, overrides: Partial<OutdoorBanner> = {}): OutdoorBanner => ({
  id: `banner-${index}`,
  title: `Banner ${index}`,
  altText: `Imagem do banner ${index}`,
  imageDesktopUrl: `/desktop-${index}.jpg`,
  imageMobileUrl: `/mobile-${index}.jpg`,
  linkType: 'CUSTOM_URL',
  linkUrl: `/blog/${index}`,
  externalLink: false,
  position: index,
  ...overrides
});

/**
 * O outdoor ocupa toda a largura, troca de arte no mobile e só mostra setas
 * quando há mais de um banner.
 */
describe('OutdoorCarousel', () => {
  it('não renderiza nada sem banners', () => {
    render(<OutdoorCarousel banners={[]} />);

    expect(screen.queryByLabelText('Outdoor da loja')).toBeNull();
  });

  it('com apenas um banner esconde as setas', () => {
    render(<OutdoorCarousel banners={[buildBanner(1)]} />);

    expect(screen.queryByLabelText('Banner anterior')).toBeNull();
    expect(screen.queryByLabelText('Próximo banner')).toBeNull();
    expect(screen.getByAltText('Imagem do banner 1')).toBeInTheDocument();
  });

  it('alterna entre banners com as setas laterais', () => {
    render(<OutdoorCarousel banners={[buildBanner(1), buildBanner(2)]} />);

    const link = screen.getByRole('link');
    expect(link).toHaveAttribute('href', '/blog/1');
    fireEvent.click(screen.getByLabelText('Próximo banner'));
    expect(screen.getByRole('link')).toHaveAttribute('href', '/blog/2');
    fireEvent.click(screen.getByLabelText('Banner anterior'));
    expect(screen.getByRole('link')).toHaveAttribute('href', '/blog/1');
  });

  it('usa a arte mobile na fonte responsiva e abre links externos em nova aba', () => {
    render(
      <OutdoorCarousel
        banners={[buildBanner(1, { externalLink: true, linkUrl: 'https://example.com/velas' })]}
      />
    );

    expect(screen.getByTestId('outdoor-mobile-source')).toHaveAttribute('srcSet', '/mobile-1.jpg');
    expect(screen.getByRole('link')).toHaveAttribute('target', '_blank');
    expect(screen.getByRole('link')).toHaveAttribute('rel', 'noopener noreferrer');
  });
});
