import { useState, useEffect, useCallback } from 'react';
import { Affiliate } from '@/types'
import { creatorService } from '../services/creatorService';
import { AxiosError } from 'axios';

export interface CreatorAuthState {
  affiliate: Affiliate | null;
  loading: boolean;
  error: string | null;
  isNotAffiliate: boolean;
}

const isAxiosError = (error: unknown): error is AxiosError => {
  return (error as AxiosError)?.isAxiosError === true;
};

/**
 * Hook para gerenciar o estado de autenticação do affiliate
 * @description Fornece informações sobre o status do affiliate e métodos para buscar dados
 * @returns Estado do affiliate, loading, erro e métodos de refresh
 */
export const useCreatorAuth = () => {
  const [affiliate, setAffiliate] = useState<Affiliate | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);
  const [isNotAffiliate, setIsNotAffiliate] = useState<boolean>(false);

  const fetchAffiliate = useCallback(async () => {
    const token = localStorage.getItem('token');
    if (!token) {
      setAffiliate(null);
      setIsNotAffiliate(true);
      setError(null);
      setLoading(false);
      return;
    }

    setLoading(true);
    setError(null);
    setIsNotAffiliate(false);
    try {
      const data = await creatorService.getProfile();
      setAffiliate(data);
    } catch (error) {
      if (isAxiosError(error)) {
        const status = error.response?.status;
        if (status === 403 || status === 404) {
          setIsNotAffiliate(true);
          setError(null);
        } else {
          const serverMessage = (error.response?.data as { message?: string })?.message;
          setError(serverMessage || 'Erro ao buscar dados do afiliado');
          setAffiliate(null);
        }
      } else {
        const errorMessage = error instanceof Error ? error.message : 'Erro ao buscar dados do afiliado';
        setError(errorMessage);
        setAffiliate(null);
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchAffiliate();
  }, [fetchAffiliate]);

  /**
   * Verifica se o affiliate está aprovado
   */
  const isApproved = useCallback((): boolean => {
    return affiliate?.status === 'APPROVED';
  }, [affiliate]);

  /**
   * Verifica se o affiliate está pendente
   */
  const isPending = useCallback((): boolean => {
    return affiliate?.status === 'PENDING';
  }, [affiliate]);

  /**
   * Verifica se o affiliate está suspenso
   */
  const isSuspended = useCallback((): boolean => {
    return affiliate?.status === 'SUSPENDED';
  }, [affiliate]);

  /**
   * Verifica se o affiliate está em qualquer estado ativo (aprovado ou pendente)
   */
  const isActive = useCallback((): boolean => {
    return affiliate?.status !== 'REJECTED';
  }, [affiliate]);

  return {
    affiliate,
    loading,
    error,
    isNotAffiliate,
    isApproved: isApproved(),
    isPending: isPending(),
    isSuspended: isSuspended(),
    isActive: isActive(),
    refresh: fetchAffiliate,
  };
};

/**
 * Hook para verificar se um usuário tem role AFFILIATE
 * @description Verifica se o usuário possui a role de affiliate
 * @returns boolean indicando se é affiliate
 */
export const useIsCreator = (): boolean => {
  const [isAffiliate, setIsAffiliate] = useState<boolean>(false);

  useEffect(() => {
    const checkAffiliateRole = () => {
      const user = localStorage.getItem('user');
      if (user) {
        try {
          const userData = JSON.parse(user);
          // Verifica se o usuário tem role AFFILIATE
          const roles = userData?.roles || [];
          const hasAffiliateRole = roles.some(
            (role: string | { name: string }) =>
              role === 'AFFILIATE' || (typeof role === 'object' && role.name === 'AFFILIATE')
          );
          setIsAffiliate(hasAffiliateRole);
        } catch {
          setIsAffiliate(false);
        }
      } else {
        setIsAffiliate(false);
      }
    };

    checkAffiliateRole();

    // Adiciona listener para mudanças de autenticação
    const handleAuthChange = () => checkAffiliateRole();
    window.addEventListener('auth-changed', handleAuthChange);

    return () => {
      window.removeEventListener('auth-changed', handleAuthChange);
    };
  }, []);

  return isAffiliate;
};

/**
 * Hook para verificar se o affiliate tem acesso ao dashboard
 * @description Verifica se o affiliate está aprovado e pode acessar o dashboard
 * @returns boolean indicando se pode acessar o dashboard
 */
export const useCreatorDashboardAccess = (): boolean => {
  const { isApproved, isNotAffiliate } = useCreatorAuth();

  return !isNotAffiliate && isApproved;
};
