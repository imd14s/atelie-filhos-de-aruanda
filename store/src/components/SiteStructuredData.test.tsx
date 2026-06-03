import { render, waitFor } from '@testing-library/react';
import { HelmetProvider } from 'react-helmet-async';
import SiteStructuredData from './SiteStructuredData';

/**
 * Lê o JSON-LD injetado no <head> pelo Helmet e retorna o objeto parseado.
 * O Helmet aplica os efeitos de forma assíncrona; por isso lemos após o render.
 */
function readStructuredData(): Record<string, unknown> | null {
  const script = document.head.querySelector('script[type="application/ld+json"]');
  return script?.textContent ? JSON.parse(script.textContent) : null;
}

describe('SiteStructuredData', () => {
  it('injeta Organization e WebSite com o domínio canônico', async () => {
    render(
      <HelmetProvider>
        <SiteStructuredData />
      </HelmetProvider>,
    );

    await waitFor(() => expect(readStructuredData()).not.toBeNull());
    const data = readStructuredData();
    const graph = (data?.['@graph'] as Array<Record<string, unknown>>) ?? [];
    const types = graph.map((node) => node['@type']);
    expect(types).toContain('Organization');
    expect(types).toContain('WebSite');

    const website = graph.find((node) => node['@type'] === 'WebSite');
    expect(website?.url).toBe('https://mundodearuanda.com.br');
    const organization = graph.find((node) => node['@type'] === 'Organization');
    expect(organization?.url).toBe('https://mundodearuanda.com.br');
  });
});
