import {
  acceptAll,
  rejectNonEssential,
  setConsent,
  getConsent,
  hasConsent,
  hasStoredConsent,
  clearConsent,
  syncConsentModeFromStorage,
  CONSENT_COOKIE_NAME,
  CONSENT_POLICY_VERSION,
  CONSENT_CHANGED_EVENT,
  type CookieConsentPreferences,
} from './cookieConsent';

/** Remove todos os cookies do jsdom entre os testes. */
function wipeCookies(): void {
  document.cookie.split('; ').forEach((cookieRow) => {
    const cookieName = cookieRow.split('=')[0];
    if (cookieName) document.cookie = `${cookieName}=; path=/; max-age=0`;
  });
}

describe('cookieConsent', () => {
  let gtagMock: jest.Mock;

  beforeEach(() => {
    wipeCookies();
    gtagMock = jest.fn();
    (window as unknown as { gtag?: jest.Mock }).gtag = gtagMock;
  });

  afterEach(() => {
    jest.restoreAllMocks();
    delete (window as unknown as { gtag?: jest.Mock }).gtag;
  });

  it('sem cookie salvo, não há consentimento e o banner deve aparecer', () => {
    expect(getConsent()).toBeNull();
    expect(hasStoredConsent()).toBe(false);
    expect(hasConsent('analiticos')).toBe(false);
    expect(hasConsent('marketing')).toBe(false);
  });

  it('necessários é sempre consentido, mesmo sem cookie', () => {
    expect(hasConsent('necessarios')).toBe(true);
  });

  it('acceptAll consente todas as categorias e persiste no cookie', () => {
    acceptAll();
    expect(hasConsent('analiticos')).toBe(true);
    expect(hasConsent('marketing')).toBe(true);
    expect(hasConsent('funcionais')).toBe(true);
    expect(hasStoredConsent()).toBe(true);
    expect(document.cookie).toContain(CONSENT_COOKIE_NAME);
  });

  it('rejectNonEssential mantém só necessários', () => {
    rejectNonEssential();
    expect(hasConsent('analiticos')).toBe(false);
    expect(hasConsent('marketing')).toBe(false);
    expect(hasConsent('funcionais')).toBe(false);
    expect(hasConsent('necessarios')).toBe(true);
    expect(hasStoredConsent()).toBe(true);
  });

  it('setConsent grava exatamente a seleção informada', () => {
    const preferences: CookieConsentPreferences = {
      necessarios: true,
      funcionais: false,
      analiticos: true,
      marketing: false,
    };
    setConsent(preferences);
    expect(hasConsent('analiticos')).toBe(true);
    expect(hasConsent('marketing')).toBe(false);
    const stored = getConsent();
    expect(stored?.version).toBe(CONSENT_POLICY_VERSION);
  });

  it('aplica o Google Consent Mode ao aceitar (analytics_storage granted)', () => {
    acceptAll();
    expect(gtagMock).toHaveBeenCalledWith('consent', 'update', expect.objectContaining({
      analytics_storage: 'granted',
      ad_storage: 'granted',
    }));
  });

  it('aplica o Consent Mode negado ao recusar', () => {
    rejectNonEssential();
    expect(gtagMock).toHaveBeenCalledWith('consent', 'update', expect.objectContaining({
      analytics_storage: 'denied',
      ad_storage: 'denied',
    }));
  });

  it('dispara o evento de mudança de consentimento', () => {
    const listener = jest.fn();
    window.addEventListener(CONSENT_CHANGED_EVENT, listener);
    acceptAll();
    expect(listener).toHaveBeenCalledTimes(1);
    window.removeEventListener(CONSENT_CHANGED_EVENT, listener);
  });

  it('clearConsent remove o consentimento e faz o banner reaparecer', () => {
    acceptAll();
    expect(hasStoredConsent()).toBe(true);
    clearConsent();
    expect(hasStoredConsent()).toBe(false);
  });

  it('consentimento de versão antiga é ignorado (re-solicita)', () => {
    const outdated = {
      version: CONSENT_POLICY_VERSION - 1,
      preferences: { necessarios: true, funcionais: true, analiticos: true, marketing: true },
      timestamp: Date.now(),
    };
    document.cookie = `${CONSENT_COOKIE_NAME}=${encodeURIComponent(JSON.stringify(outdated))}; path=/`;
    expect(getConsent()).toBeNull();
    expect(hasConsent('analiticos')).toBe(false);
  });

  it('consentimento expirado (>12 meses) é ignorado', () => {
    const nowSpy = jest.spyOn(Date, 'now');
    const baseTime = 1_000_000_000_000;
    nowSpy.mockReturnValue(baseTime);
    acceptAll();
    expect(hasConsent('analiticos')).toBe(true);

    // Avança o relógio em 13 meses; o consentimento deve expirar.
    nowSpy.mockReturnValue(baseTime + 13 * 30 * 24 * 60 * 60 * 1000);
    expect(getConsent()).toBeNull();
    expect(hasConsent('analiticos')).toBe(false);
  });

  it('syncConsentModeFromStorage reaplica a escolha salva ao gtag', () => {
    acceptAll();
    gtagMock.mockClear();
    syncConsentModeFromStorage();
    expect(gtagMock).toHaveBeenCalledWith('consent', 'update', expect.objectContaining({
      analytics_storage: 'granted',
    }));
  });
});
