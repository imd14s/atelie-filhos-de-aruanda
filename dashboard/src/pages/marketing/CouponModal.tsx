import React, { useState, useEffect, useMemo } from 'react';
import { Search, ToggleLeft, ToggleRight } from 'lucide-react';
import type { CreateCouponDTO } from '../../types/marketing';
import { COUPON_LIMITS } from '../../types/marketing';
import type { Product } from '../../types/product';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';
import { ProductService } from '../../services/ProductService';
import { getVariantImages } from '../../utils/productImages';
import { ProductImageLightbox } from '../../components/common/ProductImageLightbox';
import { useProductImageLightbox } from '../../hooks/useProductImageLightbox';

interface CouponModalProps {
  isOpen: boolean;
  onClose: () => void;
  onSave: (_coupon: CreateCouponDTO) => Promise<void>;
  initialData?: CreateCouponDTO & { usageLimit?: number | null };
}

type CouponFormData = CreateCouponDTO & { usageLimit?: number | null; unlimitedUsage: boolean };

/**
 * Validates coupon value against business rules.
 * PERCENTAGE: value must be >= MIN_VALUE and <= MAX_PERCENTAGE
 * FIXED: value must be >= MIN_VALUE and <= MAX_FIXED_VALUE
 * Returns error message or empty string if valid.
 */
function validateCouponValue(value: number, type: 'PERCENTAGE' | 'FIXED'): string {
  if (!value || value <= 0) {
    return 'O valor deve ser maior que zero.';
  }
  if (type === 'PERCENTAGE' && value > COUPON_LIMITS.MAX_PERCENTAGE) {
    return `Porcentagem máxima permitida é ${COUPON_LIMITS.MAX_PERCENTAGE}%.`;
  }
  if (type === 'FIXED' && value > COUPON_LIMITS.MAX_FIXED_VALUE) {
    return `Valor fixo máximo permitido é R$ ${COUPON_LIMITS.MAX_FIXED_VALUE},00.`;
  }
  return '';
}

export function CouponModal({ isOpen, onClose, onSave, initialData }: CouponModalProps) {
  const [formData, setFormData] = useState<CouponFormData>({
    code: '',
    type: 'PERCENTAGE',
    value: 0,
    usageLimit: 100,
    maxUsage: 100,
    unlimitedUsage: false,
    usageLimitPerUser: 1,
    minPurchaseValue: 0,
    validProductIds: []
  });
  const { addToast } = useToast();
  const [loading, setLoading] = useState(false);
  const [products, setProducts] = useState<Product[]>([]);
  const [searchTerm, setSearchTerm] = useState('');
  const lightbox = useProductImageLightbox();

  const valueError = useMemo(
    () => validateCouponValue(formData.value, formData.type),
    [formData.value, formData.type]
  );

  const isFormValid = formData.value > 0 && !valueError;

  useEffect(() => {
    if (isOpen) {
      ProductService.getAll({ size: 1000 }).then(response => setProducts(response.content || [])).catch(console.error);
      if (initialData) {
        const currentUsageLimit = initialData.usageLimit ?? initialData.maxUsage ?? null;
        const isUnlimited = currentUsageLimit === null;
        setFormData({
          code: initialData.code || '',
          type: initialData.type || 'PERCENTAGE',
          value: initialData.value || 0,
          usageLimit: isUnlimited ? null : currentUsageLimit,
          maxUsage: isUnlimited ? null : currentUsageLimit,
          unlimitedUsage: isUnlimited,
          usageLimitPerUser: initialData.usageLimitPerUser || 1,
          minPurchaseValue: initialData.minPurchaseValue || 0,
          validProductIds: initialData.validProductIds || [],
          expiresAt: initialData.expiresAt,
          active: initialData.active,
          isPublic: initialData.isPublic,
          requiresSubscription: initialData.requiresSubscription
        });
      } else {
        setFormData({
          code: '',
          type: 'PERCENTAGE',
          value: 0,
          usageLimit: 100,
          maxUsage: 100,
          unlimitedUsage: false,
          usageLimitPerUser: 1,
          minPurchaseValue: 0,
          validProductIds: []
        });
      }
    }
  }, [initialData, isOpen]);

  if (!isOpen) return null;

  const maxValue = formData.type === 'PERCENTAGE' ? COUPON_LIMITS.MAX_PERCENTAGE : COUPON_LIMITS.MAX_FIXED_VALUE;

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    if (valueError) return;
    try {
      setLoading(true);
      await onSave(formData);
      addToast(initialData ? 'Cupom atualizado com sucesso!' : 'Cupom criado com sucesso!', 'success');
      onClose();
    } catch {
      addToast(initialData ? 'Erro ao atualizar cupom' : 'Erro ao criar cupom', 'error');
    } finally {
      setLoading(false);
    }
  };

  return (
    <BaseModal
      isOpen={isOpen}
      onClose={onClose}
      title={initialData ? 'Editar Cupom' : 'Novo Cupom'}
    >
      <form onSubmit={handleSubmit} className="space-y-4">
        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Código do Cupom</label>
          <input
            required
            type="text"
            value={formData.code}
            onChange={event => setFormData({ ...formData, code: event.target.value.toUpperCase() })}
            placeholder="Ex: VERAS25"
            className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none uppercase"
          />
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Tipo</label>
            <select
              value={formData.type}
              onChange={event => setFormData({ ...formData, type: event.target.value as 'PERCENTAGE' | 'FIXED' })}
              className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
            >
              <option value="PERCENTAGE">Porcentagem (%)</option>
              <option value="FIXED">Valor Fixo (R$)</option>
            </select>
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">
              {formData.type === 'PERCENTAGE' ? 'Porcentagem (%)' : 'Valor (R$)'}
            </label>
            <input
              required
              type="number"
              step="0.01"
              min={COUPON_LIMITS.MIN_VALUE}
              max={maxValue}
              value={formData.value === 0 ? '' : formData.value}
              onChange={event => setFormData({ ...formData, value: event.target.value === '' ? 0 : parseFloat(event.target.value) })}
              placeholder={formData.type === 'PERCENTAGE' ? "10" : "10.00"}
              className={`w-full p-2 border rounded-lg focus:ring-2 outline-none ${valueError ? 'border-red-500 focus:ring-red-500' : 'focus:ring-indigo-500'}`}
            />
            {valueError && (
              <p className="mt-1 text-xs text-red-600" data-testid="value-error">{valueError}</p>
            )}
            <p className="mt-1 text-xs text-gray-500 italic">
              {formData.type === 'PERCENTAGE'
                ? `Máximo: ${COUPON_LIMITS.MAX_PERCENTAGE}%`
                : `Máximo: R$ ${COUPON_LIMITS.MAX_FIXED_VALUE},00`}
            </p>
          </div>
        </div>

        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Limite Total</label>
            {!formData.unlimitedUsage && (
              <input
                required
                type="number"
                min={1}
                value={formData.usageLimit === 0 || !formData.usageLimit ? '' : formData.usageLimit}
                onChange={event => {
                  const parsedValue = event.target.value === '' ? 0 : parseInt(event.target.value);
                  setFormData({ ...formData, usageLimit: parsedValue, maxUsage: parsedValue });
                }}
                placeholder="100"
                data-testid="coupon-usage-limit-input"
                className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
              />
            )}
            <button
              type="button"
              role="switch"
              aria-checked={formData.unlimitedUsage}
              aria-label="Cupom com limite total de usos ilimitado"
              data-testid="coupon-unlimited-toggle"
              onClick={() => {
                const isUnlimited = !formData.unlimitedUsage;
                setFormData({
                  ...formData,
                  unlimitedUsage: isUnlimited,
                  usageLimit: isUnlimited ? null : (formData.usageLimit || 100),
                  maxUsage: isUnlimited ? null : (formData.maxUsage || 100)
                });
              }}
              className="mt-2 inline-flex items-center gap-1.5 text-sm text-gray-600 hover:text-gray-800 transition"
            >
              {formData.unlimitedUsage
                ? <ToggleRight size={20} className="text-indigo-600" />
                : <ToggleLeft size={20} className="text-gray-300" />}
              Ilimitado
            </button>
          </div>
          <div>
            <label className="block text-sm font-medium text-gray-700 mb-1">Limite por Usuário</label>
            <input
              required
              type="number"
              min={1}
              value={formData.usageLimitPerUser === 0 ? '' : formData.usageLimitPerUser}
              onChange={event => setFormData({ ...formData, usageLimitPerUser: event.target.value === '' ? 0 : parseInt(event.target.value) })}
              placeholder="1"
              className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
            />
          </div>
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Valor Mínimo da Compra (R$)</label>
          <input
            type="number"
            step="0.01"
            value={formData.minPurchaseValue === 0 ? '' : formData.minPurchaseValue}
            onChange={event => setFormData({ ...formData, minPurchaseValue: event.target.value === '' ? 0 : parseFloat(event.target.value) })}
            placeholder="0.00"
            className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
          />
          <p className="mt-1 text-xs text-gray-500 italic">Deixe em branco ou digite 0 para ignorar o valor mínimo.</p>
        </div>

        <div>
          <label className="block text-sm font-medium text-gray-700 mb-1">Produtos Aplicáveis</label>
          <div className="relative mb-2">
            <input
              type="text"
              placeholder="Buscar produto..."
              value={searchTerm}
              onChange={event => setSearchTerm(event.target.value)}
              className="w-full p-2 pl-8 border rounded-lg text-sm focus:ring-2 focus:ring-indigo-500 outline-none"
            />
            <Search className="absolute left-2.5 top-2.5 text-gray-400" size={16} />
          </div>
          <div className="border rounded-lg max-h-[200px] overflow-y-auto divide-y bg-gray-50/50">
            {products.length === 0 ? (
              <div className="p-4 text-center text-sm text-gray-500 italic">Carregando produtos...</div>
            ) : products.filter((product: Product) => !searchTerm || product.variants[0]?.title?.toLowerCase().includes(searchTerm.toLowerCase())).length === 0 ? (
              <div className="p-4 text-center text-sm text-gray-500">Nenhum produto encontrado.</div>
            ) : (
              products
                .filter((product: Product) => !searchTerm || product.variants[0]?.title?.toLowerCase().includes(searchTerm.toLowerCase()))
                .map((product: Product) => (
                  <label key={product.id} className="flex items-center p-2 hover:bg-white cursor-pointer transition">
                    <input
                      type="checkbox"
                      checked={formData.validProductIds?.includes(product.id)}
                      onChange={() => {
                        const currentIds = formData.validProductIds || [];
                        const newIds = currentIds.includes(product.id)
                          ? currentIds.filter((id: string) => id !== product.id)
                          : [...currentIds, product.id];
                        setFormData({ ...formData, validProductIds: newIds });
                      }}
                      className="rounded border-gray-300 text-indigo-600 focus:ring-indigo-500 mr-3"
                    />
                    <div className="flex items-center gap-2 overflow-hidden">
                      {product.variants?.[0]?.media && product.variants[0].media.length > 0 && (
                        <button type="button" onClick={(event) => { event.stopPropagation(); lightbox.open(getVariantImages(product.variants?.[0]), product.variants?.[0]?.title || 'Produto'); }} aria-label="Visualizar imagem do produto" className="block focus:outline-none focus-visible:ring-2 focus-visible:ring-indigo-500 rounded">
                          <img src={product.variants[0].media[0].url} alt="" className="w-8 h-8 rounded object-cover flex-shrink-0" />
                        </button>
                      )}
                      <span className="text-sm text-gray-700 truncate">{product.variants[0]?.title}</span>
                    </div>

                  </label>
                ))
            )}
          </div>
          <p className="mt-1 text-xs text-gray-500 italic">
            {formData.validProductIds?.length || 0} produto(s) selecionado(s). Se vazio, o cupom vale para todos os produtos.
          </p>
        </div>

        <div className="flex gap-3 pt-4">
          <Button
            type="button"
            onClick={onClose}
            variant="secondary"
            className="flex-1"
          >
            Cancelar
          </Button>
          <Button
            isLoading={loading}
            type="submit"
            variant="primary"
            className="flex-1"
            disabled={!isFormValid}
          >
            {initialData ? 'Salvar Alterações' : 'Criar Cupom'}
          </Button>
    <ProductImageLightbox
      isOpen={lightbox.isOpen}
      images={lightbox.images}
      initialIndex={lightbox.initialIndex}
      title={lightbox.title}
      onClose={lightbox.close}
    />
        </div>
      </form>
    </BaseModal>
  );
}
