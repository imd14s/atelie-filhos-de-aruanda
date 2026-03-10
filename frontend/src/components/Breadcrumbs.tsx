import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { ChevronRight, Home } from 'lucide-react';

interface BreadcrumbsProps {
    hideVisually?: boolean;
}

const Breadcrumbs: React.FC<BreadcrumbsProps> = ({ hideVisually = false }) => {
    const location = useLocation();
    const pathnames = location.pathname.split('/').filter((x) => x);

    if (pathnames.length === 0) return null;

    // Mapa de nomes amigáveis para rotas estáticas
    const routeNameMap: Record<string, string> = {
        'store': 'Loja',
        'about': 'Nossa História',
        'ethics': 'Axé & Ética',
        'contato': 'Contato',
        'assinaturas': 'Assinaturas',
        'checkout': 'Finalizar Compra',
        'perfil': 'Minha Conta',
        'favoritos': 'Favoritos',
        'faq': 'Dúvidas',
        'categoria': 'Categoria',
        'produto': 'Produto'
    };

    return (
        <nav 
            aria-label="Breadcrumb" 
            className={`max-w-7xl mx-auto px-4 py-4 ${hideVisually ? 'sr-only' : ''}`}
        >
            <ol className="flex items-center space-x-2 text-[10px] md:text-xs font-lato uppercase tracking-widest text-[var(--azul-profundo)]/40">
                <li className="flex items-center">
                    <Link to="/" className="hover:text-[var(--dourado-suave)] transition-colors flex items-center gap-1">
                        <Home size={12} strokeWidth={1.5} />
                        <span>Início</span>
                    </Link>
                </li>
                
                {pathnames.map((value, index) => {
                    const last = index === pathnames.length - 1;
                    const to = `/${pathnames.slice(0, index + 1).join('/')}`;
                    const name = routeNameMap[value] || value;

                    return (
                        <li key={to} className="flex items-center">
                            <ChevronRight size={10} className="mx-2 opacity-50" />
                            {last ? (
                                <span className="text-[var(--dourado-suave)] font-bold">{name}</span>
                            ) : (
                                <Link to={to} className="hover:text-[var(--dourado-suave)] transition-colors">
                                    {name}
                                </Link>
                            )}
                        </li>
                    );
                })}
            </ol>
        </nav>
    );
};

export default Breadcrumbs;
