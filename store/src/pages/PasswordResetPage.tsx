import React, { useState, useEffect } from 'react';
import { useSearchParams, useNavigate } from 'react-router-dom';
import { Lock, CheckCircle, AlertCircle, Loader2, ArrowLeft } from 'lucide-react';
import { authService } from '../services/authService';
import SEO from '../components/SEO';
import { Input } from '../components/ui/Input';

const PasswordResetPage: React.FC = () => {
    const [searchParams] = useSearchParams();
    const navigate = useNavigate();
    const token = searchParams.get('token');

    const [password, setPassword] = useState<string>('');
    const [confirmPassword, setConfirmPassword] = useState<string>('');
    const [loading, setLoading] = useState<boolean>(false);
    const [status, setStatus] = useState<'IDLE' | 'SUCCESS' | 'ERROR'>('IDLE');
    const [message, setMessage] = useState<string>('');

    useEffect(() => {
        if (!token) {
            setStatus('ERROR');
            setMessage('Token de recuperação inválido ou ausente.');
        }
    }, [token]);

const handleSubmit = async (event: React.FormEvent) => {
  event.preventDefault();
    if (!token) return;

    if (password.length < 6) {
      setStatus('ERROR');
      setMessage('Senha fraca. A senha deve ter no mínimo 6 caracteres.');
      return;
    }

    if (password !== confirmPassword) {
      setStatus('ERROR');
      setMessage('As senhas não coincidem.');
      return;
    }

    setLoading(true);
        setStatus('IDLE');
        setMessage('');

        try {
            await authService.resetPassword(token, password);
            setStatus('SUCCESS');
            setMessage('Sua senha foi redefinida com sucesso!');
            setTimeout(() => {
                window.dispatchEvent(new CustomEvent('open-auth-modal'));
                navigate('/');
            }, 3000);
} catch (error: unknown) {
  setStatus('ERROR');
  const errorResponse = error as { response?: { status?: number; data?: { message?: string } } };
  const statusCode = errorResponse.response?.status;
  const backendMessage = errorResponse.response?.data?.message;
      
      if (statusCode === 403) {
        setMessage(backendMessage || 'Erro 403: Não autorizado. Você não tem permissão para redefinir esta senha.');
      } else if (statusCode === 401) {
        setMessage(backendMessage || 'Erro: Token expirado ou inválido.');
      } else {
        setMessage(backendMessage || 'Erro ao redefinir senha. O link pode ter expirado.');
      }
    } finally {
            setLoading(false);
        }
    };

    return (
        <div className="min-h-[70vh] flex items-center justify-center p-4 bg-[var(--branco-off-white)]">
            <SEO title="Redefinir Senha" noIndex={true} />
            <div className="bg-white p-8 md:p-12 max-w-md w-full shadow-lg border border-[var(--azul-profundo)]/5 rounded-sm">
                <div className="text-center mb-10">
                    <h1 className="font-playfair text-3xl text-[var(--azul-profundo)] mb-3">Redefinir Senha</h1>
                    <p className="font-lato text-[11px] uppercase tracking-[0.2em] text-[var(--dourado-suave)]">
                        Crie uma nova credencial para sua conta
                    </p>
                </div>

                {status === 'SUCCESS' ? (
                    <div className="text-center space-y-4">
                        <div className="flex justify-center">
                            <CheckCircle className="text-green-500 w-16 h-16" />
                        </div>
                        <p className="text-gray-700 font-lato">{message}</p>
                        <p className="text-[10px] text-gray-400">Você será redirecionado para o início em instantes...</p>
                    </div>
                ) : (
                    <form onSubmit={handleSubmit} className="space-y-6 text-left">
<Input
          label="Nova Senha"
          type="password"
          required
          value={password}
          onChange={(event) => setPassword(event.target.value)}
          placeholder="Nova Senha"
          minLength={6}
          icon={<Lock size={18} className="text-gray-300" />}
          showPasswordToggle
          data-testid="password-input"
        />

<Input
          label="Confirmar Nova Senha"
          type="password"
          required
          value={confirmPassword}
          onChange={(event) => setConfirmPassword(event.target.value)}
          placeholder="Confirmar Nova Senha"
          minLength={6}
          icon={<Lock size={18} className="text-gray-300" />}
          showPasswordToggle
          data-testid="confirm-password-input"
        />

                        {status === 'ERROR' && (
                            <div className="flex items-start gap-2 text-red-600 bg-red-50 p-4 border border-red-100 italic text-xs font-lato">
                                <AlertCircle size={16} className="shrink-0" />
                                <p>{message}</p>
                            </div>
                        )}

                        <button
                            type="submit"
                            disabled={loading || (status === 'ERROR' && !token)}
                            className="w-full bg-[var(--azul-profundo)] text-white py-5 font-lato text-xs uppercase tracking-[0.2em] hover:bg-[var(--dourado-suave)] transition-all flex items-center justify-center gap-2 shadow-md hover:shadow-lg disabled:opacity-50"
                        >
                            {loading ? <Loader2 size={18} className="animate-spin" /> : "Alterar Senha"}
                        </button>

                        <button
                            type="button"
                            onClick={() => navigate('/')}
                            className="w-full flex items-center justify-center gap-2 text-[10px] text-gray-400 uppercase tracking-widest hover:text-[var(--azul-profundo)] transition-colors"
                        >
                            <ArrowLeft size={14} /> Voltar para o início
                        </button>
                    </form>
                )}
            </div>
        </div>
    );
};

export default PasswordResetPage;
