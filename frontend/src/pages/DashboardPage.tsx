import React, { useEffect, useState } from 'react';
import {
  Send,
  CheckCircle2,
  XCircle,
  Clock,
  Activity,
  ArrowUpRight,
  TrendingUp,
  Cpu,
  Database,
  ShieldCheck,
  RefreshCw,
  AlertTriangle
} from 'lucide-react';
import { api } from '../services/api';
import { AnalyticsSummary, HealthCheck, RequestHistoryItem } from '../types';
import { StatusCodeBadge } from '../components/StatusCodeBadge';
import { PageId } from '../components/Sidebar';
import {
  AreaChart,
  Area,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  BarChart,
  Bar,
  PieChart,
  Pie,
  Cell
} from 'recharts';

interface Props {
  health: HealthCheck | null;
  healthLoading: boolean;
  healthError: string | null;
  onRefreshHealth: () => Promise<HealthCheck | null>;
  onNavigate: (page: PageId) => void;
  onSelectHistoryForDebug?: (item: RequestHistoryItem) => void;
}

export const DashboardPage: React.FC<Props> = ({
  health,
  healthLoading,
  healthError,
  onRefreshHealth,
  onNavigate,
  onSelectHistoryForDebug
}) => {
  const [analytics, setAnalytics] = useState<AnalyticsSummary | null>(null);
  const [recentHistory, setRecentHistory] = useState<RequestHistoryItem[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = async (refreshHealthToo = false) => {
    try {
      setLoading(true);
      setError(null);
      if (refreshHealthToo) {
        await onRefreshHealth();
      }
      const [sum, hist] = await Promise.all([
        api.getAnalyticsSummary(),
        api.getHistory(0, 8)
      ]);
      setAnalytics(sum);
      setRecentHistory(hist.content || []);
    } catch (err: any) {
      setAnalytics(null);
      setRecentHistory([]);
      setError(err.message || 'Failed to fetch dashboard metrics');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData(false);
  }, []);

  const combinedError = error || healthError;
  const isBackendUp = Boolean(health);
  const isDbUp = health?.database === 'UP';
  const allNominal = health?.status === 'UP' && isDbUp;
  const dbShortLabel = health?.databaseProduct
    ? health.databaseProduct.toLowerCase().includes('h2')
      ? 'H2 (Test)'
      : health.databaseProduct.toLowerCase().includes('mysql')
        ? 'MySQL'
        : 'Database'
    : 'Database';

  const statusLabel = healthLoading && !health
    ? 'CHECKING...'
    : allNominal
      ? 'ALL SYSTEMS NOMINAL'
      : isBackendUp && !isDbUp
        ? `DEGRADED (${dbShortLabel.toUpperCase()} DOWN)`
        : 'BACKEND DOWN';

  const statusDotClass = healthLoading && !health
    ? 'bg-slate-400 animate-pulse'
    : allNominal
      ? 'bg-emerald-400 animate-pulse'
      : isBackendUp
        ? 'bg-amber-400'
        : 'bg-rose-500';

  const aiLabel = !health
    ? 'AI: Unavailable (Backend offline)'
    : health.aiFallbackActive
      ? 'AI: Fallback Engine'
      : 'AI: Live Provider';

  const COLORS = ['#10b981', '#06b6d4', '#f59e0b', '#ef4444', '#8b5cf6'];

  const statusPieData = analytics?.statusDistribution
    ? Object.entries(analytics.statusDistribution).map(([code, count]) => ({
        name: `HTTP ${code}`,
        value: count
      }))
    : [];

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-8">
      {/* Top Banner & Refresh */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4 pb-2">
        <div>
          <h2 className="text-2xl font-bold text-slate-100 tracking-tight">Executive Dashboard</h2>
          <p className="text-xs text-slate-400 mt-1">
            Real-time API performance, error distribution, and regression metrics from MySQL.
          </p>
        </div>
        <div className="flex items-center gap-3">
          <button
            onClick={() => loadData(true)}
            disabled={loading || healthLoading}
            className="flex items-center gap-2 px-3.5 py-2 rounded-lg border border-slate-800 bg-slate-900/60 hover:bg-slate-800 text-xs text-slate-300 font-medium transition-colors disabled:opacity-50"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading || healthLoading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </button>
          <button
            onClick={() => onNavigate('tester')}
            className="flex items-center gap-2 px-4 py-2 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold shadow-md shadow-brand-600/20 transition-colors"
          >
            <Send className="w-3.5 h-3.5" />
            <span>New Request</span>
          </button>
        </div>
      </div>

      {combinedError && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-sm flex items-center gap-3">
          <AlertTriangle className="w-5 h-5 flex-shrink-0" />
          <span>{combinedError}</span>
        </div>
      )}

      {/* KPI Cards */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-5">
        {/* Total Requests */}
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/40 relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-medium text-slate-400">Total Executions</span>
            <div className="p-2 rounded-lg bg-brand-500/10 text-brand-400 border border-brand-500/20">
              <Send className="w-4 h-4" />
            </div>
          </div>
          <div className="text-2xl font-bold text-slate-100 font-mono">
            {loading ? '...' : analytics ? analytics.totalRequests : '--'}
          </div>
          <p className="text-[11px] text-slate-400 mt-1 flex items-center gap-1">
            {analytics ? (
              <>
                <span className="text-brand-400 font-semibold">Live</span>
                <span>tracked executions in {dbShortLabel}</span>
              </>
            ) : (
              <span>Database metrics unavailable</span>
            )}
          </p>
        </div>

        {/* Pass Rate */}
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/40 relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-medium text-slate-400">Success Rate</span>
            <div className="p-2 rounded-lg bg-emerald-500/10 text-emerald-400 border border-emerald-500/20">
              <CheckCircle2 className="w-4 h-4" />
            </div>
          </div>
          <div className={`text-2xl font-bold font-mono ${analytics && analytics.totalRequests > 0 ? 'text-emerald-400' : 'text-slate-300'}`}>
            {loading
              ? '...'
              : !analytics
                ? '--'
                : analytics.totalRequests === 0
                  ? 'N/A'
                  : `${analytics.passRate}%`}
          </div>
          <p className="text-[11px] text-slate-400 mt-1">
            {analytics ? `${analytics.failedCount} failures recorded` : 'Metrics unavailable'}
          </p>
        </div>

        {/* Avg Response Time */}
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/40 relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-medium text-slate-400">Avg Latency</span>
            <div className="p-2 rounded-lg bg-cyan-500/10 text-cyan-400 border border-cyan-500/20">
              <Clock className="w-4 h-4" />
            </div>
          </div>
          <div className="text-2xl font-bold text-cyan-400 font-mono">
            {loading ? '...' : analytics ? `${analytics.avgResponseTimeMs} ms` : '--'}
          </div>
          <p className="text-[11px] text-slate-400 mt-1 font-mono">
            Median: {analytics ? `${analytics.medianResponseTimeMs} ms` : '--'}
          </p>
        </div>

        {/* System Health */}
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/40 relative overflow-hidden">
          <div className="flex items-center justify-between mb-3">
            <span className="text-xs font-medium text-slate-400">Guardian Status</span>
            <div className="p-2 rounded-lg bg-indigo-500/10 text-indigo-400 border border-indigo-500/20">
              <ShieldCheck className="w-4 h-4" />
            </div>
          </div>
          <div className="text-2xl font-bold text-slate-100 flex items-center gap-2">
            <span className={`w-2.5 h-2.5 rounded-full flex-shrink-0 ${statusDotClass}`} />
            <span className="text-base sm:text-lg font-mono font-semibold leading-tight">{statusLabel}</span>
          </div>
          <p className="text-[11px] text-slate-400 mt-1 flex items-center gap-1.5">
            <Cpu className="w-3 h-3 text-brand-400 flex-shrink-0" />
            <span>{aiLabel}</span>
          </p>
        </div>
      </div>

      {/* Charts Section */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Timeline Chart */}
        <div className="lg:col-span-2 p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2">
              <TrendingUp className="w-4 h-4 text-brand-400" />
              <h3 className="text-sm font-bold text-slate-100">Execution Volume Over Time</h3>
            </div>
            <span className="text-xs font-mono text-slate-400">Grouped by Day</span>
          </div>

          <div className="h-64 w-full">
            {analytics?.timeline && analytics.timeline.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={analytics.timeline}>
                  <defs>
                    <linearGradient id="colorTotal" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#8b5cf6" stopOpacity={0.3} />
                      <stop offset="95%" stopColor="#8b5cf6" stopOpacity={0} />
                    </linearGradient>
                  </defs>
                  <XAxis dataKey="date" stroke="#64748b" fontSize={11} />
                  <YAxis stroke="#64748b" fontSize={11} />
                  <Tooltip
                    contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: '8px' }}
                    labelStyle={{ color: '#cbd5e1', fontWeight: 600 }}
                  />
                  <Area type="monotone" dataKey="total" stroke="#8b5cf6" fillOpacity={1} fill="url(#colorTotal)" name="Total Requests" />
                  <Area type="monotone" dataKey="passed" stroke="#10b981" fillOpacity={0} name="Passed" />
                  <Area type="monotone" dataKey="failed" stroke="#ef4444" fillOpacity={0} name="Failed" />
                </AreaChart>
              </ResponsiveContainer>
            ) : (
              <div className="h-full flex flex-col items-center justify-center text-center p-6 text-slate-400 text-xs space-y-2 border border-dashed border-slate-800 rounded-xl">
                <Activity className="w-8 h-8 text-slate-400" />
                <p>No historical requests recorded yet.</p>
                <button
                  onClick={() => onNavigate('tester')}
                  className="text-brand-400 hover:underline font-semibold"
                >
                  Send your first API request
                </button>
              </div>
            )}
          </div>
        </div>

        {/* Status Code Distribution Pie */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-slate-100">Status Code Breakdown</h3>
            <span className="text-xs text-slate-400 font-mono">Actual</span>
          </div>

          <div className="h-64 w-full flex items-center justify-center">
            {statusPieData.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={statusPieData}
                    cx="50%"
                    cy="50%"
                    innerRadius={55}
                    outerRadius={80}
                    paddingAngle={4}
                    dataKey="value"
                  >
                    {statusPieData.map((_, index) => (
                      <Cell key={`cell-${index}`} fill={COLORS[index % COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip
                    contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: '8px' }}
                  />
                </PieChart>
              </ResponsiveContainer>
            ) : (
              <div className="text-center text-xs text-slate-400">
                <span>No status codes recorded</span>
              </div>
            )}
          </div>

          <div className="flex flex-wrap gap-2 justify-center pt-1">
            {statusPieData.map((entry, index) => (
              <div key={entry.name} className="flex items-center gap-1.5 text-xs text-slate-300">
                <span className="w-2.5 h-2.5 rounded-full" style={{ backgroundColor: COLORS[index % COLORS.length] }} />
                <span>{entry.name}: {entry.value}</span>
              </div>
            ))}
          </div>
        </div>
      </div>

      {/* Recent Activity Table */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
        <div className="flex items-center justify-between">
          <div className="flex items-center gap-2">
            <Clock className="w-4 h-4 text-cyan-400" />
            <h3 className="text-sm font-bold text-slate-100">Recent Test Executions</h3>
          </div>
          <button
            onClick={() => onNavigate('history')}
            className="text-xs text-brand-400 hover:text-brand-300 flex items-center gap-1 font-semibold transition-colors"
          >
            <span>View Full History</span>
            <ArrowUpRight className="w-3.5 h-3.5" />
          </button>
        </div>

        {recentHistory.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="text-slate-400 border-b border-slate-800/80 bg-slate-950/40 font-mono">
                <tr>
                  <th className="py-2.5 px-3">Method</th>
                  <th className="py-2.5 px-3">URL</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Latency</th>
                  <th className="py-2.5 px-3">Size</th>
                  <th className="py-2.5 px-3">Timestamp</th>
                  <th className="py-2.5 px-3 text-right">Action</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/40">
                {recentHistory.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-800/30 transition-colors font-mono">
                    <td className="py-3 px-3">
                      <span className="font-bold text-slate-200">{item.method}</span>
                    </td>
                    <td className="py-3 px-3 max-w-xs truncate text-slate-300 font-sans">
                      {item.url}
                    </td>
                    <td className="py-3 px-3">
                      <StatusCodeBadge code={item.statusCode} text={item.statusText} size="sm" />
                    </td>
                    <td className="py-3 px-3 text-slate-400">{item.responseTimeMs} ms</td>
                    <td className="py-3 px-3 text-slate-400">{item.responseSizeBytes} B</td>
                    <td className="py-3 px-3 text-slate-400 font-sans">
                      {new Date(item.createdAt).toLocaleTimeString()}
                    </td>
                    <td className="py-3 px-3 text-right font-sans">
                      {item.isError && (
                        <button
                          onClick={() => {
                            if (onSelectHistoryForDebug) onSelectHistoryForDebug(item);
                            onNavigate('ai-debugger');
                          }}
                          className="px-2.5 py-1 rounded bg-amber-500/10 hover:bg-amber-500/20 text-amber-300 border border-amber-500/30 text-[11px] font-medium transition-colors"
                        >
                          AI Debug
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="p-8 text-center text-slate-400 text-xs">
            No requests executed yet. Click "New Request" above or run demo requests from Collections!
          </div>
        )}
      </div>
    </div>
  );
};
