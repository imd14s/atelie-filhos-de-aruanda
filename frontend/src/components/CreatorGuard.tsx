import React from 'react';
import { useCreatorAuth } from '../hooks/useCreatorAuth';

interface AffiliateGuardProps {
  children: React.ReactNode;
  fallback?: React.ReactNode;
  requireApproval?: boolean;
}

export const AffiliateGuard: React.FC<AffiliateGuardProps> = ({
  children,
  fallback = null,
  requireApproval = false,
}) => {
  const { affiliate, isApproved, loading, isNotAffiliate } = useCreatorAuth();

  if (loading) {
    return null;
  }

  if (isNotAffiliate || !affiliate) {
    return <>{fallback}</>;
  }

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
