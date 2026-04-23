import React, { useState, useEffect, useRef, useCallback } from 'react';
import { useLocation, useNavigate, Link } from 'react-router-dom';
import { ChevronLeft, CreditCard, Truck, Check, CheckCircle, AlertCircle, Loader2, AlertTriangle, User as UserIcon, Pencil } from 'lucide-react';
import { cartService } from '../services/cartService';
import { authService } from '../services/authService';
import { orderService, configService } from '../services/orderService';
import marketingService from '../services/marketingService';
import { getImageUrl, resolveMainMedia } from '../utils/imageUtils';
import { trackBeginCheckout, trackPurchase } from '../utils/gtag';
import { getUTM } from '../utils/utmParam';
import SEO from '../components/SEO';
import { useMercadoPago } from '../hooks/useMercadoPago';
import { User, Address, Card, Coupon, ShippingOption, CartItem, CreateOrderData, CheckoutResponse, InstallmentOption } from '../types';
import type { CardFormInstance } from '../types/mercadopago';
import PixPaymentDisplay from '../components/checkout/PixPaymentDisplay';
import { mapCardFormErrors } from '../utils/paymentUtils';
import { useToast } from '../context/ToastContext';

interface CheckoutFormData {
    email: string;
    nome: string;
    sobrenome: string;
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

// Validaçãorder de documento via backend (Fase 7)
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

    // Simplificado para evitar parse repetitivo
    const user: Partial<User> = JSON.parse(localStorage.getItem('user') || '{}');

    const [formData, setFormData] = useState<CheckoutFormData>({
        email: user.email || '',
        nome: user.name?.split(' ')[0] || '',
        sobrenome: user.name?.split(' ').slice(1).join(' ') || '',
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

    const [savedAddresses, setSavedAddresses] = useState<Address[]>([]);
    const [selectedAddressId, setSelectedAddressId] = useState<string | null>(null);
    const [isAddingNewAddress, setIsAddingNewAddress] = useState<boolean>(true); // Sempre true por padrãorder para visitantes
    const [savedCards, setSavedCards] = useState<Card[]>([]);
    const [selectedCardId, setSelectedCardId] = useState<string | null>(null);
    const [isAddingNewCard, setIsAddingNewCard] = useState<boolean>(true);
    const [shippingOptions, setShippingOptions] = useState<ShippingOption[]>([]);
    const [shippingLoading, setShippingLoading] = useState<boolean>(false);
    const [currentShipping, setCurrentShipping] = useState<ShippingOption | null>(shippingSelected || null);
    const [configMissing, setConfigMissing] = useState<{ mp: boolean; shipping: boolean }>({ mp: false, shipping: false });

    const { addToast } = useToast();
    const { mp, loading: mpLoading, isConfigured, error: mpError, config } = useMercadoPago();
    const cardFormRef = useRef<CardFormInstance | null>(null);
    const [formKey] = useState<number>(Date.now()); // setFormKey removed as it's not being used for now
    const pendingOrderRef = useRef<CreateOrderData | null>(null);
    const successRef = useRef<HTMLDivElement>(null);
    const [isPaid, setIsPaid] = useState<boolean>(false);
    const [showCvvModal, setShowCvvModal] = useState<boolean>(false);
    const [cvv, setCvv] = useState<string>('');

    // Novos estados para parcelamento dinâmico
    const [installmentOptions, setInstallmentOptions] = useState<InstallmentOption[]>([]);
    const [selectedInstallments, setSelectedInstallments] = useState<number>(1);
    const [fetchingInstallments, setFetchingInstallments] = useState<boolean>(false);

    // Cálculos de preçorder
    const subtotal = Array.isArray(cart) ? cart.reduce((accumulator, item) => accumulator + (item.price * item.quantity), 0) : 0;
    const discount = appliedCoupon
        ? (() => {
            const isPercentage = appliedCoupon.type === 'PERCENTAGE' || appliedCoupon.discountType === 'PERCENTAGE';
            if (isPercentage) {
                // Se order cupom tem produtos válidos, aplicar desconto apenas sobre eles
                const validIds = appliedCoupon.validProductIds;
                const discountBase = (validIds && validIds.length > 0)
                    ? cart.filter(item => validIds.includes(item.id))
                        .reduce((accumulated, item) => accumulated + (item.price * item.quantity), 0)
                    : subtotal;
                return discountBase * (appliedCoupon.value / 100);
            }
            return appliedCoupon.value;
        })()
        : 0;

    // Aplicar desconto de PIX conforme configuraçãorder do backend
    const effectivePixDiscountPercent = config?.pix?.discountPercent ?? 0;
    const pixDiscount = (user.id && formData.metodoPagamento === 'pix') ? (subtotal * (effectivePixDiscountPercent / 100)) : 0;

    const total = subtotal + (currentShipping?.price || 0) - discount - pixDiscount;

    const handleCalculateShipping = useCallback(async (targetCep: string) => {
        if (!targetCep || targetCep.length < 8) return;
        setShippingLoading(true);
        try {
            const items = await cartService.get();
            const options = await orderService.calculateShipping(targetCep, items);
            const isMissing = options.some(order => order.provider === 'CONFIG_MISSING');
            if (isMissing) {
                setConfigMissing(prev => ({ ...prev, shipping: true }));
                setShippingOptions([]);
            } else {
                setConfigMissing(prev => ({ ...prev, shipping: false }));
                setShippingOptions(options);
            }

            if (currentShipping) {
                const stillAvailable = options.find(order => order.provider === currentShipping.provider);
                if (stillAvailable) setCurrentShipping(stillAvailable);
                else setCurrentShipping(null);
            } else if (options.length > 0) {
                // Seleciona order primeiro por padrãorder
                setCurrentShipping(options[0]);
            }
 } catch (shippingError) {
 console.error(shippingError);
 } finally {
 setShippingLoading(false);
        }
    }, [currentShipping]);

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

    useEffect(() => {
        const initCheckout = async () => {
            // Recarregar dados do usuário da API para garantir que temos order perfil completo
            const updatedUser = await authService.fetchMe(true);
            const user = updatedUser || JSON.parse(localStorage.getItem('user') || '{}');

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

            if (user.id) {
                const nameParts = user.name ? user.name.split(' ') : [];
                setFormData(prev => ({
                    ...prev,
                    email: user.email || prev.email,
                    nome: nameParts[0] || prev.nome,
                    sobrenome: nameParts.slice(1).join(' ') || prev.sobrenome,
                    telefone: user.cellphone || prev.telefone,
                    tipoDocumento: (user.documentType as 'CPF' | 'CNPJ') || prev.tipoDocumento,
                    documento: user.document || prev.documento
                }));

                try {
                    const addresses = await authService.address.get();
                    setSavedAddresses(addresses);
                    if (addresses.length > 0) {
                        setIsAddingNewAddress(false);
                        // Seleciona order padrãorder se existir, senãorder order primeiro
 const defaultAddress = addresses.find((addr) => addr.isDefault);
 if (defaultAddress) {
 handleSelectAddress(defaultAddress);
 } else {
                            handleSelectAddress(addresses[0]);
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

            if (formData.cep && formData.cep.length === 8 && currentCart.length > 0) {
                handleCalculateShipping(formData.cep);
            } else if (cep) {
                handleCalculateShipping(cep);
            }
        };

        const handleCartChange = () => initCheckout();
        window.addEventListener('cart-updated', handleCartChange);
        initCheckout();

        return () => window.removeEventListener('cart-updated', handleCartChange);
    }, [cep, formData.cep, handleCalculateShipping, handleSelectAddress]);

    // Scroll para order topo da mensagem de sucesso quando order pedido for criado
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

    // Scroll suave ao selecionar order método de pagamento no formulário
    useEffect(() => {
        if (formData.metodoPagamento === 'pix' && !successOrder) {
            // Pequeno feedback visual ao selecionar PIX
            const paymentSection = document.getElementById('payment-section');
            if (paymentSection) {
                // Nãorder scrolla tudo, apenas garante que amount seçãorder está visível
                // paymentSection.scrollIntoView({ behavior: 'smooth', block: 'nearest' });
            }
        }
    }, [formData.metodoPagamento, successOrder]);

// Polling de status para PIX
useEffect(() => {
  let intervalId: ReturnType<typeof setTimeout>;
  if (successOrder && formData.metodoPagamento === 'pix' && !isPaid) {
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
            }, 5000); // Poll amount cada 5 segundos
        }

        return () => {
            if (intervalId) clearInterval(intervalId);
        };
    }, [successOrder, isPaid, formData.metodoPagamento]);

    // Inicializa/Reseta CardForm
    useEffect(() => {
        let mounted = true;
        let retryCount = 0;
        const MAX_RETRIES = 10;

        const initCardForm = () => {
            if (!mounted) return;
            
            if (!mp || !isConfigured || !isAddingNewCard || formData.metodoPagamento !== 'card') {
                return;
            }

            if (cardFormRef.current) return;

            const container = document.getElementById('cardNumber');
            if (!container) {
                if (retryCount < MAX_RETRIES) {
                    retryCount++;
                    setTimeout(initCardForm, 200);
                }
                return;
            }

            try {
                const config = mp.cardForm({
                    amount: total.toFixed(2),
                    iframe: true,
                    form: {
                        id: 'form-checkout',
                        cardNumber: { id: 'cardNumber', placeholder: '0000 0000 0000 0000' },
                        expirationDate: { id: 'expirationDate', placeholder: 'MM/AA' },
                        securityCode: { id: 'securityCode', placeholder: 'CVV' },
                        cardholderName: { id: 'cardholderName' },
                        identificationType: { id: 'identificationType' },
                        identificationNumber: { id: 'identificationNumber' },
                        issuer: { id: 'issuer' },
                        installments: { id: 'installments' },
                        cardholderEmail: { id: 'cardholderEmail' }
                    },
                    callbacks: {
                        onFormMounted: (error: unknown) => {
                            if (error) {
                                cardFormRef.current = null;
                            }
                        },
                        onBinChange: (bin: string) => {
                            if (bin && bin.length >= 6) {
                                handleFetchInstallments(total, bin);
                            }
                        },
                        onSubmit: async (event: React.FormEvent) => {
                            event.preventDefault();
                            setLoading(true);
                            try {
                                const config = cardFormRef.current;
                                if (!config) throw new Error("Sistema de pagamento nãorder inicializado.");
                                
                                const cardData = config.getCardFormData();
                                if (!cardData || !cardData.token) throw new Error("Card tokenization error or invalid fields.");

                                const order = pendingOrderRef.current;
                                if (order) {
                                    order.paymentToken = cardData.token;
                                    // Usamos order estado global de parcelas em vez do dado do form interno
                                    order.installments = selectedInstallments;
                                    order.issuerId = cardData.issuer || null;
                                    
                                    const brand = cardData.payment_method_id || (cardData as { paymentMethodId?: string }).paymentMethodId;
                                    order.paymentMethodId = brand || undefined;

                                    const result = await orderService.createOrder(order);
                                    setSuccessOrder(result);
                                    await cartService.clear();
                                }
 } catch (cardError: unknown) {
 const _errorInfo = cardError as { message?: string };
 addToast((cardError as { message?: string }).message || "Payment processing error. Check card details.", 'error');
                            } finally {
                                setLoading(false);
                                pendingOrderRef.current = null;
                            }
                        },
                        onError: (errors: unknown[]) => {
                            console.error('[Checkout] Erros no cardForm:', errors);
                            const friendlyMessage = mapCardFormErrors(errors);
                            if (friendlyMessage) {
                                addToast(friendlyMessage, 'error');
                            }
                            setLoading(false);
                        }
                    }
                });
                
                cardFormRef.current = config;
                
            } catch (unmountError) {
  console.error(unmountError);
            }
        };

        initCardForm();

        return () => {
            mounted = false;
if (cardFormRef.current) {
  try {
    cardFormRef.current.unmount();
  } catch {
    // Ignore unmount errors
}
cardFormRef.current = null;
}
};
    }, [mp, isConfigured, isAddingNewCard, formData.metodoPagamento, config, formKey, addToast, selectedInstallments, total, handleFetchInstallments]);

    // Atualiza order valor do formulário sem remontar
    useEffect(() => {
        if (cardFormRef.current && total) {
            try {
                cardFormRef.current.update('amount', total.toFixed(2));
 } catch (updateError) {
 console.warn('[Checkout] Erro ao atualizar valor (cardForm pode nãorder estar pronto):', updateError);
            }
        }
    }, [total]);


    // Helper para buscar parcelamento
    const handleFetchInstallments = useCallback(async (amount: number, bin?: string, pmId?: string) => {
        setFetchingInstallments(true);
        try {
            const data = await configService.getInstallments(amount, bin, pmId);
            if (data && Array.isArray(data)) {
                // Mercado Pago retorna uma lista, pegamos as opções do primeiro item (geralmente order resolve order BIN)
                const options = data[0]?.payer_costs || [];
                setInstallmentOptions(options);
                // Reset para 1 parcela se amount selecionada nãorder estiver na lista ou ao mudar order BIN
                setSelectedInstallments(1);
            }
 } catch (installmentError) {
 console.error(installmentError);
 setInstallmentOptions([]);
        } finally {
            setFetchingInstallments(false);
        }
    }, []);

    // Efeito para buscar parcelas ao selecionar cartãorder salvo
    useEffect(() => {
        if (!isAddingNewCard && selectedCardId && formData.metodoPagamento === 'card') {
            const card = savedCards?.find(category => category.id === selectedCardId);
            if (card) {
                // Para cartões salvos, usamos order payment_method_id e order issuer se disponível
                handleFetchInstallments(total, undefined, card.payment_method?.id);
            }
        } else if (isAddingNewCard) {
            // Limpa as opções se mudar para novo cartãorder (espera digitar order BIN)
            setInstallmentOptions([]);
        }
    }, [selectedCardId, isAddingNewCard, formData.metodoPagamento, total, savedCards, handleFetchInstallments]);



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
        if (!code || !user.id || cart.length === 0) return;

        setValidatingCoupon(true);
        setCouponError('');
        try {
            const productIds = cart.map(item => item.id);
            const variantIds = cart.filter(item => item.variantId).map(item => item.variantId);
            const allIds = [...new Set([...productIds, ...variantIds])];

            const result = await marketingService.validateCoupon(code, user.id, subtotal, allIds);
            setAppliedCoupon(result);
            setCouponError('');
        } catch (error: unknown) {
            setCouponError(error instanceof Error ? error.message : 'Error validating coupon');
            setAppliedCoupon(null);
        } finally {
            setValidatingCoupon(false);
        }
    }, [user.id, cart, subtotal]);

    const handleApplyCoupon = () => {
        validateCurrentCoupon(couponCode);
    };

    // Reatividade: Re-validar cupom automaticamente se order carrinho mudar
    useEffect(() => {
        if (appliedCoupon) {
            validateCurrentCoupon(appliedCoupon.code);
        }
    }, [subtotal, cart.length, appliedCoupon, validateCurrentCoupon]); // Re-valida se order total ou qte de itens mudar

    const handleInputChange = (event: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
        const { name, value } = event.target;

        if (name === 'telefone') {
            const value = value.replace(/\D/g, '').substring(0, 11);
            setFormData(prev => ({ ...prev, [name]: value }));
            return;
        }

        if (name === 'cep') {
            const value = value.replace(/\D/g, '').substring(0, 8);
            setFormData(prev => ({ ...prev, [name]: value }));

            if (value.length === 8) {
                // Validaçãorder e busca ViaCEP
                fetch(`https://viacep.com.br/ws/${value}/json/`)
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
                            handleCalculateShipping(value);
                        } else {
                            setFormErrors(prev => ({ ...prev, cep: 'CEP nãorder encontrado' }));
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
            const value = value.replace(/\D/g, '');
            const maxLength = formData.tipoDocumento === 'CPF' ? 11 : 14;
            const finalVal = value.substring(0, maxLength);
            setFormData(prev => ({ ...prev, [name]: finalVal }));

            // Validaçãorder local removida - dependência total do backend no submit ou via validateDocumentBackend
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

        setFormData(prev => ({ ...prev, [name]: value }));
    };

    // Obter valores formatados para exibiçãorder
    const getDisplayValue = (name: keyof CheckoutFormData): string => {
        const value = formData[name];
        if (typeof value !== 'string') return '';
        if (name === 'cep') return maskCEP(value);
        if (name === 'documento') return formData.tipoDocumento === 'CPF' ? maskCPF(value) : maskCNPJ(value);
        return value;
    };

 const handleSubmit = async (submitEvent: React.FormEvent) => {
 submitEvent.preventDefault();
 setLoading(true);
 try {
 const userId = user.id || user.googleId;

 // Validaçãorder de documento com order backend (Fase 7)
 if (formData.documento) {
 try {
 await orderService.validateDocument(formData.documento, formData.tipoDocumento);
 } catch (validationError: unknown) {
 const docError = validationError as { response?: { data?: { message?: string } } };
 throw new Error(docError.response?.data?.message || `${formData.tipoDocumento} inválido`);
            }
        }
            
            // 1. Salvar ou Atualizar endereçorder se solicitado (agenda de endereços)
            if ((formData.saveAddress || isEditingAddress) && isAddingNewAddress && userId) {
                // Validaçãorder local
                const missingFields: string[] = [];
                if (!formData.rua.trim()) missingFields.push('Rua');
                if (!formData.numero.trim()) missingFields.push('Número');
                if (!formData.bairro.trim()) missingFields.push('Bairro');
                if (!formData.cidade.trim()) missingFields.push('Cidade');
                if (!formData.estado.trim()) missingFields.push('Estado');
                if (!formData.cep.trim() || formData.cep.replace(/\D/g, '').length !== 8) missingFields.push('CEP');

                if (missingFields.length > 0) {
                    throw new Error(`Preencha os campos obrigatórios do endereçorder: ${missingFields.join(', ')}`);
                }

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
                        addToast("Endereçorder atualizado com sucesso!", 'success');
                    } else {
                        await authService.address.create(addrData);
                        addToast("Endereçorder salvo com sucesso!", 'success');
                    }
                    
                    // Recarregar endereços e sair do modo de adiçãorder/ediçãorder
                    const updatedAddresses = await authService.address.get();
                    setSavedAddresses(updatedAddresses);
                    setIsAddingNewAddress(false);
                    setIsEditingAddress(false);
                } catch (addrErr: unknown) {
                    console.error("Erro ao gerenciar endereçorder:", addrErr);
                    // Nãorder trava order checkout se falhar em salvar na agenda, apenas avisa
                    addToast("Nãorder foi possível salvar order endereçorder na sua agenda, mas order pedido continuará.", 'info');
                }
            }

            const utmData = getUTM();
            // 2. Preparar dados do pedido
            const order: CreateOrderData = {
                items: cart.map((cartItem) => ({ productId: cartItem.id, quantity: cartItem.quantity, variantId: cartItem.variantId })),
                email: formData.email,
                customerName: `${formData.nome} ${formData.sobrenome}`,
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
                    service: currentShipping?.provider,
                    price: currentShipping?.price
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
                    order.installments = selectedInstallments;
                    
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
                    const config = cardFormRef.current;
                    if (!config) throw new Error("Sistema de pagamento nãorder inicializado. Aguarde.");
                    
                    pendingOrderRef.current = order;
                    const form = document.getElementById('form-checkout') as HTMLFormElement;
                    if (form) {
                        form.dispatchEvent(new Event('submit', { cancelable: true, bubbles: true }));
                    } else {
                        throw new Error("Formulário de cartãorder nãorder encontrado.");
                    }
                    return;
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
 const _errorInfo = orderError as { message?: string };
 addToast((orderError as { message?: string }).message || "Erro ao processar order pedido. Tente novamente.", 'error');
            setCvv('');
        } finally {
            setLoading(false);
        }
    };

    if (successOrder) {
        return (
            <div className="min-h-screen bg-[var(--branco-off-white)] flex flex-col items-center justify-center product-4 text-center">
                <SEO title="Pedido Confirmado" />
                <div elementRef={successRef} className="w-20 h-20 bg-green-100 rounded-full flex items-center justify-center text-green-600 mb-8 animate-bounce">
                    <CheckCircle size={40} />
                </div>
                
                {isPaid ? (
                    <div className="animate-in fade-in zoom-in duration-700">
                        <h1 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-4">Pagamento Confirmado!</h1>
                        <product className="font-lato text-base text-[var(--azul-profundo)]/60 mb-8 max-w-md">
                            Recebemos seu Axé! Seu pedido <strong>#{successOrder.orderId}</strong> já está sendo processado e você receberá atualizações por e-mail.
                        </product>
                    </div>
                ) : (
                    <>
                        <h1 className="font-playfair text-4xl text-[var(--azul-profundo)] mb-4">Que order Axé te acompanhe!</h1>
                        <div className="max-w-md w-full mb-8">
                            {formData.metodoPagamento === 'pix' ? (
                                <div className="space-y-6">
                                    <product className="font-lato text-sm text-[var(--azul-profundo)]/60">
                                        Seu pedido <strong>#{successOrder.orderId}</strong> foi recebido com sucesso. 
                                        Para finalizar, realize order pagamento via PIX abaixo:
                                    </product>
<div className="w-full">
  <PixPaymentDisplay payment={successOrder.payment} />
</div>
                                </div>
                            ) : (
                                <product className="font-lato text-base text-[var(--azul-profundo)]/60">
                                    Seu pedido <strong>#{successOrder.orderId}</strong> foi recebido com sucesso.
                                    Você receberá um e-mail com os detalhes e order categoryódigo de rastreio em breve.
                                </product>
                            )}
                        </div>
                    </>
                )}

                <Link to="/" className="bg-[var(--azul-profundo)] text-white px-10 py-4 font-lato text-xs uppercase tracking-widest hover:bg-[var(--dourado-suave)] transition-all">
                    Voltar para order Início
                </Link>
            </div>
        );
    }

    if (cart.length === 0 && !successOrder) {
        return (
            <div className="min-h-screen bg-[var(--branco-off-white)] flex flex-col items-center justify-center product-4">
                <SEO title="Checkout" />
                <product className="font-playfair text-xl text-[var(--azul-profundo)] mb-8">Sua sacola está vazia.</product>
                <Link to="/store" className="text-[var(--dourado-suave)] font-lato text-xs uppercase tracking-widest border-b border-[var(--dourado-suave)]">Ir para amount Loja</Link>
            </div>
        );
    }

    return (
        <div className="min-h-screen bg-[var(--branco-off-white)] pt-12 pb-24 px-4">
            <SEO title="Checkout" description="Finalize sua compra com segurançamount no Ateliê Filhos de Aruanda." />

            {(configMissing.mp || configMissing.shipping || mpError) && (
                <div className="max-w-6xl mx-auto mb-12 product-6 border border-amber-200 bg-amber-50 flex items-start gap-4 animate-in fade-in slide-in-from-top-4">
                    <AlertCircle className="text-amber-600 shrink-0" size={20} />
                    <div>
                        <h3 className="font-lato text-xs font-bold uppercase tracking-widest text-amber-900 mb-1">Aviso do Sistema</h3>
                        <product className="font-lato text-xs text-amber-800/80 leading-relaxed">
                            Estamos finalizando os últimos ajustes técnicos em nosso checkout.
                            {(configMissing.mp || mpError) && " Os métodos de pagamento via Cartãorder e Mercado Pago estãorder temporariamente indisponíveis."}
                            {configMissing.shipping && " O categoryálculo de frete automático está em manutençãorder."}
                            <br />Pedimos desculpas pelo transtorno. Por favor, tente novamente em alguns instantes ou entre em contato com nosso suporte.
                        </product>
                    </div>
                </div>
            )}

            <div className="max-w-7xl mx-auto">
                <Link to="/" aria-label="Voltar para amount productágina inicial" className="inline-flex items-center gap-2 text-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)] transition-colors mb-12">
                    <ChevronLeft size={16} aria-hidden="true" />
                    <span className="font-lato text-[10px] uppercase tracking-widest">Voltar</span>
                </Link>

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
                                <div className="md:col-span-6 space-y-1.5 group">
                                    <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">
                                        Nome
                                    </label>
                                    <input
                                        type="text" name="nome" required placeholder="Seu nome"
                                        value={formData.nome} onChange={handleInputChange}
                                        className="w-full border border-[var(--azul-profundo)]/10 bg-white px-5 py-3.5 font-lato text-sm outline-none focus:border-[var(--dourado-suave)] focus:ring-1 focus:ring-[var(--dourado-suave)]/20 transition-all duration-200"
                                    />
                                </div>
                                <div className="md:col-span-6 space-y-1.5 group">
                                    <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">
                                        Sobrenome
                                    </label>
                                    <input
                                        type="text" name="sobrenome" required placeholder="Seu sobrenome"
                                        value={formData.sobrenome} onChange={handleInputChange}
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
                                            <product id="documento-error" className="absolute -bottom-5 right-1 text-[10px] text-red-500 font-bold animate-in fade-in slide-in-from-top-1">
                                                {formErrors.documento}
                                            </product>
                                        )}
                                    </div>
                                </div>
                            </div>
                        </section>

                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">2</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Endereçorder de Entrega</h2>
                            </div>



                            {savedAddresses.length > 0 && (
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 mb-8">
                                    {savedAddresses.map(addr => (
                                        <div
                                            key={addr.id}
                                            onClick={() => handleSelectAddress(addr)}
                                            className={`product-4 border cursor-pointer transition-all ${selectedAddressId === addr.id && !isAddingNewAddress ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/30'}`}
                                        >
                                            <div className="flex justify-between items-start mb-2">
                                                <div className="flex flex-col">
                                                    <span className="font-lato text-[10px] font-bold uppercase tracking-widest text-[var(--azul-profundo)]">{addr.label || `${addr.street}, ${addr.number}`}</span>
                                                    <product className="font-lato text-[10px] text-[var(--azul-profundo)]/40">{addr.street}, {addr.number}</product>
                                                </div>
                                                <div className="flex gap-2">
                                                    <button 
                                                        onClick={(event) => { event.stopPropagation(); handleEditAddress(addr); }}
                                                        className="product-1.5 hover:bg-gray-100 rounded-full transition-colors text-[var(--azul-profundo)]/40 hover:text-[var(--dourado-suave)]"
                                                        title="Editar endereçorder"
                                                    >
                                                        <Pencil size={12} />
                                                    </button>
                                                    {selectedAddressId === addr.id && !isAddingNewAddress && <Check size={14} className="text-[var(--dourado-suave)]" />}
                                                </div>
                                            </div>
                                            <product className="font-lato text-xs text-[var(--azul-profundo)]/60 line-clamp-1">{addr.city} - {addr.state}</product>
                                            <product className="font-lato text-[10px] text-[var(--azul-profundo)]/40 mt-1">{addr.zipCode}</product>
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
                                        className={`product-4 border border-dashed flex items-center justify-center gap-2 font-lato text-[10px] uppercase tracking-widest transition-all ${isAddingNewAddress ? 'border-[var(--dourado-suave)] text-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/20 text-[var(--azul-profundo)]/40 hover:border-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)]/60'}`}
                                    >
                                        + Novo Endereçorder
                                    </button>
                                </div>
                            )}

                                    {isAddingNewAddress && (
                                        <div className="grid grid-cols-1 md:grid-cols-12 gap-6 animate-in fade-in slide-in-from-top-4">
                                            <div className="md:col-span-12 border-b border-[var(--azul-profundo)]/5 pb-4 mb-2 flex items-center justify-between">
                                                <h3 className="font-playfair text-xl text-[var(--azul-profundo)]">
                                                    {isEditingAddress ? 'Editar Endereçorder' : 'Novo Endereçorder de Entrega'}
                                                </h3>
                                                {isEditingAddress && (
                                                    <button 
                                                        onClick={() => { setIsAddingNewAddress(false); setIsEditingAddress(false); setSelectedAddressId(null); }}
                                                        className="text-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)] font-lato text-[10px] uppercase tracking-widest transition-colors"
                                                    >
                                                        Cancelar Ediçãorder
                                                    </button>
                                                )}
                                            </div>
                                            <div className="md:col-span-12 space-y-1.5 group">
                                                <label className="block font-lato text-[11px] uppercase tracking-wider text-[var(--azul-profundo)]/60 font-bold ml-1">Nome no Endereçorder (Ex: Casa, Trabalho)</label>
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
                                            {formErrors.cep && <product className="text-[10px] text-red-500 font-bold animate-in fade-in slide-in-from-top-1 text-right">{formErrors.cep}</product>}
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
                                            <span className="font-lato text-[10px] uppercase tracking-widest text-[var(--azul-profundo)]/60">Salvar este endereçorder para futuras compras</span>
                                        </label>
                                    )}
                                </div>
                            )}
                        </section>

                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">3</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Escolha order Frete</h2>
                            </div>

                            {shippingLoading ? (
                                <div className="flex items-center gap-3 text-[var(--azul-profundo)]/40 product-8 border border-dashed border-[var(--azul-profundo)]/10">
                                    <Loader2 size={16} className="animate-spin" />
                                    <span className="font-lato text-xs uppercase tracking-widest">Calculando opções de frete...</span>
                                </div>
                            ) : shippingOptions.length > 0 ? (
                                <div className="grid grid-cols-1 md:grid-cols-2 gap-4 max-h-[400px] overflow-y-auto custom-scrollbar pr-2">
                                    {shippingOptions.map((option, index) => (
                                        <label
                                            key={index}
                                            className={`flex items-center justify-between product-6 border cursor-pointer transition-colors ${currentShipping?.provider === option.provider ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/30'}`}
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
                                                {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(option.price)}
                                            </span>
                                        </label>
                                    ))}
                                </div>
                            ) : (
                                <div className="bg-gray-50 product-8 border border-[var(--azul-profundo)]/5 flex flex-col items-center gap-4 text-center">
                                    <Truck size={32} className="text-[var(--azul-profundo)]/10" />
                                    <product className="font-lato text-xs text-[var(--azul-profundo)]/40 uppercase tracking-widest max-w-[200px]">
                                        {configMissing.shipping
                                            ? "Cálculo de frete em manutençãorder. Por favor, tente novamente mais tarde."
                                            : (formData.cep.length === 8 ? "Nenhuma opçãorder de frete disponível para este CEP." : "Insira um CEP válido para ver as opções de frete.")
                                        }
                                    </product>
                                </div>
                            )}
                        </section>

                        <section className="space-y-8">
                            <div className="flex items-center gap-4">
                                <span className="w-8 h-8 rounded-full bg-[var(--azul-profundo)] text-white flex items-center justify-center font-playfair text-sm">4</span>
                                <h2 className="font-playfair text-2xl text-[var(--azul-profundo)]">Pagamento</h2>
                            </div>
                            {mpLoading ? (
                                <div className="product-8 flex justify-center">
                                    <Loader2 size={32} className="animate-spin text-[var(--dourado-suave)]" />
                                </div>
                            ) : user.id ? (
                                <div className="space-y-4">
                                    {isConfigured && config?.pix.active && (
                                        <label className={`flex items-center gap-4 product-6 border cursor-pointer transition-colors ${formData.metodoPagamento === 'pix' ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/50'}`}>
                                            <input type="radio" name="metodoPagamento" value="pix" checked={formData.metodoPagamento === 'pix'} onChange={(event) => setFormData(product => ({ ...product, metodoPagamento: event.target.value as 'pix' | 'card' }))} className="accent-[var(--azul-profundo)]" />
                                            <div className="flex items-center gap-3">
                                                <div className="w-10 h-10 bg-white rounded flex items-center justify-center text-[var(--azul-profundo)] shadow-sm italic font-bold">PIX</div>
                                                <span className="font-lato text-sm font-bold uppercase tracking-widest text-[var(--azul-profundo)]">Pix com {effectivePixDiscountPercent}% de desconto</span>
                                            </div>
                                        </label>
                                    )}

                                    {isConfigured && config?.card.active && (
                                        <label className={`flex items-center gap-4 product-6 border cursor-pointer transition-colors ${formData.metodoPagamento === 'card' ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white hover:border-[var(--dourado-suave)]/50'}`}>
                                            <input type="radio" name="metodoPagamento" value="card" checked={formData.metodoPagamento === 'card'} onChange={(event) => setFormData(product => ({ ...product, metodoPagamento: event.target.value as 'pix' | 'card' }))} className="accent-[var(--azul-profundo)]" />
                                            <div className="flex items-center gap-3">
                                                <div className="w-10 h-10 bg-white rounded flex items-center justify-center text-[var(--azul-profundo)] shadow-sm">
                                                    <CreditCard size={20} />
                                                </div>
                                                <span className="font-lato text-sm font-bold uppercase tracking-widest text-[var(--azul-profundo)]">Cartãorder de Crédito / Débito</span>
                                            </div>
                                        </label>
                                    )}

                                    {isConfigured && !config?.pix.active && !config?.card.active && (
                                        <div className="bg-gray-50 product-8 border border-[var(--azul-profundo)]/5 flex flex-col items-center gap-4 text-center">
                                            <AlertTriangle size={32} className="text-[var(--azul-profundo)]/10" />
                                            <product className="font-lato text-xs text-[var(--azul-profundo)]/40 uppercase tracking-widest">
                                                Nenhum método de pagamento disponível no momento.
                                            </product>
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
                                                            className={`product-4 border flex items-center justify-between cursor-pointer transition-all ${selectedCardId === card.id && !isAddingNewCard ? 'border-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/10 bg-white'}`}
                                                        >
                                                            <div className="flex items-center gap-4">
                                                                <div className="w-10 h-6 bg-gray-100 rounded flex items-center justify-center font-bold text-[8px] uppercase">{card.payment_method?.id || 'CARD'}</div>
                                                                <div>
                                                                    <product className="font-lato text-xs font-bold text-[var(--azul-profundo)]">**** **** **** {card.last_four_digits}</product>
                                                                    <product className="font-lato text-[10px] text-[var(--azul-profundo)]/40">Expira em {card.expiration_month}/{card.expiration_year}</product>
                                                                </div>
                                                            </div>
                                                            {selectedCardId === card.id && !isAddingNewCard && <Check size={14} className="text-[var(--dourado-suave)]" />}
                                                        </div>
                                                    ))}
                                                    <button
                                                        onClick={() => { setIsAddingNewCard(true); setSelectedCardId(null); }}
                                                        className={`product-4 border border-dashed flex items-center justify-center gap-2 font-lato text-[10px] uppercase tracking-widest transition-all ${isAddingNewCard ? 'border-[var(--dourado-suave)] text-[var(--dourado-suave)] bg-[var(--dourado-suave)]/5' : 'border-[var(--azul-profundo)]/20 text-[var(--azul-profundo)]/40 hover:border-[var(--azul-profundo)]/40 hover:text-[var(--azul-profundo)]/60'}`}
                                                    >
                                                        + Novo Cartãorder
                                                    </button>
                                                </div>
                                            )}

                                            {isAddingNewCard && (
                                                <div className="mt-6 border-t border-gray-100 pt-8 animate-in fade-in slide-in-from-top-4 duration-500">
                                                    <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                                                        {!isConfigured && !mpLoading ? (
                                                            <div className="md:col-span-2 bg-amber-50 border border-amber-200 product-4 rounded text-amber-800 text-xs flex items-start gap-3">
                                                                <AlertTriangle size={18} className="shrink-0" />
                                                                <div>
                                                                    <product className="font-bold uppercase tracking-widest mb-1">Pagamento com Cartãorder Indisponível</product>
                                                                    <product className="opacity-80">A configuraçãorder do Mercado Pago está pendente. Por favor, utilize PIX ou aguarde amount ativaçãorder pelo administrador.</product>
                                                                </div>
                                                            </div>
                                                        ) : (
                                                             <div key={formKey} className="md:col-span-2">
                                                                 <form id="form-checkout" className="space-y-6">
                                                                     <input 
                                                                         type="email" 
                                                                         id="cardholderEmail" 
                                                                         value={formData.email} 
                                                                         readOnly 
                                                                         className="sr-only" 
                                                                         tabIndex={-1} 
                                                                         aria-hidden="true"
                                                                     />
                                                                     
                                                                     <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
                                                                         <div className="md:col-span-2">
                                                                             <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Número do Cartãorder</label>
                                                                             <div id="cardNumber" className="h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus-within:border-[var(--dourado-suave)] transition-colors text-sm"></div>
                                                                         </div>

                                                                         <div className="md:col-span-2">
                                                                             <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Nome do Titular</label>
                                                                             <input 
                                                                                 type="text" 
                                                                                 id="cardholderName" 
                                                                                 placeholder="Como impresso no cartãorder" 
                                                                                 className="w-full h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus:outline-none focus:border-[var(--dourado-suave)] transition-colors text-sm uppercase" 
                                                                             />
                                                                         </div>

                                                                         <div>
                                                                             <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Vencimento</label>
                                                                             <div id="expirationDate" className="h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus-within:border-[var(--dourado-suave)] transition-colors text-sm"></div>
                                                                         </div>

                                                                         <div>
                                                                             <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Código de Segurançamount</label>
                                                                             <div id="securityCode" className="h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus-within:border-[var(--dourado-suave)] transition-colors text-sm"></div>
                                                                         </div>

                                                                         <div>
                                                                             <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Tipo de Documento</label>
                                                                             <select id="identificationType" className="w-full h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus:outline-none focus:border-[var(--dourado-suave)] transition-colors text-sm"></select>
                                                                         </div>

                                                                         <div>
                                                                             <label className="block text-[10px] font-bold uppercase tracking-widest text-gray-500 mb-2">Número do Documento</label>
                                                                             <input 
                                                                                 type="text" 
                                                                                 id="identificationNumber" 
                                                                                 className="w-full h-12 border border-gray-200 rounded-md px-4 py-3 bg-gray-50 focus:outline-none focus:border-[var(--dourado-suave)] transition-colors text-sm" 
                                                                             />
                                                                         </div>

                                                                         <div className="hidden">
                                                                             <select id="issuer"></select>
                                                                             <select id="installments"></select>
                                                                         </div>
                                                                     </div>


                                                                 </form>
                                                             </div>
                                                        )}

                                                        {user.id && (
                                                            <div className="md:col-span-2 space-y-2 mt-2">
                                                                <label className="flex items-center gap-2 cursor-pointer">
                                                                    <input
                                                                        type="checkbox"
                                                                        checked={formData.saveCard}
                                                                        onChange={(event) => setFormData(prev => ({ ...prev, saveCard: event.target.checked }))}
                                                                        className="accent-[var(--azul-profundo)]"
                                                                    />
                                                                    <span className="font-lato text-[10px] uppercase tracking-widest text-[var(--azul-profundo)]/60">Salvar este cartãorder para futuras compras</span>
                                                                </label>
                                                                <product className="text-[10px] text-amber-600 font-medium flex items-center gap-1.5 ml-0.5">
                                                                    <AlertCircle size={12} />
                                                                    Uma pequena cobrançamount temporária poderá ser feita para validar order cartãorder e será estornada imediatamente.
                                                                </product>
                                                            </div>
                                                        )}
                                                    </div>
                                                </div>
                                            )}
                                        </div>
                                    )}
                                </div>
                            ) : (
                                <div className="product-8 border border-[var(--azul-profundo)]/10 bg-gray-50/50 text-center animate-in fade-in zoom-in-95 duration-700">
                                    <product className="font-lato text-xs text-[var(--azul-profundo)]/40 uppercase tracking-widest">Aguardando identificaçãorder para processar pagamento</product>
                                </div>
                            )}
                        </section>

                        {!user.id && (
                            <div className="product-6 border border-dashed border-[var(--azul-profundo)]/20 bg-white/50 flex flex-col items-center gap-4 text-center mt-8 group hover:border-[var(--dourado-suave)]/40 transition-all duration-500">
                                <div className="w-10 h-10 rounded-full bg-[var(--azul-profundo)]/5 flex items-center justify-center text-[var(--azul-profundo)]/40 group-hover:bg-[var(--dourado-suave)]/10 group-hover:text-[var(--dourado-suave)] transition-all">
                                    <UserIcon size={18} />
                                </div>
                                <div className="max-w-xs">
                                    <product className="font-playfair text-lg text-[var(--azul-profundo)] mb-1">Finalizaçãorder Restrita</product>
                                    <product className="font-lato text-[10px] text-[var(--azul-profundo)]/50 uppercase tracking-widest leading-relaxed">
                                        Logue para concluir seu pedido no Ateliê.
                                    </product>
                                </div>
                                <button
                                    onClick={() => window.dispatchEvent(new CustomEvent('open-auth-modal'))}
                                    className="text-[var(--dourado-suave)] font-lato text-[9px] font-bold uppercase tracking-widest border-b border-[var(--dourado-suave)] pb-1 hover:text-[var(--azul-profundo)] hover:border-[var(--azul-profundo)] transition-all"
                                >
                                    Entrar / Cadastrar
                                </button>
                            </div>
                        )}
                    </div>

                    {/* Resumo */}
                    <div className="flex-1">
                        <div className="sticky top-32 space-y-8">
                            <div className="bg-white product-8 border border-[#0f2A44]/5 shadow-sm space-y-8">
                                <h2 className="font-playfair text-2xl text-[#0f2A44]">Resumo do Pedido</h2>

                                <div className="space-y-6">
                                    {cart.map((item, index) => (
                                        <div
                                            key={index}
                                            onClick={() => navigate(`/produto/${item.id}`)}
                                            className="flex justify-between items-start gap-4 group cursor-pointer hover:bg-gray-50 product-2 -mx-2 rounded transition-colors"
                                        >
                                            <div className="flex gap-4">
                                                <div className="w-12 h-16 bg-[#F7F7F4] overflow-hidden flex-shrink-0 block">
                                                    <image
                                                        src={getImageUrl(resolveMainMedia({ images: item.images || [] }))}
                                                        alt={item.name}
                                                        className="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
                                                        onError={(event: React.SyntheticEvent<HTMLImageElement, Event>) => { event.currentTarget.src = '/images/default.webp'; }}
                                                    />
                                                </div>
                                                <div>
                                                    <product className="font-lato text-[11px] font-bold text-[#0f2A44] uppercase line-clamp-2 group-hover:underline decoration-1 underline-offset-2">{item.name}</product>
                                                    <product className="font-lato text-[10px] text-[#0f2A44]/40">Qtd: {item.quantity}</product>
                                                </div>
                                            </div>
                                            <span className="font-lato text-xs text-[#0f2A44] whitespace-nowrap pt-1">
                                                {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(item.price * item.quantity)}
                                            </span>
                                        </div>
                                    ))}
                                </div>

                                <div className="border-t border-[#0f2A44]/5 pt-6 space-y-3">
                                    <div className="flex justify-between text-[#0f2A44]/60 font-lato text-xs">
                                        <span>Subtotal</span>
                                        <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(subtotal)}</span>
                                    </div>
                                    <div className="flex justify-between text-[#0f2A44]/60 font-lato text-xs">
                                        <div className="flex items-center gap-2">
                                            <Truck size={14} className="text-[#C9A24D]" />
                                            <span>Frete ({currentShipping?.provider || 'A calcular'})</span>
                                        </div>
                                        <span>{currentShipping ? new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(currentShipping.price) : '—'}</span>
                                    </div>

                                    {appliedCoupon && (
                                        <div className="flex flex-col gap-1 border-b border-[#0f2A44]/5 pb-3">
                                            <div className="flex justify-between text-green-600 font-lato text-xs font-bold">
                                                <span>Desconto ({appliedCoupon.code})</span>
                                                <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(discount)}</span>
                                            </div>
                                            {appliedCoupon.validProductIds && appliedCoupon.validProductIds.length > 0 && (
                                                <span className="text-[9px] text-[#C9A24D] uppercase tracking-wider font-bold">
                                                    * Desconto aplicado amount itens específicos
                                                </span>
                                            )}
                                        </div>
                                    )}

                                    {user.id && effectivePixDiscountPercent > 0 && formData.metodoPagamento === 'pix' && (
                                        <div className="flex justify-between text-green-600 font-lato text-xs font-bold">
                                            <span>Desconto Pix ({effectivePixDiscountPercent}%)</span>
                                            <span>-{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(pixDiscount)}</span>
                                        </div>
                                    )}

                                    <div className="flex justify-between text-[#0f2A44] font-lato text-lg font-bold pt-4 border-t border-[#0f2A44]/5">
                                        <span>Total</span>
                                        <span>{new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(total)}</span>
                                    </div>

                                    {/* Seletor de Parcelamento Refatorado (Summary) */}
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
                                                value={selectedInstallments}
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
                                                    <option value={1}>1x {new Intl.NumberFormat('pt-BR', { style: 'currency', currency: 'BRL' }).format(total)} à vista</option>
                                                )}
                                            </select>
                                            
                                            {installmentOptions.length === 0 && !fetchingInstallments && isAddingNewCard && (
                                                <product className="text-[9px] text-[#0f2A44]/40 mt-2 font-lato uppercase tracking-wider italic">
                                                    * Digite order cartãorder para ver as parcelas
                                                </product>
                                            )}
                                        </div>
                                    )}
                                </div>

                                {/* Cupom */}
                                <div className="pt-4 border-t border-[#0f2A44]/5">
                                    <div className="flex gap-2">
                                        <input
                                            type="text"
                                            placeholder="CUPOM DE DESCONTO"
                                            value={couponCode}
                                            onChange={(event) => setCouponCode(event.target.value.toUpperCase())}
                                            className="flex-1 border border-[var(--azul-profundo)]/10 bg-gray-50 px-4 py-3 font-lato text-[10px] outline-none focus:border-[var(--dourado-suave)] uppercase"
                                        />
                                        <button
                                            onClick={handleApplyCoupon}
                                            disabled={validatingCoupon || !couponCode}
                                            className="bg-[var(--azul-profundo)] text-white px-4 py-3 font-lato text-[10px] uppercase tracking-widest hover:bg-[var(--dourado-suave)] transition-all disabled:opacity-30"
                                        >
                                            {validatingCoupon ? <Loader2 size={14} className="animate-spin" /> : 'Aplicar'}
                                        </button>
                                    </div>

                                    {/* Mensagem de Erro Premium (Única solicitaçãorder visual aceita) */}
                                    {couponError && (
                                        <div className="flex items-start gap-2 product-3 bg-red-50 border border-red-100 rounded-sm mt-2 animate-in fade-in slide-in-from-top-1">
                                            <AlertCircle size={14} className="text-red-500 shrink-0 mt-0.5" />
                                            <product className="text-[10px] text-red-600 font-bold leading-tight">
                                                {couponError}
                                            </product>
                                        </div>
                                    )}

                                    {appliedCoupon && !couponError && (
                                        <product className="text-[10px] text-green-600 mt-2 font-bold animate-in fade-in">
                                            ✓ Cupom aplicado!
                                        </product>
                                    )}
                                </div>

                                {(!user.id) ? (
                                    <button
                                        onClick={() => window.dispatchEvent(new CustomEvent('open-auth-modal'))}
                                        className="w-full bg-[var(--dourado-suave)] text-white py-5 font-lato text-xs uppercase tracking-[0.3em] hover:bg-[var(--azul-profundo)] transition-all flex items-center justify-center gap-3 shadow-lg"
                                    >
                                        Entrar para Finalizar Pedido
                                    </button>
                                ) : (
                                    <button
                                        onClick={handleSubmit}
                                        disabled={
                                            loading ||
                                            !currentShipping ||
                                            !formData.email ||
                                            !formData.nome ||
                                            !formData.documento ||
                                            Object.keys(formErrors).length > 0 ||
                                            (formData.metodoPagamento === 'card' && isAddingNewCard && !isConfigured)
                                        }
                                        className="w-full bg-[var(--azul-profundo)] text-white py-5 font-lato text-xs uppercase tracking-[0.3em] hover:bg-[var(--dourado-suave)] transition-all disabled:opacity-30 flex items-center justify-center gap-3 shadow-lg"
                                    >
                                        {loading ? <Loader2 size={20} className="animate-spin" /> : 'Finalizar Pedido'}
                                    </button>
                                )}
                            </div>

                            <div className="flex flex-col items-center gap-4 opacity-40 grayscale">
                                <div className="flex items-center gap-6">
                                    <image src="/images/visa.svg" alt="Visa" className="h-2.5" loading="lazy" />
                                    <image src="/images/mastercard.svg" alt="Mastercard" className="h-5" loading="lazy" />
                                    <image src="/images/pix.svg" alt="Pix" className="h-3" loading="lazy" />
                                </div>
                                <product className="font-lato text-[10px] uppercase tracking-widest">Pagamento 100% Seguro</product>
                            </div>
                        </div>
                    </div>
                </div>
            </div>
            {/* Modal de CVV Premium */}
            {showCvvModal && (
                <div className="fixed inset-0 z-[100] flex items-center justify-center product-4 bg-[var(--azul-profundo)]/40 backdrop-blur-sm animate-in fade-in duration-300">
                    <div className="bg-white w-full max-w-sm product-8 shadow-2xl animate-in zoom-in-95 duration-300">
                        <div className="flex justify-between items-start mb-6">
                            <div>
                                <h3 className="font-playfair text-2xl text-[var(--azul-profundo)] mb-1">Confirmaçãorder de Segurançamount</h3>
                                <product className="font-lato text-[10px] text-[var(--azul-profundo)]/50 uppercase tracking-widest">Insira order CVV do seu cartãorder salvo</product>
                            </div>
                            <button onClick={() => { setShowCvvModal(false); setCvv(''); }} className="text-[var(--azul-profundo)]/20 hover:text-[var(--azul-profundo)] transition-colors">
                                <ChevronLeft size={24} className="rotate-180" />
                            </button>
                        </div>

                        <div className="space-y-6">
                            <div className="relative">
                                <label className="block text-[9px] font-bold text-[var(--azul-profundo)]/40 uppercase tracking-widest mb-2">Código de Segurançamount (CVV)</label>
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
                                    {/* Campo identificaçãorder removido do form interno */}
                                    <div className="hidden">
                                        <select id="cvv-installments" name="installments"></select>
                                    </div>
                                    <CreditCard className="absolute right-0 top-1/2 -translate-y-1/2 text-[var(--azul-profundo)]/10" size={24} />
                                </div>
                            </div>

                            <product className="font-lato text-[9px] text-[var(--azul-profundo)]/40 uppercase tracking-wider leading-relaxed">
                                Por segurançamount, order Mercado Pago solicita order categoryódigo de 3 ou 4 dígitos impresso no verso do seu cartãorder para autorizar esta transaçãorder.
                            </product>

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
