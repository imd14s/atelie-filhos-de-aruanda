import React, { useCallback } from 'react';
import { GoogleLogin, CredentialResponse } from '@react-oauth/google';
import Button from './ui/Button';

interface GoogleLoginButtonProps {
  onSuccess: (response: CredentialResponse) => void;
  onError: (error: unknown) => void;
  isLoading: boolean;
}

/**
 * handleGooglePrompt - Triggers the native Google FedCM credential prompt.
 * Requires a user gesture (click) to activate the browser's native
 * credential selector. Falls back silently if GSI is not loaded yet.
 *
 * @returns void
 */
const handleGooglePrompt = () => {
  const gsiPrompt = (window as unknown as {
    google?: { accounts?: { id?: { prompt?: (callback?: unknown) => void } } };
  }).google?.accounts?.id?.prompt;
  if (gsiPrompt) {
    gsiPrompt(undefined);
  }
};

/**
 * GoogleLoginButton - Custom styled wrapper for Google login button.
 * Renders a visible custom button matching the project design system and
 * a hidden GoogleLogin component (sr-only) that initializes the GSI SDK.
 * When the user clicks the visible button, handleGooglePrompt triggers
 * the native FedCM credential prompt (no popup, no COOP error).
 *
 * @param onSuccess - Callback executed when Google login succeeds with credential response
 * @param onError - Callback executed when Google login fails with error object
 * @param isLoading - Loading state that disables the button during authentication
 * @returns Styled Google login button component with FedCM flow
 */
const GoogleLoginButton: React.FC<GoogleLoginButtonProps> = ({
  onSuccess,
  onError,
  isLoading,
}) => {
  const handleClick = useCallback(() => {
    handleGooglePrompt();
  }, []);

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

      <div className="sr-only">
        <GoogleLogin
          onSuccess={onSuccess}
          onError={() => onError(new Error('Google login failed'))}
          use_fedcm_for_button
          text="signin_with"
          shape="rectangular"
          theme="outline"
          size="large"
        />
      </div>
    </div>
  );
};

export default GoogleLoginButton;
