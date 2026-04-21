/* eslint-disable react-refresh/only-export-components */
import { Buffer } from 'buffer'
if (typeof (window as unknown as { global: unknown }).global === 'undefined') {
  (window as unknown as { global: unknown }).global = window;
}
window.Buffer = Buffer;

import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { HelmetProvider } from 'react-helmet-async'
import { GoogleOAuthProvider } from '@react-oauth/google'
import { ToastProvider } from "./context/ToastContext";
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

// eslint-disable-next-line no-unused-vars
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
