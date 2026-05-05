import React, { useState, useEffect } from 'react';
import { Search } from 'lucide-react';
import type { CreateCouponDTO } from '../../types/marketing';
import type { Product } from '../../types/product';
import BaseModal from '../../components/ui/BaseModal';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';
import { ProductService } from '../../services/ProductService';

interface CouponModalProps {
    isOpen: boolean;
    onClose: () => void;
    onSave: (_coupon: CreateCouponDTO) => Promise<void>;
    initialData?: CreateCouponDTO;
}

export function CouponModal({ isOpen, onClose, onSave, initialData }: CouponModalProps) {
  const [formData, setFormData] = useState<CreateCouponDTO & { usageLimit?: number }>({
    code: '',
    type: 'PERCENTAGE',
    value: 0,
    usageLimit: 100,
    maxUsage: 100,
    usageLimitPerUser: 1,
    minPurchaseValue: 0,
    validProductIds: []
  });
    const { addToast } = useToast();
    const [loading, setLoading] = useState(false);
    const [products, setProducts] = useState<Product[]>([]);
    const [searchTerm, setSearchTerm] = useState('');

    useEffect(() => {
        if (isOpen) {
            ProductService.getAll({ size: 1000 }).then(response => setProducts(response.data.content || [])).catch(console.error);
      if (initialData) {
        setFormData({
          code: initialData.code || '',
          type: initialData.type || 'PERCENTAGE',
          value: initialData.value || 0,
          usageLimit: (initialData as unknown as { usageLimit?: number }).usageLimit || initialData.maxUsage || 100,
          maxUsage: initialData.maxUsage || 100,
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
          usageLimitPerUser: 1,
          minPurchaseValue: 0,
          validProductIds: []
        });
      }
        }
    }, [initialData, isOpen]);

    if (!isOpen) return null;

    const handleSubmit = async (event: React.FormEvent) => {
        event.preventDefault();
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

                <div className="grid grid-cols-2 gap-4">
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
                            value={formData.value === 0 ? '' : formData.value}
                            onChange={event => setFormData({ ...formData, value: event.target.value === '' ? 0 : parseFloat(event.target.value) })}
                            placeholder={formData.type === 'PERCENTAGE' ? "10" : "50.00"}
                            className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                        />
                    </div>
                </div>

                <div className="grid grid-cols-2 gap-4">
                    <div>
                        <label className="block text-sm font-medium text-gray-700 mb-1">Limite Total</label>
                        <input
                            required
                            type="number"
                            value={formData.usageLimit === 0 ? '' : formData.usageLimit}
                            onChange={event => {
              const parsedValue = event.target.value === '' ? 0 : parseInt(event.target.value);
              setFormData({ ...formData, usageLimit: parsedValue, maxUsage: parsedValue });
            }}
                            placeholder="100"
                            className="w-full p-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                        />
                    </div>
                    <div>
                        <label className="block text-sm font-medium text-gray-700 mb-1">Limite por Usuário</label>
                        <input
                            required
                            type="number"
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
                        ) : products.filter((product: Product) => !searchTerm || product.title?.toLowerCase().includes(searchTerm.toLowerCase())).length === 0 ? (
                            <div className="p-4 text-center text-sm text-gray-500">Nenhum produto encontrado.</div>
                        ) : (
                            products
                                .filter((product: Product) => !searchTerm || product.title?.toLowerCase().includes(searchTerm.toLowerCase()))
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
                                                <img src={product.variants[0].media[0].url} alt="" className="w-8 h-8 rounded object-cover flex-shrink-0" />
                                            )}
                                            <span className="text-sm text-gray-700 truncate">{product.title}</span>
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
                    >
                        {initialData ? 'Salvar Alterações' : 'Criar Cupom'}
                    </Button>
                </div>
            </form>
        </BaseModal>
    );
}
