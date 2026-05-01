/// <reference types="vite/client" />
import type { HTMLAttributes } from 'react';
declare module 'react' {
  interface ImgHTMLAttributes<T> extends HTMLAttributes<T> {
    fetchPriority?: 'high' | 'low' | 'auto';
  }
}
export {};
