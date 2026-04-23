import React, { useEffect } from "react";
import { useLocation } from "react-router-dom";

// Declaração global para evitar erros de TypeScript
declare global {
    interface Window {
        gtag?: (_command: string, ..._args: unknown[]) => void;
    }
}

const ScrollToTop: React.FC = () => {
    const { pathname, search } = useLocation();

    useEffect(() => {
        // Rola para o topo de forma instantânea
        window.scrollTo(0, 0);

        // Notifica o Google Analytics sobre a mudança de rota
        if (window.gtag) {
            window.gtag('config', 'G-PV88B2GK4R', {
                page_path: pathname + search,
            });
        }
    }, [pathname, search]); // Executa sempre que o caminho ou query da URL mudar

    return null;
};

export default ScrollToTop;
