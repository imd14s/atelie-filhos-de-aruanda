import { act, fireEvent, render, screen } from '../test-utils';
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
 * O outdoor ocupa toda a largura, troca de arte no mobile, desliza em loop
 * infinito e só mostra setas quando há mais de um banner.
 */
describe('OutdoorCarousel', () => {
  afterEach(() => {
    jest.useRealTimers();
  });

  it('não renderiza nada sem banners', () => {
    render(<OutdoorCarousel banners={[]} />);

    expect(screen.queryByLabelText('Outdoor da loja')).toBeNull();
  });

  it('com apenas um banner esconde as setas', () => {
    render(<OutdoorCarousel banners={[buildBanner(1)]} />);

    expect(screen.queryByLabelText('Banner anterior')).toBeNull();
    expect(screen.queryByLabelText('Próximo banner')).toBeNull();
    expect(screen.getByTestId('outdoor-active-image')).toHaveAttribute(
      'alt',
      'Imagem do banner 1'
    );
  });

  it('alterna entre banners com as setas laterais', () => {
    render(<OutdoorCarousel banners={[buildBanner(1), buildBanner(2)]} />);

    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/1');
    fireEvent.click(screen.getByLabelText('Próximo banner'));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/2');
    fireEvent.transitionEnd(screen.getByTestId('outdoor-track'));
    fireEvent.click(screen.getByLabelText('Banner anterior'));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/1');
  });

  it('usa a arte mobile na fonte responsiva e abre links externos em nova aba', () => {
    render(
      <OutdoorCarousel
        banners={[buildBanner(1, { externalLink: true, linkUrl: 'https://example.com/velas' })]}
      />
    );

    expect(screen.getByTestId('outdoor-active-mobile-source')).toHaveAttribute(
      'srcSet',
      '/mobile-1.jpg'
    );
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('target', '_blank');
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute(
      'rel',
      'noopener noreferrer'
    );
  });

  it('avança sozinho a cada 5 segundos e retorna ao primeiro em loop', () => {
    jest.useFakeTimers();
    render(<OutdoorCarousel banners={[buildBanner(1), buildBanner(2)]} />);

    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/1');
    act(() => jest.advanceTimersByTime(5000));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/2');
    act(() => jest.advanceTimersByTime(5000));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/1');
  });

  it('volta ao banner real após deslizar para a cópia do primeiro', () => {
    jest.useFakeTimers();
    render(<OutdoorCarousel banners={[buildBanner(1), buildBanner(2)]} />);

    act(() => jest.advanceTimersByTime(10000));
    fireEvent.transitionEnd(screen.getByTestId('outdoor-track'));
    act(() => jest.advanceTimersByTime(5000));

    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/2');
  });

  it('continua avançando mesmo com o mouse sobre o outdoor', () => {
    jest.useFakeTimers();
    render(<OutdoorCarousel banners={[buildBanner(1), buildBanner(2)]} />);

    fireEvent.mouseEnter(screen.getByLabelText('Outdoor da loja'));
    act(() => jest.advanceTimersByTime(5000));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/2');
    act(() => jest.advanceTimersByTime(5000));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/1');
  });

  it('mantém o degradê abaixo da guia de banners', () => {
    render(<OutdoorCarousel banners={[buildBanner(1), buildBanner(2)]} />);

    expect(screen.getByTestId('outdoor-fade')).toHaveClass('h-6');
    expect(screen.getByTestId('outdoor-dots')).toHaveClass('bottom-6');
  });

  it('não avança automaticamente quando há apenas um banner', () => {
    jest.useFakeTimers();
    render(<OutdoorCarousel banners={[buildBanner(1)]} />);

    act(() => jest.advanceTimersByTime(15000));
    expect(screen.getByTestId('outdoor-active-link')).toHaveAttribute('href', '/blog/1');
  });
});
