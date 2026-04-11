import { useState, useEffect, useCallback } from 'react';
import { Affiliate, AffiliateStatus } from '../types/affiliate';
import { affiliateService } from '../services/affiliateService';

/**
 * Hook para gerenciar o estado de autenticação do affiliate
 * @description Fornece informações sobre o status do affiliate e métodos para buscar dados
 * @returns Estado do affiliate, loading, erro e métodos de refresh
 */
export const useAffiliateAuth = () => {
  const [affiliate, setAffiliate] = useState<Affiliate | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  /**
   * Busca os dados do affiliate logado
   */
  const fetchAffiliate = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await affiliateService.getProfile();
      setAffiliate(data);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Erro ao buscar dados do affiliate';
      setError(errorMessage);
      setAffiliate(null);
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
export const useIsAffiliate = (): boolean => {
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
export const useAffiliateDashboardAccess = (): boolean => {
  const { isApproved } = useAffiliateAuth();
  const isAffiliate = useIsAffiliate();

  return isAffiliate && isApproved;
};
