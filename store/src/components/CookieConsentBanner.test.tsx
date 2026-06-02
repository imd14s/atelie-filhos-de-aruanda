import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import { MemoryRouter } from 'react-router-dom';
import CookieConsentBanner from './CookieConsentBanner';
import * as cookieConsent from '../utils/cookieConsent';

jest.mock('../utils/cookieConsent', () => ({
  acceptAll: jest.fn(),
  rejectNonEssential: jest.fn(),
  setConsent: jest.fn(),
  hasStoredConsent: jest.fn(),
}));

const mocked = cookieConsent as jest.Mocked<typeof cookieConsent>;

/** Renderiza o banner dentro de um Router (necessário para os <Link>). */
function renderBanner() {
  return render(
    <MemoryRouter>
      <CookieConsentBanner />
    </MemoryRouter>,
  );
}

describe('CookieConsentBanner', () => {
  beforeEach(() => {
    jest.clearAllMocks();
    mocked.hasStoredConsent.mockReturnValue(false);
  });

  it('exibe as três ações com destaque equivalente quando não há consentimento', () => {
    renderBanner();
    expect(screen.getByTestId('cookie-consent-banner')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-accept-all')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-reject-all')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-manage-preferences')).toBeInTheDocument();
  });

  it('não renderiza quando já existe consentimento salvo', () => {
    mocked.hasStoredConsent.mockReturnValue(true);
    renderBanner();
    expect(screen.queryByTestId('cookie-consent-banner')).not.toBeInTheDocument();
  });

  it('"Aceitar todos" chama acceptAll e fecha o banner', () => {
    renderBanner();
    fireEvent.click(screen.getByTestId('cookie-accept-all'));
    expect(mocked.acceptAll).toHaveBeenCalledTimes(1);
    expect(screen.queryByTestId('cookie-consent-banner')).not.toBeInTheDocument();
  });

  it('"Rejeitar não essenciais" chama rejectNonEssential e fecha o banner', () => {
    renderBanner();
    fireEvent.click(screen.getByTestId('cookie-reject-all'));
    expect(mocked.rejectNonEssential).toHaveBeenCalledTimes(1);
    expect(screen.queryByTestId('cookie-consent-banner')).not.toBeInTheDocument();
  });

  it('"Gerenciar preferências" abre o painel de categorias', () => {
    renderBanner();
    expect(screen.queryByTestId('cookie-preferences-panel')).not.toBeInTheDocument();
    fireEvent.click(screen.getByTestId('cookie-manage-preferences'));
    expect(screen.getByTestId('cookie-preferences-panel')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-cat-analiticos')).toBeInTheDocument();
    expect(screen.getByTestId('cookie-cat-marketing')).toBeInTheDocument();
  });

  it('salva exatamente as categorias marcadas no painel', () => {
    renderBanner();
    fireEvent.click(screen.getByTestId('cookie-manage-preferences'));
    fireEvent.click(screen.getByTestId('cookie-cat-analiticos'));
    fireEvent.click(screen.getByTestId('cookie-save-preferences'));
    expect(mocked.setConsent).toHaveBeenCalledWith(
      expect.objectContaining({ necessarios: true, analiticos: true, marketing: false, funcionais: false }),
    );
  });
});
