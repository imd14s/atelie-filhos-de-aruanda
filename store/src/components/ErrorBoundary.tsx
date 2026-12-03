import React, { Component, ErrorInfo, ReactNode } from 'react';

interface ErrorBoundaryProps {
  /** Árvore de componentes protegida contra falhas de renderização. */
  children: ReactNode;
}

interface ErrorBoundaryState {
  /** Indica se algum filho lançou erro e o fallback deve ser exibido. */
  hasError: boolean;
}

const CHUNK_RETRY_KEY = 'store:chunk-recover-attempt';
const CHUNK_RETRY_WINDOW_MS = 60_000;

/**
 * Identifica falhas de carregamento de módulos lazy (chunk antigo/inexistente).
 * @param error erro capturado pelo React
 * @returns verdadeiro quando o erro veio de um import() dinâmico
 */
const isChunkLoadError = (error: Error): boolean => {
  const message = error.message || '';
  return (
    error.name === 'ChunkLoadError' ||
    message.includes('Failed to fetch dynamically imported module') ||
    message.includes('Failed to load module script') ||
    message.includes('dynamically imported module') ||
    message.includes('Loading chunk')
  );
};

/**
 * Garante no máximo uma recuperação automática por janela de tempo.
 * @returns verdadeiro se a recuperação deve ser tentada agora
 */
const shouldRetryChunk = (): boolean => {
  try {
    const rawAttempt = sessionStorage.getItem(CHUNK_RETRY_KEY);
    const previousAttempt = rawAttempt ? Number(rawAttempt) : 0;
    if (Number.isFinite(previousAttempt)
        && Date.now() - previousAttempt < CHUNK_RETRY_WINDOW_MS) {
      return false;
    }
    sessionStorage.setItem(CHUNK_RETRY_KEY, String(Date.now()));
    return true;
  } catch {
    return true;
  }
};

/**
 * Remove service workers obsoletos e recarrega a URL atual com um marcador.
 * @returns promessa resolvida após solicitar o reload da página
 */
const recoverFromChunkError = async (): Promise<void> => {
  if ('serviceWorker' in navigator) {
    const registrations = await navigator.serviceWorker
      .getRegistrations()
      .catch(() => [] as ServiceWorkerRegistration[]);
    await Promise.all(
      registrations.map((registration) => registration.unregister().catch(() => false)),
    );
  }

  const target = new URL(window.location.href);
  target.searchParams.set('__chunk_retry', '1');
  window.location.replace(target.toString());
};

/**
 * Barreira de erro global da Store.
 * Evita tela branca quando um componente lança durante a renderização e,
 * especificamente quando o erro é de chunk lazy, tenta uma recuperação única
 * descartando service workers antigos antes de recarregar.
 */
class ErrorBoundary extends Component<ErrorBoundaryProps, ErrorBoundaryState> {
  state: ErrorBoundaryState = { hasError: false };

  /**
   * Atualiza o estado para exibir o fallback quando um filho falha.
   * @returns estado com a flag de erro ativada
   */
  static getDerivedStateFromError(): ErrorBoundaryState {
    return { hasError: true };
  }

  /**
   * Registra o erro e dispara a recuperação automática de chunk, se aplicável.
   * @param error erro lançado pelo componente filho
   * @param info metadados do React sobre o componente que falhou
   * @returns nada
   */
  componentDidCatch(error: Error, info: ErrorInfo): void {
    console.error('[ErrorBoundary] Falha de renderização:', error, info.componentStack);
    if (isChunkLoadError(error) && shouldRetryChunk()) {
      void recoverFromChunkError();
    }
  }

  /**
   * Recarrega a página quando o visitante clica no botão do fallback.
   * @returns nada
   */
  private handleManualRetry = (): void => {
    window.location.reload();
  };

  /**
   * Renderiza os filhos normalmente ou o fallback de erro.
   * @returns árvore protegida ou mensagem de recuperação
   */
  render(): ReactNode {
    if (!this.state.hasError) return this.props.children;

    return (
      <div
        role="alert"
        aria-live="assertive"
        className="min-h-screen flex items-center justify-center bg-[var(--branco-off-white)] px-6"
      >
        <div className="max-w-md text-center">
          <h1 className="font-playfair text-2xl text-[var(--azul-profundo)] mb-3">
            Não foi possível carregar esta página
          </h1>
          <p className="font-lato text-sm text-[var(--azul-profundo)]/70 mb-6">
            Detectamos um problema ao buscar os arquivos da loja. Sua sessão foi preservada —
            tente novamente.
          </p>
          <button
            type="button"
            onClick={this.handleManualRetry}
            className="font-lato text-xs uppercase tracking-[0.2em] bg-[var(--azul-profundo)] text-white px-6 py-3 rounded-sm hover:bg-[var(--dourado-suave)] transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[var(--dourado-suave)] focus-visible:ring-offset-2"
          >
            Tentar novamente
          </button>
        </div>
      </div>
    );
  }
}

export default ErrorBoundary;
