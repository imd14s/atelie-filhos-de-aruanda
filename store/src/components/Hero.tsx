import React from 'react';
import { useNavigate } from 'react-router-dom';
import { ChevronRight } from 'lucide-react';

const Hero: React.FC = () => {
    const navigate = useNavigate();
    return (
        <section className="relative w-full h-[70vh] md:h-[85vh] overflow-hidden bg-[var(--branco-off-white)]">
            {/* Camada de Textura Orgânica */}
            <div className="absolute inset-0 z-10 opacity-[0.04] pointer-events-none mix-blend-multiply bg-[url('/images/textures/p6.png')]">
            </div>

            <div className="flex flex-col md:flex-row h-full">
                {/* Conteúdo: frente no mobile, metade esquerda no desktop */}
                <div className="absolute inset-0 z-20 flex items-center justify-center px-6 py-6 md:static md:w-1/2 md:px-20 md:py-0">
                    <div className="max-w-lg space-y-4 md:space-y-6 text-center md:text-left">
                        <div className="space-y-3">
                            <span className="font-lato text-[10px] md:text-xs uppercase tracking-[0.35em] md:tracking-[0.5em] text-[var(--dourado-suave)] block animate-fade-in">
                                Artesania & Espiritualidade
                            </span>
                            <h1 className="font-playfair text-3xl md:text-6xl text-[var(--azul-profundo)] leading-[1.1] animate-slide-up">
                                Energia que ilumina <br />
                                <span className="italic font-normal">o seu caminhar.</span>
                            </h1>
                        </div>

                        <p className="font-lato text-sm md:text-base text-[var(--azul-profundo)]/70 leading-relaxed max-w-sm md:max-w-md mx-auto md:mx-0 animate-fade-in-delayed">
                            Descubra nossa coleção de velas artesanais, guias consagradas e ervas selecionadas,
                            criadas com o respeito e o axé do Ateliê Filhos de Aruanda.
                        </p>

                        <div className="pt-4 md:pt-6 flex flex-col sm:flex-row items-center justify-center md:justify-start gap-3 md:gap-4 animate-fade-in-delayed">
                            <button
                                data-testid="hero-cta"
                                onClick={() => navigate('/loja-de-artigos-religiosos')}
                                aria-label="Ver coleção completa de produtos"
                                className="w-full sm:w-auto bg-[var(--azul-profundo)] text-[var(--branco-off-white)] px-8 py-3 md:px-10 md:py-4 font-lato text-[10px] md:text-[11px] uppercase tracking-[0.2em] hover:bg-[var(--dourado-suave)] transition-all duration-500 shadow-xl flex items-center justify-center gap-2 group"
                            >
                                Ver Coleção
                                <ChevronRight size={16} className="group-hover:translate-x-1 transition-transform" />
                            </button>
                            <button
                                onClick={() => navigate('/sobre')}
                                aria-label="Nossa história"
                                className="w-full sm:w-auto border border-[var(--azul-profundo)]/20 bg-[var(--branco-off-white)]/80 text-[var(--azul-profundo)] px-8 py-3 md:px-10 md:py-4 font-lato text-[10px] md:text-[11px] uppercase tracking-[0.2em] hover:bg-[var(--azul-profundo)] hover:text-[var(--branco-off-white)] transition-all duration-500 text-center shadow-sm"
                            >
                                Nossa História
                            </button>
                        </div>
                    </div>
                </div>

                {/* Imagem: fundo no mobile, metade direita no desktop */}
                <div className="absolute inset-0 md:relative md:w-1/2 md:h-full overflow-hidden z-0">
                    {/* Overlay de leitura no mobile */}
                    <div className="absolute inset-0 bg-gradient-to-b from-[var(--branco-off-white)]/80 via-[var(--branco-off-white)]/35 to-transparent md:hidden z-10"></div>

                    <img
                        src="/images/fe.webp"
                        alt="Velas artesanais e ervas"
                        fetchpriority="high"
                        width={1920}
                        height={1080}
                        className="w-full h-full object-cover scale-105 animate-slow-zoom"
                    />
                </div>
            </div>
        </section>
    );
};

export default Hero;
