import { useForm } from 'react-hook-form';
import { useAuth } from '../../context/AuthContext';
import { AuthService } from '../../services/AuthService';
import { useNavigate } from 'react-router-dom';
import { useState, useEffect } from 'react';
import Button from '../../components/ui/Button';
import { useToast } from '../../context/ToastContext';

/**
 * LoginPage
 * Renders the authentication form for the admin dashboard.
 * Uses the real backend API for login via AuthService.
 * Displays specific error messages based on HTTP status codes from the backend.
 * Shows loading state during the authentication request.
 * Redirects to the dashboard home page on successful login.
 *
 * @returns LoginPage component with form, error display, and loading state
 */
export function LoginPage() {
  const { register, handleSubmit, formState: { errors } } = useForm<{ email: string; password: string }>();
  const { login, isSessionExpired } = useAuth();
  const navigate = useNavigate();
  const { addToast } = useToast();
  const [isLoading, setIsLoading] = useState(false);
  const [loginError, setLoginError] = useState<string | null>(null);
  const [showSessionExpired, setShowSessionExpired] = useState(false);

  /**
   * Checks on mount whether the user was redirected here because the
   * session expired (either via the AuthContext flag or the sessionStorage
   * marker set by the axios interceptor). Shows a one-time info banner.
   */
  useEffect(() => {
    const sessionExpiredFlag = sessionStorage.getItem('sessionExpired');
    if (sessionExpiredFlag === 'true' || isSessionExpired) {
      setShowSessionExpired(true);
      sessionStorage.removeItem('sessionExpired');
    }
  }, [isSessionExpired]);

  /**
   * Handles form submission for login.
   * Calls the real backend API via AuthService.login().
   * On success: updates auth context with user profile and navigates to home.
   * On error: displays a specific error message based on the HTTP status code.
   *
   * @param data - Form data containing email and password
   */
  const onSubmit = async (data: { email: string; password: string }) => {
      setLoginError(null);
      setShowSessionExpired(false);
    setIsLoading(true);
    try {
      const userProfile = await AuthService.login(data);
      login(userProfile);
      addToast('Bem-vindo ao painel!', 'success');
      navigate('/');
    } catch (error) {
      const errorMessage = AuthService.parseAuthError(error);
      setLoginError(errorMessage);
      addToast(errorMessage, 'error');
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div className="min-h-screen flex items-center justify-center bg-gray-100">
      <div className="bg-white p-8 rounded-xl shadow-lg w-full max-w-md">
        <h2 className="text-2xl font-bold mb-6 text-center text-gray-800">Acesso Administrativo</h2>

      {showSessionExpired && (
        <div className="bg-indigo-50 border border-indigo-200 text-indigo-700 px-4 py-3 rounded-lg text-sm mb-4">
          Sua sessão expirou. Faça login novamente para continuar.
        </div>
      )}

      <form onSubmit={handleSubmit(onSubmit)} className="space-y-4">
          {loginError && (
            <div className="bg-red-50 border border-red-200 text-red-600 px-4 py-3 rounded-lg text-sm">
              {loginError}
            </div>
          )}
          <div>
            <label htmlFor="email" className="block text-sm font-medium text-gray-700">Email</label>
            <input
              {...register('email', { required: 'Obrigatório' })}
              id="email"
              type="email"
              className="mt-1 w-full px-4 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
              placeholder="admin@atelie.com"
            />
            {errors.email && <p className="text-red-500 text-sm mt-1">{String(errors.email.message)}</p>}
          </div>
          <div>
            <label htmlFor="password" className="block text-sm font-medium text-gray-700">Senha</label>
            <input
              {...register('password', { required: 'Obrigatório' })}
              id="password"
              type="password"
              className="mt-1 w-full px-4 py-2 border rounded-lg focus:ring-2 focus:ring-indigo-500 outline-none"
              placeholder="••••••"
            />
            {errors.password && <p className="text-red-500 text-sm mt-1">{String(errors.password.message)}</p>}
          </div>
          <Button
            type="submit"
            isLoading={isLoading}
            className="w-full"
          >
            Entrar
          </Button>
        </form>
      </div>
    </div>
  );
}
