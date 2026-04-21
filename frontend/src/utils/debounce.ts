/* eslint-disable no-unused-vars */
/**
 * Utility para debounce de funções assíncronas
 * Útil para validações em tempo real que dependem de API
 */
export function debounceAsync<Args extends any[], Return>(
  func: (...args: Args) => Promise<Return>,
  wait: number
): (...args: Args) => Promise<Return> {
  let timeout: ReturnType<typeof setTimeout> | null = null;
  let lastResolve: ((value: Return | PromiseLike<Return>) => void) | null = null;
  
  return (...args: Args): Promise<Return> => {
    return new Promise((resolve) => {
      if (lastResolve) {
        // Resolve a promessa anterior com undefined casted para o tipo (geralmente ignorado no debouncing)
        lastResolve(undefined as unknown as Return);
      }
      lastResolve = resolve;
      
      if (timeout) {
        clearTimeout(timeout);
      }
      
      timeout = setTimeout(async () => {
        const result = await func(...args);
        resolve(result);
        lastResolve = null;
      }, wait);
    });
  };
}

/**
 * Hook utilitário para debounce de validações
 */
export class ValidationDebounce {
  private timeouts: Map<string, ReturnType<typeof setTimeout>> = new Map();
  
  public debounce(validationFn: () => Promise<void>, delay: number = 500): () => void {
    return () => {
      const key = `validation-${Date.now()}`;
      
      if (this.timeouts.has(key)) {
        clearTimeout(this.timeouts.get(key));
      }
      
      this.timeouts.set(key, setTimeout(() => {
        validationFn().catch(err => {
          console.error("[ValidationDebounce] Error in validation function:", err);
        });
        this.timeouts.delete(key);
      }, delay));
    };
  }
  
  public cleanup(): void {
    this.timeouts.forEach(timeout => clearTimeout(timeout));
    this.timeouts.clear();
  }
}
