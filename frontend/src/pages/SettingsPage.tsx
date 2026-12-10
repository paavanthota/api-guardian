import React, { useState } from 'react';
import {
  Cpu,
  Database,
  ShieldCheck,
  Moon,
  Sun,
  Clock,
  Trash2,
  Check,
  AlertTriangle,
  RefreshCw,
  Lock
} from 'lucide-react';
import { api, loadClientSettings, saveClientSettings, loadAuthTokens, saveAuthTokens, clearAuthTokens } from '../services/api';
import { HealthCheck } from '../types';

interface Props {
  darkMode: boolean;
  onToggleTheme: () => void;
  health: HealthCheck | null;
  healthLoading: boolean;
  healthError: string | null;
  onRefreshHealth: () => Promise<HealthCheck | null>;
}

export const SettingsPage: React.FC<Props> = ({
  darkMode,
  onToggleTheme,
  health,
  healthLoading,
  healthError,
  onRefreshHealth
}) => {
  const initialDefaults = loadClientSettings();
  const initialTokens = loadAuthTokens();
  const [defaultTimeout, setDefaultTimeout] = useState(String(initialDefaults.defaultTimeoutMs));
  const [defaultContentType, setDefaultContentType] = useState(initialDefaults.defaultContentType);
  const [defaultAccept, setDefaultAccept] = useState(initialDefaults.defaultAccept);
  const [apiTokenInput, setApiTokenInput] = useState(initialTokens.apiToken);
  const [adminTokenInput, setAdminTokenInput] = useState(initialTokens.adminToken);
  const [savedTokens, setSavedTokens] = useState(false);
  const [savedSettings, setSavedSettings] = useState(false);
  const [showPurgeModal, setShowPurgeModal] = useState(false);
  const [actionMessage, setActionMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  const handleSaveDefaults = (e: React.FormEvent) => {
    e.preventDefault();
    const parsedTimeout = Number(defaultTimeout);
    if (Number.isNaN(parsedTimeout) || parsedTimeout < 500 || parsedTimeout > 30000) {
      setActionMessage({
        type: 'error',
        text: 'Default request timeout must be between 500 ms and 30000 ms.'
      });
      return;
    }
    saveClientSettings({
      defaultTimeoutMs: parsedTimeout,
      defaultContentType: defaultContentType.trim() || 'application/json',
      defaultAccept: defaultAccept.trim() || 'application/json'
    });
    setActionMessage(null);
    setSavedSettings(true);
    setTimeout(() => setSavedSettings(false), 2000);
  };

  const handleConfirmPurgeHistory = async () => {
    try {
      const res = await api.clearHistory();
      setShowPurgeModal(false);
      setActionMessage({
        type: 'success',
        text: `Cleared ${res.count} request history records from MySQL.`
      });
    } catch (err: any) {
      setShowPurgeModal(false);
      setActionMessage({
        type: 'error',
        text: err.message || 'Failed to purge request history.'
      });
    }
  };

  const handleSaveAuthTokens = async (e: React.FormEvent) => {
    e.preventDefault();
    saveAuthTokens({ apiToken: apiTokenInput, adminToken: adminTokenInput });
    setSavedTokens(true);
    setActionMessage({ type: 'success', text: 'Access tokens stored in browser session storage.' });
    setTimeout(() => setSavedTokens(false), 2000);
    await onRefreshHealth();
  };

  const handleClearAuthTokens = () => {
    clearAuthTokens();
    setApiTokenInput('');
    setAdminTokenInput('');
    setActionMessage({ type: 'success', text: 'Cleared stored access tokens from session storage.' });
  };

  const isBackendUp = Boolean(health);
  const isDbUp = health?.database === 'UP';

  return (
    <div className="p-4 sm:p-8 max-w-5xl mx-auto space-y-8">
      {/* Page Title */}
      <div>
        <h2 className="text-xl font-bold text-slate-100 tracking-tight">System & Environment Settings</h2>
        <p className="text-xs text-slate-400">
          Inspect backend infrastructure status, configure timeouts, manage themes, and view SSRF firewall policies.
        </p>
      </div>

      {healthError && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{healthError}</span>
        </div>
      )}

      {actionMessage && (
        <div
          className={`p-4 rounded-xl border text-xs flex items-center gap-3 ${
            actionMessage.type === 'success'
              ? 'border-emerald-500/30 bg-emerald-500/10 text-emerald-300'
              : 'border-rose-500/30 bg-rose-500/10 text-rose-300'
          }`}
        >
          {actionMessage.type === 'success' ? (
            <Check className="w-4 h-4 flex-shrink-0" />
          ) : (
            <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          )}
          <span>{actionMessage.text}</span>
        </div>
      )}

      {/* Grid: Theme + System Health */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Appearance Settings */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
          <div className="flex items-center gap-2 pb-2 border-b border-slate-800">
            <Moon className="w-4 h-4 text-brand-400" />
            <h3 className="text-sm font-bold text-slate-100">Appearance & Theme</h3>
          </div>

          <p className="text-xs text-slate-400 leading-relaxed">
            API Guardian defaults to a deep navy dark mode optimized for code inspection and supports light mode switching.
          </p>

          <div className="flex items-center justify-between p-4 rounded-xl bg-slate-950 border border-slate-800 text-xs">
            <div>
              <span className="font-semibold text-slate-200">Current Theme: {darkMode ? 'Dark Mode' : 'Light Mode'}</span>
              <p className="text-[11px] text-slate-400">Toggle between dark developer dashboard and clean light UI</p>
            </div>
            <button
              onClick={onToggleTheme}
              className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-200 font-semibold transition-colors"
            >
              {darkMode ? <Sun className="w-3.5 h-3.5 text-amber-400" /> : <Moon className="w-3.5 h-3.5 text-slate-400" />}
              <span>Switch</span>
            </button>
          </div>
        </div>

        {/* Database & Application Health */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
          <div className="flex items-center justify-between pb-2 border-b border-slate-800">
            <div className="flex items-center gap-2">
              <Database className="w-4 h-4 text-cyan-400" />
              <h3 className="text-sm font-bold text-slate-100">Database & Backend Health</h3>
            </div>
            <button
              onClick={() => onRefreshHealth()}
              disabled={healthLoading}
              className="text-slate-400 hover:text-slate-200 transition-colors disabled:opacity-50"
              title="Refresh Health"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${healthLoading ? 'animate-spin' : ''}`} />
            </button>
          </div>

          <div className="space-y-2 text-xs font-mono">
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">Spring Boot Server:</span>
              <span className={`font-semibold ${health?.status === 'UP' ? 'text-emerald-400' : isBackendUp ? 'text-amber-400' : 'text-rose-400'}`}>
                {healthLoading && !health ? 'CHECKING' : health ? health.status : 'DOWN (Unreachable)'}
              </span>
            </div>
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">Database Connection:</span>
              <span className={`font-semibold ${isDbUp ? 'text-cyan-400' : 'text-rose-400'}`}>
                {healthLoading && !health
                  ? 'CHECKING'
                  : health
                    ? `${health.database}${health.databaseProduct ? ` (${health.databaseProduct})` : ''}`
                    : 'DOWN'}
              </span>
            </div>
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">Flyway Migrations:</span>
              <span className="text-brand-300 font-semibold">
                {health?.flywayVersion || (isBackendUp ? 'Unknown' : 'Unavailable')}
              </span>
            </div>
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">Rate Limiting & Auth:</span>
              <span className="text-slate-200 font-semibold">
                {!health
                  ? 'Unavailable'
                  : `${health.rateLimitEnabled ? 'Rate-Limited' : 'Unlimited'} / ${health.authRequired ? 'Token Auth' : 'Open'}`}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* AI Provider Configuration Info */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
        <div className="flex items-center gap-2 pb-2 border-b border-slate-800">
          <Cpu className="w-4 h-4 text-purple-400" />
          <h3 className="text-sm font-bold text-slate-100">AI Diagnostic Engine Status</h3>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs font-mono">
          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
            <span className="text-slate-400">Active Provider:</span>
            <div className="text-sm font-bold text-purple-300 break-words">
              {health ? health.aiProvider : 'Unavailable'}
            </div>
          </div>
          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
            <span className="text-slate-400">Fallback Engine:</span>
            <div className={`text-sm font-bold ${!health ? 'text-rose-400' : health.aiFallbackActive ? 'text-amber-400' : 'text-emerald-400'}`}>
              {!health
                ? 'Unavailable (Backend offline)'
                : health.aiFallbackActive
                  ? 'Active (Zero-Cost Mode)'
                  : 'Inactive (Live LLM)'}
            </div>
          </div>
          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
            <span className="text-slate-400">Secret Redaction:</span>
            <div className="text-sm font-bold text-emerald-400">Enabled (Bearer & Keys Masked)</div>
          </div>
        </div>

        <p className="text-xs text-slate-400 leading-relaxed">
          To connect an external AI model (such as OpenAI, Anthropic, or Gemini), configure the <code className="text-purple-300 font-mono">AI_API_KEY</code> and <code className="text-purple-300 font-mono">AI_PROVIDER</code> environment variables on the backend server. No keys are ever committed to version control.
        </p>
      </div>

      {/* SSRF & Security Firewall Policies */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
        <div className="flex items-center gap-2 pb-2 border-b border-slate-800">
          <ShieldCheck className="w-4 h-4 text-indigo-400" />
          <h3 className="text-sm font-bold text-slate-100">SSRF Security Policy & Allowed Ports</h3>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-2">
            <div className="flex items-center gap-2 text-rose-400 font-semibold font-mono">
              <Lock className="w-4 h-4" />
              <span>Blocked IP Ranges:</span>
            </div>
            <ul className="text-slate-400 space-y-1 text-[11px] font-mono">
              <li>• 127.0.0.0/8 & ::1 (Loopback — {health ? (health.loopbackTestingAllowed ? 'Allowed via env' : 'Blocked except /api/v1/mock') : 'Backend offline'})</li>
              <li>• 10.0.0.0/8, 172.16.0.0/12, 192.168.0.0/16 (RFC 1918)</li>
              <li>• fc00::/7 & fe80::/10 (Private / Link-local IPv6)</li>
              <li>• 169.254.169.254 (Cloud metadata services)</li>
            </ul>
          </div>

          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-2">
            <div className="flex items-center gap-2 text-emerald-400 font-semibold font-mono">
              <Check className="w-4 h-4" />
              <span>Allowed Ports:</span>
            </div>
            <p className="text-slate-300 font-mono">
              {health?.allowedPorts?.length ? health.allowedPorts.join(', ') : '80, 443, 8080, 8081'}
            </p>
            <p className="text-[11px] text-slate-400 leading-relaxed font-sans pt-1">
              URLs are path-normalized, checked against private/reserved IP ranges before dispatch, and executed with redirects disabled.
            </p>
          </div>
        </div>
      </div>

      {/* API Access Token Authentication (Session-Scoped) */}
      <form onSubmit={handleSaveAuthTokens} className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
        <div className="flex items-center justify-between pb-2 border-b border-slate-800">
          <div className="flex items-center gap-2">
            <Lock className="w-4 h-4 text-emerald-400" />
            <h3 className="text-sm font-bold text-slate-100">API Access & Admin Tokens</h3>
          </div>
          <span className={`text-[11px] font-mono px-2 py-0.5 rounded border ${
            health?.authRequired
              ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
              : 'bg-slate-800 text-slate-400 border-slate-700'
          }`}>
            {health?.authRequired ? 'Backend Token Required' : 'Optional / Open Mode'}
          </span>
        </div>

        <p className="text-xs text-slate-400 leading-relaxed">
          When <code className="text-emerald-300 font-mono">APP_API_TOKEN</code> or <code className="text-emerald-300 font-mono">APP_ADMIN_TOKEN</code> are enabled on the server, enter them here for the current browser session (stored only in <code className="font-mono">sessionStorage</code>, never persisted to disk).
        </p>

        <div className="grid grid-cols-1 sm:grid-cols-2 gap-4 text-xs">
          <div>
            <label className="block text-slate-400 font-medium mb-1">API Access Token</label>
            <input
              type="password"
              value={apiTokenInput}
              onChange={(e) => setApiTokenInput(e.target.value)}
              placeholder="Sent as X-API-Guardian-Token"
              className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>
          <div>
            <label className="block text-slate-400 font-medium mb-1">Admin Token (Destructive Actions)</label>
            <input
              type="password"
              value={adminTokenInput}
              onChange={(e) => setAdminTokenInput(e.target.value)}
              placeholder="Sent as X-Admin-Token"
              className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>
        </div>

        <div className="flex items-center justify-end gap-2 pt-1">
          <button
            type="button"
            onClick={handleClearAuthTokens}
            className="px-3 py-2 rounded-xl border border-slate-800 bg-slate-950 hover:bg-slate-800 text-slate-300 text-xs font-semibold transition-colors"
          >
            Clear Tokens
          </button>
          <button
            type="submit"
            className="flex items-center gap-2 px-4 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white font-semibold text-xs shadow-md transition-colors"
          >
            {savedTokens ? (
              <>
                <Check className="w-3.5 h-3.5" />
                <span>Tokens Applied</span>
              </>
            ) : (
              <span>Apply Session Tokens</span>
            )}
          </button>
        </div>
      </form>

      {/* Default Request Headers & Timeouts */}
      <form onSubmit={handleSaveDefaults} className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
        <div className="flex items-center gap-2 pb-2 border-b border-slate-800">
          <Clock className="w-4 h-4 text-amber-400" />
          <h3 className="text-sm font-bold text-slate-100">Default Client Headers & Timeout</h3>
        </div>

        <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 text-xs">
          <div>
            <label className="block text-slate-400 font-medium mb-1">Default Request Timeout (ms)</label>
            <input
              type="number"
              min={500}
              max={30000}
              value={defaultTimeout}
              onChange={(e) => setDefaultTimeout(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>

          <div>
            <label className="block text-slate-400 font-medium mb-1">Default 'Content-Type'</label>
            <input
              type="text"
              value={defaultContentType}
              onChange={(e) => setDefaultContentType(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>

          <div>
            <label className="block text-slate-400 font-medium mb-1">Default 'Accept'</label>
            <input
              type="text"
              value={defaultAccept}
              onChange={(e) => setDefaultAccept(e.target.value)}
              className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>
        </div>

        <div className="flex justify-end pt-2">
          <button
            type="submit"
            className="flex items-center gap-2 px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-500 text-white font-semibold text-xs shadow-md transition-colors"
          >
            {savedSettings ? (
              <>
                <Check className="w-3.5 h-3.5 text-emerald-400" />
                <span>Defaults Saved!</span>
              </>
            ) : (
              <span>Save Defaults</span>
            )}
          </button>
        </div>
      </form>

      {/* Danger Zone */}
      <div className="p-6 rounded-2xl border border-rose-500/30 bg-rose-500/5 space-y-3">
        <h3 className="text-sm font-bold text-rose-400 flex items-center gap-2">
          <AlertTriangle className="w-4 h-4" />
          <span>Danger Zone: Purge Stored Data</span>
        </h3>
        <p className="text-xs text-slate-400 leading-relaxed">
          Permanently delete all request history records from MySQL. Saved collections will not be affected.
        </p>
        <button
          onClick={() => setShowPurgeModal(true)}
          className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white font-semibold text-xs transition-colors"
        >
          <Trash2 className="w-3.5 h-3.5" />
          <span>Purge Execution History</span>
        </button>
      </div>

      {/* Purge Confirmation Modal */}
      {showPurgeModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-sm p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4 text-center">
            <div className="w-12 h-12 rounded-full bg-rose-500/10 text-rose-400 border border-rose-500/20 flex items-center justify-center mx-auto">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <h3 className="text-base font-bold text-slate-100">Purge Execution History?</h3>
            <p className="text-xs text-slate-400 leading-relaxed">
              This will permanently delete all stored request execution records from MySQL.
            </p>
            <div className="flex items-center justify-center gap-3 pt-2">
              <button
                onClick={() => setShowPurgeModal(false)}
                className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-400 hover:text-slate-200"
              >
                Cancel
              </button>
              <button
                onClick={handleConfirmPurgeHistory}
                className="px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white text-xs font-semibold transition-colors"
              >
                Yes, Purge All
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
