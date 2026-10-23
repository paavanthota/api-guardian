import React from 'react';

interface Props {
  code: number;
  text?: string;
  size?: 'sm' | 'md' | 'lg';
}

export const StatusCodeBadge: React.FC<Props> = ({ code, text, size = 'md' }) => {
  let color = 'bg-slate-700 text-slate-300 border-slate-600';

  if (code >= 200 && code < 300) {
    color = 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30';
  } else if (code >= 300 && code < 400) {
    color = 'bg-sky-500/10 text-sky-400 border-sky-500/30';
  } else if (code >= 400 && code < 500) {
    color = 'bg-amber-500/10 text-amber-400 border-amber-500/30';
  } else if (code >= 500) {
    color = 'bg-rose-500/10 text-rose-400 border-rose-500/30';
  }

  const sizeClasses = {
    sm: 'px-2 py-0.5 text-xs font-mono font-medium',
    md: 'px-2.5 py-1 text-xs font-mono font-semibold',
    lg: 'px-3.5 py-1.5 text-sm font-mono font-bold'
  }[size];

  return (
    <span className={`inline-flex items-center gap-1.5 rounded-md border ${color} ${sizeClasses}`}>
      <span className="w-1.5 h-1.5 rounded-full bg-current opacity-80" />
      <span>{code}</span>
      {text && <span className="opacity-75 font-sans font-normal">{text}</span>}
    </span>
  );
};
