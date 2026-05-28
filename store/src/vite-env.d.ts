/// <reference types="vite/client" />
import type { HTMLAttributes } from 'react';
declare module 'react' {
  // O atributo HTML real é minúsculo. React 18 não reconhece a forma camelCase
  // `fetchPriority` e emite warning ("React does not recognize the
  // fetchPriority prop..."). Declaramos a forma minúscula que React passa
  // direto para o DOM sem validação. Suporte camelCase só veio em React 19.
  interface ImgHTMLAttributes<T> extends HTMLAttributes<T> {
    fetchpriority?: 'high' | 'low' | 'auto';
  }
}
export {};
