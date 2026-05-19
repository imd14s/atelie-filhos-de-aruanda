import React, { useState, FormEvent, ChangeEvent } from "react";
import { X, Mail, Lock, User, Key, Loader2 } from "lucide-react";
import { GoogleLogin, CredentialResponse } from "@react-oauth/google";
import { authService } from "../services/authService";
import Button from "./ui/Button";
import { Input } from "./ui/Input";
import { useToast } from "../context/ToastContext";

interface AuthModalProps {
  isOpen: boolean;
  onClose: () => void;
}

type AuthView = "LOGIN" | "REGISTER" | "VERIFY" | "RECOVERY";

const AuthModal: React.FC<AuthModalProps> = ({ isOpen, onClose }) => {
  const [view, setView] = useState<AuthView>("LOGIN");
  const [email, setEmail] = useState<string>("");
  const [password, setPassword] = useState<string>("");
  const [name, setName] = useState<string>("");
  const [code, setCode] = useState<string>("");
  const [loading, setLoading] = useState<boolean>(false);
  const [error, setError] = useState<string | null>(null);
  const [successMessage, setSuccessMessage] = useState<string | null>(null);
  const { addToast } = useToast();

    if (!isOpen) return null;

    const handleGoogleSuccess = async (credentialResponse: CredentialResponse) => {
        setLoading(true);
        try {
            const idToken = credentialResponse.credential;
            if (!idToken) {
                addToast("Falha ao obter credencial do Google.", "error");
                return;
            }
            await authService.googleLoginWithIdToken(idToken);
            addToast("Login realizado com sucesso!", "success");
            onClose();
            window.location.reload();
} catch (error) {
  console.error("[Google Login] Erro:", error);
      addToast("Falha ao entrar com Google. Tente novamente.", "error");
        } finally {
            setLoading(false);
        }
    };

const handleGoogleError = (error: unknown) => {
  console.error("[Google Login] Erro OAuth:", error);
        addToast("Falha ao autenticar com Google. Tente novamente.", "error");
    };

    const resetState = () => {
        setView("LOGIN");
        setEmail("");
        setPassword("");
        setName("");
        setCode("");
        setLoading(false);
        setError(null);
    };

    const handleClose = () => {
        resetState();
        onClose();
    };

    const handleLogin = async (event: FormEvent) => {
        event?.preventDefault();
        setLoading(true);
        try {
            setError(null);
            await authService.login(email, password);
            addToast("Bem-vindo de volta!", "success");
            handleClose();
            window.location.reload();
} catch (error) {
  console.error("[Login] Error:", error);
    setError("E-mail ou senha incorretos.");
    addToast("E-mail ou senha incorretos.", "error");
  }
    };

    const handleRegister = async (event: FormEvent) => {
        event?.preventDefault();
  
        if (!name || name.trim().length < 2) {
            const message = "Nome deve ter no mínimo 2 caracteres.";
            setError(message);
            addToast(message, "error");
            return;
        }

        if (!email || !email.includes('@')) {
            const message = "E-mail inválido.";
            setError(message);
            addToast(message, "error");
            return;
        }

        if (!password || password.length < 6 || !/\d/.test(password)) {
            const message = "Senha deve ter no mínimo 6 caracteres e conter um número.";
            setError(message);
            addToast(message, "error");
            return;
        }

        setLoading(true);
        setError(null);
        try {
            await authService.register({ name, email, password });
            addToast("Código de verificação enviado para seu e-mail.", "success");
            setView("VERIFY");
        } catch (error: unknown) {
            const errorInfo = error as { response?: { data?: { detail?: string; message?: string } } };
            const message = errorInfo.response?.data?.detail || errorInfo.response?.data?.message || "Erro ao cadastrar. Verifique os dados ou tente outro e-mail.";
            setError(message);
            addToast(message, "error");
        } finally {
            setLoading(false);
        }
    };

    const handleVerify = async (event: FormEvent) => {
        event?.preventDefault();
        setLoading(true);
        try {
            await authService.verify(email, code);
            addToast("Conta verificada com sucesso! Faça login para continuar.", "success");
            setView("LOGIN");
} catch (error) {
  console.error("[Verify] Error:", error);
            addToast("Código de verificação inválido ou expirado.", "error");
        } finally {
            setLoading(false);
        }
    };

    const handleRequestReset = async (event: FormEvent) => {
        event?.preventDefault();
    setLoading(true);
    setError(null);
    try {
        await authService.requestPasswordReset(email);
        addToast("Instruções enviadas para seu e-mail.", "success");
        setSuccessMessage("Instruções enviadas para seu e-mail.");
        setView("LOGIN");
} catch (error) {
  console.error("[RequestReset] Error:", error);
        const errorMsg = "Erro: Não encontramos uma conta com este e-mail.";
        addToast(errorMsg, "error");
        setError(errorMsg);
    } finally {
        setLoading(false);
    }
};

    return (
        <div data-testid="auth-modal-overlay" className="fixed inset-0 z-[2000] flex items-center justify-center p-4 bg-[#0f2A44]/60">
            <div className="bg-[#F7F7F4] w-full max-w-md overflow-hidden relative shadow-2xl rounded-sm">
<button
        data-testid="auth-modal-close"
        onClick={handleClose}
        aria-label="Fechar modal de autenticação"
        className="absolute top-4 right-4 text-[#0f2A44]/40 hover:text-[#0f2a44] transition-colors"
      >
                    <X size={20} aria-hidden="true" />
                </button>

                <div className="p-8 md:p-10">
                    <div className="text-center mb-8">
                        <h2 data-testid="auth-modal-title" className="font-playfair text-xl font-black text-[#0f2A44] mb-1">
                            {view === "LOGIN" && "Bem-vindo"}
                            {view === "REGISTER" && "Criar Conta"}
                            {view === "VERIFY" && "Verificação"}
                            {view === "RECOVERY" && "Recuperação"}
                        </h2>
                        <p className="font-lato text-[10px] uppercase tracking-[0.2em] text-[#C9A24D]">
                            {view === "LOGIN" && "Entre na sua conta para continuar"}
                            {view === "REGISTER" && "Cadastre-se para aproveitar ofertas"}
                            {view === "VERIFY" && `Código enviado para ${email}`}
                            {view === "RECOVERY" && successMessage ? successMessage : "Informe seu e-mail para recuperar o acesso"}
                        </p>
                    </div>

        {/* VIEW: LOGIN */}
        {view === "LOGIN" && (
        <form noValidate onSubmit={handleLogin} className="space-y-5">
          <label htmlFor="login-email" className="sr-only">E-mail</label>
          <Input
          id="login-email"
          data-testid="auth-email-input"
          type="email"
          required
          value={email}
          onChange={(event: ChangeEvent<HTMLInputElement>) => setEmail(event.target.value)}
          placeholder="E-mail"
          icon={<Mail className="text-[#0f2A44]/30" size={16} />}
          aria-label="E-mail"
          />

          <label htmlFor="login-password" className="sr-only">Senha</label>
          <Input
          id="login-password"
          data-testid="auth-password-input"
          type="password"
          required
          value={password}
          onChange={(event: ChangeEvent<HTMLInputElement>) => setPassword(event.target.value)}
          placeholder="Senha"
          icon={<Lock className="text-[#0f2A44]/30" size={16} />}
          showPasswordToggle
          aria-label="Senha"
          />

                            <div className="flex justify-end">
                                <span onClick={() => { setView("RECOVERY"); setError(null); }} className="text-[11px] text-[#C9A24D] cursor-pointer hover:underline font-lato">Esqueci minha senha</span>
                            </div>

                            {error && <p data-testid="auth-error-message" className="text-red-600 text-[11px] font-lato italic">{error}</p>}

<Button
          data-testid="auth-submit-button"
          type="submit"
          isLoading={loading}
          className="w-full py-4"
        >
          Entrar
        </Button>

                            <div className="relative flex py-2 items-center">
                                <div className="flex-grow border-t border-gray-200"></div>
                                <span className="flex-shrink-0 mx-4 text-gray-400 text-xs">OU</span>
                                <div className="flex-grow border-t border-gray-200"></div>
                            </div>

                            <div className="flex justify-center w-full">
                                <GoogleLogin
                                    onSuccess={handleGoogleSuccess}
                                    onError={() => handleGoogleError(new Error("Erro no componente GoogleLogin"))}
                                    theme="outline"
                                    size="large"
                                    shape="rectangular"
                                    use_fedcm_for_prompt={false}
                                />
                            </div>

                            <div className="mt-4 text-center">
                                <p className="font-lato text-[11px] text-[#0f2A44]/40">
                                    Ainda não tem conta?{" "}
                                    <span data-testid="auth-register-link" onClick={() => { setView("REGISTER"); setError(null); }} className="text-[#C9A24D] cursor-pointer hover:underline">
                                        Cadastre-se
                                    </span>
                                </p>
                            </div>
                        </form>
                    )}

        {/* VIEW: REGISTER */}
        {view === "REGISTER" && (
        <form noValidate onSubmit={handleRegister} className="space-y-5">
          <label htmlFor="register-name" className="sr-only">Nome Completo</label>
          <Input
          id="register-name"
          data-testid="auth-name-input"
          type="text"
          required
          value={name}
          onChange={(event: ChangeEvent<HTMLInputElement>) => setName(event.target.value)}
          placeholder="Nome Completo"
          icon={<User className="text-[#0f2A44]/30" size={16} />}
          aria-label="Nome Completo"
          />

          <label htmlFor="register-email" className="sr-only">E-mail</label>
          <Input
          id="register-email"
          data-testid="auth-register-email-input"
          type="email"
          required
          value={email}
          onChange={(event: ChangeEvent<HTMLInputElement>) => setEmail(event.target.value)}
          placeholder="E-mail"
          icon={<Mail className="text-[#0f2A44]/30" size={16} />}
          aria-label="E-mail"
          />

          <label htmlFor="register-password" className="sr-only">Senha</label>
          <Input
          id="register-password"
          data-testid="auth-register-password-input"
          type="password"
          required
          value={password}
          onChange={(event: ChangeEvent<HTMLInputElement>) => setPassword(event.target.value)}
          placeholder="Senha"
          icon={<Lock className="text-[#0f2A44]/30" size={16} />}
          showPasswordToggle
          aria-label="Senha"
          />

        {error && <p data-testid="auth-error-message" className="text-red-600 text-[11px] font-lato italic">{error}</p>}

        <button
          data-testid="auth-register-submit-button"
          type="submit"
          disabled={loading}
          className="w-full bg-[#0f2A44] text-white py-4 font-lato text-xs uppercase tracking-[0.2em] hover:bg-[#C9A24D] transition-all flex items-center justify-center gap-2"
        >
                                {loading ? <Loader2 size={16} className="animate-spin" /> : "Criar Conta"}
                            </button>

                            <div className="mt-4 text-center">
                                <p className="font-lato text-[11px] text-[#0f2A44]/40">
                                    Já tem conta?{" "}
                                    <span data-testid="auth-login-link" onClick={() => setView("LOGIN")} className="text-[#C9A24D] cursor-pointer hover:underline">
                                        Fazer Login
                                    </span>
                                </p>
                            </div>
                        </form>
                    )}

                    {/* VIEW: VERIFY */}
                    {view === "VERIFY" && (
                        <form onSubmit={handleVerify} className="space-y-5">
                            <div className="text-center mb-4">
                                <p className="text-sm text-gray-600 mb-2">Digite o código de 6 dígitos:</p>
                            </div>
                            <div>
                                <div className="relative">
                                    <Key className="absolute left-3 top-1/2 -translate-y-1/2 text-[#0f2A44]/30" size={16} />
                                    <input
data-testid="auth-verify-code-input"
          type="text"
          required
          maxLength={6}
          value={code}
          onChange={(event: ChangeEvent<HTMLInputElement>) => setCode(event.target.value)}
                                        className="w-full bg-white border border-[#0f2A44]/10 py-3 pl-10 pr-4 text-sm focus:border-[#C9A24D] outline-none transition-colors tracking-widest text-center text-lg"
                                        placeholder="000000"
                                    />
                                </div>
                            </div>

                            {error && <p data-testid="auth-error-message" className="text-red-600 text-[11px] font-lato italic">{error}</p>}

                            <button
                                data-testid="auth-verify-submit-button"
                                type="submit"
                                disabled={loading}
                                className="w-full bg-[#0f2A44] text-white py-4 font-lato text-xs uppercase tracking-[0.2em] hover:bg-[#C9A24D] transition-all flex items-center justify-center gap-2"
                            >
                                {loading ? <Loader2 size={16} className="animate-spin" /> : "Verificar E-mail"}
                            </button>
                            <div className="mt-4 text-center">
                                <p
                                    className="font-lato text-[11px] text-[#0f2A44]/40 cursor-pointer hover:underline"
                                    onClick={() => setView("REGISTER")}
                                >
                                    Voltar
                                </p>
                            </div>
                        </form>
                    )}

                    {/* VIEW: RECOVERY */}
                    {view === "RECOVERY" && (
                        <form onSubmit={handleRequestReset} className="space-y-5">
                            <div className="text-center mb-4">
                                <p className="text-sm text-gray-600 mb-2">Informe seu e-mail para receber o link de recuperação:</p>
                            </div>
                            <div>
                                <div className="relative">
                                    <Mail className="absolute left-3 top-1/2 -translate-y-1/2 text-[#0f2A44]/30" size={16} />
                                    <input
                                        data-testid="auth-recovery-email-input"
                                        type="email"
                                        required
                                        value={email}
onChange={(event: ChangeEvent<HTMLInputElement>) => setEmail(event.target.value)}
                                        className="w-full bg-white border border-[#0f2A44]/10 py-3 pl-10 pr-4 text-sm focus:border-[#C9A24D] outline-none transition-colors"
                                        placeholder="Seu e-mail cadastrado"
                                    />
                                </div>
                            </div>

                            {error && <p data-testid="auth-error-message" className="text-red-600 text-[11px] font-lato italic">{error}</p>}

                            <button
                                data-testid="auth-recovery-submit-button"
                                type="submit"
                                disabled={loading}
                                className="w-full bg-[#0f2A44] text-white py-4 font-lato text-xs uppercase tracking-[0.2em] hover:bg-[#C9A24D] transition-all flex items-center justify-center gap-2"
                            >
                                {loading ? <Loader2 size={16} className="animate-spin" /> : "Enviar Recuperação"}
                            </button>
                            <div className="mt-4 text-center">
                                <p
                                    className="font-lato text-[11px] text-[#0f2A44]/40 cursor-pointer hover:underline"
                                    onClick={() => setView("LOGIN")}
                                >
                                    Voltar para o Login
                                </p>
                            </div>
                        </form>
                    )}
                </div>
            </div>
        </div>
    );
};

export default AuthModal;
