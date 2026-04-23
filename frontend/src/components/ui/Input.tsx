import React, { InputHTMLAttributes, forwardRef, useState } from 'react';
import { classNames } from '../../utils/cn';
import { Eye, EyeOff } from 'lucide-react';

export interface InputProps extends InputHTMLAttributes<HTMLInputElement> {
    label?: string;
    error?: string;
    icon?: React.ReactNode;
    showPasswordToggle?: boolean;
}

const Input = forwardRef<HTMLInputElement, InputProps>(
  ({ className, type = 'text', label, error, icon, showPasswordToggle, ...props }, _inputRef) => {
        const [showPassword, setShowPassword] = useState(false);
        const isPassword = type === 'password';
        const inputType = isPassword && showPassword ? 'text' : type;

        return (
            <div className="w-full flex flex-col gap-1.5 focus-within:z-10 text-left">
                {label && (
                    <label className="text-[10px] font-bold text-[#0f2A44] uppercase tracking-widest pl-1">
                        {label}
                    </label>
                )}
                <div className="relative">
                    {icon && (
                        <div className="absolute inset-y-0 left-0 pl-3 flex items-center pointer-events-none text-gray-400">
                            {icon}
                        </div>
                    )}
                    <input
                        type={inputType}
                        className={classNames(
                            "flex w-full bg-transparent px-4 py-3 text-sm text-[#0f2A44] transition-all",
                            "border border-gray-200 outline-none placeholder:text-gray-400",
                            "focus:border-[#C9A24D] focus:ring-1 focus:ring-[#C9A24D]",
                            "disabled:cursor-not-allowed disabled:opacity-50",
                            error ? "border-red-500 focus:border-red-500 focus:ring-red-500" : "",
                            icon ? "pl-10" : "",
                            isPassword && showPasswordToggle ? "pr-12" : "",
                            label ? "rounded-none border-t-0 border-x-0 border-b-2 bg-gray-50/50" : "rounded-none",
                            className
                        )}
                        elementRef={inputRef}
                        aria-invalid={!!error}
                        {...props}
                    />
                    {isPassword && showPasswordToggle && (
                        <button
                            type="button"
                            onClick={() => setShowPassword(!showPassword)}
                            className="absolute inset-y-0 right-0 pr-3 flex items-center text-gray-400 hover:text-[#C9A24D] transition-colors"
                            tabIndex={-1}
                        >
                            {showPassword ? <EyeOff size={18} /> : <Eye size={18} />}
                        </button>
                    )}
                </div>
                {error && (
                    <span className="text-[10px] text-red-500 font-bold uppercase tracking-wide pl-1 mt-1">
                        {error}
                    </span>
                )}
            </div>
        );
    }
);
Input.displayName = "Input";

export { Input };
