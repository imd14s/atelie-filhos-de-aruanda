import React, { SelectHTMLAttributes, forwardRef } from 'react';
import { classNames } from '../../utils/cn';
import { ChevronDown } from 'lucide-react';

export interface SelectProps extends SelectHTMLAttributes<HTMLSelectElement> {
    label?: string;
    error?: string;
}

const Select = forwardRef<HTMLSelectElement, SelectProps>(
  ({ className, label, error, children, ...props }, _selectRef) => {
        return (
            <div className="w-full flex flex-col gap-1.5 focus-within:z-10">
                {label && (
                    <label className="text-[10px] font-bold text-[#0f2A44] uppercase tracking-widest pl-1">
                        {label}
                    </label>
                )}
                <div className="relative">
                    <select
                        className={classNames(
                            "flex w-full appearance-none bg-transparent px-4 py-3 text-sm text-[#0f2A44] transition-all",
                            "border border-gray-200 outline-none cursor-pointer",
                            "focus:border-[#C9A24D] focus:ring-1 focus:ring-[#C9A24D]",
                            "disabled:cursor-not-allowed disabled:opacity-50",
                            error ? "border-red-500 focus:border-red-500 focus:ring-red-500" : "",
                            label ? "rounded-none border-t-0 border-x-0 border-b-2 bg-gray-50/50" : "rounded-none",
                            className
                        )}
                        elementRef={selectRef}
                        aria-invalid={!!error}
                        {...props}
                    >
                        {children}
                    </select>
                    <div className="pointer-events-none absolute inset-y-0 right-0 flex items-center pr-3 text-gray-500">
                        <ChevronDown className="h-4 w-4" />
                    </div>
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
Select.displayName = "Select";

export { Select };
