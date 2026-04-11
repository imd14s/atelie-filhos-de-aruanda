import React from 'react';
import { useIsAffiliate, useAffiliateAuth } from '../hooks/useAffiliateAuth';

/**
 * Props do componente AffiliateGuard
 */
interface AffiliateGuardProps {
  children: React.ReactNode;
  fallback?: React.ReactNode;
  requireApproval?: boolean;
}

/**
 * Componente de proteção de rotas e visibilidade para Affiliate
 * @description Protege componentes que devem ser exibidos apenas para affiliates
 * @param children - Componentes filhos a serem renderizados se a condição for verdadeira
 * @param fallback - Componente a ser renderizado se a condição for falsa (opcional)
 * @param requireApproval - Se true, exige que o affiliate esteja aprovado (padrão: false)
 * @returns Componentes filhos se as condições forem atendidas, null caso contrário
 */
export const AffiliateGuard: React.FC<AffiliateGuardProps> = ({
  children,
  fallback = null,
  requireApproval = false,
}) => {
  const isAffiliate = useIsAffiliate();
  const { isApproved, loading } = useAffiliateAuth();

  // Durante o loading, não renderiza nada para evitar flash
  if (loading) {
    return null;
  }

  // Verifica se é affiliate
  if (!isAffiliate) {
    return <>{fallback}</>;
  }

  // Se exigir aprovação, verifica se está aprovado
  if (requireApproval && !isApproved) {
    return <>{fallback}</>;
  }

  return <>{children}</>;
};

/**
 * Componente para proteger rotas que exigem affiliate aprovado
 * @description Wrapper para AffiliateGuard com requireApproval=true
 */
export const ApprovedAffiliateGuard: React.FC<{ children: React.ReactNode; fallback?: React.ReactNode }> = ({
  children,
  fallback = null,
}) => {
  return <AffiliateGuard requireApproval={true}>{children}</AffiliateGuard>;
};
