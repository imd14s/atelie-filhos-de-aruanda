import React, { useState } from 'react';
import { Link } from 'react-router-dom';
import { Cookie, SlidersHorizontal, Check, X } from 'lucide-react';
import Button from './ui/Button';
import {
  acceptAll,
  rejectNonEssential,
  setConsent,
  hasStoredConsent,
  type CookieConsentPreferences,
} from '../utils/cookieConsent';

/**
 * Descreve uma categoria de cookie configurável no painel de preferências.
 */
interface CategoryOption {
  key: 'funcionais' | 'analiticos' | 'marketing';
  label: string;
  description: string;
}

/** Categorias não essenciais exibidas no painel "Gerenciar preferências". */
const CATEGORY_OPTIONS: CategoryOption[] = [
  {
    key: 'funcionais',
    label: 'Funcionais',
    description: 'Lembram preferências (ex.: itens recentes) para melhorar a experiência.',
  },
  {
    key: 'analiticos',
    label: 'Analíticos',
    description: 'Medem o uso do site (Google Analytics) para entender e melhorar a navegação.',
  },
  {
    key: 'marketing',
    label: 'Marketing',
    description: 'Personalizam ofertas e anúncios com base no seu interesse.',
  },
];

/**
 * Banner de consentimento de cookies (LGPD / Guia da ANPD).
 *
 * Exibe três ações com destaque equivalente (sem dark pattern): aceitar todos,
 * recusar não essenciais e gerenciar preferências. Só aparece quando ainda não
 * há consentimento válido salvo. Espera: nada. Retorna: o banner, ou `null` se
 * já houver consentimento.
 */
const CookieConsentBanner: React.FC = () => {
  // Visível apenas se o visitante ainda não registrou uma escolha válida.
  const [isVisible, setIsVisible] = useState<boolean>(() => !hasStoredConsent());
  // Alterna entre a visão compacta e o painel detalhado de categorias.
  const [isManaging, setIsManaging] = useState<boolean>(false);
  // Seleção do painel; necessários sempre ligados.
  const [selection, setSelection] = useState<CookieConsentPreferences>({
    necessarios: true,
    funcionais: false,
    analiticos: false,
    marketing: false,
  });

  if (!isVisible) return null;

  /**
   * Aceita todas as categorias e fecha o banner.
   */
  const handleAcceptAll = (): void => {
    acceptAll();
    setIsVisible(false);
  };

  /**
   * Recusa as categorias não essenciais e fecha o banner.
   */
  const handleRejectNonEssential = (): void => {
    rejectNonEssential();
    setIsVisible(false);
  };

  /**
   * Persiste exatamente as categorias marcadas no painel e fecha o banner.
   */
  const handleSaveSelection = (): void => {
    setConsent(selection);
    setIsVisible(false);
  };

  /**
   * Liga/desliga uma categoria não essencial no painel de preferências.
   * @param key categoria a alternar.
   */
  const toggleCategory = (key: CategoryOption['key']): void => {
    setSelection((previous) => ({ ...previous, [key]: !previous[key] }));
  };

  return (
    <div
      role="dialog"
      aria-modal="false"
      aria-label="Aviso de cookies"
      data-testid="cookie-consent-banner"
      className="fixed inset-x-0 bottom-0 z-[2100] p-3 sm:p-4"
    >
      <div className="mx-auto max-w-4xl bg-[var(--azul-profundo)] text-[var(--branco-off-white)] rounded-lg shadow-2xl border border-[var(--dourado-suave)]/30 p-5 sm:p-6">
        <div className="flex items-start gap-3 mb-4">
          <Cookie className="text-[var(--dourado-suave)] shrink-0 mt-0.5" size={22} aria-hidden="true" />
          <div>
            <h2 className="font-playfair text-base sm:text-lg mb-1">Nós usamos cookies</h2>
            <p className="font-lato text-xs sm:text-sm text-[var(--branco-off-white)]/80 leading-relaxed">
              Usamos cookies essenciais para o funcionamento do site e, com o seu consentimento,
              cookies analíticos e de marketing. Você decide o que aceitar. Saiba mais na nossa{' '}
              <Link to="/cookies" className="underline hover:text-[var(--dourado-suave)]">Política de Cookies</Link>{' '}
              e na{' '}
              <Link to="/privacidade" className="underline hover:text-[var(--dourado-suave)]">Política de Privacidade</Link>.
            </p>
          </div>
        </div>

        {isManaging && (
          <ul className="space-y-3 mb-5" data-testid="cookie-preferences-panel">
            <li className="flex items-start justify-between gap-4 border-b border-[var(--branco-off-white)]/10 pb-3">
              <div>
                <p className="font-lato text-sm font-bold">Necessários</p>
                <p className="font-lato text-[11px] text-[var(--branco-off-white)]/60">
                  Indispensáveis para navegação e segurança. Sempre ativos.
                </p>
              </div>
              <span className="font-lato text-[10px] uppercase tracking-widest text-[var(--dourado-suave)] mt-1">
                Sempre ativo
              </span>
            </li>

            {CATEGORY_OPTIONS.map((option) => (
              <li
                key={option.key}
                className="flex items-start justify-between gap-4 border-b border-[var(--branco-off-white)]/10 pb-3"
              >
                <label htmlFor={`cookie-cat-${option.key}`} className="cursor-pointer">
                  <span className="font-lato text-sm font-bold block">{option.label}</span>
                  <span className="font-lato text-[11px] text-[var(--branco-off-white)]/60">
                    {option.description}
                  </span>
                </label>
                <input
                  id={`cookie-cat-${option.key}`}
                  data-testid={`cookie-cat-${option.key}`}
                  type="checkbox"
                  checked={selection[option.key]}
                  onChange={() => toggleCategory(option.key)}
                  className="mt-1 h-4 w-4 shrink-0 accent-[var(--dourado-suave)]"
                  aria-label={`Ativar cookies ${option.label}`}
                />
              </li>
            ))}
          </ul>
        )}

        <div className="flex flex-col sm:flex-row gap-2 sm:gap-3">
          {isManaging ? (
            <Button
              variant="gold"
              onClick={handleSaveSelection}
              data-testid="cookie-save-preferences"
              className="w-full sm:w-auto py-3 px-5"
            >
              <Check size={14} aria-hidden="true" />
              Salvar preferências
            </Button>
          ) : (
            <Button
              variant="outline"
              onClick={() => setIsManaging(true)}
              data-testid="cookie-manage-preferences"
              className="w-full sm:w-auto py-3 px-5 border-[var(--branco-off-white)]/40 text-[var(--branco-off-white)] hover:bg-[var(--branco-off-white)] hover:text-[var(--azul-profundo)]"
            >
              <SlidersHorizontal size={14} aria-hidden="true" />
              Gerenciar preferências
            </Button>
          )}

          <Button
            variant="outline"
            onClick={handleRejectNonEssential}
            data-testid="cookie-reject-all"
            className="w-full sm:w-auto py-3 px-5 border-[var(--branco-off-white)]/40 text-[var(--branco-off-white)] hover:bg-[var(--branco-off-white)] hover:text-[var(--azul-profundo)]"
          >
            <X size={14} aria-hidden="true" />
            Rejeitar não essenciais
          </Button>

          <Button
            variant="gold"
            onClick={handleAcceptAll}
            data-testid="cookie-accept-all"
            className="w-full sm:w-auto py-3 px-5 sm:ml-auto"
          >
            <Check size={14} aria-hidden="true" />
            Aceitar todos
          </Button>
        </div>
      </div>
    </div>
  );
};

export default CookieConsentBanner;
