/**
 * Dados públicos da empresa para as funções do servidor (sitemap, robots, llms.txt).
 * Lidos do backend (Configurações › Empresa). O padrão abaixo só vale se o
 * backend estiver fora do ar e espelha `src/config/company.ts` (as funções do
 * servidor não importam código da loja).
 */
export interface ServerCompany {
  name: string;
  siteUrl: string;
  instagramUrl: string | null;
  youtubeUrl: string | null;
}

const FALLBACK_COMPANY: ServerCompany = {
  name: 'Ateliê Filhos de Aruanda',
  siteUrl: 'https://mundodearuanda.com.br',
  instagramUrl: 'https://www.instagram.com/atelie_filhosdearuanda/',
  youtubeUrl: 'https://www.youtube.com/@MundodeAruanda',
};

type CompanyResponse = Partial<Record<keyof ServerCompany, string | null>>;

/**
 * Valor preenchido ou o padrão.
 *
 * @param value valor da API
 * @param fallback padrão
 * @returns valor resultante
 */
function filledOr(value: string | null | undefined, fallback: string | null): string | null {
  return value && value.trim() ? value.trim() : fallback;
}

/**
 * Busca os dados públicos da empresa no backend.
 *
 * @param apiUrl endereço do backend
 * @returns dados da empresa (padrão em caso de falha)
 */
export async function fetchCompany(apiUrl: string): Promise<ServerCompany> {
  try {
    const response = await fetch(`${apiUrl}/api/config/public/company`);
    if (!response.ok) {
      return FALLBACK_COMPANY;
    }
    const data = (await response.json()) as CompanyResponse;
    return {
      name: filledOr(data.name, FALLBACK_COMPANY.name) ?? FALLBACK_COMPANY.name,
      siteUrl: (filledOr(data.siteUrl, FALLBACK_COMPANY.siteUrl) ?? FALLBACK_COMPANY.siteUrl).replace(/\/+$/, ''),
      instagramUrl: filledOr(data.instagramUrl, FALLBACK_COMPANY.instagramUrl),
      youtubeUrl: filledOr(data.youtubeUrl, FALLBACK_COMPANY.youtubeUrl),
    };
  } catch {
    return FALLBACK_COMPANY;
  }
}

/** Endereço do backend usado pelas funções do servidor. */
export const SERVER_API_URL = process.env.VITE_API_URL || 'http://localhost:8000';
