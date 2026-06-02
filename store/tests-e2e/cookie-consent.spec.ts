import { test, expect, Page } from '@playwright/test';

/**
 * @file cookie-consent.spec.ts
 * @description E2E do consentimento de cookies (LGPD / Guia da ANPD).
 * Invariante de segurança: nenhum cookie de analytics (`_ga`/`_gid`) pode existir
 * antes do opt-in (Google Consent Mode iniciado como `denied`).
 *
 * Metodologia DDT — cenários tipados com securityLevel.
 */

interface ConsentScenario {
  id: string;
  description: string;
  action: 'none' | 'reject' | 'accept';
  expectAnalyticsCookie: boolean;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
}

const SCENARIOS: ConsentScenario[] = [
  {
    id: 'CC-01',
    description: 'Primeira visita sem interação: NENHUM cookie de analytics',
    action: 'none',
    expectAnalyticsCookie: false,
    securityLevel: 'HIGH',
  },
  {
    id: 'CC-02',
    description: 'Rejeitar não essenciais: continua sem cookie de analytics',
    action: 'reject',
    expectAnalyticsCookie: false,
    securityLevel: 'HIGH',
  },
  {
    id: 'CC-03',
    description: 'Aceitar todos: cookie de analytics passa a existir',
    action: 'accept',
    expectAnalyticsCookie: true,
    securityLevel: 'MEDIUM',
  },
];

/** Retorna true se houver algum cookie de Google Analytics (`_ga`/`_gid`). */
async function hasAnalyticsCookie(page: Page): Promise<boolean> {
  const cookies = await page.context().cookies();
  return cookies.some((cookie) => cookie.name === '_ga' || cookie.name.startsWith('_ga_') || cookie.name === '_gid');
}

test.describe('Consentimento de cookies (LGPD)', () => {
  test.beforeEach(async ({ context }) => {
    await context.clearCookies();
  });

  for (const scenario of SCENARIOS) {
    test(`[${scenario.id}][${scenario.securityLevel}] ${scenario.description}`, async ({ page }) => {
      await page.goto('/');

      const banner = page.getByTestId('cookie-consent-banner');
      await expect(banner).toBeVisible();

      if (scenario.action === 'reject') {
        await page.getByTestId('cookie-reject-all').click();
      } else if (scenario.action === 'accept') {
        await page.getByTestId('cookie-accept-all').click();
      }

      if (scenario.action !== 'none') {
        await expect(banner).toBeHidden();
      }

      // Dá tempo para o gtag eventualmente gravar cookies após a decisão.
      await page.waitForTimeout(1500);

      expect(await hasAnalyticsCookie(page)).toBe(scenario.expectAnalyticsCookie);
    });
  }

  test('[CC-04][LOW] Consentimento persiste: banner não reaparece após reload', async ({ page }) => {
    await page.goto('/');
    await page.getByTestId('cookie-accept-all').click();
    await expect(page.getByTestId('cookie-consent-banner')).toBeHidden();

    await page.reload();
    await expect(page.getByTestId('cookie-consent-banner')).toBeHidden();
  });

  test('[CC-05][HIGH] Dente: sem decisão, o cookie de consentimento próprio não é gravado', async ({ page }) => {
    await page.goto('/');
    await expect(page.getByTestId('cookie-consent-banner')).toBeVisible();
    const cookies = await page.context().cookies();
    expect(cookies.some((cookie) => cookie.name === 'afa_cookie_consent')).toBe(false);
  });
});
