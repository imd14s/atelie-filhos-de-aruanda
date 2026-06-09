import React from 'react';
import { Helmet } from 'react-helmet-async';

/** Domínio canônico do site (decisão de SEO). */
const SITE_URL = 'https://mundodearuanda.com.br';

/**
 * Injeta os dados estruturados globais do site (JSON-LD): `Organization` e
 * `WebSite` (com SearchAction para a sitelinks searchbox do Google).
 * Deve ser renderizado uma única vez no layout raiz.
 *
 * Espera: nada. Retorna: um <Helmet> com o script application/ld+json.
 */
const SiteStructuredData: React.FC = () => {
  const structuredData = {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'Organization',
        name: 'Ateliê Filhos de Aruanda',
        url: SITE_URL,
        logo: `${SITE_URL}/logo.png`,
        sameAs: [
          'https://www.instagram.com/atelie_filhosdearuanda/',
          'https://www.tiktok.com/@atelie_filhos_de_aruanda',
          'https://www.youtube.com/@MundodeAruanda',
        ],
      },
      {
        '@type': 'WebSite',
        name: 'Ateliê Filhos de Aruanda',
        url: SITE_URL,
        potentialAction: {
          '@type': 'SearchAction',
          target: `${SITE_URL}/buscar?q={search_term_string}`,
          'query-input': 'required name=search_term_string',
        },
      },
    ],
  };

  return (
    <Helmet>
      <script type="application/ld+json">{JSON.stringify(structuredData)}</script>
    </Helmet>
  );
};

export default SiteStructuredData;
