import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import GoogleLoginButton from './GoogleLoginButton';
import { CredentialResponse } from '@react-oauth/google';

jest.mock('@react-oauth/google', () => ({
  GoogleLogin: ({ onSuccess, onError }: { onSuccess: (response: CredentialResponse) => void; onError: (error: unknown) => void }) => (
    <button
      data-testid="mock-google-login"
      onClick={() => onSuccess({ credential: 'mock-token' } as CredentialResponse)}
      onError={onError}
    >
      Google Login Mock
    </button>
  ),
}));

describe('GoogleLoginButton Component', () => {
  const mockOnSuccess = jest.fn();
  const mockOnError = jest.fn();

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('should render with Google logo and correct text', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    expect(screen.getByText('Continuar com Google')).toBeInTheDocument();
    expect(screen.getByTestId('google-login-button-wrapper')).toBeInTheDocument();
  });

  it('should be disabled when isLoading is true', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={true}
      />
    );

    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    expect(button).toBeDisabled();
  });

  it('should be enabled when isLoading is false', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    expect(button).not.toBeDisabled();
  });

  it('should have correct styling classes', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    const wrapper = screen.getByTestId('google-login-button-wrapper');
    expect(wrapper).toHaveClass('w-full');

    const button = wrapper.querySelector('button');
    expect(button).toHaveClass('py-4');
  });

  it('should render Google SVG logo', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    const svg = document.querySelector('svg[aria-hidden="true"]');
    expect(svg).toBeInTheDocument();
  });

  it('should render hidden Google OAuth button for accessibility', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    const hiddenDiv = screen.getByTestId('google-login-button-wrapper').querySelector('.sr-only');
    expect(hiddenDiv).toBeInTheDocument();
    expect(hiddenDiv).toContainElement(screen.getByTestId('mock-google-login'));
  });
});
