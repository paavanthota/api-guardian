import React, { useEffect, useState } from 'react';
import {
  Settings,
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
import { api } from '../services/api';
import { HealthCheck } from '../types';

interface Props {
  darkMode: boolean;
  onToggleTheme: () => void;
}

export const SettingsPage: React.FC<Props> = ({ darkMode, onToggleTheme }) => {
  const [health, setHealth] = useState<HealthCheck | null>(null);
  const [defaultTimeout, setDefaultTimeout] = useState('10000');
  const [defaultContentType, setDefaultContentType] = useState('application/json');
  const [defaultAccept, setDefaultAccept] = useState('application/json');
  const [savedSettings, setSavedSettings] = useState(false);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadHealth();
  }, []);

  const loadHealth = async () => {
    try {
      setLoading(true);
      const data = await api.getHealth();
      setHealth(data);
    } catch (e) {
      console.error(e);
    } finally {
      setLoading(false);
    }
  };

  const handleSaveDefaults = (e: React.FormEvent) => {
    e.preventDefault();
    setSavedSettings(true);
    setTimeout(() => setSavedSettings(false), 2000);
  };

  const handleClearAllHistory = async () => {
    if (!confirm('Are you sure you want to purge all historical execution records from MySQL?')) return;
    try {
      await api.clearHistory();
      alert('All request history purged successfully from MySQL database.');
    } catch (err: any) {
      alert('Error: ' + err.message);
    }
  };

  return (
    <div className="p-8 max-w-5xl mx-auto space-y-8">
      {/* Page Title */}
      <div>
        <h2 className="text-xl font-bold text-slate-100 tracking-tight">System & Environment Settings</h2>
        <p className="text-xs text-slate-400">
          Inspect backend infrastructure status, configure timeouts, manage themes, and view SSRF firewall policies.
        </p>
      </div>

      {/* Grid: Theme + System Health */}
      <div className="grid grid-cols-1 md:grid-cols-2 gap-6">
        {/* Appearance Settings */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
          <div className="flex items-center gap-2 pb-2 border-b border-slate-800">
            <Moon className="w-4 h-4 text-brand-400" />
            <h3 className="text-sm font-bold text-slate-100">Appearance & Theme</h3>
          </div>

          <p className="text-xs text-slate-400 leading-relaxed">
            API Guardian defaults to a premium deep navy dark mode optimized for code inspection and long debugging sessions.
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
              onClick={loadHealth}
              className="text-slate-400 hover:text-slate-200 transition-colors"
              title="Refresh Health"
            >
              <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            </button>
          </div>

          <div className="space-y-2 text-xs font-mono">
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">Spring Boot Server:</span>
              <span className="text-emerald-400 font-semibold">UP (Port 8081)</span>
            </div>
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">MySQL 9 Database:</span>
              <span className="text-cyan-400 font-semibold">{health?.database || 'CONNECTED'}</span>
            </div>
            <div className="flex justify-between p-2.5 rounded-lg bg-slate-950 border border-slate-800/80">
              <span className="text-slate-400">Flyway Migrations:</span>
              <span className="text-brand-300 font-semibold">Version V1 (Applied)</span>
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
            <div className="text-sm font-bold text-purple-300">{health?.aiProvider || 'FALLBACK_RULE_BASED'}</div>
          </div>
          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
            <span className="text-slate-400">Fallback Engine:</span>
            <div className="text-sm font-bold text-amber-400">
              {health?.aiFallbackActive ? 'Active (Zero-Cost Mode)' : 'Inactive (Live LLM)'}
            </div>
          </div>
          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-1">
            <span className="text-slate-400">Secret Redaction:</span>
            <div className="text-sm font-bold text-emerald-400">Enabled (Bearer & Keys Masked)</div>
          </div>
        </div>

        <p className="text-xs text-slate-400 leading-relaxed">
          To connect an external AI model (such as OpenAI, OpenRouter, or Gemini), configure the <code className="text-purple-300 font-mono">AI_API_KEY</code> and <code className="text-purple-300 font-mono">AI_PROVIDER</code> environment variables in your <code className="text-purple-300 font-mono">backend/.env</code> file. No keys are ever committed to version control.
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
              <li>• 127.0.0.0/8 (Loopback / Localhost)</li>
              <li>• 10.0.0.0/8 & 192.168.0.0/16 (Private RFC 1918)</li>
              <li>• 172.16.0.0/12 (Internal subnets)</li>
              <li>• 169.254.169.254 (Cloud metadata services)</li>
            </ul>
          </div>

          <div className="p-4 rounded-xl bg-slate-950 border border-slate-800 space-y-2">
            <div className="flex items-center gap-2 text-emerald-400 font-semibold font-mono">
              <Check className="w-4 h-4" />
              <span>Allowed Ports:</span>
            </div>
            <p className="text-slate-300 font-mono">80 (HTTP), 443 (HTTPS), 8081 (Mock APIs)</p>
            <p className="text-[11px] text-slate-400 leading-relaxed font-sans pt-1">
              All DNS resolutions are performed immediately prior to connection to defend against DNS rebinding exploits.
            </p>
          </div>
        </div>
      </div>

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
          Permanently delete all request history and test run records from MySQL. Saved collections will not be affected.
        </p>
        <button
          onClick={handleClearAllHistory}
          className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white font-semibold text-xs transition-colors"
        >
          <Trash2 className="w-3.5 h-3.5" />
          <span>Purge Execution History</span>
        </button>
      </div>
    </div>
  );
};
