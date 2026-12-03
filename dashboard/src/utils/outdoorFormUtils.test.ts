import type { OutdoorBannerFormData } from '../types/outdoor';
import { OUTDOOR_IMAGE_SIZES, buildOutdoorPayload, isOutdoorFormValid, isValidOutdoorUrl } from './outdoorFormUtils';

/**
 * Regras do formulário do outdoor: dimensões exibidas, URL segura e payload
 * enviado ao backend (apenas um destino preenchido).
 */
describe('outdoorFormUtils', () => {
  const baseForm: OutdoorBannerFormData = {
    title: 'Velas',
    altText: '',
    imageDesktopUrl: '/uploads/desktop.png',
    imageMobileUrl: '/uploads/mobile.png',
    linkType: 'CUSTOM_URL',
    variantId: null,
    customUrl: '/blog/velas'
  };

  it('define 1920x600 para desktop e 800x600 para mobile', () => {
    expect(OUTDOOR_IMAGE_SIZES.desktop).toEqual({ width: 1920, height: 600 });
    expect(OUTDOOR_IMAGE_SIZES.mobile).toEqual({ width: 800, height: 600 });
  });

  it.each([
    ['/blog/velas', true],
    ['https://example.com/velas', true],
    ['http://example.com', true],
    ['javascript:alert(1)', false],
    ['www.example.com', false],
    ['/blog velas', false],
    ['', false]
  ])('valida a URL %s como %s', (url, expected) => {
    expect(isValidOutdoorUrl(url)).toBe(expected);
  });

  it('monta o payload com URL personalizada e sem variante', () => {
    expect(buildOutdoorPayload(baseForm, { desktop: '/d.png', mobile: '/m.png' })).toEqual({
      title: 'Velas',
      altText: null,
      imageDesktopUrl: '/d.png',
      imageMobileUrl: '/m.png',
      linkType: 'CUSTOM_URL',
      variantId: null,
      customUrl: '/blog/velas'
    });
  });

  it('monta o payload com variante e sem URL personalizada', () => {
    const form: OutdoorBannerFormData = { ...baseForm, linkType: 'VARIANT', variantId: 'variant-1', customUrl: '/ignorada' };

    expect(buildOutdoorPayload(form, { desktop: '/d.png', mobile: '/m.png' })).toMatchObject({
      linkType: 'VARIANT',
      variantId: 'variant-1',
      customUrl: null
    });
  });

  it('rejeita formulário sem imagem mobile ou sem destino válido', () => {
    expect(isOutdoorFormValid(baseForm, { desktop: '/d.png', mobile: '/m.png' })).toBe(true);
    expect(isOutdoorFormValid(baseForm, { desktop: '/d.png', mobile: '' })).toBe(false);
    expect(isOutdoorFormValid({ ...baseForm, customUrl: 'javascript:alert(1)' }, { desktop: '/d.png', mobile: '/m.png' })).toBe(false);
    expect(isOutdoorFormValid({ ...baseForm, linkType: 'VARIANT', variantId: null }, { desktop: '/d.png', mobile: '/m.png' })).toBe(false);
  });
});
