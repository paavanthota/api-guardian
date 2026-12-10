import React, { useState, useEffect, useRef } from 'react';
import {
  Bot,
  Sparkles,
  HelpCircle,
  Lightbulb,
  CheckCircle2,
  AlertTriangle,
  Send,
  Clock
} from 'lucide-react';
import { api } from '../services/api';
import { AiAnalysis, AiAnalysisHistoryItem, HealthCheck, RequestExecution, ResponseExecution } from '../types';
import { StatusCodeBadge } from '../components/StatusCodeBadge';
import { PageId } from '../components/Sidebar';

interface Props {
  initialDebugData?: {
    request?: RequestExecution;
    response?: ResponseExecution;
  };
  health?: HealthCheck | null;
  mockBaseUrl?: string;
  onNavigate: (page: PageId) => void;
  onLoadRequestInTester: (req: RequestExecution) => void;
}

export const AiDebuggerPage: React.FC<Props> = ({
  initialDebugData,
  health,
  mockBaseUrl = '',
  onNavigate,
  onLoadRequestInTester
}) => {
  const defaultBadRequestUrl = mockBaseUrl ? `${mockBaseUrl}/error/bad-request` : '';
  const [statusCode, setStatusCode] = useState<number>(initialDebugData?.response?.statusCode || 400);
  const [errorMessage, setErrorMessage] = useState<string>(
    initialDebugData?.response?.errorMessage || 'MISSING_REQUIRED_PARAMETER'
  );
  const [method, setMethod] = useState<string>(initialDebugData?.request?.method || 'POST');
  const [url, setUrl] = useState<string>(
    initialDebugData?.request?.url || defaultBadRequestUrl
  );
  const [responseBody, setResponseBody] = useState<string>(
    initialDebugData?.response?.body ||
      '{\n  "error": "MISSING_REQUIRED_PARAMETER",\n  "message": "The account_id property is required in request payload"\n}'
  );
  const [beginnerFriendly, setBeginnerFriendly] = useState<boolean>(true);

  const [loading, setLoading] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [analysis, setAnalysis] = useState<AiAnalysis | null>(null);
  const [aiStatus, setAiStatus] = useState<{ provider: string; fallbackActive: boolean } | null>(null);
  const [recentHistory, setRecentHistory] = useState<AiAnalysisHistoryItem[]>([]);
  const lastAutoAnalyzedKeyRef = useRef<string | null>(null);

  const loadAiHistory = () => {
    api.getAiHistory()
      .then(setRecentHistory)
      .catch(() => setRecentHistory([]));
  };

  const runAnalysis = async (overrides?: {
    statusCode?: number;
    errorMessage?: string;
    method?: string;
    url?: string;
    requestHeaders?: Record<string, string>;
    requestBody?: string;
    responseBody?: string;
  }) => {
    try {
      setLoading(true);
      setError(null);
      const res = await api.analyzeWithAi({
        statusCode: overrides?.statusCode ?? statusCode,
        errorMessage: overrides?.errorMessage ?? errorMessage,
        method: overrides?.method ?? method,
        url: overrides?.url ?? url,
        requestHeaders: overrides?.requestHeaders ?? initialDebugData?.request?.headers,
        requestBody: overrides?.requestBody ?? initialDebugData?.request?.body,
        responseBody: overrides?.responseBody ?? responseBody,
        beginnerFriendly
      });
      setAnalysis(res);
      loadAiHistory();
    } catch (err: any) {
      setError(err.message || 'AI diagnostic analysis failed');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    api.getAiStatus()
      .then(setAiStatus)
      .catch(() => setAiStatus(null));
    loadAiHistory();
  }, []);

  useEffect(() => {
    if (!url && defaultBadRequestUrl && !initialDebugData?.request?.url) {
      setUrl(defaultBadRequestUrl);
    }
  }, [defaultBadRequestUrl]);

  useEffect(() => {
    if (initialDebugData?.response) {
      const code = initialDebugData.response.statusCode || 400;
      const err = initialDebugData.response.errorMessage || `HTTP_${code}`;
      const reqMethod = initialDebugData.request?.method || 'GET';
      const reqUrl = initialDebugData.request?.url || defaultBadRequestUrl;
      const respBody = initialDebugData.response.body || '';
      const dedupeKey = `${reqMethod}|${reqUrl}|${code}|${err}|${respBody.slice(0, 200)}`;
      setStatusCode(code);
      setErrorMessage(err);
      setMethod(reqMethod);
      setUrl(reqUrl);
      setResponseBody(respBody);

      if (lastAutoAnalyzedKeyRef.current === dedupeKey) {
        return;
      }
      lastAutoAnalyzedKeyRef.current = dedupeKey;
      runAnalysis({
        statusCode: code,
        errorMessage: err,
        method: reqMethod,
        url: reqUrl,
        requestHeaders: initialDebugData.request?.headers,
        requestBody: initialDebugData.request?.body,
        responseBody: respBody
      });
    }
  }, [initialDebugData]);

  const effectiveAiFallback = aiStatus ? aiStatus.fallbackActive : health?.aiFallbackActive;
  const aiBadgeKnown = Boolean(aiStatus || health);

  const handleAnalyze = () => runAnalysis();

  const loadScenario = (code: number, err: string, m: string, targetUrl: string, bodyText: string) => {
    setStatusCode(code);
    setErrorMessage(err);
    setMethod(m);
    setUrl(targetUrl);
    setResponseBody(bodyText);
    setAnalysis(null);
    setError(null);
  };

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-8">
      {/* Header & Status Indicator */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <div className="flex items-center gap-2">
            <h2 className="text-xl font-bold text-slate-100 tracking-tight">AI Debugging Assistant</h2>
            <span
              className={`text-[10px] font-mono px-2 py-0.5 rounded-full border ${
                !aiBadgeKnown
                  ? 'bg-rose-500/10 text-rose-400 border-rose-500/30'
                  : effectiveAiFallback
                    ? 'bg-amber-500/10 text-amber-400 border-amber-500/30'
                    : 'bg-emerald-500/10 text-emerald-400 border-emerald-500/30'
              }`}
            >
              {!aiBadgeKnown ? 'Backend Offline' : effectiveAiFallback ? 'Rule-Based Fallback' : 'Live LLM Provider'}
            </span>
          </div>
          <p className="text-xs text-slate-400 mt-0.5">
            Diagnose HTTP failures, understand root causes through analogies, and get verifiable suggested fixes.
          </p>
        </div>

        {/* Beginner Friendly Toggle */}
        <div className="flex items-center gap-2 px-3 py-1.5 rounded-xl border border-slate-800 bg-slate-900/60 text-xs">
          <HelpCircle className="w-3.5 h-3.5 text-brand-400" />
          <span className="text-slate-300 font-medium">Explain like I'm a beginner:</span>
          <button
            type="button"
            onClick={() => setBeginnerFriendly(!beginnerFriendly)}
            aria-pressed={beginnerFriendly}
            className={`w-9 h-5 rounded-full transition-colors relative ${
              beginnerFriendly ? 'bg-brand-600' : 'bg-slate-700'
            }`}
          >
            <div
              className={`w-3.5 h-3.5 rounded-full bg-white transition-transform absolute top-[3px] left-0.5 ${
                beginnerFriendly ? 'translate-x-4' : 'translate-x-0'
              }`}
            />
          </button>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Quick Scenarios Bar for Demo & Interviews */}
      <div className="p-4 rounded-xl border border-slate-800 bg-slate-900/30 flex flex-wrap items-center gap-2 text-xs">
        <span className="text-slate-400 font-mono text-[11px] font-semibold pr-2">Simulate Error:</span>
        <button
          onClick={() =>
            loadScenario(
              400,
              'MISSING_REQUIRED_PARAMETER',
              'POST',
              `${mockBaseUrl}/error/bad-request`,
              '{\n  "error": "MISSING_REQUIRED_PARAMETER",\n  "message": "The account_id property is required in request payload"\n}'
            )
          }
          className="px-2.5 py-1 rounded-lg bg-amber-500/10 hover:bg-amber-500/20 text-amber-300 border border-amber-500/30 font-mono"
        >
          400 Bad Request
        </button>
        <button
          onClick={() =>
            loadScenario(
              401,
              'UNAUTHORIZED_ACCESS',
              'GET',
              `${mockBaseUrl}/error/unauthorized`,
              '{\n  "error": "UNAUTHORIZED_ACCESS",\n  "message": "Bearer token is invalid or missing in Authorization header"\n}'
            )
          }
          className="px-2.5 py-1 rounded-lg bg-purple-500/10 hover:bg-purple-500/20 text-purple-300 border border-purple-500/30 font-mono"
        >
          401 Unauthorized
        </button>
        <button
          onClick={() =>
            loadScenario(
              403,
              'INSUFFICIENT_PERMISSIONS',
              'DELETE',
              `${mockBaseUrl}/error/forbidden`,
              '{\n  "error": "INSUFFICIENT_PERMISSIONS",\n  "message": "User lacks admin:write scope to delete resource"\n}'
            )
          }
          className="px-2.5 py-1 rounded-lg bg-rose-500/10 hover:bg-rose-500/20 text-rose-300 border border-rose-500/30 font-mono"
        >
          403 Forbidden
        </button>
        <button
          onClick={() =>
            loadScenario(
              404,
              'RESOURCE_NOT_FOUND',
              'GET',
              `${mockBaseUrl}/users/9999`,
              '{\n  "error": "NOT_FOUND",\n  "message": "User with ID 9999 does not exist"\n}'
            )
          }
          className="px-2.5 py-1 rounded-lg bg-sky-500/10 hover:bg-sky-500/20 text-sky-300 border border-sky-500/30 font-mono"
        >
          404 Not Found
        </button>
        <button
          onClick={() =>
            loadScenario(
              500,
              'DATABASE_CONNECTION_POOL_EXHAUSTED',
              'GET',
              `${mockBaseUrl}/error/server-error`,
              '{\n  "error": "DATABASE_CONNECTION_POOL_EXHAUSTED",\n  "message": "Failed to acquire JDBC connection from HikariPool within 30000ms"\n}'
            )
          }
          className="px-2.5 py-1 rounded-lg bg-red-500/10 hover:bg-red-500/20 text-red-300 border border-red-500/30 font-mono"
        >
          500 Server Error
        </button>
      </div>

      {/* Input Parameters Form */}
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        {/* Left Column: Input Request & Error Info */}
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
          <div className="flex items-center justify-between pb-2 border-b border-slate-800">
            <span className="text-xs font-bold font-mono text-slate-300 uppercase">Input Error Context</span>
            <span className="text-xs text-slate-500">Sensitive headers redacted automatically</span>
          </div>

          <div className="grid grid-cols-3 gap-3 text-xs">
            <div>
              <label className="block text-slate-400 font-medium mb-1">Status Code</label>
              <input
                type="number"
                value={statusCode}
                onChange={(e) => setStatusCode(Number(e.target.value))}
                className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono font-bold focus:outline-none focus:border-brand-500"
              />
            </div>
            <div>
              <label className="block text-slate-400 font-medium mb-1">HTTP Method</label>
              <input
                type="text"
                value={method}
                onChange={(e) => setMethod(e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono font-bold focus:outline-none focus:border-brand-500"
              />
            </div>
            <div>
              <label className="block text-slate-400 font-medium mb-1">Error Code</label>
              <input
                type="text"
                value={errorMessage}
                onChange={(e) => setErrorMessage(e.target.value)}
                className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
              />
            </div>
          </div>

          <div>
            <label className="block text-xs text-slate-400 font-medium mb-1">Target URL</label>
            <input
              type="text"
              value={url}
              onChange={(e) => setUrl(e.target.value)}
              className="w-full px-3 py-2 text-xs rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>

          <div>
            <label className="block text-xs text-slate-400 font-medium mb-1">Response Body Payload</label>
            <textarea
              rows={5}
              value={responseBody}
              onChange={(e) => setResponseBody(e.target.value)}
              className="w-full p-3 text-xs rounded-xl bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
            />
          </div>

          <button
            onClick={handleAnalyze}
            disabled={loading}
            className="w-full flex items-center justify-center gap-2 py-2.5 rounded-xl bg-brand-600 hover:bg-brand-500 text-white font-semibold text-xs shadow-md transition-all disabled:opacity-50"
          >
            <Sparkles className={`w-4 h-4 ${loading ? 'animate-spin' : ''}`} />
            <span>{loading ? 'Analyzing Failure...' : 'Run AI Diagnostic'}</span>
          </button>
        </div>

        {/* Right Column: AI Analysis Result */}
        <div className="space-y-4">
          {analysis ? (
            <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-5">
              {/* Summary Header */}
              <div className="space-y-2">
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-2">
                    <Bot className="w-5 h-5 text-brand-400" />
                    <h3 className="text-base font-bold text-slate-100">Diagnostic Summary</h3>
                  </div>
                  <StatusCodeBadge code={statusCode} size="sm" />
                </div>
                <p className="text-xs text-slate-300 leading-relaxed font-medium">
                  {analysis.summary}
                </p>
              </div>

              {/* Beginner Friendly Analogy */}
              {beginnerFriendly && analysis.beginnerExplanation && (
                <div className="p-4 rounded-xl border border-indigo-500/30 bg-indigo-500/10 space-y-1.5">
                  <div className="flex items-center gap-2 text-xs font-bold text-indigo-300">
                    <Lightbulb className="w-4 h-4 text-amber-400" />
                    <span>Real-World Analogy (Beginner Concept)</span>
                  </div>
                  <p className="text-xs text-indigo-200/90 leading-relaxed">
                    {analysis.beginnerExplanation}
                  </p>
                </div>
              )}

              {/* Likely Causes */}
              <div className="space-y-2">
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400 font-mono">
                  Likely Root Causes
                </h4>
                <ul className="space-y-1.5 text-xs text-slate-300">
                  {analysis.likelyCauses?.map((cause, i) => (
                    <li key={i} className="flex items-start gap-2">
                      <span className="text-amber-400 mt-0.5">•</span>
                      <span>{cause}</span>
                    </li>
                  ))}
                </ul>
              </div>

              {/* Suggested Fixes */}
              <div className="space-y-2">
                <h4 className="text-xs font-bold uppercase tracking-wider text-slate-400 font-mono">
                  Recommended Actionable Fixes
                </h4>
                <ul className="space-y-1.5 text-xs text-slate-300">
                  {analysis.suggestedFixes?.map((fix, i) => (
                    <li key={i} className="flex items-start gap-2">
                      <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400 mt-0.5 flex-shrink-0" />
                      <span>{fix}</span>
                    </li>
                  ))}
                </ul>
              </div>

              {/* Corrected Request Quick Action */}
              {analysis.correctedRequest && (
                <div className="p-4 rounded-xl border border-brand-500/30 bg-slate-950 space-y-2">
                  <div className="flex items-center justify-between">
                    <span className="text-xs font-bold text-slate-200 font-mono">Example Corrected Request</span>
                    <button
                      onClick={() => {
                        onLoadRequestInTester(analysis.correctedRequest!);
                        onNavigate('tester');
                      }}
                      className="flex items-center gap-1.5 px-3 py-1 rounded-md bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold transition-colors"
                    >
                      <Send className="w-3 h-3" />
                      <span>Test in API Tester</span>
                    </button>
                  </div>
                  <pre className="text-[11px] font-mono text-slate-400 overflow-x-auto">
                    {analysis.correctedRequest.method} {analysis.correctedRequest.url}
                  </pre>
                </div>
              )}

              {/* Confidence Disclaimer */}
              <div className="text-[11px] text-slate-400 leading-relaxed border-t border-slate-800/80 pt-3">
                {analysis.confidenceDisclaimer}
              </div>
            </div>
          ) : (
            <div className="h-full min-h-[300px] flex flex-col items-center justify-center text-center p-8 border border-dashed border-slate-800 rounded-2xl space-y-3">
              <Bot className="w-10 h-10 text-slate-400" />
              <h4 className="text-sm font-semibold text-slate-200">No Diagnosis Generated Yet</h4>
              <p className="text-xs text-slate-400 max-w-sm">
                Click "Run AI Diagnostic" on the left or select any simulated error above to get instant explanations and fixes.
              </p>
            </div>
          )}
        </div>
      </div>

      {/* Recent AI Analysis History */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
        <div className="flex items-center justify-between">
          <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
            <Clock className="w-4 h-4 text-cyan-400" />
            <span>Recent AI Diagnostic History ({recentHistory.length})</span>
          </h3>
        </div>
        {recentHistory.length > 0 ? (
          <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
            {recentHistory.slice(0, 6).map((item) => (
              <button
                key={item.id}
                type="button"
                onClick={() => {
                  if (item.statusCode) setStatusCode(item.statusCode);
                  if (item.requestUrl) setUrl(item.requestUrl);
                  if (item.errorMessage) setErrorMessage(item.errorMessage);
                  setAnalysis({
                    providerUsed: item.providerUsed,
                    fallbackActive: item.providerUsed.includes('FALLBACK'),
                    summary: item.summary,
                    likelyCauses: item.likelyCauses || [],
                    suggestedFixes: item.suggestedFixes || [],
                    beginnerExplanation: item.beginnerExplanation || '',
                    correctedRequest: item.correctedRequest,
                    suggestedAssertions: item.suggestedAssertions,
                    confidenceScore: item.confidenceScore
                  });
                }}
                className="text-left p-4 rounded-xl border border-slate-800 bg-slate-950/60 hover:border-brand-500/40 transition-colors space-y-1.5"
              >
                <div className="flex items-center justify-between gap-2">
                  <StatusCodeBadge code={item.statusCode || 500} size="sm" />
                  <span className="text-[10px] font-mono text-slate-400 truncate">{item.providerUsed}</span>
                </div>
                <p className="text-xs font-medium text-slate-200 line-clamp-2">{item.summary}</p>
                {item.requestUrl && (
                  <p className="text-[11px] font-mono text-slate-400 truncate">{item.requestUrl}</p>
                )}
              </button>
            ))}
          </div>
        ) : (
          <p className="text-xs text-slate-400">
            No persisted AI analyses yet. Run a diagnostic above to store it in the database.
          </p>
        )}
      </div>
    </div>
  );
};
