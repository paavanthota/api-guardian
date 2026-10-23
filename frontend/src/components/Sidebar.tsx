import React from 'react';
import {
  ShieldCheck,
  LayoutDashboard,
  Send,
  FolderKanban,
  CheckCircle2,
  Bot,
  BarChart3,
  GraduationCap,
  History,
  Settings,
  Sparkles,
  ExternalLink
} from 'lucide-react';

export type PageId =
  | 'landing'
  | 'dashboard'
  | 'tester'
  | 'collections'
  | 'test-builder'
  | 'ai-debugger'
  | 'analytics'
  | 'learning'
  | 'history'
  | 'settings';

interface Props {
  activePage: PageId;
  onSelectPage: (page: PageId) => void;
  aiFallbackActive?: boolean;
}

export const Sidebar: React.FC<Props> = ({ activePage, onSelectPage, aiFallbackActive }) => {
  interface NavItem {
    id: PageId;
    label: string;
    icon: any;
    badge?: string;
  }

  const navItems: NavItem[] = [
    { id: 'dashboard', label: 'Dashboard', icon: LayoutDashboard },
    { id: 'tester', label: 'API Tester', icon: Send },
    { id: 'collections', label: 'Collections', icon: FolderKanban },
    { id: 'test-builder', label: 'Test Builder', icon: CheckCircle2 },
    { id: 'ai-debugger', label: 'AI Debugger', icon: Bot, badge: aiFallbackActive ? 'Fallback' : 'AI' },
    { id: 'analytics', label: 'Analytics', icon: BarChart3 },
    { id: 'learning', label: 'Learning Center', icon: GraduationCap },
    { id: 'history', label: 'History', icon: History },
    { id: 'settings', label: 'Settings', icon: Settings },
  ];

  return (
    <aside className="w-64 flex-shrink-0 border-r border-slate-800 bg-slate-950 flex flex-col justify-between select-none">
      <div>
        {/* Brand Header */}
        <div
          onClick={() => onSelectPage('landing')}
          className="flex items-center gap-3 px-6 py-5 cursor-pointer border-b border-slate-800/80 hover:bg-slate-900/40 transition-colors"
        >
          <div className="w-9 h-9 rounded-xl bg-gradient-to-br from-brand-500 to-indigo-600 flex items-center justify-center shadow-lg shadow-brand-500/20">
            <ShieldCheck className="w-5 h-5 text-white" />
          </div>
          <div>
            <div className="flex items-center gap-1.5">
              <span className="font-bold text-base text-slate-100 tracking-tight">API Guardian</span>
              <span className="px-1.5 py-0.2 text-[10px] font-mono font-bold bg-brand-500/20 text-brand-400 border border-brand-500/30 rounded">
                v1.0
              </span>
            </div>
            <p className="text-[11px] text-slate-400">AI Testing & Observability</p>
          </div>
        </div>

        {/* Navigation Items */}
        <nav className="p-3 space-y-1">
          {navItems.map((item) => {
            const Icon = item.icon;
            const isActive = activePage === item.id;
            return (
              <button
                key={item.id}
                onClick={() => onSelectPage(item.id as PageId)}
                className={`w-full flex items-center justify-between px-3.5 py-2.5 rounded-lg text-sm font-medium transition-all ${
                  isActive
                    ? 'bg-brand-600/15 text-brand-300 border border-brand-500/30 shadow-sm'
                    : 'text-slate-400 hover:text-slate-200 hover:bg-slate-900/60 border border-transparent'
                }`}
              >
                <div className="flex items-center gap-3">
                  <Icon className={`w-4 h-4 ${isActive ? 'text-brand-400' : 'text-slate-400'}`} />
                  <span>{item.label}</span>
                </div>
                {item.badge && (
                  <span
                    className={`text-[10px] font-mono px-1.5 py-0.5 rounded border ${
                      item.badge === 'AI'
                        ? 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
                        : 'bg-amber-500/10 text-amber-400 border-amber-500/30'
                    }`}
                  >
                    {item.badge}
                  </span>
                )}
              </button>
            );
          })}
        </nav>
      </div>

      {/* Footer Info / Recruiter Banner */}
      <div className="p-4 border-t border-slate-800/80 bg-slate-900/20 m-3 rounded-xl border">
        <div className="flex items-center gap-2 mb-2">
          <Sparkles className="w-4 h-4 text-cyan-400" />
          <span className="text-xs font-semibold text-slate-200">Placement-Ready</span>
        </div>
        <p className="text-[11px] text-slate-400 leading-relaxed mb-3">
          Java 17 Spring Boot + React + MySQL with SSRF Shield & AI diagnostics.
        </p>
        <button
          onClick={() => onSelectPage('landing')}
          className="w-full flex items-center justify-center gap-1.5 text-xs font-medium py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-slate-300 hover:text-white transition-colors"
        >
          <span>Architecture Tour</span>
          <ExternalLink className="w-3 h-3" />
        </button>
      </div>
    </aside>
  );
};
