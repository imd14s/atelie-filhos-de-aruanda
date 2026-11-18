import api from './api';
import marketingService from './marketingService';
import type { OutdoorBanner } from '../types/marketing';

jest.mock('./productService', () => ({ TENANT_HEADER: { 'X-Tenant-ID': 'default' } }));

const mockedGet = api.get as jest.Mock;

/**
 * O outdoor é público: a vitrine busca os banners em /home/outdoor e trata
 * respostas vazias sem quebrar a Home.
 */
describe('marketingService.getOutdoorBanners', () => {
  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('normaliza a lista de banners devolvida pelo backend', async () => {
    const payload: OutdoorBanner[] = [
      {
        id: 'banner-1',
        title: 'Velas',
        altText: 'Velas artesanais',
        imageDesktopUrl: '/local-media/desktop.png',
        imageMobileUrl: '/local-media/mobile.png',
        linkType: 'CUSTOM_URL',
        linkUrl: '/blog/velas',
        externalLink: false,
        position: 0
      }
    ];
    mockedGet.mockResolvedValue({ data: payload });

    const result = await marketingService.getOutdoorBanners();

    expect(mockedGet).toHaveBeenCalledWith('/home/outdoor', { headers: { 'X-Tenant-ID': 'default' } });
    expect(result).toEqual(payload);
  });

  it('devolve lista vazia quando não há banners salvos', async () => {
    mockedGet.mockResolvedValue({ data: [] });

    await expect(marketingService.getOutdoorBanners()).resolves.toEqual([]);
  });

  it('não quebra a Home se o backend responder com formato inesperado', async () => {
    mockedGet.mockResolvedValue({ data: { content: [] } });

    await expect(marketingService.getOutdoorBanners()).resolves.toEqual([]);
  });
});
