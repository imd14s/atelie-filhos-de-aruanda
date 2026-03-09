import { Buffer } from 'buffer'
if (typeof (window as any).global === 'undefined') {
  (window as any).global = window;
}
window.Buffer = Buffer;

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { HelmetProvider } from 'react-helmet-async'
import { GoogleOAuthProvider } from '@react-oauth/google'
import { ToastProvider } from "./context/ToastContext";
import './index.css'
import App from './App'
import { captureUTM } from './utils/utm'
import { onCLS, onINP, onLCP, onFCP, onTTFB } from 'web-vitals';

const GOOGLE_CLIENT_ID = import.meta.env.VITE_GOOGLE_CLIENT_ID || '';

// 1. Capturar UTM globalmente antes de renderizar
captureUTM();

// 2. Inicializar Google Analytics (GA4/Ads) dinamicamente
import { initDynamicAnalytics } from './utils/gtag';
initDynamicAnalytics();

// 3. Web Vitals Reporting to GA4
function sendToAnalytics({ name, delta, id, value }: any) {
  if (typeof window.gtag === 'function') {
    window.gtag('event', name, {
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
  <HelmetProvider>
    <ToastProvider>
      <App />
    </ToastProvider>
  </HelmetProvider>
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
