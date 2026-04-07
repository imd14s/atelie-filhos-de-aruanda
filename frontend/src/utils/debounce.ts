/**
 * Utility para debounce de funções assíncronas
 * Útil para validações em tempo real que dependem de API
 */
export function debounceAsync<T extends (...args: any[]) => Promise<any>>(
  func: T,
  wait: number
): (...args: Parameters<T>) => Promise<ReturnType<T>> {
  let timeout: NodeJS.Timeout | null = null;
  let lastResolve: ((value: ReturnType<T>) => void) | null = null;
  
  return (...args: Parameters<T>): Promise<ReturnType<T>> => {
    return new Promise((resolve) => {
      if (lastResolve) {
        lastResolve(undefined as any);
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
  private timeouts: Map<string, NodeJS.Timeout> = new Map();
  
  public debounce(validationFn: () => Promise<void>, delay: number = 500): () => void {
    return () => {
      const key = `validation-${Date.now()}`;
      
      if (this.timeouts.has(key)) {
        clearTimeout(this.timeouts.get(key));
      }
      
      this.timeouts.set(key, setTimeout(() => {
        validationFn();
        this.timeouts.delete(key);
      }, delay));
    };
  }
  
  public cleanup(): void {
    this.timeouts.forEach(timeout => clearTimeout(timeout));
    this.timeouts.clear();
  }
}
