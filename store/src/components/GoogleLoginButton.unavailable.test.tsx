import React from 'react';
import { render, screen } from '@testing-library/react';
import GoogleLoginButton from './GoogleLoginButton';

// Simula a lib real SEM o GoogleOAuthProvider: useGoogleLogin lança erro.
// Se o componente chamasse o hook quando não configurado, este teste falharia.
jest.mock('@react-oauth/google', () => ({
  useGoogleLogin: () => {
    throw new Error('Google OAuth components must be used within GoogleOAuthProvider');
  },
}));

// Força o estado "não configurado" (sem client ID).
jest.mock('../config/env', () => ({
  VITE_API_URL: 'http://localhost:8000/api',
  VITE_GOOGLE_CLIENT_ID: '',
}));

describe('GoogleLoginButton (não configurado)', () => {
  it('exibe mensagem amigável e NÃO crasha quando não há client ID', () => {
    render(
      <GoogleLoginButton onSuccess={jest.fn()} onError={jest.fn()} isLoading={false} />
    );

    // Estado indisponível visível, com mensagem para o cliente da loja.
    expect(screen.getByTestId('google-login-button-unavailable')).toBeInTheDocument();
    expect(screen.getByText('Entrar com Google')).toBeInTheDocument();
    expect(screen.getByText(/Indisponível no momento/)).toBeInTheDocument();

    // O botão real (com hook) NÃO é montado.
    expect(screen.queryByTestId('google-login-button-wrapper')).not.toBeInTheDocument();
  });
});
