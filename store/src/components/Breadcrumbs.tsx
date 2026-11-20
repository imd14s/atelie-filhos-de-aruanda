import React from 'react';
import { Link, useLocation } from 'react-router-dom';
import { ChevronRight, Home } from 'lucide-react';

interface BreadcrumbsProps {
    hideVisually?: boolean;
}

const Breadcrumbs: React.FC<BreadcrumbsProps> = ({ hideVisually = false }) => {
    const location = useLocation();
    const pathnames = location?.pathname?.split('/').filter((value) => value) ?? [];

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
        'produto': 'Produto',
        'destaques': 'Destaques do Ateliê',
        'promocao': 'Promoções',
        'compras': 'Compras',
        'blog': 'Blog',
        'endereco': 'Endereços',
        'cartoes': 'Cartões',
        'configuracoes': 'Configurações',
    };

    const formatSegment = (value: string): string => {
        if (/^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value)) {
            return `#${value.slice(0, 8).toUpperCase()}`;
        }
        return routeNameMap[value] || value;
    };

    return (
        <nav 
            aria-label="Breadcrumb" 
            className={`max-w-7xl mx-auto px-4 py-4 ${hideVisually ? 'sr-only' : ''}`}
        >
            <ol className="flex items-center space-x-2 min-w-0 text-[10px] md:text-xs font-lato uppercase tracking-widest text-[var(--azul-profundo)]/40">
                <li className="flex items-center shrink-0">
                    <Link to="/" className="hover:text-[var(--dourado-suave)] transition-colors flex items-center gap-1">
                        <Home size={12} strokeWidth={1.5} />
                        <span>Início</span>
                    </Link>
                </li>
                
                {pathnames.map((value, index) => {
                    const last = index === pathnames.length - 1;
    const target = `/${pathnames.slice(0, index + 1).join('/')}`;
    const name = formatSegment(value);

    return (
      <li key={target} className={`flex items-center ${last ? 'min-w-0' : 'shrink-0'}`}>
        <ChevronRight size={10} className="mx-2 opacity-50 shrink-0" />
        {last ? (
          <span className="truncate min-w-0 text-[var(--dourado-suave)] font-bold">{name}</span>
        ) : (
          <Link to={target} className="hover:text-[var(--dourado-suave)] transition-colors">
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
