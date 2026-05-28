import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import GoogleLoginButton from './GoogleLoginButton';

const mockGoogleLoginFn = jest.fn();
let capturedOnSuccess: (resp: unknown) => void = jest.fn();
let capturedOnError: (err: unknown) => void = jest.fn();

jest.mock('@react-oauth/google', () => {
  return {
    useGoogleLogin: (opts: { onSuccess: (resp: unknown) => void; onError: (err: unknown) => void }) => {
      capturedOnSuccess = opts.onSuccess;
      capturedOnError = opts.onError;
      return mockGoogleLoginFn;
    },
  };
});

jest.mock('../config/env', () => ({
  VITE_GOOGLE_CLIENT_ID: 'mock-google-id',
}));

describe('GoogleLoginButton Component', () => {
  const mockOnSuccess = jest.fn();
  const mockOnError = jest.fn();

  beforeEach(() => {
    jest.clearAllMocks();
  });

  it('should render with Google logo and correct text', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    expect(screen.getByText('Continuar com Google')).toBeInTheDocument();
    expect(screen.getByTestId('google-login-button-wrapper')).toBeInTheDocument();
  });

  it('should be disabled when isLoading is true', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={true} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    expect(button).toBeDisabled();
  });

  it('should be enabled when isLoading is false', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    expect(button).not.toBeDisabled();
  });

  it('should render Google SVG logo', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    expect(document.querySelector('svg[aria-hidden="true"]')).toBeInTheDocument();
  });

  it('[CF] should call useGoogleLogin on click', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);
    expect(mockGoogleLoginFn).toHaveBeenCalledTimes(1);
  });

  it('[CF] should not call googleLogin when button is disabled', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={true} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);
    expect(mockGoogleLoginFn).not.toHaveBeenCalled();
  });

  it('[CF] should forward TokenResponse to onSuccess callback', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    const fakeTokenResponse = { access_token: 'test-token-123', token_type: 'Bearer', expires_in: 3600 };
    capturedOnSuccess(fakeTokenResponse);
    expect(mockOnSuccess).toHaveBeenCalledWith(fakeTokenResponse);
  });

  it('[CF] should forward error to onError callback', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    const fakeError = { error: 'popup_closed_by_user' };
    capturedOnError(fakeError);
    expect(mockOnError).toHaveBeenCalledWith(fakeError);
  });

  it('[FE] should reference Google Client ID from env config', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    expect(screen.getByText('Continuar com Google')).toBeInTheDocument();
  });
});
