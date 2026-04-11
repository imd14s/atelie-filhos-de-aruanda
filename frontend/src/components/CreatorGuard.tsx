import React from 'react';
import { useIsCreator, useCreatorAuth } from '../hooks/useCreatorAuth';

/**
 * Props do componente CreatorGuard
 */
interface CreatorGuardProps {
  children: React.ReactNode;
  fallback?: React.ReactNode;
  requireApproval?: boolean;
}

/**
 * Componente de proteção de rotas e visibilidade para Creator
 * @description Protege componentes que devem ser exibidos apenas para creators
 * @param children - Componentes filhos a serem renderizados se a condição for verdadeira
 * @param fallback - Componente a ser renderizado se a condição for falsa (opcional)
 * @param requireApproval - Se true, exige que o creator esteja aprovado (padrão: false)
 * @returns Componentes filhos se as condições forem atendidas, null caso contrário
 */
export const CreatorGuard: React.FC<CreatorGuardProps> = ({
  children,
  fallback = null,
  requireApproval = false,
}) => {
  const isCreator = useIsCreator();
  const { isApproved, loading } = useCreatorAuth();

  // Durante o loading, não renderiza nada para evitar flash
  if (loading) {
    return null;
  }

  // Verifica se é creator
  if (!isCreator) {
    return <>{fallback}</>;
  }

  // Se exigir aprovação, verifica se está aprovado
  if (requireApproval && !isApproved) {
    return <>{fallback}</>;
  }

  return <>{children}</>;
};

/**
 * Componente para proteger rotas que exigem creator aprovado
 * @description Wrapper para CreatorGuard com requireApproval=true
 */
export const ApprovedCreatorGuard: React.FC<{ children: React.ReactNode; fallback?: React.ReactNode }> = ({
  children,
  fallback = null,
}) => {
  return <CreatorGuard requireApproval={true}>{children}</CreatorGuard>;
};
