import React, { useState } from 'react';
import { X, User, CreditCard, Percent } from 'lucide-react';
import type { AffiliateCreateRequest } from '../../types/affiliate';

interface AffiliateCreateModalProps {
  isOpen: boolean;
  onClose: () => void;
  onCreate: (data: AffiliateCreateRequest) => Promise<void>;
}

export function AffiliateCreateModal({ isOpen, onClose, onCreate }: AffiliateCreateModalProps) {
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
const [formData, setFormData] = useState<AffiliateCreateRequest>({
name: '',
email: '',
document: '',
code: '',
commissionRate: 10,
couponDiscountPercentage: 5,
bankCode: '',
bankAgency: '',
bankAccount: '',
bankAccountType: 'CHECKING',
pixKey: '',
});

  if (!isOpen) return null;

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    setError('');

    // Validate email format
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    if (!emailRegex.test(formData.email)) {
      setError('Email inválido');
      return;
    }

    // Validate code is not empty
    if (!formData.code || formData.code.trim() === '') {
      setError('Código do cupom é obrigatório');
      return;
    }

    setLoading(true);
    try {
      await onCreate(formData);
      onClose();
    } catch (exception: unknown) {
      const axiosErr = exception as { response?: { data?: { message?: string } }; message?: string };
      const errorMessage = axiosErr.response?.data?.message || axiosErr.message || 'Erro ao criar afiliado';
      setError(errorMessage);
      console.error('Failed to create affiliate:', exception);
    } finally {
      setLoading(false);
    }
  };

  const handleChange = (event: React.ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
    const { name, value } = event.target;
setFormData(prev => ({
...prev,
[name]: name === 'commissionRate' || name === 'couponDiscountPercentage' ? parseFloat(value) : value
}));
  };

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/50 backdrop-blur-sm">
      <div className="bg-white rounded-2xl shadow-xl w-full max-w-2xl max-h-[90vh] overflow-y-auto">
<div className="flex justify-between items-center p-6 border-b sticky top-0 bg-white z-10">
<h2 className="text-xl font-bold text-gray-800">Novo Afiliado</h2>
<button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-full transition">
<X size={20} />
</button>
</div>

{error && (
<div className="p-4 bg-red-50 border border-red-200 rounded-lg m-6">
<p className="text-red-700 text-sm font-medium">{error}</p>
</div>
)}

<form onSubmit={handleSubmit} className="p-6 space-y-8">
          {/* Dados Pessoais */}
          <section>
            <div className="flex items-center gap-2 mb-4 text-indigo-600 font-semibold">
              <User size={18} />
              <h3>Informações Pessoais</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">Nome Completo <span className="text-red-500">*</span></label>
                <input
                  required
                  name="name"
                  value={formData.name}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="Ex: João Silva"
                />
              </div>
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">E-mail <span className="text-red-500">*</span></label>
                <input
                  required
                  type="email"
                  name="email"
                  value={formData.email}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="joao@email.com"
                />
              </div>
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">CPF ou CNPJ</label>
                <input
                  name="document"
                  value={formData.document}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="Apenas números"
                />
              </div>
            </div>
          </section>

          {/* Configuração do Programa */}
          <section>
            <div className="flex items-center gap-2 mb-4 text-green-600 font-semibold">
              <Percent size={18} />
              <h3>Programa de Afiliados</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">Código do Cupom <span className="text-red-500">*</span></label>
                <input
                  required
                  name="code"
                  value={formData.code}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="Ex: JOAO10"
                />
              </div>
<div className="space-y-1">
<label className="text-xs font-medium text-gray-500 uppercase">Taxa de Comissão (%) <span className="text-red-500">*</span></label>
<input
required
type="number"
name="commissionRate"
value={formData.commissionRate}
onChange={handleChange}
min="0"
max="50"
className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
/>
</div>
<div className="space-y-1">
<label className="text-xs font-medium text-gray-500 uppercase">Desconto do Cupom (%) <span className="text-red-500">*</span></label>
<input
required
type="number"
name="couponDiscountPercentage"
value={formData.couponDiscountPercentage}
onChange={handleChange}
min="0"
max="5"
step="0.5"
className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
/>
<p className="text-xs text-gray-400 mt-1">Máx. 5%. Código: <span className="font-mono font-bold text-indigo-600">{formData.code || '—'}</span></p>
</div>
            </div>
          </section>

          {/* Dados Bancários */}
          <section>
            <div className="flex items-center gap-2 mb-4 text-amber-600 font-semibold">
              <CreditCard size={18} />
              <h3>Dados para Pagamento</h3>
            </div>
            <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">Banco (Código)</label>
                <input
                  name="bankCode"
                  value={formData.bankCode}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="Ex: 001"
                />
              </div>
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">Agência</label>
                <input
                  name="bankAgency"
                  value={formData.bankAgency}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                />
              </div>
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">Conta</label>
                <input
                  name="bankAccount"
                  value={formData.bankAccount}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="Número com dígito"
                />
              </div>
              <div className="space-y-1">
                <label className="text-xs font-medium text-gray-500 uppercase">Tipo de Conta</label>
                <select
                  name="bankAccountType"
                  value={formData.bankAccountType}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                >
                  <option value="CHECKING">Corrente</option>
                  <option value="SAVINGS">Poupança</option>
                </select>
              </div>
              <div className="space-y-1 md:col-span-2">
                <label className="text-xs font-medium text-gray-500 uppercase">Chave PIX</label>
                <input
                  name="pixKey"
                  value={formData.pixKey}
                  onChange={handleChange}
                  className="w-full px-4 py-2 bg-gray-50 border border-gray-200 rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
                  placeholder="Email, CPF, Telefone ou Aleatória"
                />
              </div>
            </div>
          </section>

          <div className="pt-4 flex gap-3 sticky bottom-0 bg-white pb-6">
            <button
              type="button"
              onClick={onClose}
              className="flex-1 px-4 py-2 text-gray-600 font-medium hover:bg-gray-100 rounded-lg transition"
            >
              Cancelar
            </button>
            <button
              type="submit"
              disabled={loading}
              className="flex-1 px-4 py-2 bg-indigo-600 text-white font-medium rounded-lg hover:bg-indigo-700 disabled:opacity-50 transition"
            >
              {loading ? 'Criando...' : 'Criar Afiliado'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
