import React from 'react';
import { ShoppingBag, ArrowRight } from 'lucide-react';
import { Link } from 'react-router-dom';
import { useUI } from '../context/UIContext';
import SEO from '../components/SEO';

const CartPage: React.FC = () => {
    const { cart } = useUI();
    const cartItems = cart?.items || [];

    const isEmpty = cartItems.length === 0;

    return (
        <>
            <SEO
                title="Carrinho | Ateliê Filhos de Aruanda"
                description="Seu carrinho de compras no Ateliê Filhos de Aruanda"
            />
            <div className="min-h-[60vh] flex items-center justify-center py-20 px-4">
                {isEmpty ? (
                    <div className="text-center max-w-md">
                        <ShoppingBag size={64} className="text-[#0f2A44]/10 mx-auto mb-6" />
                        <h2 className="font-playfair text-2xl text-[#0f2A44] mb-3">
                            Carrinho vazio
                        </h2>
                        <p className="font-lato text-sm text-[#0f2A44]/50 mb-8">
                            Que tal explorar nossas koleções e encontrar algo especial?
                        </p>
                        <Link
                            to="/store"
                            className="inline-flex items-center gap-2 px-8 py-3 bg-[#0f2A44] text-white font-lato text-sm uppercase tracking-wider hover:bg-[#0f2A44]/90 transition-colors"
                        >
                            Continuar Comprando
                            <ArrowRight size={16} />
                        </Link>
                    </div>
                ) : (
                    <div className="w-full max-w-2xl">
                        <h1 className="font-playfair text-2xl text-[#0f2A44] mb-6">Seu carrinho</h1>
                        <p className="font-lato text-sm text-[#0f2A44]/50">Itens: {cartItems.length}</p>
                    </div>
                )}
            </div>
        </>
    );
};

export default CartPage;