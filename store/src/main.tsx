/* eslint-disable react-refresh/only-export-components */
import { Buffer } from 'buffer'
if (typeof (window as unknown as { global: unknown }).global === 'undefined') {
  (window as unknown as { global: unknown }).global = window;
}
window.Buffer = Buffer;

(function suppressGsiStatusErrors() {
  const origFetch = window.fetch;
  window.fetch = function (...args) {
    const url = typeof args[0] === 'string' ? args[0] : (args[0] instanceof Request ? args[0].url : '');
    if (url.includes('accounts.google.com/gsi/status')) {
      return origFetch.apply(this, args).then((response) => {
        if (response.status === 403) {
          return new Response(null, { status: 204, statusText: 'No Content' });
        }
        return response;
      });
    }
    return origFetch.apply(this, args);
  };

  const origOpen = XMLHttpRequest.prototype.open;
  const origSend = XMLHttpRequest.prototype.send;
  XMLHttpRequest.prototype.open = function (method: string, url: string | URL, async?: boolean, user?: string | null, password?: string | null) {
    const urlStr = typeof url === 'string' ? url : url.toString();
    (this as unknown as { _isGsiStatus?: boolean })._isGsiStatus = urlStr.includes('accounts.google.com/gsi/status');
    return origOpen.call(this, method, url, async ?? true, user ?? null, password ?? null);
  };
  XMLHttpRequest.prototype.send = function (...args) {
    if ((this as unknown as { _isGsiStatus?: boolean })._isGsiStatus) {
      this.addEventListener('error', (event: Event) => { event.stopImmediatePropagation(); });
      this.addEventListener('load', () => {
        if (this.status === 403) {
          Object.defineProperty(this, 'status', { value: 204 });
          Object.defineProperty(this, 'statusText', { value: 'No Content' });
        }
      });
    }
    return origSend.apply(this, args);
  };
})();

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { HelmetProvider } from 'react-helmet-async'
import { GoogleOAuthProvider } from '@react-oauth/google'
import { ToastProvider } from "./context/ToastContext";
import ErrorBoundary from './components/ErrorBoundary';
import './index.css'
import './styles/GlobalStyles.css'
import App from './App'
import { captureUTM } from './utils/utm'
import { onCLS, onINP, onLCP, onFCP, onTTFB } from 'web-vitals';

const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

// 1. Capturar UTM globalmente antes de renderizar
captureUTM();

// 2. Google Analytics (GA4/Ads) será inicializado no App.tsx via useEffect

interface WebVitalsMetric {
  name: string;
  delta: number;
  id: string;
  value: number;
}


type GtagFunc = (event: string, action: string, params: Record<string, unknown>) => void;

// 3. Web Vitals Reporting to GA4
function sendToAnalytics({ name, delta, id, value }: WebVitalsMetric) {
  const gtag = (window as unknown as { gtag?: GtagFunc }).gtag;
  if (typeof gtag === 'function') {
    gtag('event', name, {
      value: delta,
      metric_id: id,
      metric_value: value,
      metric_delta: delta,
    });
  }
}

onCLS(sendToAnalytics);
onINP(sendToAnalytics);
onLCP(sendToAnalytics);
onFCP(sendToAnalytics);
onTTFB(sendToAnalytics);

const AppTree = () => (
  <ErrorBoundary>
    <HelmetProvider>
      <ToastProvider>
        <App />
      </ToastProvider>
    </HelmetProvider>
  </ErrorBoundary>
);

const rootElement = document.getElementById('root');
if (!rootElement) throw new Error('Failed to find the root element');

createRoot(rootElement).render(
  <StrictMode>
    {GOOGLE_CLIENT_ID ? (
      <GoogleOAuthProvider clientId={GOOGLE_CLIENT_ID}>
        <AppTree />
      </GoogleOAuthProvider>
    ) : (
      <AppTree />
    )}
  </StrictMode>,
)
