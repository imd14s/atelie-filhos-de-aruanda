import React, { useState, ChangeEvent } from 'react';
import { User as UserIcon, Shield, CreditCard, ChevronRight, MapPin, Bell, Lock, Gift, Mail, AlertTriangle, X, Loader2, Camera } from 'lucide-react';
import Cropper, { Area, Point } from 'react-easy-crop';
import { getCroppedImg } from '../utils/imageUtils';
import { useOutletContext, useNavigate, Link } from 'react-router-dom';
import api from '../services/api';
import { authService } from '../services/authService';
import { User } from '../types';
import PasswordChangeForm from '../components/profile/PasswordChangeForm';
import SEO from '../components/SEO';

interface UserContext {
    user: User | null;
}

type ModalType = 'info' | 'security' | 'cancel' | 'crop' | null;

const ProfilePage: React.FC = () => {
    const { user } = useOutletContext<UserContext>();
    const navigate = useNavigate();

    const [modal, setModal] = useState<ModalType>(null);
    const [loading, setLoading] = useState<boolean>(false);
    const [actionMsg, setActionMsg] = useState<string>('');

    const [formData, setFormData] = useState({
        name: user?.name || '',
        cellphone: user?.cellphone || '',
        birthDate: user?.birthDate || '',
        gender: user?.gender || ''
    });

    const formatPhone = (value: string) => {
        const numbers = value.replace(/\D/g, '');
        return numbers.replace(/(\d{2})(\d{5})(\d{4})/, '($1) $2-$3').substring(0, 15);
    };

    const handleFormChange = (e: ChangeEvent<HTMLInputElement>) => {
        const { name, value } = e.target;
        if (name === 'cellphone') {
            setFormData(prev => ({ ...prev, [name]: formatPhone(value) }));
        } else {
            setFormData(prev => ({ ...prev, [name]: value }));
        }
    };

    const handleUpdateProfile = async (e: React.FormEvent) => {
        e.preventDefault();
        setLoading(true);
        setActionMsg('');
        try {
            await api.patch('/users/profile', formData);
            authService.updateUserLocal(formData);
            setActionMsg('Perfil atualizado com sucesso!');
            setTimeout(() => {
                setModal(null);
                setActionMsg('');
            }, 2000);
        } catch (error: unknown) {
            const err = error as { response?: { data?: { message?: string } } };
            setActionMsg(err.response?.data?.message || 'Erro ao atualizar perfil.');
        } finally {
            setLoading(false);
        }
    };

    // State for Cropping
    const [image, setImage] = useState<string | null>(null);
    const [crop, setCrop] = useState<Point>({ x: 0, y: 0 });
    const [zoom, setZoom] = useState<number>(1);
    const [croppedAreaPixels, setCroppedAreaPixels] = useState<Area | null>(null);

    const onCropComplete = (_croppedArea: Area, croppedAreaPixels: Area) => {
        setCroppedAreaPixels(croppedAreaPixels);
    };

    const handleAction = async (endpoint: string, payload: Record<string, unknown>, successMsg: string) => {
        setLoading(true);
        setActionMsg('');
        try {
            await api.post(endpoint, payload);
            setActionMsg(successMsg);
            setTimeout(() => { setModal(null); setActionMsg(''); }, 2000);
        } catch (error: unknown) {
            const err = error as { response?: { data?: { message?: string } } };
            setActionMsg(err.response?.data?.message || 'Ocorreu um erro.');
        }
        setLoading(false);
    };

    const handleCancelAccount = async () => {
        if (!user?.id) return;
        setLoading(true); // Keep setLoading(true) here as it's part of the original logic before the try block
        try {
            // The instruction implies a change to this line, and the provided snippet shows a new structure.
            // Assuming the user wants to replace the old delete call with the new one,
            // and the surrounding `if (confirmResult.isConfirmed)` and `setIsDeleting(true)`
            // are part of a larger, unprovided context (e.g., a SweetAlert confirmation).
            // For now, I will only apply the direct change to the API call as per the primary instruction.
            // If the user intended to add SweetAlert logic, they would need to provide the full context.
            await api.delete('/users/profile');
            authService.logout();
            navigate('/login');
        } catch (err) {
            setActionMsg('Erro ao cancelar conta. Entre em contato com o suporte.');
            setLoading(false);
        }
    };

    const onFileChange = (e: ChangeEvent<HTMLInputElement>) => {
        if (e.target.files && e.target.files.length > 0) {
            const file = e.target.files[0];
            const reader = new FileReader();
            reader.addEventListener('load', () => {
                setImage(reader.result as string);
                setModal('crop');
            });
            reader.readAsDataURL(file);
        }
    };

    const handleUploadCrop = async () => {
        if (!image || !croppedAreaPixels || !user) return;
        setLoading(true);
        try {
            const croppedImageBlob = await getCroppedImg(image, croppedAreaPixels);
            if (!croppedImageBlob) throw new Error("Falha ao gerar imagem cortada");

            const file = new File([croppedImageBlob], 'profile-photo.jpg', { type: 'image/jpeg' });

            const formData = new FormData();
            formData.append('file', file);
            formData.append('category', 'avatars');
            formData.append('public', 'true');

            // 1. Upload da imagem
            const uploadResp = await api.post('/media/upload', formData, {
                headers: { 'Content-Type': 'multipart/form-data' }
            });

            // 2. A url retornada direta do Cloudinary (storageKey)
            const photoUrl = uploadResp.data.url;

            // 3. Atualizar o perfil do usuário
            await api.patch('/users/profile/photo', { photoUrl });

            // 4. Atualizar localStorage e estado global (reatividade imediata)
            authService.updateUserLocal({ photoUrl });

            setActionMsg('Foto atualizada com sucesso!');
            setModal(null);
            setTimeout(() => setActionMsg(''), 3000);
        } catch (error: unknown) {
            console.error('Erro ao atualizar foto:', error);
            const err = error as { response?: { data?: { error?: string, message?: string } } };
            const detail = err.response?.data?.error || err.response?.data?.message || 'Erro ao atualizar foto.';
            console.log('Detalhes da falha no upload:', err.response?.data);
            setActionMsg(detail);
        } finally {
            setLoading(false);
        }
    };

    if (!user) return null;

    return (
        <div className="w-full pb-12 font-lato relative">
            <SEO
                title={`Meu Perfil | ${user.name || 'Ateliê Filhos de Aruanda'}`}
                description="Gerencie sua conta, endereços e pedidos no Ateliê Filhos de Aruanda."
            />
            <div className="max-w-4xl mx-auto px-4 pt-8">
                {/* Header Profile */}
                <div className="flex items-center gap-6 mb-10">
                    <div className="relative group">
                        <div className="w-24 h-24 rounded-full bg-[var(--azul-profundo)] text-[var(--dourado-suave)] flex items-center justify-center text-3xl font-bold font-playfair shadow-lg overflow-hidden border-2 border-[var(--dourado-suave)]">
                            {user.photoUrl ? (
                                <img
                                    src={user.photoUrl}
                                    alt={user.name}
                                    className="w-full h-full object-cover"
                                    referrerPolicy="no-referrer"
                                />
                            ) : (
                                <span>{user.name?.[0]?.toUpperCase() || user.email?.[0]?.toUpperCase() || 'U'}</span>
                            )}
                        </div>

                        {/* Botão de Trocar Foto (Ativado para todos os usuários) */}
                        <label
                            htmlFor="photo-upload"
                            className="absolute bottom-0 right-0 p-1.5 bg-white rounded-full shadow-md cursor-pointer hover:bg-gray-100 transition-colors border border-gray-200"
                            title="Mudar foto de perfil"
                        >
                            <Camera size={16} className="text-[var(--azul-profundo)]" />
                            <input
                                id="photo-upload"
                                type="file"
                                className="hidden"
                                accept="image/*"
                                onChange={onFileChange}
                                disabled={loading}
                            />
                        </label>
                    </div>
                    <div className="flex-1">
                        <h1 className="text-2xl font-bold text-gray-800">{user.name || 'Visitante'}</h1>
                        <p className="text-gray-500 mt-1 flex items-center gap-2">
                            <Mail size={14} /> {user.email}
                        </p>
                    </div>
                </div>

                {/* Mensagens Globais */}
                {actionMsg && !modal && (
                    <div className="mb-6 p-4 bg-blue-50 border border-blue-200 text-blue-800 rounded-lg text-sm flex items-center gap-2">
                        <Bell size={16} />
                        {actionMsg}
                    </div>
                )}

                {/* Banner de Verificação (Apenas para não verificados) */}
                {user.emailVerified === false && (
                    <div className="bg-yellow-50 border border-yellow-200 rounded-lg p-4 mb-10 flex items-start gap-4">
                        <AlertTriangle className="text-yellow-500 shrink-0 mt-0.5" size={20} />
                        <div>
                            <h3 className="text-sm font-bold text-yellow-800">Verifique seu e-mail</h3>
                            <p className="text-sm text-yellow-700 mt-1 mb-3">Para garantir a segurança da sua conta e receber notificações de pedidos, confirme seu endereço de e-mail.</p>
                            <button
                                onClick={() => handleAction('/users/resend-verification', { email: user.email }, 'Link enviado para o e-mail!')}
                                className="bg-yellow-500 text-white px-4 py-2 rounded text-sm font-bold hover:bg-yellow-600 transition-colors"
                            >
                                {loading && modal === null ? <Loader2 size={16} className="animate-spin inline mr-2" /> : 'Validar E-mail'}
                            </button>
                        </div>
                    </div>
                )}

                <div className="grid grid-cols-1 md:grid-cols-2 gap-4">
                    <button onClick={() => setModal('info')} className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
                        <div className="flex items-center gap-4">
                            <div className="w-12 h-12 bg-indigo-50 rounded-full flex items-center justify-center text-indigo-500 group-hover:bg-indigo-500 group-hover:text-white transition-colors">
                                <UserIcon size={24} />
                            </div>
                            <div>
                                <h3 className="font-bold text-gray-800">Informações Pessoais</h3>
                                <p className="text-sm text-gray-500 mt-1">{user.cellphone || 'Nenhum contato salvo'}</p>
                            </div>
                        </div>
                        <ChevronRight className="text-gray-300 group-hover:text-indigo-500 transition-colors" />
                    </button>

                    <button onClick={() => setModal('security')} className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
                        <div className="flex items-center gap-4">
                            <div className="w-12 h-12 bg-blue-50 rounded-full flex items-center justify-center text-blue-500 group-hover:bg-blue-500 group-hover:text-white transition-colors">
                                <Shield size={24} />
                            </div>
                            <div>
                                <h3 className="font-bold text-gray-800">Segurança</h3>
                                <p className="text-sm text-gray-500 mt-1">Senha e autenticação</p>
                            </div>
                        </div>
                        <ChevronRight className="text-gray-300 group-hover:text-blue-500 transition-colors" />
                    </button>

                    <Link to="/assinaturas" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
                        <div className="flex items-center gap-4">
                            <div className="w-12 h-12 bg-yellow-50 rounded-full flex items-center justify-center text-yellow-500 group-hover:bg-yellow-500 group-hover:text-white transition-colors">
                                <Gift size={24} />
                            </div>
                            <div>
                                <h3 className="font-bold text-gray-800">Assinaturas Ateliê+</h3>
                                <p className="text-sm text-gray-500 mt-1">Gerencie seu plano mensal</p>
                            </div>
                        </div>
                        <ChevronRight className="text-gray-300 group-hover:text-yellow-500 transition-colors" />
                    </Link>

                    <Link to="/perfil/cartoes" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
                        <div className="flex items-center gap-4">
                            <div className="w-12 h-12 bg-blue-50 rounded-full flex items-center justify-center text-blue-500 group-hover:bg-blue-500 group-hover:text-white transition-colors">
                                <CreditCard size={24} />
                            </div>
                            <div>
                                <h3 className="font-bold text-gray-800">Cartões Salvos</h3>
                                <p className="text-sm text-gray-500 mt-1">Gerencie formas de pagamento</p>
                            </div>
                        </div>
                        <ChevronRight className="text-gray-300 group-hover:text-blue-500 transition-colors" />
                    </Link>

                    <Link to="/perfil/enderecos" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
                        <div className="flex items-center gap-4">
                            <div className="w-12 h-12 bg-blue-50 rounded-full flex items-center justify-center text-blue-500 group-hover:bg-blue-500 group-hover:text-white transition-colors">
                                <MapPin size={24} />
                            </div>
                            <div>
                                <h3 className="font-bold text-gray-800">Endereços</h3>
                                <p className="text-sm text-gray-500 mt-1">Locais de entrega das compras</p>
                            </div>
                        </div>
                        <ChevronRight className="text-gray-300 group-hover:text-blue-500 transition-colors" />
                    </Link>

                </div>

                <div className="mt-12 text-center">
                    <button onClick={() => setModal('cancel')} className="text-sm text-gray-400 hover:text-red-500 transition-colors hover:underline">
                        Deseja cancelar sua conta?
                    </button>
                </div>
            </div>

            {/* Modals Extras */}
            {modal && (
                <div 
                    className="fixed inset-0 z-[1000] bg-black/60 flex items-center justify-center p-4 backdrop-blur-sm cursor-pointer"
                    onClick={() => { setModal(null); setActionMsg(''); }}
                    role="button"
                    aria-label="Fechar modal"
                >
                    <div 
                        className={`${modal === 'crop' ? 'max-w-xl' : 'max-w-md'} bg-white w-full rounded shadow-2xl p-6 relative cursor-default`}
                        onClick={(e) => e.stopPropagation()}
                    >
                        <button onClick={() => { setModal(null); setActionMsg(''); }} className="absolute top-4 right-4 z-10 text-gray-400 hover:text-gray-800 bg-white rounded-full p-1">
                            <X size={20} />
                        </button>

                        {modal === 'info' && (
                            <div>
                                <h2 className="text-xl font-bold mb-1 text-gray-800">Informações Pessoais</h2>
                                <p className="text-sm text-gray-500 mb-6">Mantenha seus dados de contato atualizados para facilitar suas compras.</p>
                                
                                <form onSubmit={handleUpdateProfile} className="space-y-4">
                                    <div>
                                        <label className="block text-xs font-bold text-gray-400 uppercase tracking-wider mb-1">E-mail (Não editável)</label>
                                        <div className="w-full bg-gray-50 border border-gray-200 rounded px-3 py-2 text-gray-500 flex items-center gap-2 cursor-not-allowed">
                                            <Mail size={16} />
                                            {user.email}
                                        </div>
                                    </div>

                                    <div>
                                        <label className="block text-xs font-bold text-gray-700 uppercase tracking-wider mb-1">Nome Completo</label>
                                        <input
                                            type="text"
                                            name="name"
                                            value={formData.name}
                                            onChange={handleFormChange}
                                            className="w-full border border-gray-300 rounded px-3 py-2 focus:ring-2 focus:ring-[var(--azul-profundo)] outline-none transition-all"
                                            placeholder="Seu nome completo"
                                            required
                                        />
                                    </div>

                                    <div>
                                        <label className="block text-xs font-bold text-gray-700 uppercase tracking-wider mb-1">Celular / WhatsApp</label>
                                        <input
                                            type="text"
                                            name="cellphone"
                                            placeholder="(00) 00000-0000"
                                            value={formData.cellphone}
                                            onChange={handleFormChange}
                                            className="w-full border border-gray-300 rounded px-3 py-2 focus:ring-2 focus:ring-[var(--azul-profundo)] outline-none transition-all"
                                            required
                                        />
                                    </div>

                                    <div>
                                        <label className="block text-xs font-bold text-gray-700 uppercase tracking-wider mb-1">Data de Nascimento</label>
                                        <input
                                            type="date"
                                            name="birthDate"
                                            value={formData.birthDate}
                                            onChange={(e) => setFormData(prev => ({ ...prev, birthDate: e.target.value }))}
                                            className="w-full border border-gray-300 rounded px-3 py-2 focus:ring-2 focus:ring-[var(--azul-profundo)] outline-none transition-all"
                                            required
                                        />
                                    </div>

                                    <div>
                                        <label className="block text-xs font-bold text-gray-700 uppercase tracking-wider mb-1">Gênero</label>
                                        <select
                                            name="gender"
                                            value={formData.gender}
                                            onChange={(e) => setFormData(prev => ({ ...prev, gender: e.target.value }))}
                                            className="w-full border border-gray-300 rounded px-3 py-2 focus:ring-2 focus:ring-[var(--azul-profundo)] outline-none transition-all bg-white"
                                            required
                                        >
                                            <option value="">Selecione...</option>
                                            <option value="Feminino">Feminino</option>
                                            <option value="Masculino">Masculino</option>
                                            <option value="Não-binário">Não-binário</option>
                                            <option value="Mulher Trans">Mulher Trans</option>
                                            <option value="Homem Trans">Homem Trans</option>
                                            <option value="Outro">Outro</option>
                                            <option value="Prefiro não responder">Prefiro não responder</option>
                                        </select>
                                    </div>

                                    <div className="pt-2">
                                        <button
                                            type="submit"
                                            disabled={loading}
                                            className="w-full bg-[var(--azul-profundo)] text-white py-3 rounded-lg font-bold hover:bg-[#0a1e33] flex items-center justify-center gap-2 transition-transform active:scale-95 shadow-md"
                                        >
                                            {loading ? <Loader2 size={18} className="animate-spin" /> : 'Salvar Alterações'}
                                        </button>
                                    </div>
                                </form>
                                {actionMsg && (
                                    <p className={`mt-4 p-3 rounded-lg text-sm font-bold text-center ${actionMsg.includes('sucesso') ? 'bg-green-50 text-green-700 border border-green-100' : 'bg-red-50 text-red-700 border border-red-100'}`}>
                                        {actionMsg}
                                    </p>
                                )}
                            </div>
                        )}

                        {modal === 'security' && (
                            <div>
                                <h2 className="text-xl font-bold mb-4 text-gray-800">Segurança da Conta</h2>
                                <p className="text-sm text-gray-600 mb-6">Mantenha sua conta protegida atualizando sua senha regularmente.</p>

                                <PasswordChangeForm
                                    onSuccess={() => {
                                        setModal(null);
                                        setActionMsg('Senha alterada com sucesso!');
                                    }}
                                    onCancel={() => setModal(null)}
                                />

                                <div className="mt-6 pt-6 border-t border-gray-100">
                                    <p className="text-xs text-gray-400 text-center">
                                        Esqueceu sua senha atual? <button onClick={() => handleAction('/auth/forgot-password', { email: user.email }, 'Link de redefinição enviado!')} className="text-[var(--azul-profundo)] hover:underline font-bold">Solicitar redefinição por e-mail</button>
                                    </p>
                                </div>
                            </div>
                        )}

                        {modal === 'crop' && image && (
                            <div className="flex flex-col">
                                <h2 className="text-xl font-bold mb-4 text-gray-800">Ajustar Foto</h2>
                                <div className="relative w-full h-80 bg-gray-100 rounded-lg overflow-hidden mb-4">
                                    <Cropper
                                        image={image}
                                        crop={crop}
                                        zoom={zoom}
                                        aspect={1}
                                        onCropChange={setCrop}
                                        onCropComplete={onCropComplete}
                                        onZoomChange={setZoom}
                                    />
                                </div>
                                <div className="flex flex-col gap-4">
                                    <div className="flex items-center gap-4">
                                        <span className="text-sm text-gray-500">Zoom</span>
                                        <input
                                            type="range"
                                            value={zoom}
                                            min={1}
                                            max={3}
                                            step={0.1}
                                            onChange={(e) => setZoom(parseFloat(e.target.value))}
                                            className="grow accent-[var(--azul-profundo)]"
                                        />
                                    </div>
                                    <div className="flex gap-3">
                                        <button
                                            onClick={() => setModal(null)}
                                            className="flex-1 border border-gray-300 text-gray-700 py-2 rounded font-bold hover:bg-gray-50"
                                        >
                                            Cancelar
                                        </button>
                                        <button
                                            onClick={handleUploadCrop}
                                            disabled={loading}
                                            className="flex-1 bg-[var(--azul-profundo)] text-white py-2 rounded font-bold hover:bg-[#0a1e33] flex items-center justify-center gap-2"
                                        >
                                            {loading ? <Loader2 size={16} className="animate-spin" /> : 'Salvar Foto'}
                                        </button>
                                    </div>
                                    {actionMsg && <p className="text-sm font-bold text-red-600 text-center">{actionMsg}</p>}
                                </div>
                            </div>
                        )}


                        {modal === 'cancel' && (
                            <div>
                                <h2 className="text-xl font-bold mb-2 text-red-600">Alerta de Exclusão</h2>
                                <p className="text-sm text-gray-600 mb-6">Tem certeza que deseja cancelar sua conta? <b>Esta ação não pode ser desfeita</b> e todo o seu histórico será permanentemente apagado.</p>
                                <div className="flex gap-3">
                                    <button onClick={() => setModal(null)} className="flex-1 border border-gray-300 text-gray-700 py-2 rounded font-bold hover:bg-gray-50">Voltar</button>
                                    <button onClick={handleCancelAccount} disabled={loading} className="flex-1 bg-red-600 text-white py-2 rounded font-bold hover:bg-red-700 disabled:opacity-50">
                                        {loading ? <Loader2 size={16} className="animate-spin mx-auto" /> : 'Confirmar Exclusão'}
                                    </button>
                                </div>
                                {actionMsg && <p className="mt-3 text-sm font-bold text-red-600 text-center">{actionMsg}</p>}
                            </div>
                        )}
                    </div>
                </div>
            )}
        </div>
    );
};

export default ProfilePage;
