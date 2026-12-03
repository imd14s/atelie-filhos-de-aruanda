import React from 'react';
import { Navigate, useLocation } from 'react-router-dom';

interface LegacyRouteRedirectProps {
    /** Caminho de destino (sem query string nem hash). */
    to: string;
}

/**
 * Redireciona uma rota legada para o caminho informado, preservando a query
 * string e o hash. Usa `replace` para não manter a URL antiga no histórico.
 *
 * @param to - caminho de destino dentro da aplicação
 * @returns um <Navigate> para o destino com a localização atual preservada
 */
const LegacyRouteRedirect: React.FC<LegacyRouteRedirectProps> = ({ to }) => {
    const location = useLocation();
    return <Navigate to={`${to}${location.search}${location.hash}`} replace />;
};

export default LegacyRouteRedirect;
