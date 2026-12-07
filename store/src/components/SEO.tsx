import React from 'react';
import { Helmet } from 'react-helmet-async';
import { useCompany } from '../context/CompanyContext';

// Rotas duplicadas (aliases) que exibem o mesmo conteúdo de uma URL canônica.
// Mapeia o caminho acessado para o caminho canônico primário, evitando que o
// Google trate URLs equivalentes como "cópias sem página canônica selecionada".
const CANONICAL_ALIASES: Array<[RegExp, (match: RegExpMatchArray) => string]> = [
    [/^\/produtos\/(.+)$/, (match) => `/produto/${match[1]}`],
    [/^\/produtos$/, () => '/loja-de-artigos-religiosos'],
    [/^\/store$/, () => '/loja-de-artigos-religiosos'],
];

/**
 * Normaliza um pathname removendo barra final (exceto na raiz) e aplicando o
 * mapeamento de aliases para a URL canônica primária.
 *
 * @param pathname - caminho da URL (sem query string nem hash)
 * @returns caminho canônico normalizado
 */
const normalizePathname = (pathname: string): string => {
    let path = pathname || '/';
    for (const [pattern, replacement] of CANONICAL_ALIASES) {
        const match = path.match(pattern);
        if (match) {
            path = replacement(match);
            break;
        }
    }
    if (path.length > 1 && path.endsWith('/')) {
        path = path.slice(0, -1);
    }
    return path || '/';
};

/**
 * Constrói a URL canônica a partir de um valor arbitrário (URL absoluta, caminho
 * relativo ou undefined). Sempre remove query string e hash, garantindo uma
 * canônica estável e independente de parâmetros de campanha (utm, ref, etc.).
 *
 * @param value - URL/caminho informado pela página (opcional)
 * @param baseUrl - site da loja (dados da empresa), sem barra final
 * @returns URL canônica absoluta
 */
const toCanonicalUrl = (value: string | undefined, baseUrl: string): string => {
    if (!value) {
        if (typeof window !== 'undefined') {
            return baseUrl + normalizePathname(window.location.pathname);
        }
        return baseUrl;
    }
    try {
        const parsed = new URL(value, baseUrl);
        return baseUrl + normalizePathname(parsed.pathname || '/');
    } catch {
        const path = value.startsWith('/') ? value : `/${value}`;
        return baseUrl + normalizePathname(path);
    }
};

interface SEOProps {
    title?: string;
    description?: string;
    image?: string;
    url?: string;
    type?: string;
    /** JSON-LD string para Search Engines */
    schemaString?: string;
    /** Se true, adiciona meta robots noindex */
    noIndex?: boolean;
}

/**
 * Componente SEO para gerenciar metadados da página de forma centralizada.
 */
const SEO: React.FC<SEOProps> = ({
    title,
    description,
    image = "/og-image.jpg",
    url,
    type = "website",
    schemaString,
    noIndex = false
}) => {
    const company = useCompany();
    const siteName = company.name;
    const fullTitle = title ? `${title} | ${siteName}` : siteName;
    const currentUrl = toCanonicalUrl(url, company.siteUrl);
    const finalDescription = description
        ?? `Descubra a magia do ${siteName}. Velas, Guias, Ervas e artigos artesanais feitos com axé e devoção.`;

    return (
        <Helmet>
            {/* Títulos e Meta Tags Básicas */}
            <title>{fullTitle}</title>
            <meta name="description" content={finalDescription} />
            <link rel="canonical" href={currentUrl} />

            {/* Open Graph / Facebook */}
            <meta property="og:type" content={type} />
            <meta property="og:title" content={fullTitle} />
            <meta property="og:description" content={finalDescription} />
            <meta property="og:image" content={image} />
            <meta property="og:url" content={currentUrl} />

            {/* Twitter */}
            <meta name="twitter:card" content="summary_large_image" />
            <meta name="twitter:title" content={fullTitle} />
            <meta name="twitter:description" content={finalDescription} />
            <meta name="twitter:image" content={image} />

            {/* Acessibilidade e Social */}
            {noIndex ? (
                <meta name="robots" content="noindex, nofollow" />
            ) : (
                <meta name="robots" content="index, follow" />
            )}

            {/* Dados Estruturados (JSON-LD) */}
            {schemaString && (
                <script type="application/ld+json">
                    {schemaString}
                </script>
            )}
        </Helmet>
    );
};

export default SEO;