import React from 'react';
import { Link } from 'react-router-dom';
import { Cookie } from 'lucide-react';
import SEO from '../components/SEO';
import { clearConsent } from '../utils/cookieConsent';

/**
 * Descreve uma categoria de cookie exibida na tabela informativa da política.
 */
interface CookieCategoryInfo {
  name: string;
  consentRequired: string;
  purpose: string;
  duration: string;
}

/** Categorias de cookies usadas pelo site e suas finalidades. */
const COOKIE_CATEGORIES: CookieCategoryInfo[] = [
  {
    name: 'Estritamente necessários',
    consentRequired: 'Não exige consentimento',
    purpose: 'Funcionamento básico, sessão, segurança e carrinho de compras.',
    duration: 'Sessão / até 12 meses',
  },
  {
    name: 'Funcionais',
    consentRequired: 'Consentimento',
    purpose: 'Lembram preferências para melhorar a experiência de navegação.',
    duration: 'Até 12 meses',
  },
  {
    name: 'Analíticos',
    consentRequired: 'Consentimento',
    purpose: 'Medem o uso do site (Google Analytics) para entender e melhorar a navegação.',
    duration: 'Até 12 meses',
  },
  {
    name: 'Marketing / Publicidade',
    consentRequired: 'Consentimento',
    purpose: 'Personalizam ofertas e anúncios com base no seu interesse.',
    duration: 'Até 12 meses',
  },
  {
    name: 'Selo de reputação da loja (Google)',
    consentRequired: 'Não exige consentimento',
    purpose: 'Exibe publicamente a nota da loja no Avaliações do Consumidor do Google. Carregado em todas as páginas.',
    duration: 'NID: 6 meses · CONSENT: 2 anos · OGPC: sessão',
  },
];

/**
 * Botão que limpa o consentimento salvo e recarrega a visão para reexibir o banner.
 * Reusa `clearConsent` (TASK 01). Espera: nada. Retorna: o botão de redefinição.
 */
const CookiePreferencesReset: React.FC = () => {
  /**
   * Limpa o cookie de consentimento e recarrega a página para o banner reaparecer.
   */
  const handleReset = (): void => {
    clearConsent();
    window.location.reload();
  };

  return (
    <button
      type="button"
      onClick={handleReset}
      data-testid="cookie-reset-preferences"
      className="inline-flex items-center gap-2 bg-[var(--azul-profundo)] text-white py-2.5 px-5 rounded text-xs uppercase tracking-[0.15em] hover:bg-[var(--dourado-suave)] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)] focus-visible:ring-offset-2"
    >
      <Cookie size={14} aria-hidden="true" />
      Rever preferências de cookies
    </button>
  );
};

/**
 * Página da Política de Cookies (LGPD / Guia Orientativo da ANPD).
 * Explica as categorias de cookies, finalidade e duração, e oferece o caminho
 * para o titular rever sua escolha. Espera: nada. Retorna: a página completa.
 */
const CookiePolicyPage: React.FC = () => {
  return (
    <div className="w-full bg-[var(--branco-off-white)] pt-12 pb-24 font-lato text-[var(--azul-profundo)]">
      <SEO
        title="Política de Cookies | Ateliê Filhos de Aruanda"
        description="O que são cookies, quais categorias usamos e como gerenciar suas preferências, conforme a LGPD."
      />

      <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="text-center mb-10">
          <div className="w-16 h-16 bg-[var(--dourado-suave)]/20 text-[var(--dourado-suave)] rounded-full flex items-center justify-center mx-auto mb-4">
            <Cookie size={32} />
          </div>
          <h1 className="font-playfair text-4xl mb-4">Política de Cookies</h1>
          <p className="text-gray-600">Como usamos cookies e como você controla suas preferências.</p>
        </div>

        <div className="bg-white p-8 shadow-sm border border-gray-100 rounded-lg space-y-6 text-gray-700 text-sm leading-relaxed text-justify">
          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">1. O que são cookies</h2>
            <p>
              Cookies são pequenos arquivos guardados no seu navegador. Alguns são essenciais para o site
              funcionar; outros, opcionais, só são ativados com o seu consentimento. Cookies analíticos e de
              marketing <strong>não disparam antes</strong> de você consentir. A única exceção é o selo de
              reputação da loja do Google Avaliações do Consumidor, que é carregado sempre (ver seção 2),
              porque exibe publicamente a nossa nota de vendedor.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">2. Categorias que utilizamos</h2>
            <div className="overflow-x-auto mt-2">
              <table className="w-full text-left text-xs border-collapse">
                <thead>
                  <tr className="border-b border-gray-200 text-gray-800">
                    <th className="py-2 pr-3 font-bold">Categoria</th>
                    <th className="py-2 pr-3 font-bold">Consentimento</th>
                    <th className="py-2 pr-3 font-bold">Finalidade</th>
                    <th className="py-2 font-bold">Duração</th>
                  </tr>
                </thead>
                <tbody>
                  {COOKIE_CATEGORIES.map((category) => (
                    <tr key={category.name} className="border-b border-gray-100 align-top">
                      <td className="py-2 pr-3 font-semibold text-gray-800">{category.name}</td>
                      <td className="py-2 pr-3">{category.consentRequired}</td>
                      <td className="py-2 pr-3">{category.purpose}</td>
                      <td className="py-2">{category.duration}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">3. Como gerenciar suas preferências</h2>
            <p>
              Você pode aceitar, recusar ou ajustar as categorias a qualquer momento. Para rever sua escolha,
              limpe o consentimento salvo e o banner de cookies aparecerá novamente nesta visita:
            </p>
            <p className="mt-3">
              <CookiePreferencesReset />
            </p>
            <p className="mt-2 text-gray-500">
              Também é possível bloquear cookies nas configurações do seu navegador, mas isso pode afetar o
              funcionamento de partes do site.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">4. Mais informações</h2>
            <p>
              Para detalhes sobre o tratamento dos seus dados pessoais, consulte a{' '}
              <Link to="/privacidade" className="text-[var(--dourado-suave)] underline">Política de Privacidade</Link>.
            </p>
          </section>

          <p className="pt-4 border-t border-gray-100 text-gray-500 mt-6">
            Última atualização: 6 de Outubro de 2026.
          </p>
        </div>
      </div>
    </div>
  );
};

export default CookiePolicyPage;
