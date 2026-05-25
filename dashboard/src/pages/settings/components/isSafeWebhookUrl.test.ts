import { isSafeWebhookUrl } from './isSafeWebhookUrl';

interface WebhookUrlScenario {
  scenarioId: string;
  description: string;
  securityLevel: 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
  input: string;
  expectedSafe: boolean;
  expectedReasonContains: string;
}

const webhookUrlMatrix: ReadonlyArray<WebhookUrlScenario> = [
  {
    scenarioId: 'T01',
    description: 'URL HTTPS pública válida',
    securityLevel: 'LOW',
    input: 'https://api.minhaloja.com/api/webhooks/mercadopago',
    expectedSafe: true,
    expectedReasonContains: '',
  },
  {
    scenarioId: 'SEC01',
    description: 'URL http: (não HTTPS)',
    securityLevel: 'HIGH',
    input: 'http://api.minhaloja.com/api/webhooks/mercadopago',
    expectedSafe: false,
    expectedReasonContains: 'HTTPS',
  },
  {
    scenarioId: 'SEC02',
    description: 'javascript: URI',
    securityLevel: 'CRITICAL',
    input: 'javascript:alert(1)',
    expectedSafe: false,
    expectedReasonContains: 'HTTPS',
  },
  {
    scenarioId: 'SEC03',
    description: 'file:// URI',
    securityLevel: 'CRITICAL',
    input: 'file:///etc/passwd',
    expectedSafe: false,
    expectedReasonContains: 'HTTPS',
  },
  {
    scenarioId: 'SEC04',
    description: 'IP RFC1918 (192.168.x.x)',
    securityLevel: 'HIGH',
    input: 'https://192.168.1.1/api/webhooks/mercadopago',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'SEC05',
    description: 'IP link-local AWS metadata (169.254.169.254)',
    securityLevel: 'CRITICAL',
    input: 'https://169.254.169.254/latest/meta-data/',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'SEC06',
    description: 'localhost',
    securityLevel: 'HIGH',
    input: 'https://localhost/api/webhooks/mercadopago',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'SEC07',
    description: 'IP 10.x.x.x (RFC1918)',
    securityLevel: 'HIGH',
    input: 'https://10.0.0.1/webhook',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'SEC08',
    description: 'IP 172.16.x.x (RFC1918)',
    securityLevel: 'HIGH',
    input: 'https://172.16.0.1/webhook',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'SEC09',
    description: 'IP 127.0.0.1 (loopback)',
    securityLevel: 'HIGH',
    input: 'https://127.0.0.1/webhook',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'SEC10',
    description: 'IP 0.0.0.0',
    securityLevel: 'HIGH',
    input: 'https://0.0.0.0/webhook',
    expectedSafe: false,
    expectedReasonContains: 'Host',
  },
  {
    scenarioId: 'BV01',
    description: 'string vazia',
    securityLevel: 'MEDIUM',
    input: '',
    expectedSafe: false,
    expectedReasonContains: 'vazia',
  },
  {
    scenarioId: 'BV02',
    description: 'URL malformada',
    securityLevel: 'MEDIUM',
    input: 'htt p://x',
    expectedSafe: false,
    expectedReasonContains: 'malformada',
  },
  {
    scenarioId: 'BV03',
    description: 'data: URI',
    securityLevel: 'CRITICAL',
    input: 'data:text/html,<script>alert(1)</script>',
    expectedSafe: false,
    expectedReasonContains: 'HTTPS',
  },
];

describe('isSafeWebhookUrl - DDT', () => {
  test.each(webhookUrlMatrix.map(scenario => [scenario.scenarioId, scenario] as const))(
    '%s: %s',
    (scenarioId, scenario) => {
      const result = isSafeWebhookUrl(scenario.input);

      expect(result.safe).toBe(scenario.expectedSafe);

      if (!scenario.expectedSafe && scenario.expectedReasonContains) {
        expect(result.reason).toContain(scenario.expectedReasonContains);
      }

      if (scenario.expectedSafe) {
        expect(result.reason).toBe('');
      }
    },
  );
});
