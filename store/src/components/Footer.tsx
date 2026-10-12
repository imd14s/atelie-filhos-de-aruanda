import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import { Phone, Mail, Instagram, Video, Youtube, ShoppingBag, Heart, Send, Loader2, X } from 'lucide-react';
import marketingService from '../services/marketingService';
import { authService } from '../services/authService';
import { WHATSAPP_ORDER_PHONE } from '../config/contacts';
import { User } from '../types';
// Ícones de pagamento empacotados pelo Vite (sobem com o bundle; sem depender de /public).
import visaIcon from '../assets/payments/visa.svg';
import mastercardIcon from '../assets/payments/mastercard.svg';
import mercadoPagoIcon from '../assets/payments/mercadopago.svg';
import pixIcon from '../assets/payments/pix.svg';
// Selos de segurança empacotados pelo Vite (mesmo motivo dos ícones acima: ver MEMORIA).
import securePurchaseSeal from '../assets/trust/encry.png';
import safeSeal from '../assets/trust/safe.png';

const Footer: React.FC = () => {
    const currentYear = new Date().getFullYear();
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [isSubscribed, setIsSubscribed] = useState<boolean>(false);
  const [message, setMessage] = useState<string>('');
const [user, setUser] = useState<User | null>(null);
const [isUnsubscribing, setIsUnsubscribing] = useState<boolean>(false);
const [showUnsubscribeConfirm, setShowUnsubscribeConfirm] = useState<boolean>(false);

 useEffect(() => {
        const initUser = async () => {
            const userData = await authService.fetchMe();
            setUser(userData);
            if (userData?.subscribedNewsletter) {
                setIsSubscribed(true);
            } else {
                setIsSubscribed(false);
            }
        };
        initUser();
        window.addEventListener('auth-changed', initUser);
        return () => window.removeEventListener('auth-changed', initUser);
    }, []);

const handleSubscribe = async (event: React.MouseEvent | React.FormEvent) => {
  event.preventDefault();
        if (!user) {
            window.dispatchEvent(new CustomEvent('show-alert', {
                detail: "Você precisa estar logado para receber cupons exclusivos e novidades!"
            }));
            window.dispatchEvent(new Event('open-auth-modal'));
            return;
        }

        setIsLoading(true);
        try {
            await marketingService.subscribeNewsletter();
            // After successful subscription, re-fetch user data to update the state
            const updatedUser = await authService.fetchMe();
            console.log("[Footer] Usuário após assinatura:", updatedUser);
            setUser(updatedUser);
            if (updatedUser?.subscribedNewsletter) {
                console.log("[Footer] Inscrição confirmada via perfil do usuário.");
                setIsSubscribed(true);
                setMessage("Inscrição realizada!");
            } else {
                console.warn("[Footer] Inscrição realizada na newsletter, mas flag 'subscribedNewsletter' continua FALSE no perfil.");
            }

            // Feedback visual adicional para premium feel
            window.dispatchEvent(new CustomEvent('show-alert', {
                detail: "Sucesso! Verifique seu e-mail para novidades."
            }));
} catch (error: unknown) {
      const errorObj = error as { message?: string };
      console.error("Erro ao assinar:", error);
      window.dispatchEvent(new CustomEvent('show-alert', {
        detail: errorObj.message || "Erro ao assinar newsletter"
            }));
        } finally {
            setIsLoading(false);
        }
    };

const handleUnsubscribe = async () => {
        if (!user) return;

        setIsUnsubscribing(true);
        try {
            await marketingService.unsubscribeNewsletter();
            const updatedUser = await authService.fetchMe();
            setUser(updatedUser);
            setIsSubscribed(false);
            setMessage('');
            setShowUnsubscribeConfirm(false);

            window.dispatchEvent(new CustomEvent('show-alert', {
                detail: "Inscrição cancelada com sucesso."
            }));
        } catch (error: unknown) {
            const errorObj = error as { message?: string };
            console.error("Erro ao cancelar inscrição:", error);
            window.dispatchEvent(new CustomEvent('show-alert', {
                detail: errorObj.message || "Erro ao cancelar inscrição da newsletter"
            }));
        } finally {
            setIsUnsubscribing(false);
        }
    };

    return (
        <footer className="bg-[var(--azul-profundo)] text-[var(--branco-off-white)] pt-16 pb-8 border-t border-[var(--dourado-suave)]/20">
            <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
                <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-10 items-start mb-16">

                    {/* Coluna 1: Branding & Missão */}
                    <div className="space-y-6">
                        <h2 className="font-playfair text-2xl leading-tight">
                            Ateliê <br />
                            <span className="text-[var(--dourado-suave)] text-sm font-lato uppercase tracking-[0.2em]">Filhos de Aruanda</span>
                        </h2>
                        <p className="font-lato text-sm text-[var(--branco-off-white)]/70 leading-relaxed">
                            Espiritualidade com axé, cuidado e propósito. Produtos artesanais feitos com fé e consciência para iluminar o seu caminhar.
                        </p>

        {/* Newsletter Integrada - Versão Chamativa */}
        <div className="pt-2 bg-[var(--azul-profundo)]/40 p-4 rounded-lg border border-[var(--dourado-suave)]/10" data-testid="newsletter-section">
          <p className="font-playfair text-sm text-[var(--dourado-suave)] mb-1 italic">Quer ganhar descontos?</p>
          <p className="font-lato text-[11px] uppercase tracking-widest text-[var(--branco-off-white)]/80 mb-4">Receba novidades & cupons!</p>

          {isSubscribed ? (
            <div className="space-y-2">
              <div className="flex items-center gap-2 text-green-400 font-lato text-xs animate-in fade-in slide-in-from-bottom-2 duration-500" data-testid="newsletter-subscribed">
                <div className="w-6 h-6 rounded-full bg-green-400/10 flex items-center justify-center">
                  <Send size={12} />
                </div>
                {message || "Inscrição confirmada!"}
              </div>
              {!showUnsubscribeConfirm ? (
                <button
                  onClick={() => setShowUnsubscribeConfirm(true)}
                  className="w-full flex items-center justify-center gap-2 text-[var(--branco-off-white)]/50 hover:text-red-400 font-lato text-[10px] uppercase tracking-wider transition-colors py-2 px-3 rounded border border-[var(--branco-off-white)]/10 hover:border-red-400/30"
                  data-testid="newsletter-unsubscribe-button"
                  aria-label="Cancelar inscrição da newsletter"
                >
                  <X size={12} />
                  <span>Cancelar inscrição</span>
                </button>
              ) : (
                <div className="bg-[var(--azul-profundo)]/60 p-3 rounded-lg border border-red-400/20 space-y-2 animate-in fade-in slide-in-from-bottom-2 duration-300">
                  <p className="text-[var(--branco-off-white)]/80 font-lato text-[10px] text-center">Tem certeza que deseja cancelar?</p>
                  <div className="flex gap-2">
                    <button
                      onClick={() => setShowUnsubscribeConfirm(false)}
                      disabled={isUnsubscribing}
                      className="flex-1 py-2 px-3 text-[10px] font-lato uppercase tracking-wider border border-[var(--branco-off-white)]/20 hover:bg-[var(--branco-off-white)]/10 transition-colors disabled:opacity-50"
                    >
                      Não
                    </button>
                    <button
                      onClick={handleUnsubscribe}
                      disabled={isUnsubscribing}
                      className="flex-1 py-2 px-3 text-[10px] font-lato uppercase tracking-wider bg-red-500/20 border border-red-400/30 text-red-400 hover:bg-red-500/30 transition-colors disabled:opacity-50 flex items-center justify-center gap-1"
                      data-testid="newsletter-unsubscribe-confirm-button"
                    >
                      {isUnsubscribing ? (
                        <Loader2 size={12} className="animate-spin" />
                      ) : (
                        <span>Sim, cancelar</span>
                      )}
                    </button>
                  </div>
                </div>
              )}
            </div>
          ) : (
            <>
{!user ? (
 <>
 <button
                    onClick={() => {
                      window.dispatchEvent(new Event('open-auth-modal'));
                      window.dispatchEvent(new CustomEvent('show-alert', {
                        detail: "Você precisa estar logado para receber cupons exclusivas e novidades!"
                      }));
                    }}
                    className="w-full group relative overflow-hidden bg-gradient-to-r from-[var(--dourado-suave)] to-[#b8860b] hover:from-[#b8860b] hover:to-[var(--dourado-suave)] text-[var(--azul-profundo)] py-3 px-4 text-[10px] font-bold uppercase tracking-[0.2em] transition-all duration-300 shadow-[0_4px_15px_rgba(212,175,55,0.2)] hover:shadow-[0_6px_20px_rgba(212,175,55,0.4)] hover:-translate-y-0.5"
                    data-testid="newsletter-subscribe-button"
                  >
                    <div className="absolute inset-0 bg-white/20 translate-x-[-100%] group-hover:translate-x-[100%] transition-transform duration-700 ease-in-out"></div>
                    <div className="flex items-center justify-center gap-2 relative z-10">
                      <Mail size={16} className="group-hover:scale-110 transition-transform" />
                      <span className="font-lato">Quero Novidades e Cupons</span>
                    </div>
                  </button>
                </>
              ) : (
                <button
                  onClick={handleSubscribe}
                  disabled={isLoading}
                  className="w-full group relative overflow-hidden bg-gradient-to-r from-[var(--dourado-suave)] to-[#b8860b] hover:from-[#b8860b] hover:to-[var(--dourado-suave)] text-[var(--azul-profundo)] py-3 px-4 text-[10px] font-bold uppercase tracking-[0.2em] transition-all duration-300 shadow-[0_4px_15px_rgba(212,175,55,0.2)] hover:shadow-[0_6px_20px_rgba(212,175,55,0.4)] hover:-translate-y-0.5"
                  data-testid="newsletter-subscribe-button"
                >
                  <div className="absolute inset-0 bg-white/20 translate-x-[-100%] group-hover:translate-x-[100%] transition-transform duration-700 ease-in-out"></div>
                  <div className="flex items-center justify-center gap-2 relative z-10">
                    {isLoading ? (
                      <Loader2 size={16} className="animate-spin" />
                    ) : (
                      <Mail size={16} className="group-hover:scale-110 transition-transform" />
                    )}
                    <span className="font-lato">Quero Novidades e Cupons</span>
                  </div>
                </button>
              )}
            </>
          )}
          {!user && !isSubscribed && (
            <p className="text-[9px] font-lato text-[var(--branco-off-white)]/40 mt-2 text-center italic" data-testid="newsletter-login-required">* Exclusivo para membros logados</p>
          )}
        </div>
                    </div>

                    {/* Coluna 2: Navegação Rápida (Ajustada para rotas do site) */}
                    <div>
                        <h3 className="font-playfair text-lg mb-6 border-b border-[var(--dourado-suave)]/30 pb-2 inline-block">Navegação</h3>
          <div role="navigation" aria-label="Menu Rodapé - Links Principais">
<ul className="space-y-1 font-lato text-sm text-[var(--branco-off-white)]/70">
<li><Link to="/etica" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Axé & Ética</Link></li>
<li><Link to="/sobre" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Nossa História</Link></li>
<li><Link to="/assinaturas" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Assinaturas</Link></li>
<li><Link to="/blog" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Blog</Link></li>
</ul>
          </div>
                    </div>

                    {/* Coluna 3: Ajuda */}
                    <div>
                        <h3 className="font-playfair text-lg mb-6 border-b border-[var(--dourado-suave)]/30 pb-2 inline-block">Ajuda</h3>
                        <div role="navigation" aria-label="Menu Rodapé - Ajuda">
<ul className="space-y-1 font-lato text-sm text-[var(--branco-off-white)]/70">
<li><Link to="/contato" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Fale Conosco</Link></li>
<li><Link to="/faq" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Perguntas Frequentes</Link></li>
<li><Link to="/politicas-de-envio" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Políticas de Envio</Link></li>
<li><Link to="/trocas-e-devolucoes" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Trocas e Devoluções</Link></li>
</ul>
                        </div>
                    </div>

                    {/* Coluna 4: Legal & Privacidade */}
                    <div>
                        <h3 className="font-playfair text-lg mb-6 border-b border-[var(--dourado-suave)]/30 pb-2 inline-block">Legal & Privacidade</h3>
                        <div role="navigation" aria-label="Menu Rodapé - Legal e Privacidade">
<ul className="space-y-1 font-lato text-sm text-[var(--branco-off-white)]/70">
<li><Link to="/termos" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Termos de Uso</Link></li>
<li><Link to="/privacidade" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Política de Privacidade</Link></li>
<li><Link to="/cookies" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Política de Cookies</Link></li>
<li><Link to="/privacidade#encarregado" className="hover:text-[var(--dourado-suave)] transition-colors py-1.5 inline-flex items-center">Encarregado de Dados (DPO)</Link></li>
</ul>
                        </div>
                    </div>

                    {/* Coluna 4: Contato */}
                    <div className="space-y-6">
                        <div>
                            <h3 className="font-playfair text-lg mb-6 border-b border-[var(--dourado-suave)]/30 pb-2 inline-block">Contato</h3>
                            <ul className="space-y-4 font-lato text-sm text-[var(--branco-off-white)]/70">
                                <li className="flex items-center gap-4">
                                    <Phone size={18} className="text-[var(--dourado-suave)] shrink-0 mt-0.5" />
                                    <a
                                        href={`https://wa.me/${WHATSAPP_ORDER_PHONE}`}
                                        target="_blank"
                                        rel="noopener noreferrer"
                                        className="hover:text-[var(--dourado-suave)] transition-colors"
                                    >
                                        (11) 95273-2432
                                    </a>
                                </li>
                                <li className="flex items-center gap-4">
                                    <Mail size={18} className="text-[var(--dourado-suave)] shrink-0" />
                                    <span>mundodearuanda@gmail.com</span>
                                </li>
                            </ul>
                        </div>

                        {/* Redes Sociais com Hover */}
                        <div>
                            <p className="font-lato text-[10px] uppercase tracking-widest text-[var(--dourado-suave)] mb-4">REDES SOCIAIS</p>
                            <div className="flex gap-4">
                                <a href="https://www.instagram.com/atelie_filhosdearuanda/" target="_blank" rel="noopener noreferrer" aria-label="Siga-nos no Instagram" className="w-10 h-10 rounded-full border border-white/10 flex items-center justify-center hover:bg-[var(--dourado-suave)] hover:border-[var(--dourado-suave)] transition-all duration-300 group">
                                    <Instagram size={18} aria-hidden="true" className="group-hover:text-[var(--azul-profundo)]" />
                                </a>
                                <a href="https://www.tiktok.com/@atelie_filhos_de_aruanda" target="_blank" rel="noopener noreferrer" aria-label="Siga-nos no TikTok" className="w-10 h-10 rounded-full border border-white/10 flex items-center justify-center hover:bg-[var(--dourado-suave)] hover:border-[var(--dourado-suave)] transition-all duration-300 group">
                                    <Video size={18} aria-hidden="true" className="group-hover:text-[var(--azul-profundo)]" />
                                </a>
                                <a href="https://www.youtube.com/@MundodeAruanda" target="_blank" rel="noopener noreferrer" aria-label="Inscreva-se no nosso canal do YouTube" className="w-10 h-10 rounded-full border border-white/10 flex items-center justify-center hover:bg-[var(--dourado-suave)] hover:border-[var(--dourado-suave)] transition-all duration-300 group">
                                    <Youtube size={18} aria-hidden="true" className="group-hover:text-[var(--azul-profundo)]" />
                                </a>
                                <a href="https://lista.mercadolivre.com.br/_CustId_53072959" target="_blank" rel="noopener noreferrer" aria-label="Visite nossa loja no Mercado Livre" className="w-10 h-10 rounded-full border border-white/10 flex items-center justify-center hover:bg-[var(--dourado-suave)] hover:border-[var(--dourado-suave)] transition-all duration-300 group">
                                    <ShoppingBag size={18} aria-hidden="true" className="group-hover:text-[var(--azul-profundo)]" />
                                </a>
                            </div>
                        </div>
                    </div>

                </div>

                {/* Rodapé Inferior */}
                <div className="border-t border-[var(--branco-off-white)]/10 pt-8 flex flex-col md:flex-row justify-between items-center gap-6">
                    <p className="font-lato text-[11px] text-[var(--branco-off-white)]/30 tracking-[0.1em] text-center md:text-left">
                        © {currentYear} ATELIÊ FILHOS DE ARUANDA. CNPJ: 36.720.385/0001-09
                    </p>

                    <div className="flex items-center gap-1 font-lato text-[10px] text-[var(--branco-off-white)]/30 uppercase tracking-widest">
                        Feito com <Heart size={12} className="text-[var(--dourado-suave)] fill-[var(--dourado-suave)] animate-pulse" /> para iluminar caminhos.
                    </div>

      {/* Selos de Segurança — fundo claro obrigatório: o texto das imagens é escuro
          e o rodapé é azul-escuro (contraste 1,8:1 sem o fundo; ~8:1 com ele).
          Hover espelha os selos de pagamento (grayscale → cor, 500ms) SEM opacity-40:
          rebaixar a opacidade derruba o texto do "Selo Seguro" para 3,2:1 (WCAG fail). */}
      <a
        href="https://transparencyreport.google.com/safe-browsing/search?url=www.mundodearuanda.com.br/"
        target="_blank"
        rel="noopener noreferrer"
        aria-label="Ver site no Google Safe Browsing — abre em nova aba"
        className="flex items-center gap-3 bg-[var(--branco-off-white)] rounded-md px-3 py-2 grayscale hover:grayscale-0 transition-all duration-500 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)] focus-visible:ring-offset-2 focus-visible:ring-offset-[var(--azul-profundo)]"
      >
        <img
          src={securePurchaseSeal}
          alt="Compra segura: site protegido com certificação SSL"
          width={131}
          height={40}
          className="h-8 w-auto"
          loading="lazy"
        />
        <img
          src={safeSeal}
          alt="Selo Seguro"
          width={100}
          height={40}
          className="h-8 w-auto"
          loading="lazy"
        />
      </a>

      {/* Selos de Pagamento */}
      <div className="flex gap-4 items-center grayscale opacity-40 hover:opacity-100 hover:grayscale-0 transition-all duration-500">
        <img src={visaIcon} alt="Visa" className="h-3" loading="lazy" />
        <img src={mastercardIcon} alt="Mastercard" className="h-6" loading="lazy" />
        <img src={pixIcon} alt="Pix" className="h-4" loading="lazy" />
        <img src={mercadoPagoIcon} alt="Mercado Pago" className="h-10" loading="lazy" />
      </div>

                </div>
            </div>
        </footer>
    );
};

export default Footer;
