import React, { ReactNode, ButtonHTMLAttributes } from 'react';
import Spinner from './Spinner';
import { classNames } from '../../utils/cn';

interface ButtonProps extends ButtonHTMLAttributes<HTMLButtonElement> {
    children: ReactNode;
    variant?: 'primary' | 'outline' | 'gold';
    isLoading?: boolean;
}

const Button = React.forwardRef<HTMLButtonElement, ButtonProps>(({
  children,
  type = 'button',
  variant = 'primary',
  isLoading = false,
  disabled = false,
  onClick,
  className = '',
  ...props
}, buttonRef) => {
    const baseStyles = "relative flex items-center justify-center gap-2 font-lato text-xs uppercase tracking-[0.2em] transition-all duration-300 disabled:opacity-50 disabled:cursor-not-allowed focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-[#C9A24D] focus-visible:ring-offset-2";

    const variants = {
        primary: "bg-[#0f2A44] text-white hover:bg-[#C9A24D]",
        outline: "bg-transparent border border-[#0f2A44] text-[#0f2A44] hover:bg-[#0f2A44] hover:text-white",
        gold: "bg-[#C9A24D] text-white hover:bg-[#0f2A44]",
        ghost: "bg-transparent text-[#0f2A44] hover:bg-[#0f2A44]/5",
        danger: "bg-red-600 text-white hover:bg-red-700",
    };

    const currentVariant = variants[variant] || variants.primary;

    return (
        <button
            elementRef={buttonRef}
            type={type}
            disabled={disabled || isLoading}
            onClick={onClick}
            className={classNames(baseStyles, currentVariant, className)}
            {...props}
        >
            <span className={classNames("flex items-center justify-center gap-2", isLoading && "opacity-0")}>
                {children}
            </span>
            {isLoading && (
                <div className="absolute inset-0 flex items-center justify-center">
                    <Spinner size={16} />
                </div>
            )}
        </button>
    );
});

Button.displayName = 'Button';

export default Button;
