import React from 'react';
import { render, screen, fireEvent, act } from '@testing-library/react';
import GoogleLoginButton from './GoogleLoginButton';

const mockInitialize = jest.fn();
const mockPrompt = jest.fn();

describe('GoogleLoginButton Component', () => {
  const mockOnSuccess = jest.fn();
  const mockOnError = jest.fn();

  const installGsi = () => {
    (window as unknown as {
      google?: {
        accounts?: {
          id?: {
            initialize: typeof mockInitialize;
            prompt: typeof mockPrompt;
          };
        };
      };
    }).google = {
      accounts: { id: { initialize: mockInitialize, prompt: mockPrompt } },
    };
  };

  beforeEach(() => {
    jest.useFakeTimers();
    jest.clearAllMocks();
    installGsi();
  });

  afterEach(() => {
    jest.useRealTimers();
    delete (window as unknown as { google?: unknown }).google;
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

  it('[CF] should initialize GSI with use_fedcm_for_prompt false when SDK is ready', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    act(() => {
      jest.advanceTimersByTime(150);
    });
    expect(mockInitialize).toHaveBeenCalledTimes(1);
    const config = mockInitialize.mock.calls[0][0];
    expect(config.client_id).toBe('mock-google-id');
    expect(config.use_fedcm_for_prompt).toBe(false);
    expect(typeof config.callback).toBe('function');
  });

  it('[CF] should forward onSuccess when GSI callback fires with a credential', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    act(() => {
      jest.advanceTimersByTime(150);
    });
    const callback = mockInitialize.mock.calls[0][0].callback;
    callback({ credential: 'fake-id-token' });
    expect(mockOnSuccess).toHaveBeenCalledTimes(1);
    expect(mockOnSuccess).toHaveBeenCalledWith({ credential: 'fake-id-token' });
  });

  it('[FE] should NOT call onSuccess when GSI callback fires without credential', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    act(() => {
      jest.advanceTimersByTime(150);
    });
    const callback = mockInitialize.mock.calls[0][0].callback;
    callback({});
    expect(mockOnSuccess).not.toHaveBeenCalled();
  });

  it('should call google.accounts.id.prompt when visible button is clicked', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);
    expect(mockPrompt).toHaveBeenCalledTimes(1);
  });

  it('should not call prompt when button is disabled', () => {
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={true} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);
    expect(mockPrompt).not.toHaveBeenCalled();
  });

  it('[FE] should call onError when GSI SDK is not loaded at click time', () => {
    delete (window as unknown as { google?: unknown }).google;
    render(<GoogleLoginButton onSuccess={mockOnSuccess} onError={mockOnError} isLoading={false} />);
    const button = screen.getByTestId('google-login-button-wrapper').querySelector('button');
    fireEvent.click(button!);
    expect(mockOnError).toHaveBeenCalledTimes(1);
    expect(mockOnError).toHaveBeenCalledWith(
      new Error('Google Sign-In indisponível. Recarregue a página ou desative bloqueadores de script.')
    );
  });
});
