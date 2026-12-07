import React from 'react';
import { Link } from 'react-router-dom';
import { ShieldCheck } from 'lucide-react';
import SEO from '../components/SEO';
import { useCompany } from '../context/CompanyContext';
import { formatCompanyDocument } from '../services/companyService';

/**
 * Página da Política de Privacidade (LGPD — Lei nº 13.709/2018).
 * Renderiza a identidade do controlador, dados tratados e base legal, operadores,
 * transferência internacional, prazos de retenção, direitos do titular (Art. 18)
 * e o contato do Encarregado (DPO). Espera: nada. Retorna: a página completa.
 */
const PrivacyPolicyPage: React.FC = () => {
  const company = useCompany();
  return (
    <div className="w-full bg-[var(--branco-off-white)] pt-12 pb-24 font-lato text-[var(--azul-profundo)]">
      <SEO
        title="Política de Privacidade"
        description={`Como o ${company.name} coleta, usa, compartilha e protege seus dados pessoais, conforme a LGPD.`}
      />

      <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8">
        <div className="text-center mb-10">
          <div className="w-16 h-16 bg-[var(--dourado-suave)]/20 text-[var(--dourado-suave)] rounded-full flex items-center justify-center mx-auto mb-4">
            <ShieldCheck size={32} />
          </div>
          <h1 className="font-playfair text-4xl mb-4">Política de Privacidade</h1>
          <p className="text-gray-600">Seu axé e seus dados, tratados com transparência e respeito (LGPD).</p>
        </div>

        <div className="bg-white p-8 shadow-sm border border-gray-100 rounded-lg space-y-6 text-gray-700 text-sm leading-relaxed text-justify">
          <p>
            Esta Política explica como tratamos os seus dados pessoais de acordo com a Lei nº 13.709/2018
            (Lei Geral de Proteção de Dados — LGPD). Ao utilizar nosso site, você compreende as práticas
            descritas abaixo.
          </p>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">1. Quem é o controlador dos dados</h2>
            <p>
              <strong>{company.legalName}</strong>, inscrito no CNPJ {formatCompanyDocument(company.companyDocument)}, é o controlador
              responsável pelas decisões sobre o tratamento dos seus dados pessoais. Contato:{' '}
              <a href={`mailto:${company.contactEmail}`} className="text-[var(--dourado-suave)] underline">
                {company.contactEmail}
              </a>.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">2. Quais dados coletamos e por quê</h2>
            <p>Coletamos apenas o necessário para cada finalidade. As bases legais aplicáveis são:</p>
            <ul className="list-disc pl-5 space-y-2 mt-2">
              <li>
                <strong>Cadastro e conta</strong> (nome, e-mail, senha, telefone): para criar e gerenciar sua
                conta. Base legal: <em>execução de contrato</em>.
              </li>
              <li>
                <strong>Checkout e entrega</strong> (endereço, documento, dados de contato): para processar
                pedidos, pagamentos e envios. Base legal: <em>execução de contrato</em>.
              </li>
              <li>
                <strong>CPF/CNPJ na nota fiscal</strong>: para emissão de documentos fiscais. Base legal:{' '}
                <em>obrigação legal/fiscal</em>.
              </li>
              <li>
                <strong>Newsletter e marketing</strong> (e-mail e preferências): para enviar novidades e
                cupons. Base legal: <em>consentimento</em>, granular e revogável a qualquer momento.
              </li>
              <li>
                <strong>Cookies analíticos e de marketing</strong>: para medir o uso do site e personalizar
                ofertas. Base legal: <em>consentimento</em> (veja a{' '}
                <Link to="/cookies" className="text-[var(--dourado-suave)] underline">Política de Cookies</Link>).
              </li>
            </ul>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">3. Com quem compartilhamos</h2>
            <p>
              Compartilhamos dados apenas com operadores necessários à prestação do serviço, que tratam os
              dados em nosso nome:
            </p>
            <ul className="list-disc pl-5 space-y-2 mt-2">
              <li><strong>Mercado Pago</strong> — processamento de pagamentos.</li>
              <li><strong>Melhor Envio</strong> — cálculo de frete e logística de entrega.</li>
              <li><strong>Google Analytics</strong> — métricas de uso do site.</li>
              <li><strong>Provedor de e-mail</strong> — envio de comunicações transacionais e newsletter.</li>
            </ul>
            <p className="mt-2">
              <strong>Transferência internacional:</strong> alguns operadores (como o Google Analytics) podem
              tratar dados fora do Brasil. Nesses casos, o compartilhamento ocorre com base no seu consentimento
              e/ou em salvaguardas contratuais adequadas.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">4. Por quanto tempo guardamos</h2>
            <ul className="list-disc pl-5 space-y-2 mt-2">
              <li>Dados de pedidos e notas fiscais: <strong>5 anos</strong> (obrigação fiscal).</li>
              <li>Carrinho abandonado: até <strong>6 meses</strong>.</li>
              <li>Dados de navegação/analytics: até <strong>12 meses</strong>.</li>
              <li>Dados de marketing/newsletter: enquanto durar o seu consentimento.</li>
            </ul>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">5. Seus direitos</h2>
            <p>Como titular, você pode, a qualquer momento, solicitar:</p>
            <ul className="list-disc pl-5 space-y-2 mt-2">
              <li>Confirmação de que tratamos seus dados e acesso a eles;</li>
              <li>Correção de dados incompletos, inexatos ou desatualizados;</li>
              <li>Anonimização, bloqueio ou eliminação de dados desnecessários;</li>
              <li>Portabilidade dos dados;</li>
              <li>Informação sobre o compartilhamento com terceiros;</li>
              <li>Revogação do consentimento.</li>
            </ul>
            <p className="mt-2">
              Você pode exercer parte desses direitos diretamente na sua{' '}
              <Link to="/perfil" className="text-[var(--dourado-suave)] underline">área logada</Link> (editar
              dados, gerenciar a newsletter e excluir a conta) ou pelo contato do Encarregado abaixo.
              Responderemos em até <strong>15 dias</strong>.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-gray-800 text-lg mt-2">6. Segurança</h2>
            <p>
              Adotamos medidas técnicas e administrativas para proteger seus dados, como criptografia de dados
              sensíveis, controle de acesso e comunicação via HTTPS. Não armazenamos os números completos dos
              seus cartões — eles são tratados de forma segura pelo Mercado Pago.
            </p>
          </section>

          <section id="encarregado" className="scroll-mt-24">
            <h2 className="font-bold text-gray-800 text-lg mt-2">7. Encarregado pelo Tratamento de Dados (DPO)</h2>
            <p>
              Para exercer seus direitos ou esclarecer dúvidas sobre privacidade, fale com o nosso Encarregado:
            </p>
            <p className="mt-2">
              <strong>Canal do Encarregado:</strong>{' '}
              <a href={`mailto:${company.contactEmail}`} className="text-[var(--dourado-suave)] underline">
                {company.contactEmail}
              </a>
            </p>
          </section>

          <p className="pt-4 border-t border-gray-100 text-gray-500 mt-6">
            Última atualização: 2 de Junho de 2026.
          </p>
        </div>
      </div>
    </div>
  );
};

export default PrivacyPolicyPage;
