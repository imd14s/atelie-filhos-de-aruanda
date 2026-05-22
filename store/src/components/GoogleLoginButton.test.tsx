import React from 'react';
import { render, screen, fireEvent } from '@testing-library/react';
import GoogleLoginButton from './GoogleLoginButton';

const mockGoogleLoginProps = jest.fn();
const mockPrompt = jest.fn();

jest.mock('@react-oauth/google', () => ({
  GoogleLogin: (props: Record<string, unknown>) => {
    mockGoogleLoginProps(props);
    return <div data-testid="mock-google-login">Google Login</div>;
  },
}));

describe('GoogleLoginButton Component', () => {
  const mockOnSuccess = jest.fn();
  const mockOnError = jest.fn();

  beforeEach(() => {
    jest.clearAllMocks();
    mockPrompt.mockReset();
    const windowWithGoogle = window as unknown as {
      google?: { accounts?: { id?: { prompt?: () => void } } };
    };
    windowWithGoogle.google = {
      accounts: {
        id: { prompt: mockPrompt },
      },
    };
  });

  afterEach(() => {
    const windowWithGoogle = window as unknown as {
      google?: unknown;
    };
    delete windowWithGoogle.google;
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

  it('should render GoogleLogin component with FedCM button flow enabled', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    expect(mockGoogleLoginProps).toHaveBeenCalledTimes(1);
    const props = mockGoogleLoginProps.mock.calls[0][0];
    expect(props.use_fedcm_for_button).toBe(true);
    expect(props.onSuccess).toBe(mockOnSuccess);
    expect(screen.getByTestId('mock-google-login')).toBeInTheDocument();
  });

  it('should call google.accounts.id.prompt when visible button is clicked', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);

    expect(mockPrompt).toHaveBeenCalledTimes(1);
  });

  it('should not call prompt when button is disabled', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={true}
      />
    );

    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);

    expect(mockPrompt).not.toHaveBeenCalled();
  });

  it('should call onError when GSI SDK is not loaded', () => {
    const windowWithGoogle = window as unknown as {
      google?: unknown;
    };
    delete windowWithGoogle.google;

    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);

    expect(mockOnError).toHaveBeenCalledTimes(1);
    expect(mockOnError).toHaveBeenCalledWith(
      new Error('Google Sign-In indisponível. Recarregue a página ou desative bloqueadores de script.')
    );
  });
});
