import React, { useCallback } from 'react';
import { useGoogleLogin, TokenResponse } from '@react-oauth/google';
import { VITE_GOOGLE_CLIENT_ID } from '../config/env';
import Button from './ui/Button';

interface GoogleLoginButtonProps {
  onSuccess: (tokenResponse: TokenResponse) => void;
  onError: (error: unknown) => void;
  isLoading: boolean;
}

/**
 * Botão "Entrar com Google".
 *
 * O hook useGoogleLogin só pode ser chamado dentro de um GoogleOAuthProvider.
 * O main.tsx só renderiza esse provider quando VITE_GOOGLE_CLIENT_ID existe —
 * então, se o client ID não estiver configurado, montar o componente que usa o
 * hook derrubaria o modal inteiro com "must be used within GoogleOAuthProvider".
 * Por isso a lógica é dividida: este wrapper checa a configuração (sem hooks) e
 * só renderiza o componente interno (que usa o hook) quando o client ID existe.
 */
const GoogleLoginButton: React.FC<GoogleLoginButtonProps> = (props) => {
  if (!VITE_GOOGLE_CLIENT_ID) {
    return <GoogleLoginUnavailable />;
  }
  return <GoogleLoginInner {...props} />;
};

/**
 * Estado "não configurado": exibe uma mensagem amigável para o cliente da loja
 * (sem jargão técnico) e o convida a usar o login por e-mail, que continua
 * disponível. Nenhum hook é usado aqui — por isso é seguro renderizar mesmo
 * sem o GoogleOAuthProvider.
 */
const GoogleLoginUnavailable: React.FC = () => (
  <div className="w-full" data-testid="google-login-button-unavailable">
    <button
      type="button"
      disabled
      title="Login com Google indisponível no momento"
      className="w-full bg-white border border-gray-200 text-gray-400 py-4 font-lato text-xs uppercase tracking-[0.2em] flex items-center justify-center gap-3 cursor-not-allowed opacity-50"
    >
      <svg
        viewBox="0 0 24 24"
        width="20"
        height="20"
        xmlns="http://www.w3.org/2000/svg"
        aria-hidden="true"
      >
        <path d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z" fill="#9CA3AF" />
        <path d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z" fill="#9CA3AF" />
        <path d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z" fill="#9CA3AF" />
        <path d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z" fill="#9CA3AF" />
      </svg>
      <span className="font-lato text-xs uppercase tracking-[0.2em]">
        Entrar com Google
      </span>
    </button>
    <p className="mt-2 text-center font-lato text-[11px] text-gray-400">
      Indisponível no momento — entre com seu e-mail
    </p>
  </div>
);

/**
 * Componente interno que usa o hook do Google. Só é montado quando existe
 * GoogleOAuthProvider (ou seja, quando VITE_GOOGLE_CLIENT_ID está configurado),
 * garantindo que o hook nunca rode fora do provider.
 */
const GoogleLoginInner: React.FC<GoogleLoginButtonProps> = ({
  onSuccess,
  onError,
  isLoading,
}) => {
  const googleLogin = useGoogleLogin({
    onSuccess,
    onError,
  });

  const handleClick = useCallback(() => {
    if (isLoading) return;
    googleLogin();
  }, [isLoading, googleLogin]);

  return (
    <div
      className="w-full"
      data-testid="google-login-button-wrapper"
    >
      <Button
        type="button"
        variant="outline"
        disabled={isLoading}
        className="w-full py-4"
        aria-label="Fazer login com Google"
        onClick={handleClick}
      >
        <div className="flex items-center justify-center gap-3">
          <svg
            viewBox="0 0 24 24"
            width="20"
            height="20"
            xmlns="http://www.w3.org/2000/svg"
            aria-hidden="true"
          >
            <path
              d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
              fill="#4285F4"
            />
            <path
              d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
              fill="#34A853"
            />
            <path
              d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.07H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.93l2.85-2.22.81-.62z"
              fill="#FBBC05"
            />
            <path
              d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.99 3.47 2.18 7.07l3.66 2.84c.87-2.6 3.3-4.53 6.16-4.53z"
              fill="#EA4335"
            />
          </svg>
          <span className="font-lato text-xs uppercase tracking-[0.2em]">
            Continuar com Google
          </span>
        </div>
      </Button>
    </div>
  );
};

export default GoogleLoginButton;
