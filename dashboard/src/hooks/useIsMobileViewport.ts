import { useEffect, useState } from 'react';

const MOBILE_BREAKPOINT = 768;

/**
 * Informa se a janela atual tem largura de celular.
 *
 * A verificação é feita pela largura real da janela (e não apenas por classes
 * CSS) para que a listagem renderize apenas um formato por vez: assim o
 * conteúdo não aparece duplicado para leitores de tela e testes.
 *
 * @returns true quando a largura da janela é menor que 768px
 */
export function useIsMobileViewport(): boolean {
  const [isMobile, setIsMobile] = useState<boolean>(() => {
    if (typeof window === 'undefined') {
      return false;
    }
    return window.innerWidth < MOBILE_BREAKPOINT;
  });

  useEffect(() => {
    const handleResize = () => setIsMobile(window.innerWidth < MOBILE_BREAKPOINT);
    window.addEventListener('resize', handleResize);
    return () => window.removeEventListener('resize', handleResize);
  }, []);

  return isMobile;
}
