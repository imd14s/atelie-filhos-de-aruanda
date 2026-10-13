import React, { useState, useEffect, useCallback, ChangeEvent } from 'react';
import { useNavigate } from 'react-router-dom';
import { X, Trash2, ShoppingBag, ArrowRight } from 'lucide-react';
import { cartService } from '../services/cartService';
import { orderService } from '../services/orderService';
import { getImageUrl } from '../utils/imageUtils';
import { buildProductPath } from '../utils/productUtils';
import Button from './ui/Button';
import { useToast } from '../context/ToastContext';
import { CartItem, ShippingOption } from '../types';
import { filterShippingOptions, J3FLEX_PROVIDER_CODE } from '../utils/shippingUtils';
import FreeShippingProgress from './FreeShippingProgress';

interface CartDrawerProps {
    isOpen: boolean;
    onClose: () => void;
    cartItems: CartItem[];
    onUpdateCart: (_cart: { items: CartItem[] }) => void;
}

const CartDrawer: React.FC<CartDrawerProps> = ({ isOpen, onClose, cartItems, onUpdateCart }) => {
    const navigate = useNavigate();
    const [cepCode, setCepCode] = useState<string>('');
    const [shippingOptions, setShippingOptions] = useState<ShippingOption[]>([]);
    const [shippingSelected, setShippingSelected] = useState<ShippingOption | null>(null);
    const { addToast } = useToast();
    const [calculateLoading, setCalculateLoading] = useState<boolean>(false);
    const [shippingError, setShippingError] = useState<string | null>(null);
    // Valor mínimo do subtotal para frete grátis (J3 Flex), devolvido pelo backend
    // na cotação. null quando não há promoção de frete grátis para o CEP.
    const [freeShippingThreshold, setFreeShippingThreshold] = useState<number | null>(null);

    const subtotal = cartItems.reduce((accumulated, item) => accumulated + (item.price * item.quantity), 0);

    // Barra de progresso de frete grátis só faz sentido quando a J3 Flex está
    // disponível para o CEP — é o provedor que oferece a promoção de frete grátis.
    const hasJ3Flex = shippingOptions.some(option => option.providerCode === J3FLEX_PROVIDER_CODE);

    /**
     * Cota o frete para um CEP/itens e atualiza opções, threshold de frete grátis
     * e a seleção atual. Espera: CEP (>= 9 chars com máscara) e lista de itens do
     * carrinho. Retorna: void (atualiza estados de frete). Preserva a opção já
     * selecionada quando ela continua disponível após o recálculo; caso contrário
     * (ou quando ainda não havia escolha) seleciona a primeira da lista — que é o
     * J3Flex, graças à prioridade aplicada por filterShippingOptions.
     *
     * useCallback com deps apenas em addToast: lê CEP/itens por parâmetro e usa
     * updater funcional em setShippingSelected para manter identidade estável e
     * permitir reuso pelo effect de recálculo sem loops.
     */
    const calculateShippingForItems = useCallback(async (targetCep: string, items: CartItem[]) => {
        if (targetCep.length < 9) return;
        setCalculateLoading(true);
        setShippingError(null);
        try {
            const { options, freeShippingThreshold: threshold } = await orderService.calculateShipping(targetCep, items);
            setFreeShippingThreshold(threshold);
            // Mesmo filtro de exibição do checkout e do detalhe do produto:
            // sentinela CONFIG_MISSING vira "sem opções"; das demais, J3Flex vem
            // primeiro (+ a mais barata e a mais rápida quando não há frete grátis).
            const isMissing = options.some(option => option.provider === 'CONFIG_MISSING');
            const displayOptions = isMissing ? [] : filterShippingOptions(options);
            setShippingOptions(displayOptions);
            setShippingSelected(previous => {
                const stillAvailable = previous
                    ? displayOptions.find(option => option.provider === previous.provider)
                    : undefined;
                return stillAvailable ?? (displayOptions.length > 0 ? displayOptions[0] : null);
            });
            if (displayOptions.length === 0) {
                addToast("Nenhuma opção de frete disponível para este CEP.", "info");
            }
        } catch (error) {
            console.error('Erro ao calcular frete:', error);
            setShippingError('Não foi possível calcular o frete para este CEP.');
            setShippingOptions([]);
            setFreeShippingThreshold(null);
            addToast("Erro ao calcular frete. Tente novamente.", "error");
        } finally {
            setCalculateLoading(false);
        }
    }, [addToast]);

    /**
     * Handler do botão "Calcular": cota o frete para o CEP digitado e os itens atuais.
     */
    const handleCalculateShipping = () => calculateShippingForItems(cepCode, cartItems);

    // Recalcula o frete automaticamente quando o subtotal muda (item adicionado/
    // removido ou quantidade alterada), desde que o usuário já tenha cotado um CEP
    // válido. Mantém o frete coerente com o conteúdo do carrinho. Keyed apenas em
    // `subtotal` para evitar loops; a cotação não altera o subtotal.
    useEffect(() => {
        if (cepCode.length >= 9 && shippingOptions.length > 0) {
            const timer = setTimeout(() => {
                calculateShippingForItems(cepCode, cartItems);
            }, 500);
            return () => clearTimeout(timer);
        }
        // eslint-disable-next-line react-hooks/exhaustive-deps
    }, [subtotal]);

    const removeItem = async (id: string, variantId: string) => {
        const updatedCart = await cartService.remove(id, variantId);
        onUpdateCart({ items: updatedCart });
    };

    const updateQuantity = async (id: string, newQty: number, variantId: string) => {
        if (newQty < 1) {
            addToast("Quantidade mínima é 1", "error");
            return;
        }

const totalItems = cartItems.reduce((accumulated, item) => {
      if (item.id === id && item.variantId === variantId) return accumulated + newQty;
      return accumulated + item.quantity;
        }, 0);

        if (totalItems > 50) {
            addToast("Limite máximo de 50 itens no carrinho", "error");
            return;
        }

        if (newQty > 99) {
            addToast("Limite máximo de 99 unidades por item", "error");
            return;
        }

        
        const updatedCart = await cartService.updateQuantity(id, newQty, variantId);
        onUpdateCart({ items: updatedCart });
    };

    if (!isOpen) return null;

    return (
        <div data-testid="cart-drawer-overlay" className="fixed inset-0 z-[2000] overflow-hidden">
            <div
                className={`fixed inset-0 bg-black/30 backdrop-blur-sm z-0 transition-opacity duration-500 cursor-pointer ${isOpen ? 'opacity-100' : 'opacity-0 pointer-events-none'}`}
                onClick={onClose}
                role="button"
                aria-label="Fechar sacola"
            />

            <div className="absolute inset-y-0 right-0 max-w-full flex z-10">
                <div data-testid="cart-drawer" className="w-screen max-w-md bg-[#F7F7F4] shadow-2xl flex flex-col">
                    <div className="px-6 py-8 border-b border-[#0f2A44]/5 flex items-center justify-between">
                        <h2 className="font-playfair text-2xl text-[#0f2A44]">Sua Sacola</h2>
                        <button 
                            data-testid="cart-drawer-close"
                            onClick={onClose} 
                            aria-label="Fechar Sacola" 
                            className="text-[#0f2A44]/40 hover:text-[#0f2A44] focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#C9A24D] rounded"
                        >
                            <X size={24} />
                        </button>
                    </div>

                    <div className="flex-1 overflow-y-auto px-6 py-4">
                        {cartItems.length === 0 ? (
                            <div data-testid="empty-cart-message" className="h-full flex flex-col items-center justify-center text-center">
                                <ShoppingBag size={48} className="text-[#0f2A44]/10 mb-4" />
                                <p className="font-lato text-sm text-[#0f2A44]/50 uppercase tracking-widest">Sua sacola está vazia</p>
                            </div>
                        ) : (
                            <div data-testid="cart-items-list" className="space-y-6">
                                {cartItems.map((item) => (
                                    <div
                                        key={`${item.id}-${item.variantId}`}
                                        data-testid={`cart-item-${item.id}`}
                                        onClick={() => { onClose(); navigate(buildProductPath(item.slug)); }}
onKeyDown={(event) => {
              if (event.key === 'Enter' || event.key === ' ') {
                                                onClose(); navigate(buildProductPath(item.slug));
                                            }
                                        }}
                                        tabIndex={0}
                                        role="link"
                                        aria-label={`Ver detalhes de ${item.name}`}
                                        className="flex gap-4 group cursor-pointer hover:bg-white p-2 -mx-2 rounded transition-colors"
                                    >
                                        <div className="w-20 h-24 bg-[#F7F7F4] flex-shrink-0 overflow-hidden block">
                                            <img
                                                src={getImageUrl(item.images?.[0] || '')}
                                                alt={item.name}
                                                className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                                                onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => { event.currentTarget.src = '/images/default.webp'; }}
                                            />
                                        </div>
                                        <div className="flex-1 flex flex-col">
                                            <h3 className="font-playfair text-[#0f2A44] text-sm mb-1 line-clamp-2 group-hover:underline decoration-1 underline-offset-2">{item.name}</h3>
                                            <p className="font-lato text-xs text-[#C9A24D] mb-3">
                                                {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.price)}
                                            </p>
                                            <div className="flex items-center justify-between mt-auto">
                                                <div className="flex items-center border border-[#0f2A44]/10 bg-white" onClick={(event) => event.stopPropagation()}>
                                                    <button 
                                                        data-testid="quantity-decrement"
                                                        onClick={() => updateQuantity(item.id, item.quantity - 1, item.variantId)} 
                                                        className="px-2 py-1 text-[#0f2A44] hover:bg-gray-100 transition-colors"
                                                        aria-label={`Diminuir quantidade de ${item.name}`}
                                                    >-</button>
                                                    <span data-testid="quantity-value" className="px-2 text-xs font-lato" aria-live="polite">{item.quantity}</span>
                                                    <button 
                                                        data-testid="quantity-increment"
                                                        onClick={() => updateQuantity(item.id, item.quantity + 1, item.variantId)} 
                                                        className="px-2 py-1 text-[#0f2A44] hover:bg-gray-100 transition-colors"
                                                        aria-label={`Aumentar quantidade de ${item.name}`}
                                                    >+</button>
                                                </div>
                                                <button 
                                                    data-testid="remove-item-button"
                                                    onClick={(event) => { event.stopPropagation(); removeItem(item.id, item.variantId); }} 
                                                    aria-label={`Remover ${item.name}`} 
                                                    className="text-[#0f2A44]/30 hover:text-red-800 transition-colors z-10 relative p-1 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-red-500 rounded"
                                                >
                                                    <Trash2 size={16} />
                                                </button>
                                            </div>
                                        </div>
                                    </div>
                                ))}
                            </div>
                        )}
                    </div>

                    {cartItems.length > 0 && (
                        <div className="px-6 py-6 bg-white border-t border-[#0f2A44]/5 space-y-6">
                            {/* Cálculo de Frete */}
                            <div className="space-y-3">
                                <div className="flex items-center justify-between">
                                    <span className="font-lato text-[10px] uppercase tracking-[0.2em] text-[#0f2A44]/60">Calcular Frete</span>
                                    {shippingOptions.length > 0 && (
                                        <button onClick={() => { setCepCode(''); setShippingOptions([]); setShippingSelected(null); setFreeShippingThreshold(null); }} className="text-[9px] uppercase text-[#C9A24D]">Limpar</button>
                                    )}
                                </div>
                                <div className="flex gap-2">
                                    <input
                                        data-testid="shipping-cep-input"
                                        type="text"
                                        placeholder="00000-000"
                                        aria-label="CEP para cálculo de frete"
value={cepCode}
        onChange={(event: ChangeEvent<HTMLInputElement>) => setCepCode(event.target.value.replace(/\D/g, '').replace(/(\d{5})(\d)/, '$1-$2').substring(0, 9))}
                                        className="flex-1 border border-[#0f2A44]/10 px-3 py-2 font-lato text-xs focus:border-[#C9A24D] outline-none"
                                    />
                                    <Button
                                        data-testid="calculate-shipping-button"
                                        onClick={handleCalculateShipping}
                                        isLoading={calculateLoading}
                                        disabled={cepCode.length < 9}
                                        className="px-4 py-2"
                                    >
                                        Calcular
                                    </Button>
                                </div>

                                {shippingError && <p className="text-red-500 text-[10px] font-lato">{shippingError}</p>}

                                {shippingOptions.length > 0 && (
                                    <div className="space-y-2 pt-2 max-h-60 overflow-y-auto custom-scrollbar pr-1">
{shippingOptions.map((option, index) => (
          <label key={index} className={`flex items-center justify-between p-3 border cursor-pointer transition-all ${shippingSelected?.provider === option.provider ? 'border-[#C9A24D] bg-[#C9A24D]/5' : 'border-[#0f2A44]/5'}`}>
            <div className="flex items-center gap-3">
              <input
                type="radio"
                name="shipping"
                className="hidden"
                checked={shippingSelected?.provider === option.provider}
                onChange={() => setShippingSelected(option)}
              />
              <div className="flex flex-col">
                <span className="font-lato text-[10px] font-bold uppercase">{option.provider}</span>
                <span className="font-lato text-[9px] text-[#0f2A44]/40">{option.days} dias úteis</span>
              </div>
            </div>
            <span className="font-lato text-xs font-bold text-[#0f2A44]">
              {option.free ? <span className="text-green-600">Grátis</span> : new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(option.price)}
                                                </span>
                                            </label>
                                        ))}
                                    </div>
                                )}
                            </div>

                            <div className="border-t border-[#0f2A44]/5 pt-6 space-y-2">
                                <div className="flex justify-between">
                                    <span className="font-lato text-[10px] uppercase tracking-[0.2em] text-[#0f2A44]/60">Subtotal</span>
                                    <span data-testid="cart-subtotal" className="font-lato text-xs text-[#0f2A44]">
                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(subtotal)}
                                    </span>
                                </div>
                                {hasJ3Flex && (
                                    <FreeShippingProgress subtotal={subtotal} freeShippingThreshold={freeShippingThreshold} currentShipping={shippingSelected} />
                                )}
                                {shippingSelected && (
                                    <div className="flex justify-between">
                                        <span className="font-lato text-[10px] uppercase tracking-[0.2em] text-[#0f2A44]/60">Frete ({shippingSelected.provider})</span>
                                        <span data-testid="cart-shipping" className="font-lato text-xs text-[#0f2A44]">
                                            {shippingSelected.free ? <span className="text-green-600">Grátis</span> : new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(shippingSelected.price)}
                                        </span>
                                    </div>
                                )}
                                <div className="flex justify-between pt-2">
                                    <span className="font-lato text-[10px] uppercase tracking-[0.2em] font-bold text-[#0f2A44]">Total</span>
                                    <span data-testid="cart-total" className="font-lato font-bold text-[#0f2A44] text-lg">
                                        {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(subtotal + (shippingSelected?.price || 0))}
                                    </span>
                                </div>
                            </div>

                            <Button
                                data-testid="checkout-button"
                                onClick={() => {
                                    onClose();
                                    navigate('/checkout', { state: { shippingSelected, cep: cepCode } });
                                }}
                                className="w-full py-4 group"
                                aria-label="Ir para o checkout e finalizar compra"
                            >
                                Finalizar Compra
                                <ArrowRight size={16} className="group-hover:translate-x-1 transition-transform" />
                            </Button>
                        </div>
                    )}

                </div>
            </div>
        </div>
    );
};

export default CartDrawer;
