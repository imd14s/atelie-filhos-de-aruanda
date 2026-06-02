/**
 * Gerenciamento de consentimento de cookies (LGPD / Guia de Cookies da ANPD).
 *
 * Persiste a escolha do visitante em um cookie próprio (first-party), SEM dados
 * pessoais, e integra com o Google Consent Mode (`gtag('consent', 'update', ...)`).
 * O Analytics/Marketing só passa a armazenar dados após consentimento explícito.
 */

/** Categorias de cookies. `necessarios` é sempre verdadeiro e não exige consentimento. */
export type CookieCategory = 'necessarios' | 'funcionais' | 'analiticos' | 'marketing';

/** Preferências do titular por categoria. `necessarios` é fixo em `true`. */
export interface CookieConsentPreferences {
  necessarios: true;
  funcionais: boolean;
  analiticos: boolean;
  marketing: boolean;
}

/** Estrutura persistida no cookie (sem PII): versão da política, escolha e timestamp. */
export interface StoredConsent {
  version: number;
  preferences: CookieConsentPreferences;
  timestamp: number;
}

/** Nome do cookie próprio que guarda a escolha (sem PII). */
export const CONSENT_COOKIE_NAME = 'afa_cookie_consent';

/**
 * Versão da política de cookies. Incrementar quando a Política de Cookies mudar
 * força o banner a reaparecer e re-solicitar consentimento.
 */
export const CONSENT_POLICY_VERSION = 1;

/** Validade do consentimento: 12 meses (Guia de Cookies da ANPD). */
const CONSENT_MAX_AGE_DAYS = 365;
const CONSENT_MAX_AGE_MS = CONSENT_MAX_AGE_DAYS * 24 * 60 * 60 * 1000;

/** Evento disparado no `window` quando o consentimento muda, para reagir em runtime. */
export const CONSENT_CHANGED_EVENT = 'cookie-consent-changed';

/** Preferências usadas quando o usuário recusa cookies não essenciais. */
const REJECTED_PREFERENCES: CookieConsentPreferences = {
  necessarios: true,
  funcionais: false,
  analiticos: false,
  marketing: false,
};

/** Preferências usadas quando o usuário aceita todas as categorias. */
const ACCEPTED_PREFERENCES: CookieConsentPreferences = {
  necessarios: true,
  funcionais: true,
  analiticos: true,
  marketing: true,
};

/** Assinatura mínima do `gtag` necessária para o Consent Mode. */
type GtagFunc = (...args: unknown[]) => void;

/**
 * Acessa `window.gtag` de forma tipada (mesmo idiom usado em `main.tsx`).
 * @returns a função `gtag` se já existir no `window`, senão `undefined`.
 */
function getGtag(): GtagFunc | undefined {
  if (typeof window === 'undefined') return undefined;
  return (window as unknown as { gtag?: GtagFunc }).gtag;
}

/**
 * Lê e desserializa o cookie de consentimento bruto, sem validar versão/expiração.
 * @returns o consentimento armazenado, ou `null` se ausente/ilegível.
 */
function readRawConsent(): StoredConsent | null {
  if (typeof document === 'undefined') return null;
  const match = document.cookie
    .split('; ')
    .find((cookieRow) => cookieRow.startsWith(`${CONSENT_COOKIE_NAME}=`));
  if (!match) return null;
  try {
    const rawValue = decodeURIComponent(match.substring(CONSENT_COOKIE_NAME.length + 1));
    const parsed = JSON.parse(rawValue) as StoredConsent;
    if (!parsed || typeof parsed !== 'object' || !parsed.preferences) return null;
    return parsed;
  } catch {
    return null;
  }
}

/**
 * Retorna o consentimento válido para a versão atual da política e ainda dentro
 * da validade de 12 meses.
 * @returns o consentimento válido, ou `null` (caso em que o banner deve aparecer).
 */
export function getConsent(): StoredConsent | null {
  const stored = readRawConsent();
  if (!stored) return null;
  if (stored.version !== CONSENT_POLICY_VERSION) return null;
  if (Date.now() - stored.timestamp > CONSENT_MAX_AGE_MS) return null;
  return stored;
}

/**
 * Indica se o visitante já registrou uma escolha válida (para decidir exibir o banner).
 * @returns `true` se há consentimento válido salvo; `false` caso contrário.
 */
export function hasStoredConsent(): boolean {
  return getConsent() !== null;
}

/**
 * Verifica se uma categoria específica está consentida.
 * @param category categoria de cookie a consultar.
 * @returns `true` se consentida (necessários sempre `true`); `false` caso contrário.
 */
export function hasConsent(category: CookieCategory): boolean {
  if (category === 'necessarios') return true;
  const stored = getConsent();
  if (!stored) return false;
  return stored.preferences[category] === true;
}

/**
 * Aplica as preferências ao Google Consent Mode via `gtag('consent','update',...)`.
 * Não faz nada se o `gtag` ainda não estiver disponível (o default `denied` do
 * `index.html` permanece valendo).
 * @param preferences preferências escolhidas pelo titular.
 */
function applyConsentMode(preferences: CookieConsentPreferences): void {
  const gtag = getGtag();
  if (!gtag) return;
  gtag('consent', 'update', {
    analytics_storage: preferences.analiticos ? 'granted' : 'denied',
    ad_storage: preferences.marketing ? 'granted' : 'denied',
    ad_user_data: preferences.marketing ? 'granted' : 'denied',
    ad_personalization: preferences.marketing ? 'granted' : 'denied',
  });
}

/**
 * Persiste as preferências no cookie próprio (12 meses), aplica o Consent Mode e
 * dispara o evento de mudança para que o app reaja (ex.: carregar o Analytics).
 * @param preferences preferências escolhidas pelo titular.
 */
export function setConsent(preferences: CookieConsentPreferences): void {
  const stored: StoredConsent = {
    version: CONSENT_POLICY_VERSION,
    preferences,
    timestamp: Date.now(),
  };

  const serialized = encodeURIComponent(JSON.stringify(stored));
  const maxAgeSeconds = Math.floor(CONSENT_MAX_AGE_MS / 1000);
  document.cookie = `${CONSENT_COOKIE_NAME}=${serialized}; path=/; max-age=${maxAgeSeconds}; SameSite=Lax`;

  applyConsentMode(preferences);

  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent<CookieConsentPreferences>(CONSENT_CHANGED_EVENT, {
      detail: preferences,
    }));
  }
}

/**
 * Aceita todas as categorias de cookies.
 * @returns void (persiste via {@link setConsent}).
 */
export function acceptAll(): void {
  setConsent({ ...ACCEPTED_PREFERENCES });
}

/**
 * Recusa todas as categorias não essenciais (mantém apenas `necessarios`).
 * @returns void (persiste via {@link setConsent}).
 */
export function rejectNonEssential(): void {
  setConsent({ ...REJECTED_PREFERENCES });
}

/**
 * Remove o cookie de consentimento (força o banner a reaparecer). Útil em testes
 * e na ação "redefinir preferências".
 */
export function clearConsent(): void {
  if (typeof document === 'undefined') return;
  document.cookie = `${CONSENT_COOKIE_NAME}=; path=/; max-age=0; SameSite=Lax`;
}

/**
 * Reaplica ao Consent Mode a escolha já salva (chamar no boot, após o consentimento
 * de visitas anteriores), para que o estado do `gtag` reflita o cookie persistido.
 */
export function syncConsentModeFromStorage(): void {
  const stored = getConsent();
  if (stored) applyConsentMode(stored.preferences);
}
