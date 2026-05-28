import { buildWhatsAppOrderUrl, sanitizePhoneNumber } from '../whatsappUtils';

/**
 * DDT matrix for buildWhatsAppOrderUrl and sanitizePhoneNumber.
 * Tests written BEFORE implementation (TDD) — they MUST FAIL until logic is implemented.
 */
interface WhatsAppScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: {
    phone: string;
    productName: string;
    productUrl: string;
  };
  expectedResult: 'success' | 'error';
  expectedContains?: string[];
  expectedNotContains?: string[];
}

const matrix: readonly WhatsAppScenario[] = [
  {
    scenarioId: 'T01',
    description: 'Happy path — valid phone, name and URL',
    securityLevel: 'LOW',
    input: {
      phone: '5511963212172',
      productName: 'Vestido Floral',
      productUrl: 'https://atelie.com.br/produto/vestido-floral',
    },
    expectedResult: 'success',
    expectedContains: ['https://wa.me/5511963212172', 'Vestido%20Floral', 'atelie.com.br'],
  },
  {
    scenarioId: 'T02',
    description: 'Product name with accents and special chars',
    securityLevel: 'LOW',
    input: {
      phone: '5511963212172',
      productName: 'Saia Rancho da Serra — Edição Especial',
      productUrl: 'https://atelie.com.br/produto/123',
    },
    expectedResult: 'success',
    expectedContains: ['https://wa.me/5511963212172', 'Saia%20Rancho'],
  },
  {
    scenarioId: 'BV01',
    description: 'URL with query parameters',
    securityLevel: 'LOW',
    input: {
      phone: '5511963212172',
      productName: 'Colar Pérola',
      productUrl: 'https://atelie.com.br/produto/colar?variant=v2&cor=azul',
    },
    expectedResult: 'success',
    expectedContains: ['variant%3Dv2', 'cor%3Dazul'],
  },
  {
    scenarioId: 'BV02',
    description: 'Empty product name — still builds URL with empty name',
    securityLevel: 'MEDIUM',
    input: {
      phone: '5511963212172',
      productName: '',
      productUrl: 'https://atelie.com.br/produto/123',
    },
    expectedResult: 'success',
    expectedContains: ['https://wa.me/5511963212172'],
  },
  {
    scenarioId: 'SEC01',
    description: 'XSS attempt in product name — must be URL-encoded, not interpreted',
    securityLevel: 'CRITICAL',
    input: {
      phone: '5511963212172',
      productName: '<script>alert("xss")</script>',
      productUrl: 'https://atelie.com.br/produto/123',
    },
    expectedResult: 'success',
    expectedNotContains: ['<script>', '</script>'],
    expectedContains: ['%3Cscript%3E', '%3C%2Fscript%3E'],
  },
  {
    scenarioId: 'SEC02',
    description: 'SQL injection in product name — must be URL-encoded',
    securityLevel: 'CRITICAL',
    input: {
      phone: '5511963212172',
      productName: "'; DROP TABLE products;--",
      productUrl: 'https://atelie.com.br/produto/123',
    },
    expectedResult: 'success',
    expectedNotContains: ["DROP TABLE"],
  },
  {
    scenarioId: 'BV03',
    description: 'Phone with formatting masks — should strip non-digits',
    securityLevel: 'MEDIUM',
    input: {
      phone: '+55 (11) 9 6321-2172',
      productName: 'Brinco Dourado',
      productUrl: 'https://atelie.com.br/produto/brinco',
    },
    expectedResult: 'success',
    expectedContains: ['https://wa.me/5511963212172'],
  },
  {
    scenarioId: 'BV04',
    description: 'Very long product name (500 chars) — URL still valid',
    securityLevel: 'LOW',
    input: {
      phone: '5511963212172',
      productName: 'A'.repeat(500),
      productUrl: 'https://atelie.com.br/produto/123',
    },
    expectedResult: 'success',
    expectedContains: ['https://wa.me/5511963212172'],
  },
];

describe('whatsappUtils', () => {
  describe('buildWhatsAppOrderUrl', () => {
    for (const scenario of matrix) {
      test(`${scenario.scenarioId}: ${scenario.description}`, () => {
        const result = buildWhatsAppOrderUrl(
          scenario.input.phone,
          scenario.input.productName,
          scenario.input.productUrl
        );

        if (scenario.expectedResult === 'success') {
          expect(result).toMatch(/^https:\/\/wa\.me\/\d+\?text=/);
        }

        if (scenario.expectedContains) {
          for (const fragment of scenario.expectedContains) {
            expect(result).toContain(fragment);
          }
        }

        if (scenario.expectedNotContains) {
          for (const fragment of scenario.expectedNotContains) {
            expect(result).not.toContain(fragment);
          }
        }
      });
    }
  });

  describe('sanitizePhoneNumber', () => {
    test('S01: strips formatting and keeps only digits', () => {
      expect(sanitizePhoneNumber('+55 (11) 9 6321-2172')).toBe('5511963212172');
    });

    test('S02: already clean phone returns same value', () => {
      expect(sanitizePhoneNumber('5511963212172')).toBe('5511963212172');
    });

    test('S03: phone with spaces and dots', () => {
      expect(sanitizePhoneNumber('55.11.9.6321.2172')).toBe('5511963212172');
    });

    test('S04: empty string returns empty', () => {
      expect(sanitizePhoneNumber('')).toBe('');
    });

    test('SEC01: phone with non-digit chars stripped', () => {
      expect(sanitizePhoneNumber('55abc11xyz96321 2172')).toBe('5511963212172');
    });
  });
});
