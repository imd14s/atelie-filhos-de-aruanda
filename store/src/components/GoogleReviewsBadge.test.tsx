import { render } from '../test-utils';
import GoogleReviewsBadge from './GoogleReviewsBadge';
import { hasConsent } from '../utils/cookieConsent';

jest.mock('../utils/cookieConsent', () => ({
  hasConsent: jest.fn(),
  CONSENT_CHANGED_EVENT: 'cookie-consent-changed',
}));

const mockedHasConsent = hasConsent as jest.MockedFunction<typeof hasConsent>;

describe('GoogleReviewsBadge', () => {
  const startSpy = jest.fn();

  beforeEach(() => {
    jest.clearAllMocks();
    document.body.innerHTML = '';
    document.getElementById('merchantWidgetScript')?.remove();
    delete (window as { __merchantWidgetStarted?: boolean }).__merchantWidgetStarted;
    (window as { merchantwidget?: { start: jest.Mock } }).merchantwidget = { start: startSpy };
  });

  afterEach(() => {
    delete (window as { merchantwidget?: unknown }).merchantwidget;
  });

  it('não inicia o widget sem consentimento de marketing', () => {
    mockedHasConsent.mockReturnValue(false);

    render(<GoogleReviewsBadge />);

    expect(startSpy).not.toHaveBeenCalled();
    expect(document.getElementById('merchantWidgetScript')).toBeNull();
  });

  it('inicia o widget no canto inferior direito quando há consentimento', () => {
    mockedHasConsent.mockReturnValue(true);

    render(<GoogleReviewsBadge />);

    expect(mockedHasConsent).toHaveBeenCalledWith('marketing');
    expect(startSpy).toHaveBeenCalledTimes(1);
    expect(startSpy).toHaveBeenCalledWith(expect.objectContaining({
      merchant_id: 5760450179,
      position: 'RIGHT_BOTTOM',
    }));
  });

  it('injeta o script uma vez quando o widget ainda não está carregado', () => {
    mockedHasConsent.mockReturnValue(true);
    delete (window as { merchantwidget?: unknown }).merchantwidget;

    render(<GoogleReviewsBadge />);

    const script = document.getElementById('merchantWidgetScript') as HTMLScriptElement | null;
    expect(script).not.toBeNull();
    expect(script?.src).toContain('gstatic.com/shopping/merchant/merchantwidget.js');
    expect(startSpy).not.toHaveBeenCalled(); // só dispara no onload do script
  });
});
