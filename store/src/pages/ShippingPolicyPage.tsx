import React, { useEffect, useState } from 'react';
import SEO from '../components/SEO';
import { Package, Truck, MapPin, Loader2, Search } from 'lucide-react';
import { orderService } from '../services/orderService';
import { cartService } from '../services/cartService';
import { maskCep, isValidCep } from '../utils/cepUtils';
import { J3FLEX_PROVIDER_CODE } from '../utils/shippingUtils';
import FreeShippingProgress from '../components/FreeShippingProgress';
import { CartItem } from '../types';

const formatBRL = (value: number): string =>
  new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(value);

const ShippingPolicyPage: React.FC = () => {
  const [cepValue, setCepValue] = useState('');
  const [consulting, setConsulting] = useState(false);
  const [cartItems, setCartItems] = useState<CartItem[]>([]);
  const [result, setResult] = useState<{
    covered: boolean;
    freeShippingThreshold: number | null;
  } | null>(null);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    cartService.get().then(setCartItems).catch(() => setCartItems([]));
  }, []);

  const subtotal = cartItems.reduce((accumulator, item) => accumulator + item.price * item.quantity, 0);

  const handleConsult = async () => {
    if (!isValidCep(cepValue)) {
      setError('Digite um CEP válido com 8 dígitos.');
      setResult(null);
      return;
    }

    setError(null);
    setResult(null);
    setConsulting(true);

    try {
      const items = await cartService.get();
      const { options, freeShippingThreshold } = await orderService.calculateShipping(cepValue, items);
      const hasJ3Flex = options.some(option => option.providerCode === J3FLEX_PROVIDER_CODE);
      setResult({ covered: hasJ3Flex, freeShippingThreshold });
    } catch {
      setError('Não foi possível consultar o CEP. Tente novamente mais tarde.');
    } finally {
      setConsulting(false);
    }
  };

  return (
    <div className="w-full bg-[var(--branco-off-white)] pt-12 pb-24 font-lato text-[var(--azul-profundo)]">
      <SEO title="Políticas de Envio | Ateliê Filhos de Aruanda" description="Saiba como funcionam os nossos envios." />

      <div className="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8">
        {/* Seção de Consulta CEP */}
        <div id="consulta-frete" className="scroll-mt-20 mb-10 bg-white p-6 sm:p-8 shadow-sm border border-gray-100 rounded-lg">
          <div className="flex items-center gap-3 mb-4">
            <div className="w-12 h-12 bg-[var(--dourado-suave)]/20 text-[var(--dourado-suave)] rounded-full flex items-center justify-center">
              <MapPin size={24} />
            </div>
            <div>
              <h2 className="font-playfair text-xl font-bold">Frete Grátis</h2>
              <p className="text-gray-500 text-sm">Descubra se seu CEP é contemplado com entrega local e frete grátis.</p>
            </div>
          </div>

          <form
            onSubmit={event => { event.preventDefault(); handleConsult(); }}
            className="flex items-stretch gap-2"
          >
            <input
              type="text"
              inputMode="numeric"
              value={cepValue}
              onChange={event => setCepValue(maskCep(event.target.value))}
              placeholder="00000-000"
              aria-label="Digite seu CEP para consultar"
              className="flex-1 rounded-sm border border-gray-200 px-4 py-3 font-lato text-sm text-[var(--azul-profundo)] focus:border-[var(--dourado-suave)] focus:outline-none"
            />
            <button
              type="submit"
              disabled={consulting}
              className="flex items-center justify-center gap-2 rounded-sm bg-[var(--azul-profundo)] px-6 font-lato text-sm font-bold uppercase tracking-wider text-white transition-opacity hover:opacity-90 disabled:opacity-60"
            >
              {consulting ? <Loader2 size={16} className="animate-spin" /> : <Search size={16} />}
              {consulting ? 'Consultando...' : 'Consultar'}
            </button>
          </form>

          {error && (
            <p role="alert" className="mt-3 font-lato text-xs text-red-600">{error}</p>
          )}

          {result && (
            <div className="mt-4 p-4 rounded-sm border">
              {result.covered ? (
                <div>
                  <div className="flex items-start gap-3 mb-3">
                    <Truck size={20} className="text-green-600 shrink-0 mt-0.5" />
                    <div>
                      <p className="font-lato text-sm font-bold text-green-600">
                        Seu CEP é contemplado! ✨
                      </p>
                      <p className="font-lato text-xs text-gray-600 mt-1">
                        Compras acima de <strong>{result.freeShippingThreshold ? formatBRL(result.freeShippingThreshold) : '—'}</strong> têm frete grátis na sua região.{' '}
                        Complete o carrinho e garanta o seu axé!
                      </p>
                    </div>
                  </div>
                  <FreeShippingProgress subtotal={subtotal} freeShippingThreshold={result.freeShippingThreshold} />
                </div>
              ) : (
                <div className="flex items-start gap-3">
                  <Package size={20} className="text-[var(--dourado-suave)] shrink-0 mt-0.5" />
                  <div>
                    <p className="font-lato text-sm font-bold text-[var(--azul-profundo)]">
                      Ainda não atendemos seu CEP com frete grátis 💛
                    </p>
                    <p className="font-lato text-xs text-gray-600 mt-1">
                      Estamos expandindo nossa energia para chegar até você em breve! 
                      Enquanto isso, você pode conferir as opções de frete disponíveis 
                      no checkout do seu pedido.
                    </p>
                  </div>
                </div>
              )}
            </div>
          )}
        </div>

        <div className="text-center mb-10">
          <div className="w-16 h-16 bg-[var(--dourado-suave)]/20 text-[var(--dourado-suave)] rounded-full flex items-center justify-center mx-auto mb-4">
            <Package size={32} />
          </div>
          <h1 className="font-playfair text-4xl mb-4">Políticas de Envio</h1>
          <p className="text-gray-600">Entenda os prazos, custos e métodos de entrega do seu Axé.</p>
        </div>

        <div className="bg-white p-8 shadow-sm border border-gray-100 rounded-lg space-y-8 text-gray-700 leading-relaxed">
          <section>
            <h2 className="font-bold text-xl mb-3 text-[var(--dourado-suave)]">1. Prazo de Processamento</h2>
            <p>
              Todos os nossos produtos são carinhosamente preparados, energizados e embalados após a confirmação do pagamento. O prazo de processamento para produtos em estoque é de <strong>1 a 3 dias úteis</strong>.
              Para produtos sob encomenda (artesanais exclusivos), o prazo será informado na página do produto (geralmente de 7 a 15 dias úteis).
            </p>
          </section>

          <section>
            <h2 className="font-bold text-xl mb-3 text-[var(--dourado-suave)]">2. Formas de Envio</h2>
            <p>
              Trabalhamos em parceria com os Correios e transportadoras selecionadas para garantir que seus produtos cheguem com segurança a qualquer lugar do Brasil. Ao finalizar a sua compra, serão apresentadas as opções disponíveis para o seu CEP (PAC, SEDEX, Transportadora), com os respectivos custos e prazos.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-xl mb-3 text-[var(--dourado-suave)]">3. Rastreamento</h2>
            <p>
              Assim que o seu pedido for despachado, você receberá um e-mail com o código de rastreamento. Você também pode acompanhar o status da sua entrega diretamente pela aba <strong>Minhas Compras</strong> no seu Perfil.
            </p>
          </section>

          <section>
            <h2 className="font-bold text-xl mb-3 text-[var(--dourado-suave)]">4. Possíveis Atrasos</h2>
            <p>
              Nós nos esforçamos para que você receba o seu pedido o mais rápido possível. No entanto, prazos de entrega são estimativas e podem sofrer alterações devido a fatores climáticos, áreas de difícil acesso ou greves dos serviços de entrega. Faremos o nosso melhor para te ajudar em caso de atrasos.
            </p>
          </section>
        </div>
      </div>
    </div>
  );
};

export default ShippingPolicyPage;
