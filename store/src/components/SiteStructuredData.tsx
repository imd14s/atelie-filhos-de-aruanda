import React from 'react';
import { Helmet } from 'react-helmet-async';
import { useCompany } from '../context/CompanyContext';
import { companySocialLinks } from '../services/companyService';

/**
 * Injeta os dados estruturados globais do site (JSON-LD): `Organization` e
 * `WebSite` (com SearchAction para a sitelinks searchbox do Google).
 * Deve ser renderizado uma única vez no layout raiz: é o único `Organization`
 * do site (as páginas referenciam `#organization`). Nome, site, logo e redes vêm
 * dos dados da empresa.
 *
 * Espera: nada. Retorna: um <Helmet> com o script application/ld+json.
 */
const SiteStructuredData: React.FC = () => {
  const company = useCompany();
  const siteUrl = company.siteUrl;
  const structuredData = {
    '@context': 'https://schema.org',
    '@graph': [
      {
        '@type': 'Organization',
        '@id': `${siteUrl}/#organization`,
        name: company.name,
        legalName: company.legalName,
        url: siteUrl,
        logo: company.logoUrl,
        email: company.contactEmail,
        sameAs: companySocialLinks(company).map((link) => link.url),
      },
      {
        '@type': 'WebSite',
        '@id': `${siteUrl}/#website`,
        name: company.name,
        url: siteUrl,
        publisher: { '@id': `${siteUrl}/#organization` },
        potentialAction: {
          '@type': 'SearchAction',
          target: `${siteUrl}/buscar?q={search_term_string}`,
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
