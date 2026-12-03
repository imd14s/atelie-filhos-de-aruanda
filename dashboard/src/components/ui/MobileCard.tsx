import React from 'react';
import clsx from 'clsx';

interface MobileCardProps {
  title: string;
  subtitle?: string;
  status?: React.ReactNode;
  icon?: React.ReactNode;
  children: React.ReactNode;
  actions?: React.ReactNode;
  onClick?: () => void;
  className?: string;
}

export function MobileCard({
  title,
  subtitle,
  status,
  icon,
  children,
  actions,
  onClick,
  className
}: MobileCardProps) {
  return (
    <div 
      className={clsx(
        "bg-white p-4 rounded-xl border border-gray-100 shadow-sm space-y-3 transition-all",
        onClick && "cursor-pointer active:bg-gray-50",
        className
      )}
      onClick={onClick}
    >
      <div className="flex items-start justify-between">
        <div className="flex items-center gap-3">
          {icon && (
            <div className="flex h-10 w-10 shrink-0 items-center justify-center overflow-hidden rounded-lg bg-indigo-50 text-indigo-600">
              {icon}
            </div>
          )}
          <div className="min-w-0">
            <h4 className="text-sm font-bold text-gray-800 leading-tight truncate">{title}</h4>
            {subtitle && <p className="text-xs text-gray-500 mt-0.5">{subtitle}</p>}
          </div>
        </div>
        {status && <div className="shrink-0 ml-2">{status}</div>}
      </div>

      <div className="text-sm text-gray-600">
        {children}
      </div>

      {actions && (
        <div className="flex items-center gap-2 pt-3 border-t border-gray-50" onClick={(event) => event.stopPropagation()}>
          {actions}
        </div>
      )}
    </div>
  );
}

interface MobileCardItemProps {
  label: string;
  value: React.ReactNode;
  icon?: React.ReactNode;
}

export function MobileCardItem({ label, value, icon }: MobileCardItemProps) {
  return (
    <div className="flex items-center justify-between py-1">
      <div className="flex items-center gap-2 text-[10px] text-gray-400 font-bold uppercase tracking-wider">
        {icon && <span className="text-gray-300">{icon}</span>}
        {label}
      </div>
      <div className="text-xs font-semibold text-gray-700">
        {value}
      </div>
    </div>
  );
}
