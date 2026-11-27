import React, { useState, useEffect, useRef, useCallback, useMemo } from 'react';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import { ChevronLeft, CreditCard, Truck, Check, CheckCircle, AlertCircle, Loader2, AlertTriangle, Pencil, Trash2 } from 'lucide-react';
import { cartService } from '../services/cartService';
import { authService } from '../services/authService';
import { orderService, configService } from '../services/orderService';
import cardService from '../services/cardService';
import marketingService from '../services/marketingService';
import { getImageUrl, resolveMainMedia } from '../utils/imageUtils';
// Ícones de pagamento empacotados pelo Vite (sobem com o bundle; sem depender de /public).
import visaIcon from '../assets/payments/visa.svg';
import mastercardIcon from '../assets/payments/mastercard.svg';
import pixIcon from '../assets/payments/pix.svg';
import { trackBeginCheckout, trackPurchase } from '../utils/gtag';
import { renderCustomerReviewsOptIn, estimatedDeliveryDate } from '../utils/googleCustomerReviews';
import { getUTM } from '../utils/utm';
import SEO from '../components/SEO';
import Breadcrumbs from '../components/Breadcrumbs';
import { useMercadoPago } from '../hooks/useMercadoPago';
import CheckoutCardForm, { CheckoutCardFormHandle } from '../components/checkout/CheckoutCardForm';
import { User, Address, Card, Coupon, ShippingOption, CartItem, CreateOrderData, CheckoutResponse, InstallmentOption } from '../types';
import PixPaymentDisplay from '../components/checkout/PixPaymentDisplay';
import { getFriendlyPaymentError, extractFieldErrors } from '../utils/paymentUtils';
import { validateCheckoutForm } from '../utils/checkoutValidation';
import { calculateCouponDiscount, calculateFinalTotal, calculatePixDiscount, calculateInstallmentInterest, CartItemForTotals } from '../utils/checkoutCalculations';
import { filterShippingOptions, J3FLEX_PROVIDER_CODE } from '../utils/shippingUtils';
import { buildProductPath } from '../utils/productUtils';
import FreeShippingProgress from '../components/FreeShippingProgress';
import { useToast } from '../context/ToastContext';

interface CheckoutFormData {
    email: string;
    nomeCompleto: string;
    tipoDocumento: 'CPF' | 'CNPJ';
    documento: string;
    cep: string;
    rua: string;
    numero: string;
    complemento: string;
    bairro: string;
    cidade: string;
    estado: string;
    metodoPagamento: 'pix' | 'card';
    telefone: string;
    saveAddress: boolean;
    saveCard: boolean;
    labelEndereco?: string;
}

// Validação de documento via backend (Fase 7)
// const _validateDocumentBackend = ...

// Máscaras visuais
const maskCEP = (value: string) => value.replace(/\D/g, '').replace(/^(\d{5})(\d)/, '$1-$2').substring(0, 9);
const maskCPF = (value: string) => value.replace(/\D/g, '').replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d)/, '$1.$2').replace(/(\d{3})(\d{1,2})$/, '$1-$2').substring(0, 14);
const maskCNPJ = (value: string) => {
    const clean = value.replace(/[^0-9A-Za-z]/g, '').toUpperCase();
    if (clean.length <= 2) return clean;
    if (clean.length <= 5) return clean.replace(/^([0-9A-Z]{2})/, '$1.');
    if (clean.length <= 8) return clean.replace(/^([0-9A-Z]{2})([0-9A-Z]{3})/, '$1.$2.');
    if (clean.length <= 12) return clean.replace(/^([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})/, '$1.$2.$3/');
    return clean.replace(/^([0-9A-Z]{2})([0-9A-Z]{3})([0-9A-Z]{3})([0-9A-Z]{4})([0-9]{0,2})/, '$1.$2.$3/$4-$5').substring(0, 18);
};
const maskPhone = (value: string) => {
    value = value.replace(/\D/g, '');
    if (value.length <= 10) {
        return value.replace(/(\d{2})(\d)/, '($1) $2').replace(/(\d{4})(\d)/, '$1-$2').substring(0, 14);
    }
    return value.replace(/(\d{2})(\d)/, '($1) $2').replace(/(\d{5})(\d)/, '$1-$2').substring(0, 15);
};

const CheckoutPage: React.FC = () => {
    const location = useLocation();
    const navigate = useNavigate();
    const { shippingSelected, cep } = (location.state as { shippingSelected?: ShippingOption; cep?: string }) || {};

    const [cart, setCart] = useState<CartItem[]>([]);
    const [loading, setLoading] = useState<boolean>(false);
    const [successOrder, setSuccessOrder] = useState<CheckoutResponse | null>(null);
    const [couponCode, setCouponCode] = useState<string>('');
    const [appliedCoupon, setAppliedCoupon] = useState<Coupon | null>(null);
    const [couponError, setCouponError] = useState<string>('');
    const [validatingCoupon, setValidatingCoupon] = useState<boolean>(false);
    const [showCouponSuccess, setShowCouponSuccess] = useState<boolean>(false);
    const couponSuccessTimeoutRef = useRef<NodeJS.Timeout | null>(null);

    // Simplificado para evitar parse repetitivo
    const user: Partial<User> = JSON.parse(localStorage.getItem('user') || '{}');

    const [formData, setFormData] = useState<CheckoutFormData>({
        email: user.email || '',
        nomeCompleto: user.name || '',
        cep: cep || '',
        rua: '',
        numero: '',
        complemento: '',
        bairro: '',
        cidade: '',
        estado: '',
        metodoPagamento: 'pix',
        telefone: user.cellphone || '',
        tipoDocumento: (user.documentType as 'CPF' | 'CNPJ') || 'CPF',
        documento: user.document || '',
        saveAddress: false,
        saveCard: false,
        labelEndereco: ''
    });

    const [isEditingAddress, setIsEditingAddress] = useState<boolean>(false);

    const [formErrors, setFormErrors] = useState<Record<string, string>>({});

    // Mensagens exibidas no banner do topo quando o envio é bloqueado por campos
    // obrigatórios ausentes/inválidos (validação local ou 422 do backend).
    const [submitErrorMessages, setSubmitErrorMessages] = useState<string[]>([]);

    const [savedAddresses, setSavedAddresses] = useState<Address[]>([]);
    const [selectedAddressId, setSelectedAddressId] = useState<string | null>(null);
    const [isAddingNewAddress, setIsAddingNewAddress] = useState<boolean>(true); // Sempre true por padrão para visitantes
    const [savedCards, setSavedCards] = useState<Card[]>([]);
    const [selectedCardId, setSelectedCardId] = useState<string | null>(null);
    const [isAddingNewCard, setIsAddingNewCard] = useState<boolean>(true);
    const [shippingOptions, setShippingOptions] = useState<ShippingOption[]>([]);
    const [shippingLoading, setShippingLoading] = useState<boolean>(false);
    const [currentShipping, setCurrentShipping] = useState<ShippingOption | null>(shippingSelected || null);
    const [configMissing, setConfigMissing] = useState<{ mp: boolean; shipping: boolean }>({ mp: false, shipping: false });
    const [freeShippingThreshold, setFreeShippingThreshold] = useState<number | null>(null);

  const { addToast } = useToast();
  const { loading: mpLoading, isConfigured, error: mpError, config } = useMercadoPago();
  const successRef = useRef<HTMLDivElement>(null);
  const reviewsOptInFiredRef = useRef<boolean>(false);
    const [isPaid, setIsPaid] = useState<boolean>(false);

  // Ref para o CheckoutCardForm — expõe getToken() via useImperativeHandle
  const checkoutCardFormRef = useRef<CheckoutCardFormHandle>(null);

  const [showCvvModal, setShowCvvModal] = useState<boolean>(false);
  const [cvv, setCvv] = useState<string>('');

  // Installment state delegated to Mercado Pago
  const [installmentOptions, setInstallmentOptions] = useState<InstallmentOption[]>([]);
  const [selectedInstallments, setSelectedInstallments] = useState<number | null>(null);
  const [fetchingInstallments, setFetchingInstallments] = useState<boolean>(false);
  // payment_method_id (bandeira: visa/master/elo...) detectado pelo BIN via API de parcelas.
  // O token do createCardToken não traz esse campo, mas o backend exige ele para validar
  // parcelas > 1 (PaymentService.validateInstallments → MP installments).
  const [detectedPaymentMethodId, setDetectedPaymentMethodId] = useState<string | null>(null);

    // Cálculos de preço — fórmula compartilhada com o backend (OrderService.createOrder).
    // Testes em src/utils/checkoutCalculations.test.ts congelam os cenários acumulativos.
    const subtotal = Array.isArray(cart) ? cart.reduce((accumulator, item) => accumulator + (item.price * item.quantity), 0) : 0;
    const discount = calculateCouponDiscount(cart as CartItemForTotals[], appliedCoupon);
    const effectivePixDiscountPercent = config?.pix?.discountPercent ?? 0;
    // Guest checkout: o desconto PIX é universal — vale para visitantes e logados.
    const pixDiscount = calculatePixDiscount(subtotal, formData.metodoPagamento, effectivePixDiscountPercent, true);
    const total = calculateFinalTotal(subtotal, currentShipping?.price || 0, discount, pixDiscount);
    const hasJ3Flex = shippingOptions.some(option => option.providerCode === J3FLEX_PROVIDER_CODE);

  // Cálculo de juros do parcelamento — baseado na opção selecionada
  // Retorna 0 se não houver juros (à vista ou sem taxa)
  const installmentInterest = useMemo(
    () => calculateInstallmentInterest(total, selectedInstallments, installmentOptions),
    [total, selectedInstallments, installmentOptions]
  );

  const totalWithInterest = total + installmentInterest;

    /**
     * Atualiza a quantidade de um item no carrinho.
     * Valida limites (1-99) e atualiza o estado local.
     */
    const updateCartItemQuantity = async (productId: string, newQty: number, variantId: string) => {
        if (newQty < 1 || newQty > 99) return;
        try {
            const updated = await cartService.updateQuantity(productId, newQty, variantId);
            setCart(updated);
        } catch (error) {
            console.error('[CheckoutPage] Error updating quantity:', error);
        }
    };

    /**
     * Remove um item do carrinho por productId e variantId.
     */
    const removeCartItem = async (productId: string, variantId: string) => {
        try {
            const updated = await cartService.remove(productId, variantId);
            setCart(updated);
        } catch (error) {
            console.error('[CheckoutPage] Error removing item:', error);
        }
    };

    /**
     * Calcula opções de frete para o CEP informado e ajusta o frete atualmente selecionado.
     * Espera: string CEP (>= 8 dígitos) e lê itens do cart via cartService.
     * Retorna: void (atualiza shippingOptions, currentShipping e configMissing.shipping).
     *
     * Usa updater funcional em setCurrentShipping para NÃO depender de `currentShipping`
     * no array de deps — caso contrário a identidade do callback mudaria a cada cálculo
     * e qualquer useEffect que o tivesse como dep entraria em loop infinito.
     */
    const handleCalculateShipping = useCallback(async (targetCep: string) => {
        if (!targetCep || targetCep.length < 8) return;
        setShippingLoading(true);
        try {
            const items = await cartService.get();
            const { options, freeShippingThreshold: shippingThreshold } = await orderService.calculateShipping(targetCep, items);
            setFreeShippingThreshold(shippingThreshold);
            const isMissing = options.some(order => order.provider === 'CONFIG_MISSING');
            if (isMissing) {
                setConfigMissing(prev => ({ ...prev, shipping: true }));
            } else {
                setConfigMissing(prev => ({ ...prev, shipping: false }));
            }

            const displayOptions = isMissing ? [] : filterShippingOptions(options);
            setShippingOptions(displayOptions);

            // Prioridade do J3Flex: a lista já vem ordenada com a entrega local
            // primeiro (e so com ela quando ha frete gratis), entao selecionar o
            // primeiro item garante o J3Flex como escolha padrao. Se a opcao
            // anterior deixou de existir (ex.: J3Flex passou a ser gratis e as
            // transportadoras sumiram da lista), volta para a primeira opcao em
            // vez de deixar o checkout sem frete selecionado.
            setCurrentShipping(prevShipping => {
                if (prevShipping) {
                    const stillAvailable = displayOptions.find(order => order.id === prevShipping.id);
                    if (stillAvailable) return stillAvailable;
                }
                return displayOptions.length > 0 ? displayOptions[0] : null;
            });
        } catch (shippingError) {
            console.error(shippingError);
        } finally {
            setShippingLoading(false);
        }
    }, []);

    const handleSelectAddress = useCallback((addr: Address) => {
        const normalizedCep = addr.zipCode.replace(/\D/g, '');
        setSelectedAddressId(addr.id || null);
        setIsAddingNewAddress(false);
        setIsEditingAddress(false);
        setFormData(prev => ({
            ...prev,
            rua: addr.street,
            numero: addr.number,
            complemento: addr.complement || '',
            bairro: addr.neighborhood,
            cidade: addr.city,
            estado: addr.state,
            cep: normalizedCep,
            labelEndereco: addr.label || ''
        }));
        handleCalculateShipping(normalizedCep);
    }, [handleCalculateShipping]);

    /**
     * Inicializa o checkout: carrega usuário, carrinho, endereços, cartões e calcula
     * frete inicial. Espera: nada (lê de location.state e localStorage). Retorna: void.
     *
     * Estável via useCallback: depende apenas de callbacks já estáveis e do CEP vindo
     * da navegação. Mudanças subsequentes de CEP digitado pelo usuário são tratadas
     * em handleInputChange (que chama handleCalculateShipping diretamente).
     */
    const initCheckout = useCallback(async () => {
        // Recarregar dados do usuário da API para garantir que temos o perfil completo
        const updatedUser = await authService.fetchMe(true);
        const checkoutUser = updatedUser || JSON.parse(localStorage.getItem('user') || '{}');

        const currentCart = await cartService.get();
        setCart(currentCart);

        // GA4: Evento begin_checkout
        if (currentCart.length > 0) {
            const cartTotal = currentCart.reduce((accumulated: number, item: CartItem) => accumulated + (item.price * item.quantity), 0);
            trackBeginCheckout(
                currentCart.map((item: CartItem) => ({
                    item_id: item.id,
                    item_name: item.name,
                    price: item.price,
                    quantity: item.quantity,
                })),
                cartTotal,
            );
        }

        if (checkoutUser.id) {
            setFormData(prev => ({
                ...prev,
                email: checkoutUser.email || prev.email,
                nomeCompleto: checkoutUser.name || prev.nomeCompleto,
                telefone: checkoutUser.cellphone || prev.telefone,
                tipoDocumento: (checkoutUser.documentType as 'CPF' | 'CNPJ') || prev.tipoDocumento,
                documento: checkoutUser.document || prev.documento
            }));

            try {
                const addresses = await authService.address.get();
                setSavedAddresses(addresses);
                if (addresses.length > 0) {
                    setIsAddingNewAddress(false);
                    // Quando o CEP vem do CartDrawer via state, NÃO auto-seleciona
                    // endereço salvo para evitar request duplicado de frete.
                    if (!cep) {
                        const defaultAddress = addresses.find((addr) => addr.isDefault);
                        if (defaultAddress) {
                            handleSelectAddress(defaultAddress);
                        } else {
                            handleSelectAddress(addresses[0]);
                        }
                    }
                }

                const cards = await authService.cards.get() as Card[];
                setSavedCards(cards);
                if (cards.length > 0) {
                    setIsAddingNewCard(false);
                    setSelectedCardId(cards[0].id);
                }
            } catch (addrLoadError) {
                console.error(addrLoadError);
            }
        }

        if (cep) {
            handleCalculateShipping(cep);
        }
    }, [cep, handleCalculateShipping, handleSelectAddress]);

    useEffect(() => {
        initCheckout();
        const handleCartChange = () => initCheckout();
        window.addEventListener('cart-updated', handleCartChange);
        return () => window.removeEventListener('cart-updated', handleCartChange);
    }, [initCheckout]);

    // Scroll para o topo da mensagem de sucesso quando o pedido for criado
    useEffect(() => {
        if (successOrder) {
            const timer = setTimeout(() => {
                if (successRef.current) {
                    successRef.current.scrollIntoView({ behavior: 'smooth', block: 'start' });
                }
            }, 300);
            return () => clearTimeout(timer);
        }
    }, [successOrder]);

    // Rola até o topo da página quando o banner de erros aparece, para garantir que
    // ele fique visível. Não usamos scrollIntoView no banner porque a barra sticky do
    // topo (App.tsx: banners + Header) o encobriria — em top:0 a barra volta à posição
    // natural e o banner aparece logo abaixo dela.
    useEffect(() => {
        if (submitErrorMessages.length === 0) return;
        window.scrollTo({ top: 0, behavior: 'smooth' });
    }, [submitErrorMessages]);

    // Scroll suave ao selecionar o método de pagamento no formulário
    useEffect(() => {
        if (formData.metodoPagamento === 'pix' && !successOrder) {
            // Pequeno feedback visual ao selecionar PIX
            const paymentSection = document.getElementById('payment-section');
            if (paymentSection) {
                // Não scrolla tudo, apenas garante que a seção está visível
                // paymentSection.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            }
        }
    }, [formData.metodoPagamento, successOrder]);

// Polling de status para PIX (apenas usuários logados: GET /api/orders/{id}
// exige autenticação). O visitante acompanha a confirmação pelo e-mail informado.
useEffect(() => {
  let intervalId: ReturnType<typeof setTimeout>;
  if (successOrder && formData.metodoPagamento === 'pix' && !isPaid && !!user.id) {
            intervalId = setInterval(async () => {
                try {
                    const orderId = String(successOrder.orderId);
                    const updatedOrder = await orderService.getOrderById(orderId);
                    if (updatedOrder.status === 'PAID') {
                        setIsPaid(true);
                        clearInterval(intervalId);
                    }
                } catch (pollError) {
  console.error(pollError);
                }
            }, 5000); // Poll a cada 5 segundos
        }

        return () => {
            if (intervalId) clearInterval(intervalId);
        };
    }, [successOrder, isPaid, formData.metodoPagamento, user.id]);

    // Google Avaliações do Consumidor: dispara o opt-in uma única vez quando o
    // pagamento está confirmado (cartão = pedido criado; PIX = pago no polling).
    // A data estimada de entrega usa o prazo (dias úteis) do frete escolhido.
    useEffect(() => {
        if (!successOrder || reviewsOptInFiredRef.current) return;
        const paymentConfirmed = formData.metodoPagamento !== 'pix' || isPaid;
        if (!paymentConfirmed) return;

        reviewsOptInFiredRef.current = true;
        renderCustomerReviewsOptIn({
            orderId: String(successOrder.orderId),
            email: formData.email,
            estimatedDeliveryDate: estimatedDeliveryDate(currentShipping?.days ?? 7),
        });
    }, [successOrder, isPaid, formData.metodoPagamento, formData.email, currentShipping]);



  const handleFetchInstallments = useCallback(async (amount: number, bin?: string, paymentMethodId?: string) => {
    // Sem SDK inicializado ou sem valor a pagar (ex.: carrinho esvaziado após o
    // pedido concluído) não há o que parcelar. O backend rejeita amount <= 0 (422),
    // então nem disparamos a requisição.
    if (!isConfigured || amount <= 0) {
      setInstallmentOptions([]);
      setSelectedInstallments(null);
      setDetectedPaymentMethodId(null);
      return;
    }
    setFetchingInstallments(true);
    try {
      const installments = await configService.getInstallments(amount, bin, paymentMethodId);
      if (installments && installments.length > 0) {
        setInstallmentOptions(installments[0].payer_costs);
        setSelectedInstallments(installments[0].payer_costs.length > 0 ? installments[0].payer_costs[0].installments : null);
        setDetectedPaymentMethodId(installments[0].payment_method_id);
      } else {
        setInstallmentOptions([]);
        setSelectedInstallments(null);
        setDetectedPaymentMethodId(null);
      }
    } catch {
      setInstallmentOptions([]);
      setSelectedInstallments(null);
    } finally {
      setFetchingInstallments(false);
    }
  }, [isConfigured]);

  // Refs estáveis para que handleBinChange não dependa de state/props que mudam
  // frequentemente (total, handleFetchInstallments) — evita remount do iframe
  // no CheckoutCardForm quando o callback prop muda de referência.
  // Atribuição síncrona (sem useEffect) garante ref sempre atualizado.
  const totalRef = useRef(total);
  totalRef.current = total;
  const handleFetchInstallmentsRef = useRef(handleFetchInstallments);
  handleFetchInstallmentsRef.current = handleFetchInstallments;

  // Handler de BIN change — busca parcelas quando o usuário digita os 6 primeiros dígitos.
  // Refs estáveis garantem identidade fixa (deps = []) → prop onBinChange nunca muda
  // → CheckoutCardForm não remonta o iframe.
  const handleBinChange = useCallback((bin: string) => {
    handleFetchInstallmentsRef.current(totalRef.current, bin);
  }, []);

  // Efeito para buscar parcelas ao selecionar cartão salvo. Não roda após o pedido
  // concluído (successOrder) nem com total zerado — evita requisição inútil na
  // limpeza do carrinho pós-compra.
  useEffect(() => {
    if (!successOrder && !isAddingNewCard && selectedCardId && formData.metodoPagamento === 'card' && total > 0) {
      const card = savedCards?.find(category => category.id === selectedCardId);
      if (card) {
        handleFetchInstallments(total, undefined, card.payment_method?.id);
      }
    }
  }, [successOrder, selectedCardId, isAddingNewCard, formData.metodoPagamento, total, savedCards, handleFetchInstallments]);



    const handleEditAddress = (addr: Address) => {
        const normalizedCep = addr.zipCode.replace(/\D/g, '');
        setSelectedAddressId(addr.id || null);
        setIsAddingNewAddress(true);
        setIsEditingAddress(true);
        setFormData(prev => ({
            ...prev,
            rua: addr.street,
            numero: addr.number,
            complemento: addr.complement || '',
            bairro: addr.neighborhood,
            cidade: addr.city,
            estado: addr.state,
            cep: normalizedCep,
            labelEndereco: addr.label || ''
        }));
    };

    const validateCurrentCoupon = useCallback(async (code: string) => {
        // Guest checkout: public coupons also work for visitors. Without an
        // account, the checkout e-mail is the identity used by the per-user limit.
        if (!code || cart.length === 0) return;

        // The button stays enabled while the form is being filled; asking for the
        // e-mail here avoids the silent no-op that looked like a broken button.
        if (!user.id && !formData.email?.trim()) {
            setCouponError('Informe seu e-mail para aplicar o cupom.');
            setAppliedCoupon(null);
            return;
        }

        setValidatingCoupon(true);
        setCouponError('');
        try {
            const productIds = cart.map(item => item.id);
            const variantIds = cart.filter(item => item.variantId).map(item => item.variantId);
            const allIds = [...new Set([...productIds, ...variantIds])];

            const result = await marketingService.validateCoupon(code, user.id, subtotal, allIds, formData.metodoPagamento, formData.email);
            setAppliedCoupon(result);
            setCouponError('');
        } catch (error: unknown) {
            setCouponError(error instanceof Error ? error.message : 'Não foi possível validar o cupom. Tente novamente.');
            setAppliedCoupon(null);
        } finally {
            setValidatingCoupon(false);
        }
    }, [user.id, formData.email, cart, subtotal, formData.metodoPagamento]);

const handleApplyCoupon = () => {
  validateCurrentCoupon(couponCode);
};

/**
 * Removes the currently applied coupon from the checkout.
 * Resets appliedCoupon, couponCode and couponError states.
 * No API call is needed — coupon is only committed server-side at order creation.
 */
const handleRemoveCoupon = () => {
  setAppliedCoupon(null);
  setCouponCode('');
  setCouponError('');
};

  // Reatividade: Re-validar cupom automaticamente se o subtotal, quantidade de itens
  // ou método de pagamento mudar. A mudança de método de pagamento altera o cap
  // de desconto (25% para cartão, 30% para PIX), portanto o cupom deve ser
  // re-validado para garantir que o desconto não exceda o novo cap.
  // NÃO incluir validateCurrentCoupon nas deps: sua identidade muda a cada referência nova
  // de `cart` no useCallback original, o que dispararia re-validações redundantes a cada render.
  useEffect(() => {
    if (appliedCoupon) {
      validateCurrentCoupon(appliedCoupon.code);
    }
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [subtotal, cart.length, appliedCoupon?.code, formData.metodoPagamento]);

  // Auto-hide do banner de sucesso do cupom após 4 segundos
  useEffect(() => {
    if (appliedCoupon && !couponError) {
      setShowCouponSuccess(true);
      if (couponSuccessTimeoutRef.current) {
        clearTimeout(couponSuccessTimeoutRef.current);
      }
      couponSuccessTimeoutRef.current = setTimeout(() => {
        setShowCouponSuccess(false);
      }, 4000);
    } else {
      setShowCouponSuccess(false);
    }
    return () => {
      if (couponSuccessTimeoutRef.current) {
        clearTimeout(couponSuccessTimeoutRef.current);
      }
    };
  }, [appliedCoupon, couponError]);

    const handleInputChange = (event: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
        const { name, value } = event.target;

        if (name === 'telefone') {
            const formattedValue = value.replace(/\D/g, '').substring(0, 11);
            setFormData(prev => ({ ...prev, [name]: formattedValue }));
            return;
        }

        if (name === 'cep') {
            const formattedValue = value.replace(/\D/g, '').substring(0, 8);
            setFormData(prev => ({ ...prev, [name]: formattedValue }));

            if (formattedValue.length === 8) {
                // Validação e busca ViaCEP
                fetch(`https://viacep.com.br/ws/${formattedValue}/json/`)
                    .then(response => response.json())
                    .then(data => {
                        if (!data.erro) {
                            setFormData(prev => ({
                                ...prev,
                                rua: data.logradouro,
                                bairro: data.bairro,
                                cidade: data.localidade,
                                estado: data.uf
                            }));
                            setFormErrors(prev => {
                                const newErrors = { ...prev };
                                delete newErrors.cep;
                                return newErrors;
                            });
                            handleCalculateShipping(formattedValue);
                        } else {
                            setFormErrors(prev => ({ ...prev, cep: 'CEP não encontrado' }));
                        }
                    })
                    .catch(() => setFormErrors(prev => ({ ...prev, cep: 'Error fetching CEP' })));
            } else {
                setFormErrors(prev => {
                    const newErrors = { ...prev };
                    delete newErrors.cep;
                    return newErrors;
                });
            }
            return;
        }

        if (name === 'documento') {
            const formattedValue = value.replace(/\D/g, '');
            const maxLength = formData.tipoDocumento === 'CPF' ? 11 : 14;
            const finalVal = formattedValue.substring(0, maxLength);
            setFormData(prev => ({ ...prev, [name]: finalVal }));

            // Validação local removida - dependência total do backend no submit ou via validateDocumentBackend
            setFormErrors(prev => {
                const newErrors = { ...prev };
                delete newErrors.documento;
                return newErrors;
            });
            return;
        }

        if (name === 'tipoDocumento') {
            const docType = value as 'CPF' | 'CNPJ';
            setFormData(prev => ({ ...prev, tipoDocumento: docType, documento: '' }));
            setFormErrors(prev => {
                const newErrors = { ...prev };
                delete newErrors.documento;
                return newErrors;
            });
            return;
        }

        // Clear the coupon prompt as soon as the visitor supplies the e-mail.
        if (name === 'email' && couponError.includes('e-mail')) {
            setCouponError('');
        }

        setFormData(prev => ({ ...prev, [name]: value }));
    };

    // Obter valores formatados para exibição
    const getDisplayValue = (name: keyof CheckoutFormData): string => {
        const value = formData[name];
        if (typeof value !== 'string') return '';
        if (name === 'cep') return maskCEP(value);
        if (name === 'documento') return formData.tipoDocumento === 'CPF' ? maskCPF(value) : maskCNPJ(value);
        return value;
    };

 const handleSubmit = async (submitEvent: React.FormEvent) => {
 submitEvent.preventDefault();

 // Validação local de todos os campos obrigatórios ANTES de chamar a API.
 // Se algo faltar, exibe o banner do topo (com rolagem) e interrompe o envio.
 const validationMessages = validateCheckoutForm({
   email: formData.email,
   customerName: formData.nomeCompleto,
   phone: formData.telefone,
   document: formData.documento,
   zipCode: formData.cep,
   street: formData.rua,
   number: formData.numero,
   neighborhood: formData.bairro,
   city: formData.cidade,
   state: formData.estado,
   hasShipping: !!currentShipping,
   isAddingNewAddress,
 });
 if (validationMessages.length > 0) {
   setSubmitErrorMessages(validationMessages);
   return;
 }
 setSubmitErrorMessages([]);

 setLoading(true);
 try {
 const userId = user.id || user.googleId;

 // Validação de documento com o backend (Fase 7)
 if (formData.documento) {
 try {
 await orderService.validateDocument(formData.documento, formData.tipoDocumento);
 } catch (validationError: unknown) {
 const docError = validationError as { response?: { data?: { message?: string } } };
 throw new Error(docError.response?.data?.message || `${formData.tipoDocumento} inválido`);
            }
        }

            // 1. Salvar ou Atualizar endereço se solicitado (agenda de endereços)
            if ((formData.saveAddress || isEditingAddress) && isAddingNewAddress && userId) {
                const normalizedState = formData.estado.trim().toUpperCase();
                const normalizedCep = formData.cep.replace(/\D/g, '');

                const addrData: Address = {
                    label: formData.labelEndereco || 'Principal',
                    street: formData.rua.trim(),
                    number: formData.numero.trim(),
                    neighborhood: formData.bairro.trim(),
                    city: formData.cidade.trim(),
                    state: normalizedState,
                    zipCode: normalizedCep,
                    complement: formData.complemento?.trim() || ''
                };

                try {
                    if (isEditingAddress && selectedAddressId) {
                        await authService.address.update(selectedAddressId, addrData);
                        addToast("Endereço atualizado com sucesso!", 'success');
                    } else {
                        await authService.address.create(addrData);
                        addToast("Endereço salvo com sucesso!", 'success');
                    }
                    
                    // Recarregar endereços e sair do modo de adição/edição
                    const updatedAddresses = await authService.address.get();
                    setSavedAddresses(updatedAddresses);
                    setIsAddingNewAddress(false);
                    setIsEditingAddress(false);
                } catch (addrErr: unknown) {
                    console.error("Erro ao gerenciar endereço:", addrErr);
                    // Não trava o checkout se falhar em salvar na agenda, apenas avisa
                    addToast("Não foi possível salvar o endereço na sua agenda, mas o pedido continuará.", 'info');
                }
            }

            const utmData = getUTM();
            // 2. Preparar dados do pedido
            const order: CreateOrderData = {
                items: cart.map((cartItem) => ({ productId: cartItem.id, quantity: cartItem.quantity, variantId: cartItem.variantId })),
                email: formData.email,
                customerName: formData.nomeCompleto,
                shippingAddress: {
                    street: formData.rua,
                    number: formData.numero,
                    city: formData.cidade,
                    state: formData.estado,
                    zipCode: formData.cep,
                    neighborhood: formData.bairro,
                    complement: formData.complemento
                },
      shipping: {
        serviceId: currentShipping?.id ?? currentShipping?.provider,
        providerCode: currentShipping?.providerCode,
        price: currentShipping?.price,
        serviceName: currentShipping?.name,
        quoteId: currentShipping?.quoteId
      },
                paymentMethod: formData.metodoPagamento,
                saveCard: formData.saveCard,
                couponCode: appliedCoupon?.code,
                discount: discount + pixDiscount,
                saveAddress: formData.saveAddress,
                documentType: formData.tipoDocumento,
                documentNumber: formData.documento,
                utm_source: utmData?.utm_source,
                utm_medium: utmData?.utm_medium,
                utm_campaign: utmData?.utm_campaign,
                deviceId: window.MP_DEVICE_SESSION_ID,
                customerPhone: formData.telefone
            };

            // 3. Lógica de Pagamento
            if (formData.metodoPagamento === 'card') {
                if (!isAddingNewCard && selectedCardId) {
                    if (!cvv) {
                        setShowCvvModal(true);
                        setLoading(false);
                        return;
                    }
                    const selectedCard = (savedCards || []).find(category => category.id === selectedCardId);
                    order.cardId = selectedCardId;
                    order.paymentMethodId = selectedCard?.payment_method?.id || undefined;
                    order.securityCode = cvv;
                    order.installments = selectedInstallments ?? undefined;
                    
                    const result = await orderService.createOrder(order);
                    setSuccessOrder(result);
                    trackPurchase(
                        String(result.orderId),
                        cart.map((item: CartItem) => ({ item_id: item.id, item_name: item.name, price: item.price, quantity: item.quantity })),
                        total,
                        currentShipping?.price,
                        discount + pixDiscount,
                        appliedCoupon?.code,
                    );
                    await cartService.clear();
                    setCvv('');
      } else {
        // Cartão novo: tokeniza via CheckoutCardForm (SecureFields + createCardToken)
        const cardTokenData = await checkoutCardFormRef.current?.getToken();
        if (!cardTokenData) {
          // CheckoutCardForm já emitiu erro interno (formError state)
          setLoading(false);
          return;
        }

        // Se o usuário marcou "Salvar cartão", registra no MP/customer antes do pagamento
        if (formData.saveCard && user.id) {
          try {
            await cardService.saveCard(cardTokenData.token);
          } catch (saveCardError) {
            console.error('[Checkout] Falha ao salvar cartão — prosseguindo com pagamento:', saveCardError);
            addToast('Não foi possível salvar o cartão, mas o pagamento continuará.', 'info');
          }
        }

        order.paymentToken = cardTokenData.token;
        // O token do MP não devolve payment_method_id; usamos o detectado pelo BIN
        // (API de parcelas) como fonte confiável da bandeira do cartão.
        order.paymentMethodId = cardTokenData.paymentMethodId || detectedPaymentMethodId || undefined;
        order.installments = selectedInstallments ?? 1;

        const result = await orderService.createOrder(order);
                    setSuccessOrder(result);
                    trackPurchase(
                        String(result.orderId),
                        cart.map((item: CartItem) => ({ item_id: item.id, item_name: item.name, price: item.price, quantity: item.quantity })),
                        total,
                        currentShipping?.price,
                        discount + pixDiscount,
                        appliedCoupon?.code,
                    );
                    await cartService.clear();
                }
            } else {
                const result = await orderService.createOrder(order);
                setSuccessOrder(result);
                trackPurchase(
                    String(result.orderId),
                    cart.map((item: CartItem) => ({ item_id: item.id, item_name: item.name, price: item.price, quantity: item.quantity })),
                    total,
                    currentShipping?.price,
                    discount + pixDiscount,
                    appliedCoupon?.code,
                );
                await cartService.clear();
            }
 } catch (orderError: unknown) {
 // Erros de validação do backend (422) trazem o mapa `errors` com mensagens
 // pt-BR por campo — exibimos todas no banner do topo. Demais falhas (rede,
 // estoque, pagamento) continuam no toast.
 const backendFieldMessages = Object.values(extractFieldErrors(orderError));
 if (backendFieldMessages.length > 0) {
     setSubmitErrorMessages(backendFieldMessages);
 } else {
     addToast(getFriendlyPaymentError(orderError), 'error');
 }
            setCvv('');
        } finally {
            setLoading(false);
        }
    };

    if (successOrder) {
        return (
            <div className="min-h-screen bg-[var(--branco-off-white)] flex flex-col items-center justify-center p-4 text-center">
                <SEO title="Pedido Confirmado" noIndex={true} />
                <div ref={successRef} className="w-20 h-20 bg-green-100 rounded-full flex items-center justify-center text-green-600 mb-8 animate-bounce">
                    <CheckCircle size={40} />
                </div>
                
                {isPaid ? (
                    <div className="animate-in fade-in zoom-in duration-700">
                        <h1 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-4">Pagamento Confirmado!</h1>
                        <p className="font-lato text-base text-[var(--azul-profundo)]/60 mb-8 max-w-md">
                            Recebemos seu Axé! Seu pedido <strong>#{successOrder.orderId}</strong> já está sendo processado e você receberá atualizações por e-mail.
                        </p>
                    </div>
                ) : (
                    <>
                        <h1 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-4">Que o Axé te acompanhe!</h1>
                        <div className="max-w-md w-full mb-8">
                            {formData.metodoPagamento === 'pix' ? (
                                <div className="space-y-6">
                                    <p className="font-lato text-sm text-[var(--azul-profundo)]/60">
                                        Seu pedido <strong>#{successOrder.orderId}</strong> foi recebido com sucesso. 
                                        Para finalizar, realize o pagamento via PIX abaixo:
                                    </p>
<div className="w-full">
  <PixPaymentDisplay payment={successOrder.payment} />
</div>
                                </div>
                            ) : (
                                <p className="font-lato text-base text-[var(--azul-profundo)]/60">
                                    Seu pedido <strong>#{successOrder.orderId}</strong> foi recebido com sucesso.
                                    Você receberá um e-mail com os detalhes e o código de rastreio em breve.
                                </p>
                            )}
                        </div>
                    </>
                )}

                <Link to="/" className="bg-[var(--azul-profundo)] text-white px-10 py-4 font-lato text-xs uppercase tracking-widest hover:bg-[var(--dourado-suave)] transition-all">
                    Voltar para o Início
                </Link>
            </div>
        );
    }

    if (cart.length === 0 && !successOrder) {
        return (
            <div className="min-h-screen bg-[var(--branco-off-white)] flex flex-col items-center justify-center p-4">
                <SEO title="Checkout" noIndex={true} />
                <p className="font-playfair text-xl text-[var(--azul-profundo)] mb-8">Sua sacola está vazia.</p>
                <Link to="/loja-de-artigos-religiosos" className="text-[var(--dourado-suave)] font-lato text-xs uppercase tracking-widest border-b border-[var(--dourado-suave)]">Ir para a Loja</Link>
            </div>
        );
    }

    return (
        <div className="min-h-screen bg-[var(--branco-off-white)] pt-12 pb-24 px-4">
            <SEO title="Checkout" description="Finalize sua compra com segurança no Ateliê Filhos de Aruanda." noIndex={true} />

            {(configMissing.mp || configMissing.shipping || mpError) && (
                <div className="max-w-6xl mx-auto mb-12 p-6 border border-amber-200 bg-amber-50 flex items-start gap-4 animate-in fade-in slide-in-from-top-4">
                    <AlertCircle className="text-amber-600 shrink-0" size={20} />
                    <div>
                        <h3 className="font-lato text-xs font-bold uppercase tracking-widest text-amber-900 mb-1">Aviso do Sistema</h3>
                        <p className="font-lato text-xs text-amber-800/80 leading-relaxed">
                            Estamos finalizando os últimos ajustes técnicos em nosso checkout.
                            {(configMissing.mp || mpError) && " Os métodos de pagamento via Cartão e Mercado Pago estão temporariamente indisponíveis."}
                            {configMissing.shipping && " O categoryálculo de frete automático está em manutenção."}
                            <br />Pedimos desculpas pelo transtorno. Por favor, tente novamente em alguns instantes ou entre em contato com nosso suporte.
                        </p>
                    </div>
                </div>
            )}

            <div className="max-w-7xl mx-auto">
                {submitErrorMessages.length > 0 && (
                    <div
                        role="alert"
                        aria-live="assertive"
                        className="mb-8 p-6 border border-red-200 bg-red-50 flex items-start gap-4 animate-in fade-in slide-in-from-top-4"
                    >
                        <AlertCircle className="text-red-600 shrink-0" size={20} />
                        <div>
                            <h3 className="font-lato text-xs font-bold uppercase tracking-widest text-red-900 mb-1">
                                Não foi possível finalizar o pedido
                            </h3>
                            <p className="font-lato text-xs text-red-800/80 leading-relaxed mb-2">
                                Corrija os campos abaixo e tente novamente.
                            </p>
                            <ul className="list-disc list-inside space-y-0.5">
                                {submitErrorMessages.map((errorMessage) => (
                                    <li key={errorMessage} className="font-lato text-xs text-red-700">
                                        {errorMessage}
                                    </li>
                                ))}
                            </ul>
                        </div>
                    </div>
                )}

                <Breadcrumbs />

                <div className="flex flex-col lg:flex-row gap-16">
                    {/* Formulário */}
                    <div className="flex-[1.5] space-y-12">
                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">1</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Informações de Contato</h2>
                            </div>
                            <div className="grid grid-cols-1 md:grid-cols-12 gap-6">
                                <div className="md:col-span-12 lg:col-span-12 grid grid-cols-1 md:grid-cols-12 gap-6">
                                    <div className="md:col-span-6 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">
                                            E-mail para acompanhamento
                                        </label>
                                        <input
                                            type="email" name="email" required placeholder="exemplo@email.com"
                                            value={formData.email} onChange={handleInputChange}
                                            aria-label="E-mail para acompanhamento"
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                    <div className="md:col-span-6 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Telefone / WhatsApp</label>
                                        <input
                                            type="text" name="telefone" required placeholder="(00) 00000-0000"
                                            value={maskPhone(formData.telefone)} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                </div>
                                <div className="md:col-span-12 space-y-1.5 group">
                                    <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">
                                        Nome Completo
                                    </label>
                                    <input
                                        type="text" name="nomeCompleto" required placeholder="Seu nome completo"
                                        value={formData.nomeCompleto} onChange={handleInputChange}
                                        className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                    />
                                </div>
                                <div className="md:col-span-12 grid grid-cols-12 gap-4">
                                    <div className="col-span-4 space-y-1.5">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">
                                            Tipo
                                        </label>
                                        <select
                                            name="tipoDocumento"
                                            value={formData.tipoDocumento}
                                            onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-3 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] cursor-pointer hover:bg-gray-50 transition-colors"
                                        >
                                            <option value="CPF">CPF</option>
                                            <option value="CNPJ">CNPJ</option>
                                        </select>
                                    </div>
                                    <div className="col-span-8 space-y-1.5 group relative">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">
                                            {formData.tipoDocumento}
                                        </label>
                                        <input
                                            type="text" name="documento" required placeholder={formData.tipoDocumento === 'CPF' ? '000.000.000-00' : '00.000.000/0000-00'}
                                            value={getDisplayValue('documento')} onChange={handleInputChange}
                                            aria-invalid={!!formErrors.documento}
                                            aria-describedby={formErrors.documento ? "documento-error" : undefined}
                                            className={`w-full border ${formErrors.documento ? 'border-red-500' : 'border-[var(--azul-profundo)]/10'} bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200`}
                                        />
                                        {formErrors.documento && (
                                            <p id="documento-error" className="absolute -bottom-5 right-1 text-[10px] text-red-500 font-bold animate-in fade-in slide-in-from-top-1">
                                                {formErrors.documento}
                                            </p>
                                        )}
                                    </div>
                                </div>
                            </div>
                        </section>

                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">2</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Endereço de Entrega</h2>
                            </div>



                            {savedAddresses.length > 0 && (
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-8">
                                    {savedAddresses.map(addr => (
                                        <div
                                            key={addr.id}
                                            onClick={() => handleSelectAddress(addr)}
                                            className={`p-4 border cursor-pointer transition-all ${selectedAddressId === addr.id && !isAddingNewAddress ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/30'}`}
                                        >
                                            <div className="flex justify-between items-start mb-2">
                                                <div className="flex flex-col">
                                                    <span className="font-lato text-[10px] font-bold uppercase tracking-widest text-[var(--azul-profundo)]">{addr.label || `${addr.street}, ${addr.number}`}</span>
                                                    <p className="font-lato text-[10px] text-[var(--azul-profundo)]/40">{addr.street}, {addr.number}</p>
                                                </div>
                                                <div className="flex gap-2">
                                                    <button 
                                                        onClick={(event) => { event.stopPropagation(); handleEditAddress(addr); }}
                                                        className="p-1.5 hover:bg-gray-100 rounded-full transition-colors text-[var(--azul-profundo)]/40 hover:text-[var(--dourado-suave)]"
                                                        title="Editar endereço"
                                                    >
                                                        <Pencil size={12} />
                                                    </button>
                                                    {selectedAddressId === addr.id && !isAddingNewAddress && <Check size={14} className="text-[var(--dourado-suave)]" />}
                                                </div>
                                            </div>
                                            <p className="font-lato text-xs text-[var(--azul-profundo)]/60 line-clamp-1">{addr.city} - {addr.state}</p>
                                            <p className="font-lato text-[10px] text-[var(--azul-profundo)]/40 mt-1">{addr.zipCode}</p>
                                        </div>
                                    ))}
                                    <button
                                        onClick={() => {
                                            setIsAddingNewAddress(true);
                                            setIsEditingAddress(false);
                                            setSelectedAddressId(null);
                                            setFormData(prev => ({
                                                ...prev,
                                                rua: '',
                                                numero: '',
                                                bairro: '',
                                                complemento: '',
                                                cidade: '',
                                                estado: '',
                                                cep: ''
                                            }));
                                        }}
                                        className={`p-4 border border-dashed flex items-center justify-center gap-2 font-lato text-[10px] uppercase tracking-widest transition-all ${isAddingNewAddress ? 'border-[var(--dourado-suave)] text-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/20 text-[var(--azul-profundo)]/40 hover:border-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)]/60'}`}
                                    >
                                        + Novo Endereço
                                    </button>
                                </div>
                            )}

                                    {isAddingNewAddress && (
                                        <div className="grid grid-cols-1 md:grid-cols-12 gap-6 animate-in fade-in slide-in-from-top-4">
                                            <div className="md:col-span-12 border-b border-[var(--azul-profundo)]/5 pb-4 mb-2 flex items-center justify-between">
                                                <h3 className="font-playfair text-xl text-[var(--azul-profundo)]">
                                                    {isEditingAddress ? 'Editar Endereço' : 'Novo Endereço de Entrega'}
                                                </h3>
                                                {isEditingAddress && (
                                                    <button 
                                                        onClick={() => { setIsAddingNewAddress(false); setIsEditingAddress(false); setSelectedAddressId(null); }}
                                                        className="text-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)] font-lato text-[10px] uppercase tracking-widest transition-colors"
                                                    >
                                                        Cancelar Edição
                                                    </button>
                                                )}
                                            </div>
                                            <div className="md:col-span-12 space-y-1.5 group">
                                                <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Nome no Endereço (Ex: Casa, Trabalho)</label>
                                                <input
                                                    type="text" name="labelEndereco" required placeholder="Ex: Casa, Trabalho"
                                                    value={formData.labelEndereco} onChange={handleInputChange}
                                                    className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                                />
                                            </div>
                                    <div className="md:col-span-4 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">CEP</label>
                                        <input
                                            type="text" name="cep" required placeholder="00000-000"
                                            value={getDisplayValue('cep')} onChange={handleInputChange}
                                            className={`w-full border ${formErrors.cep ? 'border-red-500' : 'border-[var(--azul-profundo)]/10'} bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200`}
                                        />
                                        <div className="min-h-[16px] mt-1 pr-1">
                                            {formErrors.cep && <p className="text-[10px] text-red-500 font-bold animate-in fade-in slide-in-from-top-1 text-right">{formErrors.cep}</p>}
                                        </div>
                                    </div>
                                    <div className="md:col-span-8 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Rua / Logradouro</label>
                                        <input
                                            type="text" name="rua" required placeholder="Nome da rua"
                                            value={formData.rua} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                    <div className="md:col-span-3 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Nº</label>
                                        <input
                                            type="text" name="numero" required placeholder="123"
                                            value={formData.numero} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                    <div className="md:col-span-5 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Bairro</label>
                                        <input
                                            type="text" name="bairro" required placeholder="Bairro"
                                            value={formData.bairro} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                    <div className="md:col-span-4 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Complemento</label>
                                        <input
                                            type="text" name="complemento" placeholder="Apto, Bloco..."
                                            value={formData.complemento} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                    <div className="md:col-span-9 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Cidade</label>
                                        <input
                                            type="text" name="cidade" required placeholder="Cidade"
                                            value={formData.cidade} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                        />
                                    </div>
                                    <div className="md:col-span-3 space-y-1.5 group">
                                        <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">UF</label>
                                        <input
                                            type="text" name="estado" required placeholder="UF"
                                            value={formData.estado} onChange={handleInputChange}
                                            className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200 uppercase"
                                        />
                                    </div>
                                    {user.id && (
                                        <label className="md:col-span-12 flex items-center gap-2 cursor-pointer mt-4">
                                            <input
                                                type="checkbox"
                                                checked={formData.saveAddress}
                                                onChange={(event) => setFormData(prev => ({ ...prev, saveAddress: event.target.checked }))}
                                                className="accent-[var(--azul-profundo)]"
                                            />
                                            <span className="font-lato text-[10px] uppercase tracking-widest text-[var(--azul-profundo)]/60">Salvar este endereço para futuras compras</span>
                                        </label>
                                    )}
                                </div>
                            )}
                        </section>

                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">3</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Escolha o Frete</h2>
                            </div>

                            {shippingLoading ? (
                                <div className="flex items-center gap-3 text-[var(--azul-profundo)]/40 p-8 border border-dashed border-[var(--azul-profundo)]/10">
                                    <Loader2 size={16} className="animate-spin" />
                                    <span className="font-lato text-xs uppercase tracking-widest">Calculando opções de frete...</span>
                                </div>
                            ) : shippingOptions.length > 0 ? (
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 max-h-[400px] overflow-y-auto custom-scrollbar pr-2">
                                    {shippingOptions.map((option, index) => (
                                        <label
                                            key={index}
                                            className={`flex items-center justify-between p-6 border cursor-pointer transition-colors ${currentShipping?.provider === option.provider ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/30'}`}
                                        >
                                            <div className="flex items-center gap-4">
                                                <input
                                                    type="radio"
                                                    name="shipping"
                                                    checked={currentShipping?.provider === option.provider}
                                                    onChange={() => setCurrentShipping(option)}
                                                    className="accent-[var(--azul-profundo)]"
                                                />
                                                <div className="flex flex-col">
                                                    <span className="font-lato text-sm font-bold uppercase tracking-widest text-[var(--azul-profundo)]">{option.provider}</span>
                                                    <span className="font-lato text-[10px] text-[var(--azul-profundo)]/40">{option.days} dias úteis</span>
                                                </div>
                                            </div>
                                            <span className="font-lato text-sm font-bold text-[var(--azul-profundo)]">
                                                {option.free ? <span className="text-green-600">Grátis</span> : new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(option.price)}
                                            </span>
                                        </label>
                                    ))}
                                </div>
                            ) : (
                                <div className="bg-gray-50 p-8 border border-[var(--azul-profundo)]/5 flex flex-col items-center gap-4 text-center">
                                    <Truck size={32} className="text-[var(--azul-profundo)]/10" />
                                    <p className="font-lato text-xs text-[var(--azul-profundo)]/40 uppercase tracking-widest max-w-[200px]">
                                        {configMissing.shipping
                                            ? "Cálculo de frete em manutenção. Por favor, tente novamente mais tarde."
                                            : (formData.cep.length === 8 ? "Nenhuma opção de frete disponível para este CEP." : "Insira um CEP válido para ver as opções de frete.")
                                        }
                                    </p>
                                </div>
                            )}
                        </section>

                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">4</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Pagamento</h2>
                            </div>
                            {mpLoading ? (
                                <div className="p-8 flex justify-center">
                                    <Loader2 size={32} className="animate-spin text-[var(--dourado-suave)]" />
                                </div>
                            ) : (
                                <div className="space-y-4">
                                    {isConfigured && config?.pix.active && (
                                        <label className={`flex items-center gap-4 p-6 border cursor-pointer transition-colors ${formData.metodoPagamento === 'pix' ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/50'}`}>
                                            <input type="radio" name="metodoPagamento" value="pix" checked={formData.metodoPagamento === 'pix'} onChange={(event) => setFormData(prev => ({ ...prev, metodoPagamento: event.target.value as 'pix' | 'card' }))} className="accent-[var(--azul-profundo)]" />
                                            <div className="flex items-center gap-3">
                                                <div className="w-10 h-10 bg-white rounded flex items-center justify-center text-[var(--azul-profundo)] shadow-sm italic font-bold">PIX</div>
                                                <span className="font-lato text-sm font-bold uppercase tracking-widest text-[var(--azul-profundo)]">Pix com {effectivePixDiscountPercent}% de desconto</span>
                                            </div>
                                        </label>
                                    )}

                                    {isConfigured && config?.card.active && (
                                        <label className={`flex items-center gap-4 p-6 border cursor-pointer transition-colors ${formData.metodoPagamento === 'card' ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/50'}`}>
                                            <input type="radio" name="metodoPagamento" value="card" checked={formData.metodoPagamento === 'card'} onChange={(event) => setFormData(prev => ({ ...prev, metodoPagamento: event.target.value as 'pix' | 'card' }))} className="accent-[var(--azul-profundo)]" />
                                            <div className="flex items-center gap-3">
                                                <div className="w-10 h-10 bg-white rounded flex items-center justify-center text-[var(--azul-profundo)] shadow-sm">
                                                    <CreditCard size={20} />
                                                </div>
                                                <span className="font-lato text-sm font-bold uppercase tracking-widest text-[var(--azul-profundo)]">Cartão de Crédito</span>
                                            </div>
                                        </label>
                                    )}

                                    {isConfigured && !config?.pix.active && !config?.card.active && (
                                        <div className="bg-gray-50 p-8 border border-[var(--azul-profundo)]/5 flex flex-col items-center gap-4 text-center">
                                            <AlertTriangle size={32} className="text-[var(--azul-profundo)]/10" />
                                            <p className="font-lato text-xs text-[var(--azul-profundo)]/40 uppercase tracking-widest">
                                                Nenhum método de pagamento disponível no momento.
                                            </p>
                                        </div>
                                    )}

                                    {formData.metodoPagamento === 'card' && (
                                        <div className="space-y-4 animate-in fade-in slide-in-from-top-4">
                                            {savedCards.length > 0 && (
                                                <div className="grid grid-cols-1 gap-3">
                                                    {savedCards.map(card => (
                                                        <div
                                                            key={card.id}
                                                            onClick={() => { setSelectedCardId(card.id); setIsAddingNewCard(false); }}
                                                            className={`p-4 border flex items-center justify-between cursor-pointer transition-all ${selectedCardId === card.id && !isAddingNewCard ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white'}`}
                                                        >
                                                            <div className="flex items-center gap-4">
                                                                <div className="w-10 h-6 bg-gray-100 rounded flex items-center justify-center font-bold text-[8px] uppercase">{card.payment_method?.id || 'CARD'}</div>
                                                                <div>
                                                                    <p className="font-lato text-xs font-bold text-[var(--azul-profundo)]">**** **** **** {card.last_four_digits}</p>
                                                                    <p className="font-lato text-[10px] text-[var(--azul-profundo)]/40">Expira em {card.expiration_month}/{card.expiration_year}</p>
                                                                </div>
                                                            </div>
                                                            {selectedCardId === card.id && !isAddingNewCard && <Check size={14} className="text-[var(--dourado-suave)]" />}
                                                        </div>
                                                    ))}
                                                    <button
                                                        onClick={() => { setIsAddingNewCard(true); setSelectedCardId(null); }}
                                                        className={`p-4 border border-dashed flex items-center justify-center gap-2 font-lato text-[10px] uppercase tracking-widest transition-all ${isAddingNewCard ? 'border-[var(--dourado-suave)] text-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/20 text-[var(--azul-profundo)]/40 hover:border-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)]/60'}`}
                                                    >
                                                        + Novo Cartão
                                                    </button>
                                                </div>
                                            )}

            {isAddingNewCard && (
              <div className="mt-6 border-t border-gray-100 pt-8 animate-in fade-in slide-in-from-top-4 duration-500">
                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                  {!isConfigured && !mpLoading ? (
                    <div className="md:col-span-2 bg-amber-50 border border-amber-200 p-4 rounded text-amber-800 text-xs flex items-start gap-3">
                      <AlertTriangle size={18} className="shrink-0" />
                      <div>
                        <p className="font-bold uppercase tracking-widest mb-1">Pagamento com Cartão Indisponível</p>
                        <p className="opacity-80">A configuração do Mercado Pago está pendente. Por favor, utilize PIX ou aguarde a ativação pelo administrador.</p>
                      </div>
                    </div>
                  ) : (
                  <div className="md:col-span-2">
                    <CheckoutCardForm
                      ref={checkoutCardFormRef}
                      onBinChange={handleBinChange}
                      showSaveCardCheckbox={!!user.id}
                      saveCard={formData.saveCard}
                      onSaveCardChange={(value) => setFormData(prev => ({ ...prev, saveCard: value }))}
                    />
                  </div>
                )}
              </div>
              <p className="text-[10px] text-amber-600 font-medium flex items-center gap-1.5 ml-0.5">
                <AlertCircle size={12} />
                Uma pequena cobrança temporária poderá ser feita para validar o cartão e será estornada imediatamente.
              </p>
          </div>
        )}
      </div>
    )}
  </div>
)}
</section>

                        {!user.id && (
                            <p className="font-lato text-[10px] text-[var(--azul-profundo)]/40 uppercase tracking-widest text-center mt-8">
                                Já tem conta?{' '}
                                <button
                                    type="button"
                                    onClick={() => window.dispatchEvent(new CustomEvent('open-auth-modal'))}
                                    className="text-[var(--dourado-suave)] font-bold border-b border-[var(--dourado-suave)] pb-0.5 hover:text-[var(--azul-profundo)] hover:border-[var(--azul-profundo)] transition-all"
                                >
                                    Entrar / Cadastrar
                                </button>
                            </p>
                        )}
                    </div>

                    {/* Resumo */}
                    <div className="flex-1">
                        <div className="sticky top-32 space-y-8">
                            <div className="bg-white p-8 border border-[#0f2A44]/5 shadow-sm space-y-8">
                                <h2 className="font-playfair text-2xl text-[#0f2A44]">Resumo do Pedido</h2>

                                <div className="space-y-6">
                                    {cart.map((item, index) => (
                                        <div
                                            key={`${item.id}-${item.variantId}-${index}`}
                                            className="flex gap-4 group hover:bg-gray-50 p-2 -mx-2 rounded transition-colors"
                                        >
                                            <div
                                                onClick={() => navigate(buildProductPath(item.slug))}
                                                className="w-12 h-16 bg-[#F7F7F4] overflow-hidden flex-shrink-0 block cursor-pointer"
                                            >
                                                <img
                                                    src={getImageUrl(resolveMainMedia({ images: item.images || [] }))}
                                                    alt={item.name}
                                                    className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                                                    onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => { event.currentTarget.src = '/images/default.webp'; }}
                                                />
                                            </div>
                                            <div className="flex-1 flex flex-col min-w-0">
                                                <p
                                                    onClick={() => navigate(buildProductPath(item.slug))}
                                                    className="font-lato text-[11px] font-bold text-[#0f2A44] uppercase line-clamp-2 group-hover:underline decoration-1 underline-offset-2 cursor-pointer"
                                                >
                                                    {item.name}
                                                </p>
                                                {(item.color || item.size) && (
                                                    <p className="font-lato text-[10px] text-[#0f2A44]/50 mt-0.5">
                                                        {item.color && <span>Cor: {item.color}</span>}
                                                        {item.color && item.size && <span> &middot; </span>}
                                                        {item.size && <span>Tam: {item.size}</span>}
                                                    </p>
                                                )}
                                                <div className="flex items-center justify-between mt-auto pt-1">
                                                    <div
                                                        className="flex items-center border border-[#0f2A44]/10 bg-white"
                                                        onClick={(event) => event.stopPropagation()}
                                                    >
                                                        <button
                                                            onClick={() => updateCartItemQuantity(item.id, item.quantity - 1, item.variantId)}
                                                            className="px-2 py-0.5 text-[#0f2A44] hover:bg-gray-100 transition-colors text-xs"
                                                            aria-label={`Diminuir quantidade de ${item.name}`}
                                                        >-</button>
                                                        <span className="px-2 text-[10px] font-lato" aria-live="polite">{item.quantity}</span>
                                                        <button
                                                            onClick={() => updateCartItemQuantity(item.id, item.quantity + 1, item.variantId)}
                                                            className="px-2 py-0.5 text-[#0f2A44] hover:bg-gray-100 transition-colors text-xs"
                                                            aria-label={`Aumentar quantidade de ${item.name}`}
                                                        >+</button>
                                                    </div>
                                                    <div className="flex items-center gap-2">
                                                        <span className="font-lato text-xs text-[#0f2A44] whitespace-nowrap">
                                                            {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.price * item.quantity)}
                                                        </span>
                                                        <button
                                                            onClick={(event) => { event.stopPropagation(); removeCartItem(item.id, item.variantId); }}
                                                            className="text-[#0f2A44]/30 hover:text-red-800 transition-colors p-0.5 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-red-500 rounded"
                                                            aria-label={`Remover ${item.name}`}
                                                        >
                                                            <Trash2 size={14} />
                                                        </button>
                                                    </div>
                                                </div>
                                            </div>
                                        </div>
                                    ))}
                                </div>

                                <div className="border-t border-[#0f2A44]/5 pt-6 space-y-3">
                                    <div className="flex justify-between text-[#0f2A44]/60 font-lato text-xs">
                                        <span>Subtotal</span>
                                        <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(subtotal)}</span>
                                    </div>

                                    {hasJ3Flex && (
                                        <FreeShippingProgress subtotal={subtotal} freeShippingThreshold={freeShippingThreshold} currentShipping={currentShipping} />
                                    )}

                                    <div className="flex justify-between text-[#0f2A44]/60 font-lato text-xs">
                                        <div className="flex items-center gap-2">
                                            <Truck size={14} className="text-[#C9A24D]" />
                                            <span>Frete ({currentShipping?.provider || 'A calcular'})</span>
                                        </div>
                                        <span>{currentShipping ? (currentShipping.free ? <span className="text-green-600">Grátis</span> : new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(currentShipping.price)) : '—'}</span>
                                    </div>

                                    {(() => {
                                        const hasCoupon = !!appliedCoupon;
                                        const hasPix = effectivePixDiscountPercent > 0 && formData.metodoPagamento === 'pix';

                                        if (hasCoupon && hasPix) {
                                            return (
                                                <div className="flex flex-col gap-1 border-b border-[#0f2A44]/5 pb-3">
                                                    <div className="flex justify-between text-green-600 font-lato text-xs font-bold">
                                                        <span>Desconto ({appliedCoupon.code} + Pix ({effectivePixDiscountPercent}%))</span>
                                                        <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(discount + pixDiscount)}</span>
                                                    </div>
                                                    {appliedCoupon.validProductIds && appliedCoupon.validProductIds.length > 0 && (
                                                        <span className="text-[9px] text-[#C9A24D] uppercase tracking-wider font-bold">
                                                            * Desconto aplicado a itens específicos
                                                        </span>
                                                    )}
                                                </div>
                                            );
                                        }

                                        if (hasCoupon) {
                                            return (
                                                <div className="flex flex-col gap-1 border-b border-[#0f2A44]/5 pb-3">
                                                    <div className="flex justify-between text-green-600 font-lato text-xs font-bold">
                                                        <span>Desconto ({appliedCoupon.code})</span>
                                                        <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(discount)}</span>
                                                    </div>
                                                    {appliedCoupon.validProductIds && appliedCoupon.validProductIds.length > 0 && (
                                                        <span className="text-[9px] text-[#C9A24D] uppercase tracking-wider font-bold">
                                                            * Desconto aplicado a itens específicos
                                                        </span>
                                                    )}
                                                </div>
                                            );
                                        }

                                        if (hasPix) {
                                            return (
                                                <div className="flex justify-between text-green-600 font-lato text-xs font-bold">
                                                    <span>Desconto Pix ({effectivePixDiscountPercent}%)</span>
                                                    <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(pixDiscount)}</span>
                                                </div>
                                            );
                                        }

                                        return null;
                                    })()}

        <div className="flex justify-between text-[#0f2A44] font-lato text-lg font-bold pt-4 border-t border-[#0f2A44]/5">
          <span>Total</span>
          <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(total)}</span>
        </div>

        {installmentInterest > 0 && (
          <div className="flex justify-between text-[#0f2A44]/60 font-lato text-xs animate-in fade-in">
            <span>Juros ({selectedInstallments}x)</span>
            <span>+{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(installmentInterest)}</span>
          </div>
        )}

        {installmentInterest > 0 && (
          <div className="flex justify-between text-[#0f2A44] font-lato text-base font-bold pt-3 border-t border-[#0f2A44]/5 animate-in fade-in">
            <span>Total final</span>
            <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(totalWithInterest)}</span>
          </div>
        )}

        {formData.metodoPagamento === 'card' && (
          <div className="mt-4 pt-4 border-t border-[#0f2A44]/5 animate-in fade-in slide-in-from-right-1">
            <div className="flex items-center justify-between mb-2">
              <label className="text-[10px] font-bold text-[#0f2A44]/40 uppercase tracking-widest flex items-center gap-2">
                <CreditCard size={12} />
                Opções de Parcelamento
              </label>
              {fetchingInstallments && <Loader2 size={12} className="animate-spin text-[var(--dourado-suave)]" />}
            </div>

            <select
              value={selectedInstallments ?? ''}
              onChange={(event) => setSelectedInstallments(Number(event.target.value))}
              disabled={fetchingInstallments || (installmentOptions.length === 0)}
              className="w-full bg-white border border-[var(--azul-profundo)]/10 px-4 py-3 font-lato text-[11px] outline-none focus:border-[var(--dourado-suave)] shadow-sm transition-all appearance-none cursor-pointer disabled:opacity-50"
              style={{ backgroundImage: 'url("data:image/svg+xml,%3Csvg xmlns=\'http://www.w3.org/2000/svg\' fill=\'none\' viewBox=\'0 0 24 24\' stroke=\'currentColor\'%3E%3Cpath stroke-linecap=\'round\' stroke-linejoin=\'round\' stroke-width=\'2\' d=\'M19 9l-7 7-7-7\' /%3E%3C/svg%3E")', backgroundRepeat: 'no-repeat', backgroundPosition: 'right 1rem center', backgroundSize: '1rem' }}
            >
              {installmentOptions.length > 0 ? (
                (installmentOptions as InstallmentOption[]).map((option) => (
                  <option key={option.installments} value={option.installments}>
                    {option.recommended_message}
                  </option>
                ))
              ) : (
                <option value="" disabled>
                  {isAddingNewCard ? 'Digite o número do cartão para ver parcelas' : 'Aguarde as opções de parcelamento...'}
                </option>
              )}
            </select>
          </div>
        )}
      </div>

{/* Cupom */}
<div className="pt-4 border-t border-[#0f2A44]/5">
  {appliedCoupon && !couponError && showCouponSuccess ? (
    <div className="flex items-center gap-2 bg-green-50 border border-green-200 px-4 py-3 animate-in fade-in">
      <CheckCircle size={14} className="text-green-600 shrink-0" />
      <span className="text-[11px] text-green-700 font-bold">
        Cupom aplicado! {appliedCoupon.type === 'PERCENTAGE' || appliedCoupon.discountType === 'PERCENTAGE'
          ? `${appliedCoupon.value}% de desconto no seu pedido.`
          : `R$ ${appliedCoupon.value.toFixed(2)} de desconto no seu pedido.`}
      </span>
    </div>
  ) : (
    <div className="flex gap-2">
      <input
        type="text"
        placeholder="CUPOM DE DESCONTO"
        value={appliedCoupon ? appliedCoupon.code : couponCode}
        onChange={(event) => setCouponCode(event.target.value.toUpperCase())}
        disabled={!!appliedCoupon}
        className="flex-1 border border-[var(--azul-profundo)]/10 bg-gray-50 px-4 py-3 font-lato text-[10px] outline-none focus:border-[var(--dourado-suave)] uppercase disabled:bg-gray-100 disabled:text-gray-500 disabled:cursor-not-allowed"
      />
      <button
        onClick={appliedCoupon ? handleRemoveCoupon : handleApplyCoupon}
        disabled={appliedCoupon ? validatingCoupon : validatingCoupon || !couponCode}
        className="bg-[var(--azul-profundo)] text-white px-4 py-3 font-lato text-[10px] uppercase tracking-widest hover:bg-[var(--dourado-suave)] transition-all disabled:opacity-30"
      >
        {validatingCoupon ? <Loader2 size={14} className="animate-spin" /> : appliedCoupon ? 'Remover' : 'Aplicar'}
      </button>
    </div>
  )}

  {/* Mensagem de Erro Premium (Única solicitação visual aceita) */}
  {couponError && (
    <div className="flex items-start gap-2 p-3 bg-red-50 border border-red-100 rounded-sm mt-2 animate-in fade-in slide-in-from-top-1">
      <AlertCircle size={14} className="text-red-500 shrink-0 mt-0.5" />
      <p className="text-[10px] text-red-600 font-bold leading-tight">
        {couponError}
      </p>
    </div>
  )}
</div>

                                <button
                                    type="button"
                                    onClick={handleSubmit}
                                    disabled={loading}
                                    className="w-full bg-[var(--azul-profundo)] text-white py-5 font-lato text-xs uppercase tracking-[0.3em] hover:bg-[var(--dourado-suave)] transition-all disabled:opacity-30 flex items-center justify-center gap-3 shadow-lg"
                                >
                                    {loading ? <Loader2 size={20} className="animate-spin" /> : 'Finalizar Pedido'}
                                </button>

                                {/* LGPD (execução de contrato): o visitante compra sem conta e os
                                    dados informados são usados para processar/entregar o pedido e
                                    enviar as atualizações da compra por e-mail. */}
                                <p className="font-lato text-[9px] text-[var(--azul-profundo)]/40 leading-relaxed text-center mt-4">
                                    Ao concluir o pedido, você concorda com o uso dos dados informados para processar e
                                    entregar o seu pedido e para enviar as atualizações da compra por e-mail.
                                </p>
                            </div>

                            <div className="flex flex-col items-center gap-4 opacity-40 grayscale">
                                <div className="flex items-center gap-6">
                                    <img src={visaIcon} alt="Visa" className="h-2.5" loading="lazy" />
                                    <img src={mastercardIcon} alt="Mastercard" className="h-5" loading="lazy" />
                                    <img src={pixIcon} alt="Pix" className="h-3" loading="lazy" />
                                </div>
                                <p className="font-lato text-[10px] uppercase tracking-widest">Pagamento 100% Seguro</p>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            {/* Modal de CVV Premium */}
            {showCvvModal && (
                <div className="fixed inset-0 z-[100] flex items-center justify-center p-4 bg-[var(--azul-profundo)]/40 backdrop-blur-sm animate-in fade-in duration-300">
                    <div className="bg-white w-full max-w-sm p-8 shadow-2xl animate-in zoom-in-95 duration-300">
                        <div className="flex justify-between items-start mb-6">
                            <div>
                                <h3 className="font-playfair text-2xl text-[var(--azul-profundo)] mb-1">Confirmação de Segurança</h3>
                                <p className="font-lato text-[10px] text-[var(--azul-profundo)]/50 uppercase tracking-widest">Insira o CVV do seu cartão salvo</p>
                            </div>
                            <button onClick={() => { setShowCvvModal(false); setCvv(''); }} className="text-[var(--azul-profundo)]/20 hover:text-[var(--azul-profundo)] transition-colors">
                                <ChevronLeft size={24} className="rotate-180" />
                            </button>
                        </div>

                        <div className="space-y-6">
                            <div className="relative">
                                <label className="block text-[9px] font-bold text-[var(--azul-profundo)]/40 uppercase tracking-widest mb-2">Código de Segurança (CVV)</label>
                                <div className="relative">
                                    <input
                                        type="password"
                                        maxLength={4}
                                        placeholder="***"
                                        value={cvv}
                                        onChange={(event) => setCvv(event.target.value.replace(/\D/g, ''))}
                                        className="w-full border-b-2 border-[var(--azul-profundo)]/10 bg-transparent py-4 font-lato text-2xl tracking-[0.5em] outline-none focus:border-[var(--dourado-suave)] transition-all placeholder:text-[var(--azul-profundo)]/10"
                                        autoFocus
                                    />
                                    {/* Campo identificação removido do form interno */}
                                    <div className="hidden">
                                        <select id="cvv-installments" name="installments"></select>
                                    </div>
                                    <CreditCard className="absolute right-0 top-1/2 -translate-y-1/2 text-[var(--azul-profundo)]/10" size={24} />
                                </div>
                            </div>

                            <p className="font-lato text-[9px] text-[var(--azul-profundo)]/40 uppercase tracking-wider leading-relaxed">
                                Por segurança, o Mercado Pago solicita o código de 3 ou 4 dígitos impresso no verso do seu cartão para autorizar esta transação.
                            </p>

                            <button
                                onClick={() => {
                                    if (cvv.length >= 3) {
                                        setShowCvvModal(false);
                                        handleSubmit(new Event('submit') as unknown as React.FormEvent);
                                    }
                                }}
                                disabled={cvv.length < 3 || loading}
                                className="w-full bg-[var(--azul-profundo)] text-white py-4 font-lato text-[10px] font-bold uppercase tracking-[0.2em] hover:bg-[var(--dourado-suave)] transition-all disabled:opacity-30 shadow-lg flex items-center justify-center gap-2"
                            >
                                {loading ? <Loader2 size={16} className="animate-spin" /> : 'Confirmar Pagamento'}
                            </button>
                        </div>
                    </div>
                </div>
            )}
        </div>
    );
};

export default CheckoutPage;
