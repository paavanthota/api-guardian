import React from 'react';
import { ShieldCheck, Moon, Sun, Database, Cpu, Wifi } from 'lucide-react';
import { HealthCheck } from '../types';

interface Props {
  title: string;
  subtitle?: string;
  health?: HealthCheck | null;
  darkMode: boolean;
  onToggleTheme: () => void;
}

export const Header: React.FC<Props> = ({
  title,
  subtitle,
  health,
  darkMode,
  onToggleTheme
}) => {
  const isHealthy = health?.status === 'UP';
  const isDbUp = health?.database === 'UP';
  const isFallback = health?.aiFallbackActive ?? true;

  return (
    <header className="h-16 border-b border-slate-800 bg-slate-950/70 backdrop-blur-md px-6 flex items-center justify-between z-10">
      <div>
        <h1 className="text-base font-bold text-slate-100 tracking-tight">{title}</h1>
        {subtitle && <p className="text-xs text-slate-400">{subtitle}</p>}
      </div>

      <div className="flex items-center gap-3">
        {/* Backend & DB Health Badges */}
        <div className="hidden md:flex items-center gap-2">
          {/* Spring Boot Server */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              isHealthy
                ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
                : 'bg-rose-500/10 text-rose-400 border-rose-500/30'
            }`}
            title="Spring Boot Backend Service Status (Port 8081)"
          >
            <Wifi className="w-3.5 h-3.5" />
            <span>Backend: {isHealthy ? 'UP' : 'DOWN'}</span>
          </div>

          {/* MySQL DB */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              isDbUp
                ? 'bg-cyan-500/10 text-cyan-400 border-cyan-500/30'
                : 'bg-rose-500/10 text-rose-400 border-rose-500/30'
            }`}
            title="MySQL 9 Relational Database with Flyway Migrations"
          >
            <Database className="w-3.5 h-3.5" />
            <span>MySQL: {isDbUp ? 'CONNECTED' : 'DOWN'}</span>
          </div>

          {/* AI Engine Status */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              !isFallback
                ? 'bg-purple-500/10 text-purple-400 border-purple-500/30'
                : 'bg-amber-500/10 text-amber-400 border-amber-500/30'
            }`}
            title={isFallback ? 'Deterministic Expert Fallback Active' : 'Live External AI Provider'}
          >
            <Cpu className="w-3.5 h-3.5" />
            <span>AI: {isFallback ? 'Fallback Engine' : 'Live Provider'}</span>
          </div>

          {/* SSRF Protection Badge */}
          <div
            className="flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono bg-indigo-500/10 text-indigo-400 border border-indigo-500/30"
            title="SSRF Firewall actively blocking private IPs, loopback, and cloud metadata"
          >
            <ShieldCheck className="w-3.5 h-3.5" />
            <span>SSRF Shield: Active</span>
          </div>
        </div>

        {/* Theme Switcher */}
        <button
          onClick={onToggleTheme}
          className="p-2 rounded-lg border border-slate-800 bg-slate-900/60 hover:bg-slate-800 text-slate-300 hover:text-white transition-colors"
          title={`Switch to ${darkMode ? 'Light' : 'Dark'} Mode`}
        >
          {darkMode ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-slate-400" />}
        </button>
      </div>
    </header>
  );
};
