import React, { useEffect, useState } from 'react';
import {
  BarChart3,
  Clock,
  CheckCircle2,
  XCircle,
  TrendingUp,
  AlertTriangle,
  RefreshCw,
  Layers
} from 'lucide-react';
import { api } from '../services/api';
import { AnalyticsSummary, TestRunResult } from '../types';
import {
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  ResponsiveContainer,
  AreaChart,
  Area,
  PieChart,
  Pie,
  Cell
} from 'recharts';

export const AnalyticsPage: React.FC = () => {
  const [range, setRange] = useState<'24h' | '7d' | '30d' | 'all'>('all');
  const [analytics, setAnalytics] = useState<AnalyticsSummary | null>(null);
  const [testRuns, setTestRuns] = useState<TestRunResult[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  const loadData = async (selectedRange = range) => {
    try {
      setLoading(true);
      setError(null);
      const [sum, runs] = await Promise.all([
        api.getAnalyticsSummary(selectedRange),
        api.getTestRuns(0, 10)
      ]);
      setAnalytics(sum);
      setTestRuns(runs.content || []);
    } catch (e: any) {
      setAnalytics(null);
      setTestRuns([]);
      setError(e.message || 'Failed to load analytics data');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData(range);
  }, [range]);

  const COLORS = ['#10b981', '#06b6d4', '#f59e0b', '#ef4444', '#8b5cf6', '#ec4899'];

  const statusData = analytics?.statusDistribution
    ? Object.entries(analytics.statusDistribution).map(([code, count]) => ({
        code: `HTTP ${code}`,
        count
      }))
    : [];

  const methodData = analytics?.methodDistribution
    ? Object.entries(analytics.methodDistribution).map(([method, count]) => ({
        method,
        count
      }))
    : [];

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-8">
      {/* Page Title & Refresh */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-100 tracking-tight">API Quality & Observability Analytics</h2>
          <p className="text-xs text-slate-400">
            Real performance distributions, status codes, and regression trends computed from stored executions.
          </p>
        </div>
        <div className="flex flex-wrap items-center gap-2">
          <div className="flex items-center rounded-xl border border-slate-800 bg-slate-900/60 p-1 text-xs font-mono">
            {(
              [
                { id: '24h', label: '24H' },
                { id: '7d', label: '7D' },
                { id: '30d', label: '30D' },
                { id: 'all', label: 'All Time' }
              ] as const
            ).map((opt) => (
              <button
                key={opt.id}
                type="button"
                onClick={() => setRange(opt.id)}
                className={`px-2.5 py-1 rounded-lg transition-colors ${
                  range === opt.id
                    ? 'bg-brand-600 text-white font-semibold'
                    : 'text-slate-400 hover:text-slate-200'
                }`}
              >
                {opt.label}
              </button>
            ))}
          </div>
          <button
            onClick={() => loadData(range)}
            disabled={loading}
            className="flex items-center gap-2 px-3.5 py-2 rounded-xl border border-slate-800 bg-slate-900/60 hover:bg-slate-800 text-xs text-slate-300 font-semibold transition-colors disabled:opacity-50"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh Data</span>
          </button>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* KPI Highlights Bar */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/30">
          <span className="text-xs text-slate-400">Total Requests Tracked</span>
          <div className="text-2xl font-bold text-slate-100 font-mono mt-1">
            {loading ? '...' : analytics ? analytics.totalRequests : '--'}
          </div>
        </div>
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/30">
          <span className="text-xs text-slate-400">Success Rate</span>
          <div className={`text-2xl font-bold font-mono mt-1 ${analytics && analytics.totalRequests > 0 ? 'text-emerald-400' : 'text-slate-300'}`}>
            {loading ? '...' : !analytics ? '--' : analytics.totalRequests === 0 ? 'N/A' : `${analytics.passRate}%`}
          </div>
        </div>
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/30">
          <span className="text-xs text-slate-400">Average Duration</span>
          <div className="text-2xl font-bold text-cyan-400 font-mono mt-1">
            {loading ? '...' : analytics ? `${analytics.avgResponseTimeMs} ms` : '--'}
          </div>
        </div>
        <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/30">
          <span className="text-xs text-slate-400">Median Duration (p50)</span>
          <div className="text-2xl font-bold text-brand-400 font-mono mt-1">
            {loading ? '...' : analytics ? `${analytics.medianResponseTimeMs} ms` : '--'}
          </div>
        </div>
      </div>

      {/* Suite & Assertion Reliability Summary */}
      <div className="grid grid-cols-1 sm:grid-cols-3 gap-4">
        <div className="p-4 rounded-xl border border-slate-800 bg-slate-900/20 flex items-center justify-between text-xs">
          <span className="text-slate-400">Automated Suite Runs ({range.toUpperCase()})</span>
          <span className="font-mono font-bold text-slate-100">
            {loading ? '...' : analytics?.totalTestRuns ?? '--'}
          </span>
        </div>
        <div className="p-4 rounded-xl border border-slate-800 bg-slate-900/20 flex items-center justify-between text-xs">
          <span className="text-slate-400">Assertions Passed / Evaluated</span>
          <span className="font-mono font-bold text-cyan-400">
            {loading
              ? '...'
              : analytics
                ? `${analytics.totalAssertionsPassed ?? 0} / ${analytics.totalAssertionsEvaluated ?? 0}`
                : '--'}
          </span>
        </div>
        <div className="p-4 rounded-xl border border-slate-800 bg-slate-900/20 flex items-center justify-between text-xs">
          <span className="text-slate-400">Assertion Pass Rate</span>
          <span className="font-mono font-bold text-emerald-400">
            {loading
              ? '...'
              : !analytics
                ? '--'
                : (analytics.totalAssertionsEvaluated ?? 0) === 0
                  ? 'N/A'
                  : `${analytics.assertionPassRate ?? 0}%`}
          </span>
        </div>
      </div>

      {/* Main Charts: Status Codes & Methods */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Status Codes Bar Chart */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
          <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
            <BarChart3 className="w-4 h-4 text-cyan-400" />
            <span>HTTP Status Code Frequency</span>
          </h3>

          <div className="h-64 w-full">
            {statusData.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={statusData}>
                  <XAxis dataKey="code" stroke="#64748b" fontSize={11} />
                  <YAxis stroke="#64748b" fontSize={11} />
                  <Tooltip
                    contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: '8px' }}
                  />
                  <Bar dataKey="count" fill="#06b6d4" radius={[4, 4, 0, 0]} name="Executions" />
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <div className="h-full flex items-center justify-center text-xs text-slate-400">
                No status code data available yet.
              </div>
            )}
          </div>
        </div>

        {/* HTTP Methods Breakdown */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
          <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
            <Layers className="w-4 h-4 text-brand-400" />
            <span>HTTP Verb Distribution</span>
          </h3>

          <div className="h-64 w-full">
            {methodData.length > 0 ? (
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={methodData}>
                  <XAxis dataKey="method" stroke="#64748b" fontSize={11} />
                  <YAxis stroke="#64748b" fontSize={11} />
                  <Tooltip
                    contentStyle={{ backgroundColor: '#0f172a', borderColor: '#334155', borderRadius: '8px' }}
                  />
                  <Bar dataKey="count" fill="#8b5cf6" radius={[4, 4, 0, 0]} name="Requests" />
                </BarChart>
              </ResponsiveContainer>
            ) : (
              <div className="h-full flex items-center justify-center text-xs text-slate-400">
                No method data available yet.
              </div>
            )}
          </div>
        </div>
      </div>

      {/* Slowest Endpoints Table */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
        <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
          <Clock className="w-4 h-4 text-amber-400" />
          <span>Slowest Endpoints by Average Latency</span>
        </h3>

        {analytics?.slowestEndpoints && analytics.slowestEndpoints.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs font-mono">
              <thead className="text-slate-400 border-b border-slate-800 bg-slate-950/40">
                <tr>
                  <th className="py-2.5 px-3">Method</th>
                  <th className="py-2.5 px-3">Endpoint URL</th>
                  <th className="py-2.5 px-3">Avg Latency</th>
                  <th className="py-2.5 px-3">Executions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/40">
                {analytics.slowestEndpoints.map((ep, i) => (
                  <tr key={i} className="hover:bg-slate-800/30">
                    <td className="py-3 px-3 font-bold text-brand-300">{ep.method}</td>
                    <td className="py-3 px-3 text-slate-200">{ep.url}</td>
                    <td className="py-3 px-3 text-amber-400 font-semibold">{ep.avgTimeMs} ms</td>
                    <td className="py-3 px-3 text-slate-400">{ep.count}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="p-6 text-center text-xs text-slate-400">
            No endpoints executed yet. Run requests from API Tester to observe latency metrics.
          </div>
        )}
      </div>

      {/* Automated Suite Run History */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
        <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
          <CheckCircle2 className="w-4 h-4 text-emerald-400" />
          <span>Recent Automated Suite Executions</span>
        </h3>

        {testRuns.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs font-mono">
              <thead className="text-slate-400 border-b border-slate-800 bg-slate-950/40">
                <tr>
                  <th className="py-2.5 px-3">Suite Name</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Tests Passed</th>
                  <th className="py-2.5 px-3">Assertions Evaluated</th>
                  <th className="py-2.5 px-3">Duration</th>
                  <th className="py-2.5 px-3">Timestamp</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/40">
                {testRuns.map((run) => (
                  <tr key={run.id} className="hover:bg-slate-800/30">
                    <td className="py-3 px-3 font-semibold text-slate-200 font-sans">{run.suiteName}</td>
                    <td className="py-3 px-3">
                      <span
                        className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                          run.status === 'PASSED'
                            ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/30'
                            : 'bg-rose-500/10 text-rose-400 border border-rose-500/30'
                        }`}
                      >
                        {run.status}
                      </span>
                    </td>
                    <td className="py-3 px-3 text-slate-300">
                      {run.passedTests}/{run.totalTests}
                    </td>
                    <td className="py-3 px-3 text-slate-300">
                      {run.passedAssertions}/{run.totalAssertions}
                    </td>
                    <td className="py-3 px-3 text-cyan-400">{run.totalDurationMs} ms</td>
                    <td className="py-3 px-3 text-slate-400 font-sans">
                      {new Date(run.createdAt).toLocaleString()}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="p-6 text-center text-xs text-slate-400">
            No test suites have been run yet. Go to Test Builder and click "Run Test Suite"!
          </div>
        )}
      </div>
    </div>
  );
};
