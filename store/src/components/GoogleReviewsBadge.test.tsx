import { render } from '../test-utils';
import GoogleReviewsBadge from './GoogleReviewsBadge';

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

  it('inicia o widget no canto inferior direito mesmo sem consentimento de cookies', () => {
    render(<GoogleReviewsBadge />);

    expect(startSpy).toHaveBeenCalledTimes(1);
    expect(startSpy).toHaveBeenCalledWith(expect.objectContaining({
      merchant_id: 5760450179,
      position: 'RIGHT_BOTTOM',
    }));
  });

  it('não inicia o widget duas vezes quando já foi iniciado', () => {
    render(<GoogleReviewsBadge />);
    render(<GoogleReviewsBadge />);

    expect(startSpy).toHaveBeenCalledTimes(1);
  });

  it('injeta o script uma vez quando o widget ainda não está carregado', () => {
    delete (window as { merchantwidget?: unknown }).merchantwidget;

    render(<GoogleReviewsBadge />);

    const script = document.getElementById('merchantWidgetScript') as HTMLScriptElement | null;
    expect(script).not.toBeNull();
    expect(script?.src).toContain('gstatic.com/shopping/merchant/merchantwidget.js');
    expect(startSpy).not.toHaveBeenCalled(); // só dispara no onload do script
  });

  it('reutiliza o script já presente no DOM em vez de injetar outro', () => {
    delete (window as { merchantwidget?: unknown }).merchantwidget;
    const existingScript = document.createElement('script');
    existingScript.id = 'merchantWidgetScript';
    document.body.appendChild(existingScript);

    render(<GoogleReviewsBadge />);

    expect(document.querySelectorAll('#merchantWidgetScript')).toHaveLength(1);
  });
});
