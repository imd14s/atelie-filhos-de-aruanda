import { useState, useEffect, useCallback } from 'react';
import { Creator, CreatorStatus } from '../types/creator';
import { creatorService } from '../services/creatorService';

/**
 * Hook para gerenciar o estado de autenticação do creator
 * @description Fornece informações sobre o status do creator e métodos para buscar dados
 * @returns Estado do creator, loading, erro e métodos de refresh
 */
export const useCreatorAuth = () => {
  const [creator, setCreator] = useState<Creator | null>(null);
  const [loading, setLoading] = useState<boolean>(true);
  const [error, setError] = useState<string | null>(null);

  /**
   * Busca os dados do creator logado
   */
  const fetchCreator = useCallback(async () => {
    setLoading(true);
    setError(null);
    try {
      const data = await creatorService.getProfile();
      setCreator(data);
    } catch (err) {
      const errorMessage = err instanceof Error ? err.message : 'Erro ao buscar dados do creator';
      setError(errorMessage);
      setCreator(null);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    fetchCreator();
  }, [fetchCreator]);

  /**
   * Verifica se o creator está aprovado
   */
  const isApproved = useCallback((): boolean => {
    return creator?.status === 'APPROVED';
  }, [creator]);

  /**
   * Verifica se o creator está pendente
   */
  const isPending = useCallback((): boolean => {
    return creator?.status === 'PENDING';
  }, [creator]);

  /**
   * Verifica se o creator está suspenso
   */
  const isSuspended = useCallback((): boolean => {
    return creator?.status === 'SUSPENDED';
  }, [creator]);

  /**
   * Verifica se o creator está em qualquer estado ativo (aprovado ou pendente)
   */
  const isActive = useCallback((): boolean => {
    return creator?.status !== 'REJECTED';
  }, [creator]);

  return {
    creator,
    loading,
    error,
    isApproved: isApproved(),
    isPending: isPending(),
    isSuspended: isSuspended(),
    isActive: isActive(),
    refresh: fetchCreator,
  };
};

/**
 * Hook para verificar se um usuário tem role CREATOR
 * @description Verifica se o usuário possui a role de creator
 * @returns boolean indicando se é creator
 */
export const useIsCreator = (): boolean => {
  const [isCreator, setIsCreator] = useState<boolean>(false);

  useEffect(() => {
    const checkCreatorRole = () => {
      const user = localStorage.getItem('user');
      if (user) {
        try {
          const userData = JSON.parse(user);
          // Verifica se o usuário tem role CREATOR
          const roles = userData?.roles || [];
          const hasCreatorRole = roles.some(
            (role: string | { name: string }) =>
              role === 'CREATOR' || (typeof role === 'object' && role.name === 'CREATOR')
          );
          setIsCreator(hasCreatorRole);
        } catch {
          setIsCreator(false);
        }
      } else {
        setIsCreator(false);
      }
    };

    checkCreatorRole();

    // Adiciona listener para mudanças de autenticação
    const handleAuthChange = () => checkCreatorRole();
    window.addEventListener('auth-changed', handleAuthChange);

    return () => {
      window.removeEventListener('auth-changed', handleAuthChange);
    };
  }, []);

  return isCreator;
};

/**
 * Hook para verificar se o creator tem acesso ao dashboard
 * @description Verifica se o creator está aprovado e pode acessar o dashboard
 * @returns boolean indicando se pode acessar o dashboard
 */
export const useCreatorDashboardAccess = (): boolean => {
  const { isApproved } = useCreatorAuth();
  const isCreator = useIsCreator();

  return isCreator && isApproved;
};
