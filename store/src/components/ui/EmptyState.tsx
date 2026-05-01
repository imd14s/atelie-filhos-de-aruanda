import React from 'react';
import { classNames } from '../../utils/cn';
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
        <div className={classNames("flex flex-col items-center justify-center text-center py-24 lg:py-32 px-8 border border-[#0f2A44]/5 bg-white/50 w-full min-h-[400px] animate-fade-in", className)}>
            {icon && (
                <div className="text-[#0f2A44]/10 mb-8 flex justify-center items-center scale-125">
                    {icon}
                </div>
            )}
            <h3 className="text-3xl md:text-4xl text-[#0f2A44] font-playfair italic mb-4">
                {title}
            </h3>
            {description && (
                <p className="text-sm font-lato text-[#0f2A44]/60 max-w-md mx-auto leading-relaxed mb-10">
                    {description}
                </p>
            )}
            {actionLabel && onAction && (
                <Button 
                    variant="outline" 
                    onClick={onAction}
                    className="px-8 py-3 text-[10px] tracking-[0.2em]"
                >
                    {actionLabel}
                </Button>
            )}
        </div>
    );
};

export default EmptyState;
