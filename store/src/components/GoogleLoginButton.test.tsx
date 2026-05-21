import React from 'react';
import { render, screen } from '@testing-library/react';
import GoogleLoginButton from './GoogleLoginButton';

const mockGoogleLoginProps = jest.fn();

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

  it('should render GoogleLogin component with FedCM and auto_select enabled', () => {
    render(
      <GoogleLoginButton
        onSuccess={mockOnSuccess}
        onError={mockOnError}
        isLoading={false}
      />
    );

    expect(mockGoogleLoginProps).toHaveBeenCalledTimes(1);
    const props = mockGoogleLoginProps.mock.calls[0][0];
    expect(props.use_fedcm_for_prompt).toBe(true);
    expect(props.auto_select).toBe(true);
    expect(props.onSuccess).toBe(mockOnSuccess);
    expect(screen.getByTestId('mock-google-login')).toBeInTheDocument();
  });
});
