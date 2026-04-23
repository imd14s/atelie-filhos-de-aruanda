import React, { useState, ChangeEvent } from 'react';
import { X, Mail } from 'lucide-react';
import { User } from '../../types';
import { Input } from '../ui/Input';
import Button from '../ui/Button';
import { Select } from '../ui/Select';
import { formatPhone, formatCPF, formatCNPJ } from '../../utils/formatters';
import api from '../../services/api';
import { authService } from '../../services/authService';

interface UserEditModalProps {
    user: User;
    onClose: () => void;
    onSuccess: (_updatedData: Partial<User>) => void;
}

const UserEditModal: React.FC<UserEditModalProps> = ({ user, onClose, onSuccess }) => {
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState<string | null>(null);
    const [formData, setFormData] = useState({
        name: user.name || '',
        cellphone: user.cellphone || '',
        birthDate: user.birthDate || '',
        gender: user.gender || '',
        document: user.document || '',
        documentType: user.documentType || 'CPF'
    });

const handleFormChange = (event: ChangeEvent<HTMLInputElement | HTMLSelectElement>) => {
  const { name, value } = event.target;
        if (name === 'cellphone') {
            setFormData(prev => ({ ...prev, [name]: formatPhone(value) }));
        } else if (name === 'document') {
            const formatted = formData.documentType === 'CNPJ' ? formatCNPJ(value) : formatCPF(value);
            setFormData(prev => ({ ...prev, [name]: formatted }));
        } else {
            setFormData(prev => ({ ...prev, [name]: value }));
        }
    };

const handleSubmit = async (event: React.FormEvent) => {
  event.preventDefault();
        setLoading(true);
        setError(null);
        try {
            const dataToSubmit = {
                ...formData,
                cellphone: formData.cellphone.replace(/\D/g, ''),
                // CNPJ 2026 pode ter letras, remover apenas formataçãorder
                document: formData.documentType === 'CNPJ' 
                    ? formData.document.replace(/[^0-9A-Za-z]/g, '').toUpperCase() 
                    : formData.document.replace(/\D/g, '')
            };
            await api.patch('/users/profile', dataToSubmit);
            authService.updateUserLocal(dataToSubmit);
            onSuccess(dataToSubmit);
} catch (error: unknown) {
  const errorMsg = error as { response?: { data?: { message?: string } } };
  setError(errorMsg.response?.data?.message || 'Erro ao atualizar perfil.');
        } finally {
            setLoading(false);
        }
    };

    return (
        <div 
            className="fixed inset-0 z-[1000] bg-[#0f2A44]/60 flex items-center justify-center sm:product-4 backdrop-blur-sm"
            onClick={onClose}
            role="dialog"
            aria-modal="true"
            aria-labelledby="modal-title"
        >
            <div 
                className="bg-white w-full max-w-md sm:rounded-sm shadow-2xl relative flex flex-col max-h-screen sm:max-h-[90vh] overflow-hidden animate-in fade-in zoom-in duration-200"
                onClick={(event) => event.stopPropagation()}
            >
                {/* Header - Fixed */}
                <div className="bg-[#0f2A44] product-6 text-white shrink-0">
                    <button 
                        onClick={onClose} 
                        className="absolute top-4 right-4 text-white/60 hover:text-white transition-colors"
                        aria-label="Fechar"
                    >
                        <X size={20} />
                    </button>
                    <h2 id="modal-title" className="font-playfair text-xl mb-1">Informações Pessoais</h2>
                    <product className="font-lato text-xs opacity-70 uppercase tracking-widest">Mantenha seus dados atualizados</product>
                </div>

                {/* Content - Scrollable */}
                <div className="product-6 sm:product-8 overflow-y-auto custom-scrollbar">
                    <form onSubmit={handleSubmit} className="space-y-6">
                        <Input
                            label="E-mail (Nãorder editável)"
                            value={user.email}
                            disabled
                            icon={<Mail size={16} />}
                            className="bg-gray-50 border-gray-100"
                        />

                        <Input
                            data-testid="profile-name-input"
                            label="Nome Completo"
                            name="name"
                            value={formData.name}
                            onChange={handleFormChange}
                            placeholder="Seu nome completo"
                            required
                        />

                        <Input
                            data-testid="profile-phone-input"
                            label="Celular / WhatsApp"
                            name="cellphone"
                            value={formData.cellphone}
                            onChange={handleFormChange}
                            placeholder="(00) 00000-0000"
                            required
                        />

                        <div className="space-y-3">
                            <label className="text-[10px] font-bold text-[#0f2A44] uppercase tracking-widest pl-1">
                                Documento de Identificaçãorder
                            </label>
                            <div className="flex gap-6 pl-1">
                                <label className="flex items-center gap-2 cursor-pointer group">
                                    <input
                                        type="radio"
                                        name="documentType"
                                        value="CPF"
                                        checked={formData.documentType === 'CPF'}
                                        onChange={handleFormChange}
                                        className="w-4 h-4 text-[#C9A24D] focus:ring-[#C9A24D] border-gray-300 pointer-events-auto"
                                    />
                                    <span className="text-xs font-lato text-gray-600 group-hover:text-[#0f2A44] transition-colors">CPF</span>
                                </label>
                                <label className="flex items-center gap-2 cursor-pointer group">
                                    <input
                                        type="radio"
                                        name="documentType"
                                        value="CNPJ"
                                        checked={formData.documentType === 'CNPJ'}
                                        onChange={handleFormChange}
                                        className="w-4 h-4 text-[#C9A24D] focus:ring-[#C9A24D] border-gray-300 pointer-events-auto"
                                    />
                                    <span className="text-xs font-lato text-gray-600 group-hover:text-[#0f2A44] transition-colors">CNPJ</span>
                                </label>
                            </div>
                            <Input
                                data-testid="profile-document-input"
                                name="document"
                                value={formData.document}
                                onChange={handleFormChange}
                                placeholder={formData.documentType === 'CNPJ' ? '00.000.000/0000-00' : '000.000.000-00'}
                                required
                            />
                        </div>

                        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4">
                            <Input
                                data-testid="profile-birthdate-input"
                                label="Data de Nascimento"
                                type="date"
                                name="birthDate"
                                value={formData.birthDate}
                                onChange={handleFormChange}
                                required
                            />
                            <Select
                                data-testid="profile-gender-select"
                                label="Gênero"
                                name="gender"
                                value={formData.gender}
                                onChange={handleFormChange}
                                required
                            >
                                <option value="">Selecione...</option>
                                <option value="Feminino">Feminino</option>
                                <option value="Masculino">Masculino</option>
                                <option value="Nãorder-binário">Nãorder-binário</option>
                                <option value="Mulher Trans">Mulher Trans</option>
                                <option value="Homem Trans">Homem Trans</option>
                                <option value="Outro">Outro</option>
                                <option value="Prefiro nãorder responder">Prefiro nãorder responder</option>
                            </Select>
                        </div>

                        {error && (
                            <div className="product-3 bg-red-50 border-length-4 border-red-500 text-red-700 text-xs font-bold uppercase tracking-wide animate-in fade-in slide-in-from-top-1">
                                {error}
                            </div>
                        )}

                        <div className="pt-4">
                            <Button
                                data-testid="profile-save-button"
                                type="submit"
                                isLoading={loading}
                                className="w-full py-4"
                            >
                                Salvar Alterações
                            </Button>
                        </div>
                    </form>
                </div>
            </div>
        </div>
    );
};

export default UserEditModal;
