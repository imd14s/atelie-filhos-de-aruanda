import React from 'react';
import { cn } from '../../utils/cn';
import Button from './Button';

interface EmptyStateProps {
    icon?: React.ReactNode;
    title: string;
    description?: string;
    actionLabel?: string;
    onAction?: () => void;
    className?: string;
}

const EmptyState: React.FC<EmptyStateProps> = ({
    icon,
    title,
    description,
    actionLabel,
    onAction,
    className
}) => {
    return (
        <div className={cn("flex flex-col items-center justify-center text-center p-8 lg:p-16 border border-dashed border-gray-200 bg-gray-50/30 w-full min-h-[300px]", className)}>
            {icon && (
                <div className="text-gray-300 mb-6 flex justify-center items-center">
                    {icon}
                </div>
            )}
            <h3 className="text-lg font-bold text-[#0f2A44] font-serif mb-2">
                {title}
            </h3>
            {description && (
                <p className="text-sm text-gray-500 max-w-sm mx-auto leading-relaxed mb-6">
                    {description}
                </p>
            )}
            {actionLabel && onAction && (
                <Button variant="outline" onClick={onAction}>
                    {actionLabel}
                </Button>
            )}
        </div>
    );
};

export default EmptyState;
