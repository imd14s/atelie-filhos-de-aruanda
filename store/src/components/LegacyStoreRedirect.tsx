import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';

/**
 * Redireciona a rota legada `/store` para o novo slug de SEO
 * `/loja-de-artigos-religiosos`, preservando query string (ex.: `?categoria=`)
 * e hash. Usa `replace` para não manter a URL antiga no histórico.
 *
 * Espera: nada (lê a localização atual). Retorna: um <Navigate> para o novo slug.
 */
const LegacyStoreRedirect: React.FC = () => {
  const location = useLocation();
  return <Navigate to={`/loja-de-artigos-religiosos${location.search}${location.hash}`} replace />;
};

export default LegacyStoreRedirect;
