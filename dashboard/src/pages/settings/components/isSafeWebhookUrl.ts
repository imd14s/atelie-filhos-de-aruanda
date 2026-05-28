type SecurityLevel = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

interface WebhookUrlValidationResult {
  safe: boolean;
  reason: string;
  securityLevel: SecurityLevel | null;
}

const IP_LITERAL_REGEX = /^\d+\.\d+\.\d+\.\d+$/;

const BLOCKED_HOSTS = [
  'localhost',
  'localhost.localdomain',
  '[::1]',
];

const PRIVATE_IP_RANGES: ReadonlyArray<{ prefix: string; pattern: RegExp }> = [
  { prefix: '10.', pattern: /^10\./ },
  { prefix: '172.16-31.', pattern: /^172\.(1[6-9]|2\d|3[01])\./ },
  { prefix: '192.168.', pattern: /^192\.168\./ },
  { prefix: '127.', pattern: /^127\./ },
  { prefix: '169.254.', pattern: /^169\.254\./ },
  { prefix: '0.0.0.0', pattern: /^0\.0\.0\.0$/ },
];

function isPrivateOrBlockedHost(host: string): boolean {
  const lowerHost = host.toLowerCase();

  if (BLOCKED_HOSTS.includes(lowerHost)) {
    return true;
  }

  if (IP_LITERAL_REGEX.test(host)) {
    for (const range of PRIVATE_IP_RANGES) {
      if (range.pattern.test(host)) {
        return true;
      }
    }
  }

  return false;
}

export function isSafeWebhookUrl(url: string): WebhookUrlValidationResult {
  if (!url || url.trim() === '') {
    return { safe: false, reason: 'URL não pode estar vazia.', securityLevel: 'MEDIUM' };
  }

  let parsed: URL;
  try {
    parsed = new URL(url);
  } catch {
    return { safe: false, reason: 'URL malformada.', securityLevel: 'MEDIUM' };
  }

  if (parsed.protocol !== 'https:') {
    return { safe: false, reason: 'URL deve usar HTTPS.', securityLevel: 'HIGH' };
  }

  if (isPrivateOrBlockedHost(parsed.hostname)) {
    return { safe: false, reason: 'Host não permitido (IP privado, localhost ou reservado).', securityLevel: 'HIGH' };
  }

  return { safe: true, reason: '', securityLevel: null };
}

export type { WebhookUrlValidationResult, SecurityLevel };
