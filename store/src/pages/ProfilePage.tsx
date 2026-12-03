import React, { useState, ChangeEvent } from 'react';
import { User as UserIcon, Shield, CreditCard, ChevronRight, MapPin, Bell, Gift, Mail, AlertTriangle, X, Loader2, Camera, Sparkles, ShoppingBag } from 'lucide-react';
import Cropper, { Area, Point } from 'react-easy-crop';
import { getCroppedImg } from '../utils/imageUtils';
import { useOutletContext, useNavigate, Link } from 'react-router-dom';
import api from '../services/api';
import { authService } from '../services/authService';
import marketingService from '../services/marketingService';
import { User } from '../types';
import PasswordChangeForm from '../components/profile/PasswordChangeForm';
import UserEditModal from '../components/profile/UserEditModal';
import SEO from '../components/SEO';

import { AffiliateGuard } from '../components/CreatorGuard';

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
    const [newsletterLoading, setNewsletterLoading] = useState<boolean>(false);
    const [newsletterSubscribed, setNewsletterSubscribed] = useState<boolean>(user?.subscribedNewsletter || false);

    const handleUpdateSuccess = (_updatedData: Partial<User>) => {
        setActionMsg('Perfil atualizado com sucesso!');
        setModal(null);
        setTimeout(() => setActionMsg(''), 3000);
    };

    const handleNewsletterToggle = async () => {
        setNewsletterLoading(true);
        try {
            if (newsletterSubscribed) {
                await marketingService.unsubscribeNewsletter();
                setNewsletterSubscribed(false);
                setActionMsg('Inscrição na newsletter cancelada.');
            } else {
                await marketingService.subscribeNewsletter();
                setNewsletterSubscribed(true);
                setActionMsg('Inscrição na newsletter realizada com sucesso!');
            }
            setTimeout(() => setActionMsg(''), 3000);
        } catch (error: unknown) {
            const errorInfo = error as { response?: { data?: { message?: string } } };
            setActionMsg(errorInfo.response?.data?.message || 'Erro ao atualizar preferência da newsletter.');
        } finally {
            setNewsletterLoading(false);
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
            const errorInfo = error as { response?: { data?: { message?: string } } };
            setActionMsg(errorInfo.response?.data?.message || 'Ocorreu um erro.');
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
            navigate('/');
        } catch {
            setActionMsg('Erro ao cancelar conta. Entre em contato com o suporte.');
            setLoading(false);
        }
    };

    const onFileChange = (event: ChangeEvent<HTMLInputElement>) => {
        if (event.target.files && event.target.files.length > 0) {
            const file = event.target.files[0];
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
            const uploadResp = await api.post('/media', formData, {
                headers: { 'Content-Type': 'multipart/form-data' },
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
            const errorInfo = error as { response?: { data?: { error?: string, message?: string } } };
            const detail = errorInfo.response?.data?.error || errorInfo.response?.data?.message || 'Erro ao atualizar foto.';
            console.log('Detalhes da falha no upload:', errorInfo.response?.data);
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
                noIndex={true}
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
                        <h1 data-testid="profile-user-name" className="text-2xl font-bold text-gray-800">{user.name || 'Visitante'}</h1>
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
                    <button data-testid="edit-info-button" onClick={() => setModal('info')} className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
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

                    <button data-testid="security-settings-button" onClick={() => setModal('security')} className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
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

                    <Link data-testid="subscriptions-link" to="/assinaturas" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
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

                    <Link data-testid="payment-methods-link" to="/perfil/cartoes" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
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

<Link data-testid="addresses-link" to="/perfil/enderecos" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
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

{/* Central do Afiliado - Apenas para AFFILIATE */}
<AffiliateGuard>
<Link to="/perfil/affiliate-hub" className="bg-gradient-to-r from-blue-500 to-blue-600 p-6 rounded-lg shadow-md flex items-center justify-between hover:shadow-lg transition-shadow group text-left">
<div className="flex items-center gap-4">
<div className="w-12 h-12 bg-white/20 rounded-full flex items-center justify-center text-white">
<Sparkles size={24} />
</div>
<div>
<h3 className="font-bold text-white">Central do Afiliado</h3>
<p className="text-sm text-blue-100 mt-1">Acompanhe vendas e comissões</p>
</div>
</div>
<ChevronRight className="text-blue-200 group-hover:text-white transition-colors" />
</Link>
</AffiliateGuard>

<Link data-testid="orders-link" to="/perfil/compras" className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left">
    <div className="flex items-center gap-4">
        <div className="w-12 h-12 bg-blue-50 rounded-full flex items-center justify-center text-blue-500 group-hover:bg-blue-500 group-hover:text-white transition-colors">
            <ShoppingBag size={24} />
        </div>
        <div>
            <h3 className="font-bold text-gray-800">Minhas Compras</h3>
            <p className="text-sm text-gray-500 mt-1">Histórico de pedidos e status</p>
        </div>
    </div>
    <ChevronRight className="text-gray-300 group-hover:text-blue-500 transition-colors" />
</Link>

{/* Newsletter Preferences */}
<div className="bg-white p-6 rounded-lg shadow-sm border border-gray-100 flex items-center justify-between hover:shadow-md transition-shadow group text-left md:col-span-2">
    <div className="flex items-center gap-4">
        <div className={`w-12 h-12 rounded-full flex items-center justify-center transition-colors ${newsletterSubscribed ? 'bg-green-50 text-green-500' : 'bg-gray-50 text-gray-400'}`}>
            <Mail size={24} />
        </div>
        <div>
            <h3 className="font-bold text-gray-800">Newsletter & Novidades</h3>
            <p className="text-sm text-gray-500 mt-1">
                {newsletterSubscribed ? 'Você está recebendo nossas novidades e cupons exclusivos' : 'Inscreva-se para receber cupons e novidades'}
            </p>
        </div>
    </div>
    <button
        onClick={handleNewsletterToggle}
        disabled={newsletterLoading}
        data-testid="newsletter-toggle-button"
        className={`relative inline-flex items-center h-8 rounded-full transition-colors ${newsletterSubscribed ? 'bg-green-500' : 'bg-gray-300'} ${newsletterLoading ? 'opacity-50 cursor-not-allowed' : 'cursor-pointer'}`}
        aria-label={newsletterSubscribed ? 'Cancelar inscrição da newsletter' : 'Inscrever-se na newsletter'}
    >
        <span
            className={`inline-block w-6 h-6 transform bg-white rounded-full shadow-md transition-transform ${newsletterSubscribed ? 'translate-x-6' : 'translate-x-1'}`}
        />
        {newsletterLoading && (
            <Loader2 size={14} className="animate-spin absolute left-1/2 top-1/2 -translate-x-1/2 -translate-y-1/2 text-gray-600" />
        )}
    </button>
</div>
</div>

                <div className="mt-12 text-center">
                    <button data-testid="cancel-account-button" onClick={() => setModal('cancel')} className="text-sm text-gray-400 hover:text-red-500 transition-colors hover:underline">
                        Deseja cancelar sua conta?
                    </button>
                </div>
            </div>

            {/* Modals Extras */}
            {modal === 'info' && (
                <UserEditModal
                    user={user}
                    onClose={() => setModal(null)}
                    onSuccess={handleUpdateSuccess}
                />
            )}

            {modal && modal !== 'info' && (
                <div 
                    className="fixed inset-0 z-[1000] bg-black/60 flex items-center justify-center p-4 backdrop-blur-sm cursor-pointer"
                    onClick={() => { setModal(null); setActionMsg(''); }}
                    role="button"
                    aria-label="Fechar modal"
                >
                    <div 
                        className={`${modal === 'crop' ? 'max-w-xl' : 'max-w-md'} bg-white w-full rounded shadow-2xl p-6 relative cursor-default`}
                        onClick={(event) => event.stopPropagation()}
                    >
                        <button onClick={() => { setModal(null); setActionMsg(''); }} className="absolute top-4 right-4 z-10 text-gray-400 hover:text-gray-800 bg-white rounded-full p-1">
                            <X size={20} />
                        </button>

                        {/* O modal 'info' agora é renderizado via componente dedicado foras deste bloco */}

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
                                            onChange={(event) => setZoom(parseFloat(event.target.value))}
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
