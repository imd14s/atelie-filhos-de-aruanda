/* eslint-disable react-refresh/only-export-components */
import { createContext, useContext, useState, useEffect, useCallback, type ReactNode } from 'react';
import { AuthService, type AuthUserProfile } from '../services/AuthService';

/**
 * AuthContextType
 * Defines the shape of the authentication context available to consumers.
 */
interface AuthContextType {
  isAuthenticated: boolean;
  user: AuthUserProfile | null;
  login: (_userProfile: AuthUserProfile) => void;
  logout: () => Promise<void>;
  isLoading: boolean;
  isSessionExpired: boolean;
}

const AuthContext = createContext<AuthContextType>({} as AuthContextType);

/**
 * AuthProvider
 * Manages authentication state using the real backend API.
 * On mount, validates the existing HttpOnly cookie via /auth/me.
 * Tracks user profile data and session expiration state.
 *
 * @param children - React children to wrap with auth context
 * @returns AuthProvider component with context value
 */
export function AuthProvider({ children }: { children: ReactNode }) {
  const [isAuthenticated, setIsAuthenticated] = useState(false);
  const [user, setUser] = useState<AuthUserProfile | null>(null);
  const [isLoading, setIsLoading] = useState(true);
  const [isSessionExpired, setIsSessionExpired] = useState(false);

  useEffect(() => {
    /**
     * Validates the current session by calling /auth/me.
     * If the HttpOnly cookie is valid, sets the user profile and authenticated state.
     * If the cookie is invalid/expired, clears the auth state.
     * Implements retry logic to handle timing issues with cookie availability.
     */
    const validateSession = async () => {
      try {
        const userProfile = await AuthService.getCurrentUser();
        setUser(userProfile);
        setIsAuthenticated(true);
        setIsSessionExpired(false);
      } catch (error: unknown) {
        // Retry logic: if 401, wait and retry once after 500ms
        const axiosError = error as { response?: { status?: number } };
    if (axiosError.response?.status === 401) {
          try {
            await new Promise(resolve => setTimeout(resolve, 500));
            const userProfile = await AuthService.getCurrentUser();
            setUser(userProfile);
            setIsAuthenticated(true);
            setIsSessionExpired(false);
          } catch {
            setUser(null);
            setIsAuthenticated(false);
          } finally {
            setIsLoading(false);
          }
        } else {
          setUser(null);
          setIsAuthenticated(false);
        }
      } finally {
        setIsLoading(false);
      }
    };

    validateSession();
  }, []);

  /**
   * Sets the authenticated state after a successful login.
   * Stores the user profile returned by the backend.
   *
   * @param userProfile - The authenticated user profile from the backend
   */
  const login = useCallback((userProfile: AuthUserProfile) => {
    setUser(userProfile);
    setIsAuthenticated(true);
    setIsSessionExpired(false);
  }, []);

  /**
   * Logs out the current user by calling the backend logout endpoint
   * and clearing local auth state. Redirects to /login page.
   * Marks session as expired so the UI can show appropriate feedback.
   */
  const logout = useCallback(async () => {
    try {
      await AuthService.logout();
    } catch {
      // Ignore logout API errors - clear local state anyway
    }

    setUser(null);
    setIsAuthenticated(false);
    setIsSessionExpired(true);
    window.location.href = '/login';
  }, []);

  return (
    <AuthContext.Provider value={{ isAuthenticated, user, login, logout, isLoading, isSessionExpired }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
