import React from 'react';
import { ShieldCheck, Moon, Sun, Database, Cpu, Wifi, Menu, Lock } from 'lucide-react';
import { HealthCheck } from '../types';

interface Props {
  title: string;
  subtitle?: string;
  health?: HealthCheck | null;
  healthLoading?: boolean;
  darkMode: boolean;
  onToggleTheme: () => void;
  onOpenMobileMenu?: () => void;
}

export const Header: React.FC<Props> = ({
  title,
  subtitle,
  health,
  healthLoading = false,
  darkMode,
  onToggleTheme,
  onOpenMobileMenu
}) => {
  const isBackendReachable = Boolean(health);
  const isBackendHealthy = health?.status === 'UP';
  const isDbUp = health?.database === 'UP';
  const aiStatusKnown = Boolean(health);
  const isFallback = health?.aiFallbackActive ?? true;
  const dbLabel = health?.databaseProduct
    ? health.databaseProduct.toLowerCase().includes('h2')
      ? 'H2 (Test)'
      : health.databaseProduct.toLowerCase().includes('mysql')
        ? 'MySQL'
        : 'Database'
    : 'Database';

  return (
    <header className="min-h-[4rem] border-b border-slate-800 bg-slate-950/70 backdrop-blur-md px-4 sm:px-6 py-2.5 flex items-center justify-between gap-3 z-10 flex-shrink-0">
      <div className="flex items-center gap-3 min-w-0">
        {onOpenMobileMenu && (
          <button
            type="button"
            onClick={onOpenMobileMenu}
            aria-label="Open navigation menu"
            className="lg:hidden p-2 rounded-lg border border-slate-800 bg-slate-900/60 hover:bg-slate-800 text-slate-300 flex-shrink-0"
          >
            <Menu className="w-4 h-4" />
          </button>
        )}
        <div className="min-w-0">
          <h1 className="text-sm sm:text-base font-bold text-slate-100 tracking-tight truncate">
            {title}
          </h1>
          {subtitle && (
            <p className="text-[11px] sm:text-xs text-slate-400 truncate">
              {subtitle}
            </p>
          )}
        </div>
      </div>

      <div className="flex items-center gap-2 sm:gap-3 flex-shrink-0">
        {/* Backend & DB Health Badges */}
        <div className="hidden xl:flex items-center gap-2">
          {/* Spring Boot Server */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              healthLoading && !health
                ? 'bg-slate-800 text-slate-300 border-slate-700'
                : isBackendHealthy
                  ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
                  : isBackendReachable
                    ? 'bg-amber-500/10 text-amber-400 border-amber-500/30'
                    : 'bg-rose-500/10 text-rose-400 border-rose-500/30'
            }`}
            title="Spring Boot Backend Service Status"
          >
            <Wifi className="w-3.5 h-3.5" />
            <span>
              Backend: {healthLoading && !health ? 'CHECKING' : isBackendHealthy ? 'UP' : isBackendReachable ? health?.status : 'DOWN'}
            </span>
          </div>

          {/* Database */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              healthLoading && !health
                ? 'bg-slate-800 text-slate-300 border-slate-700'
                : isDbUp
                  ? 'bg-cyan-500/10 text-cyan-400 border-cyan-500/30'
                  : 'bg-rose-500/10 text-rose-400 border-rose-500/30'
            }`}
            title={health?.databaseProduct ? `Database Engine: ${health.databaseProduct}` : 'Relational Database with Flyway Migrations'}
          >
            <Database className="w-3.5 h-3.5" />
            <span>{dbLabel}: {healthLoading && !health ? 'CHECKING' : isDbUp ? 'CONNECTED' : 'DOWN'}</span>
          </div>

          {/* AI Engine Status */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              !aiStatusKnown
                ? 'bg-slate-800/80 text-slate-400 border-slate-700'
                : !isFallback
                  ? 'bg-purple-500/10 text-purple-400 border-purple-500/30'
                  : 'bg-amber-500/10 text-amber-400 border-amber-500/30'
            }`}
            title={
              !aiStatusKnown
                ? 'AI status unavailable because backend is unreachable'
                : isFallback
                  ? 'Deterministic Expert Fallback Active'
                  : `Live External AI Provider (${health?.aiProvider})`
            }
          >
            <Cpu className="w-3.5 h-3.5" />
            <span>
              AI: {!aiStatusKnown ? 'Unavailable' : isFallback ? 'Fallback Engine' : 'Live Provider'}
            </span>
          </div>

          {/* SSRF Protection Badge */}
          <div
            className={`flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-mono border ${
              isBackendReachable
                ? 'bg-indigo-500/10 text-indigo-400 border-indigo-500/30'
                : 'bg-slate-800/80 text-slate-400 border-slate-700'
            }`}
            title={
              isBackendReachable
                ? 'SSRF Firewall actively blocking private IPs, loopback, and cloud metadata'
                : 'SSRF Firewall offline while backend is unreachable'
            }
          >
            <ShieldCheck className="w-3.5 h-3.5" />
            <span>SSRF Shield: {isBackendReachable ? 'Active' : 'Offline'}</span>
          </div>

          {health?.authRequired && (
            <div
              className="flex items-center gap-1 px-2 py-1 rounded-md text-xs font-mono bg-emerald-500/10 text-emerald-400 border border-emerald-500/30"
              title="API Access Token protection enabled on backend"
            >
              <Lock className="w-3 h-3" />
              <span>Auth</span>
            </div>
          )}
        </div>

        {/* Compact Status Pill for Tablet/Mobile (< xl) */}
        <div
          className={`flex xl:hidden items-center gap-1.5 px-2 py-1 rounded-md text-[11px] font-mono border ${
            isBackendHealthy && isDbUp
              ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
              : 'bg-rose-500/10 text-rose-400 border-rose-500/30'
          }`}
        >
          <span className={`w-1.5 h-1.5 rounded-full ${isBackendHealthy && isDbUp ? 'bg-emerald-400' : 'bg-rose-400'}`} />
          <span>{isBackendHealthy && isDbUp ? 'UP' : isBackendReachable ? 'DB DOWN' : 'DOWN'}</span>
        </div>

        {/* Theme Switcher */}
        <button
          onClick={onToggleTheme}
          className="p-2 rounded-lg border border-slate-800 bg-slate-900/60 hover:bg-slate-800 text-slate-300 hover:text-white transition-colors"
          title={`Switch to ${darkMode ? 'Light' : 'Dark'} Mode`}
          aria-label={`Switch to ${darkMode ? 'Light' : 'Dark'} Mode`}
        >
          {darkMode ? <Sun className="w-4 h-4 text-amber-400" /> : <Moon className="w-4 h-4 text-slate-400" />}
        </button>
      </div>
    </header>
  );
};
