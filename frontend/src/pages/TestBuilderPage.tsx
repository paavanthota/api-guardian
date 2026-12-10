import React, { useEffect, useState } from 'react';
import {
  CheckCircle2,
  XCircle,
  Play,
  Plus,
  Trash2,
  Sparkles,
  Layers,
  Clock,
  ArrowRight,
  AlertTriangle,
  RotateCcw,
  Check
} from 'lucide-react';
import { api } from '../services/api';
import { TestSuite, TestCase, TestAssertion, TestRunResult, HttpMethod } from '../types';

interface Props {
  initialSuggestedAssertions?: TestAssertion[];
  initialRequestForTest?: {
    method: HttpMethod;
    url: string;
    headers?: Record<string, string>;
    queryParams?: Record<string, string>;
    body?: string;
  };
  mockBaseUrl?: string;
}

const OPERATORS_BY_TYPE: Record<string, Array<{ value: string; label: string }>> = {
  STATUS_CODE: [
    { value: 'EQUALS', label: 'equals' },
    { value: 'NOT_EQUALS', label: 'not equals' },
    { value: 'LESS_THAN', label: '< (less than)' },
    { value: 'GREATER_THAN', label: '> (greater than)' }
  ],
  RESPONSE_TIME: [
    { value: 'LESS_THAN', label: '< (less than)' },
    { value: 'GREATER_THAN', label: '> (greater than)' },
    { value: 'EQUALS', label: 'equals' }
  ],
  HEADER_EXISTS: [{ value: 'EXISTS', label: 'exists' }],
  JSON_EXISTS: [{ value: 'EXISTS', label: 'exists' }],
  HEADER_EQUALS: [
    { value: 'EQUALS', label: 'equals' },
    { value: 'NOT_EQUALS', label: 'not equals' },
    { value: 'CONTAINS', label: 'contains' }
  ],
  JSON_EQUALS: [
    { value: 'EQUALS', label: 'equals' },
    { value: 'NOT_EQUALS', label: 'not equals' },
    { value: 'CONTAINS', label: 'contains' }
  ]
};

export const TestBuilderPage: React.FC<Props> = ({
  initialSuggestedAssertions,
  initialRequestForTest,
  mockBaseUrl = ''
}) => {
  const defaultMockUsersUrl = mockBaseUrl ? `${mockBaseUrl}/users` : '';
  const [suites, setSuites] = useState<TestSuite[]>([]);
  const [selectedSuite, setSelectedSuite] = useState<TestSuite | null>(null);
  const [testRunResult, setTestRunResult] = useState<TestRunResult | null>(null);
  const [recentRuns, setRecentRuns] = useState<TestRunResult[]>([]);
  const [running, setRunning] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [successMsg, setSuccessMsg] = useState<string | null>(null);

  // New Suite Modal
  const [showNewSuiteModal, setShowNewSuiteModal] = useState(false);
  const [newSuiteName, setNewSuiteName] = useState('');
  const [newSuiteDesc, setNewSuiteDesc] = useState('');

  // Delete Suite Modal
  const [deleteSuiteTarget, setDeleteSuiteTarget] = useState<TestSuite | null>(null);

  // Add Case Form
  const toRows = (map?: Record<string, string>) =>
    map && Object.keys(map).length > 0 ? Object.entries(map).map(([key, value]) => ({ key, value })) : [];

  const [caseName, setCaseName] = useState(initialRequestForTest ? 'Custom API Assertion' : 'Verify Mock User Endpoint');
  const [caseMethod, setCaseMethod] = useState<HttpMethod>(initialRequestForTest?.method || 'GET');
  const [caseUrl, setCaseUrl] = useState(initialRequestForTest?.url || defaultMockUsersUrl);
  const [caseUrlTouched, setCaseUrlTouched] = useState(Boolean(initialRequestForTest?.url));
  const [caseHeaders, setCaseHeaders] = useState<Array<{ key: string; value: string }>>(toRows(initialRequestForTest?.headers));
  const [caseQueryParams, setCaseQueryParams] = useState<Array<{ key: string; value: string }>>(toRows(initialRequestForTest?.queryParams));
  const [caseBody, setCaseBody] = useState(initialRequestForTest?.body || '');
  const [assertions, setAssertions] = useState<TestAssertion[]>(
    initialSuggestedAssertions && initialSuggestedAssertions.length > 0
      ? initialSuggestedAssertions
      : [
          { type: 'STATUS_CODE', targetProperty: '', operator: 'EQUALS', expectedValue: '200' },
          { type: 'RESPONSE_TIME', targetProperty: '', operator: 'LESS_THAN', expectedValue: '1500ms' },
          { type: 'HEADER_EQUALS', targetProperty: 'Content-Type', operator: 'CONTAINS', expectedValue: 'application/json' },
          { type: 'JSON_EXISTS', targetProperty: '$.users', operator: 'EXISTS', expectedValue: '' }
        ]
  );

  useEffect(() => {
    if (initialRequestForTest) {
      setCaseName(`Test ${initialRequestForTest.method} ${initialRequestForTest.url.split('/').pop() || 'Endpoint'}`);
      setCaseMethod(initialRequestForTest.method || 'GET');
      setCaseUrl(initialRequestForTest.url || defaultMockUsersUrl);
      setCaseUrlTouched(Boolean(initialRequestForTest.url));
      setCaseHeaders(toRows(initialRequestForTest.headers));
      setCaseQueryParams(toRows(initialRequestForTest.queryParams));
      setCaseBody(initialRequestForTest.body || '');
    }
  }, [initialRequestForTest]);

  useEffect(() => {
    if (!caseUrlTouched && !initialRequestForTest && mockBaseUrl) {
      setCaseUrl(`${mockBaseUrl}/users`);
    }
  }, [mockBaseUrl, caseUrlTouched, initialRequestForTest]);

  useEffect(() => {
    if (initialSuggestedAssertions && initialSuggestedAssertions.length > 0) {
      setAssertions(initialSuggestedAssertions);
    }
  }, [initialSuggestedAssertions]);

  const loadRecentRuns = () => {
    api.getTestRuns(0, 5)
      .then((res) => setRecentRuns(res.content || []))
      .catch(() => setRecentRuns([]));
  };

  const loadSuites = async (selectId?: number) => {
    try {
      setLoading(true);
      setError(null);
      const data = await api.getSuites();
      setSuites(data);
      const targetId =
        (selectId && data.some(s => s.id === selectId) ? selectId : undefined) ??
        (selectedSuite && data.some(s => s.id === selectedSuite.id) ? selectedSuite.id : undefined) ??
        data[0]?.id;
      if (targetId) {
        const detailed = await api.getSuite(targetId).catch(() => data.find(s => s.id === targetId) || null);
        setSelectedSuite(detailed);
      } else {
        setSelectedSuite(null);
      }
      loadRecentRuns();
    } catch (e: any) {
      setError(e.message || 'Failed to load test suites');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadSuites();
  }, []);

  const handleSelectSuite = async (suite: TestSuite) => {
    setTestRunResult(null);
    setError(null);
    setSuccessMsg(null);
    try {
      const detailed = await api.getSuite(suite.id);
      setSelectedSuite(detailed);
    } catch {
      setSelectedSuite(suite);
    }
  };

  const handleCreateSuite = async () => {
    if (!newSuiteName.trim()) return;
    try {
      setError(null);
      const created = await api.createSuite({
        name: newSuiteName.trim(),
        description: newSuiteDesc.trim()
      });
      setShowNewSuiteModal(false);
      setNewSuiteName('');
      setNewSuiteDesc('');
      await loadSuites(created.id);
      setSuccessMsg(`Created test suite "${created.name}".`);
    } catch (err: any) {
      setError('Error creating suite: ' + err.message);
    }
  };

  const handleConfirmDeleteSuite = async () => {
    if (!deleteSuiteTarget) return;
    try {
      setError(null);
      await api.deleteSuite(deleteSuiteTarget.id);
      if (selectedSuite?.id === deleteSuiteTarget.id) {
        setSelectedSuite(null);
      }
      setDeleteSuiteTarget(null);
      setTestRunResult(null);
      await loadSuites();
    } catch (err: any) {
      setError('Error deleting suite: ' + err.message);
      setDeleteSuiteTarget(null);
    }
  };

  const handleAddTestCase = async () => {
    if (!selectedSuite) return;
    if (!caseName.trim() || !caseUrl.trim()) {
      setError('Test name and target endpoint URL are required.');
      return;
    }
    try {
      setError(null);
      setSuccessMsg(null);
      const headerMap: Record<string, string> = {};
      caseHeaders.forEach(h => {
        if (h.key.trim()) headerMap[h.key.trim()] = h.value;
      });
      const paramMap: Record<string, string> = {};
      caseQueryParams.forEach(p => {
        if (p.key.trim()) paramMap[p.key.trim()] = p.value;
      });
      await api.addTestCase(selectedSuite.id, {
        name: caseName.trim(),
        method: caseMethod,
        url: caseUrl.trim(),
        headers: Object.keys(headerMap).length > 0 ? headerMap : undefined,
        queryParams: Object.keys(paramMap).length > 0 ? paramMap : undefined,
        body: ['POST', 'PUT', 'PATCH', 'DELETE'].includes(caseMethod) ? caseBody : undefined,
        assertions
      });
      await loadSuites(selectedSuite.id);
      setSuccessMsg(`Test case "${caseName.trim()}" added to ${selectedSuite.name}.`);
    } catch (err: any) {
      setError('Error adding test case: ' + err.message);
    }
  };

  const handleDeleteTestCase = async (caseId?: number) => {
    if (!caseId || !selectedSuite) return;
    try {
      setError(null);
      await api.deleteTestCase(caseId);
      await loadSuites(selectedSuite.id);
    } catch (err: any) {
      setError('Error deleting test case: ' + err.message);
    }
  };

  const handleRunSuite = async () => {
    if (!selectedSuite) return;
    try {
      setRunning(true);
      setError(null);
      setTestRunResult(null);
      const result = await api.runSuite(selectedSuite.id);
      setTestRunResult(result);
      loadRecentRuns();
    } catch (err: any) {
      setError('Suite execution failed: ' + err.message);
    } finally {
      setRunning(false);
    }
  };

  const addAssertionRow = () => {
    setAssertions([
      ...assertions,
      { type: 'STATUS_CODE', targetProperty: '', operator: 'EQUALS', expectedValue: '200' }
    ]);
  };

  const removeAssertionRow = (idx: number) => {
    setAssertions(assertions.filter((_, i) => i !== idx));
  };

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-8">
      {/* Page Title & Suite Run Controls */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-100 tracking-tight">Automated Test Engine</h2>
          <p className="text-xs text-slate-400">
            Design assertion rules, group them into regression suites, and verify exact actual vs expected outputs.
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={() => setShowNewSuiteModal(true)}
            className="flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-slate-900 border border-slate-700 hover:bg-slate-800 text-xs text-slate-200 font-semibold transition-colors"
          >
            <Plus className="w-3.5 h-3.5" />
            <span>Create Suite</span>
          </button>

          {selectedSuite && (
            <button
              onClick={handleRunSuite}
              disabled={running}
              className="flex items-center gap-2 px-5 py-2 rounded-xl bg-emerald-600 hover:bg-emerald-500 text-white font-semibold text-xs shadow-lg shadow-emerald-600/25 transition-all disabled:opacity-50"
            >
              <Play className={`w-3.5 h-3.5 ${running ? 'animate-spin' : ''}`} />
              <span>{running ? 'Running Suite...' : 'Run Test Suite'}</span>
            </button>
          )}
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {successMsg && (
        <div className="p-4 rounded-xl border border-emerald-500/30 bg-emerald-500/10 text-emerald-300 text-xs flex items-center gap-3">
          <CheckCircle2 className="w-4 h-4 flex-shrink-0" />
          <span>{successMsg}</span>
        </div>
      )}

      {/* Main Suite Selector & Builder Layout */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left: Suites List */}
        <div className="space-y-3">
          <h3 className="text-xs font-mono font-bold text-slate-400 uppercase tracking-wider px-1">
            Test Suites ({suites.length})
          </h3>

          <div className="space-y-2">
            {suites.map((s) => {
              const isSelected = selectedSuite?.id === s.id;
              return (
                <div
                  key={s.id}
                  onClick={() => handleSelectSuite(s)}
                  className={`p-4 rounded-xl border transition-all cursor-pointer ${
                    isSelected
                      ? 'border-emerald-500/50 bg-slate-900/90 shadow-md'
                      : 'border-slate-800 bg-slate-950 hover:bg-slate-900/40'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="font-semibold text-sm text-slate-200 truncate">{s.name}</span>
                    <div className="flex items-center gap-2 flex-shrink-0">
                      <span className="text-[11px] font-mono text-emerald-400 font-semibold px-2 py-0.5 rounded bg-emerald-500/10">
                        {s.casesCount} tests
                      </span>
                      <button
                        onClick={(e) => {
                          e.stopPropagation();
                          setDeleteSuiteTarget(s);
                        }}
                        className="p-1 text-slate-400 hover:text-rose-400 transition-colors"
                        title="Delete Suite"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  </div>
                  {s.description && (
                    <p className="text-xs text-slate-400 mt-1 line-clamp-2">{s.description}</p>
                  )}
                </div>
              );
            })}
          </div>
        </div>

        {/* Right: Test Case Creator & Assertions Config */}
        <div className="lg:col-span-2 space-y-6">
          {/* Existing Test Cases in Selected Suite */}
          {selectedSuite && (
            <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-3">
              <div className="flex items-center justify-between">
                <h3 className="text-xs font-mono font-bold text-slate-300 uppercase tracking-wider">
                  Saved Test Cases in {selectedSuite.name} ({selectedSuite.testCases?.length || 0})
                </h3>
              </div>
              {selectedSuite.testCases && selectedSuite.testCases.length > 0 ? (
                <div className="space-y-2">
                  {selectedSuite.testCases.map((tc) => (
                    <div
                      key={tc.id}
                      className="flex items-center justify-between gap-3 p-3 rounded-xl bg-slate-950 border border-slate-800 text-xs"
                    >
                      <div className="min-w-0">
                        <div className="flex items-center gap-2">
                          <span className="font-mono font-bold text-brand-300">{tc.method}</span>
                          <span className="font-semibold text-slate-200 truncate">{tc.name}</span>
                          <span className="text-[11px] font-mono text-slate-400">
                            ({tc.assertions?.length || 0} assertions)
                          </span>
                        </div>
                        <p className="text-[11px] font-mono text-slate-400 truncate mt-0.5">{tc.url}</p>
                      </div>
                      <button
                        onClick={() => handleDeleteTestCase(tc.id)}
                        className="p-1.5 text-slate-400 hover:text-rose-400 transition-colors flex-shrink-0"
                        title="Delete Test Case"
                      >
                        <Trash2 className="w-3.5 h-3.5" />
                      </button>
                    </div>
                  ))}
                </div>
              ) : (
                <p className="text-xs text-slate-400">
                  No test cases in this suite yet. Configure and save one below.
                </p>
              )}
            </div>
          )}

          {/* Test Case Form */}
          <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-4">
            <div className="flex items-center justify-between pb-2 border-b border-slate-800">
              <h3 className="text-sm font-bold text-slate-100 flex items-center gap-2">
                <CheckCircle2 className="w-4 h-4 text-brand-400" />
                <span>Configure Test Case & Assertions</span>
              </h3>
              <span className="text-xs font-mono text-slate-400">Target Suite: {selectedSuite?.name || 'None'}</span>
            </div>

            <div className="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div className="sm:col-span-2">
                <label className="block text-xs font-medium text-slate-400 mb-1">Test Name</label>
                <input
                  type="text"
                  value={caseName}
                  onChange={(e) => setCaseName(e.target.value)}
                  className="w-full px-3 py-2 text-xs rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>

              <div>
                <label className="block text-xs font-medium text-slate-400 mb-1">Method</label>
                <select
                  value={caseMethod}
                  onChange={(e) => setCaseMethod(e.target.value as HttpMethod)}
                  className="w-full px-3 py-2 text-xs rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono focus:outline-none focus:border-brand-500"
                >
                  <option value="GET">GET</option>
                  <option value="POST">POST</option>
                  <option value="PUT">PUT</option>
                  <option value="PATCH">PATCH</option>
                  <option value="DELETE">DELETE</option>
                </select>
              </div>

              <div className="sm:col-span-3">
                <label className="block text-xs font-medium text-slate-400 mb-1">Target Endpoint URL</label>
                <input
                  type="text"
                  value={caseUrl}
                  onChange={(e) => {
                    setCaseUrlTouched(true);
                    setCaseUrl(e.target.value);
                  }}
                  placeholder="https://api.example.com/v1/users"
                  className="w-full px-3 py-2 text-xs font-mono rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>

              {/* Optional Headers & Query Params */}
              <div className="sm:col-span-3 grid grid-cols-1 md:grid-cols-2 gap-3 pt-1">
                <div className="space-y-1.5">
                  <div className="flex items-center justify-between">
                    <label className="text-[11px] font-medium text-slate-400">Headers (Optional)</label>
                    <button
                      type="button"
                      onClick={() => setCaseHeaders([...caseHeaders, { key: '', value: '' }])}
                      className="text-[11px] text-brand-400 hover:text-brand-300 font-semibold"
                    >
                      + Header
                    </button>
                  </div>
                  {caseHeaders.map((h, idx) => (
                    <div key={idx} className="flex items-center gap-1.5">
                      <input
                        type="text"
                        placeholder="Key"
                        value={h.key}
                        onChange={(e) => {
                          const next = [...caseHeaders];
                          next[idx].key = e.target.value;
                          setCaseHeaders(next);
                        }}
                        className="flex-1 px-2 py-1 text-[11px] font-mono rounded bg-slate-950 border border-slate-800 text-slate-200"
                      />
                      <input
                        type="text"
                        placeholder="Value"
                        value={h.value}
                        onChange={(e) => {
                          const next = [...caseHeaders];
                          next[idx].value = e.target.value;
                          setCaseHeaders(next);
                        }}
                        className="flex-1 px-2 py-1 text-[11px] font-mono rounded bg-slate-950 border border-slate-800 text-slate-200"
                      />
                      <button
                        type="button"
                        onClick={() => setCaseHeaders(caseHeaders.filter((_, i) => i !== idx))}
                        className="p-1 text-slate-500 hover:text-rose-400"
                      >
                        <Trash2 className="w-3 h-3" />
                      </button>
                    </div>
                  ))}
                </div>

                <div className="space-y-1.5">
                  <div className="flex items-center justify-between">
                    <label className="text-[11px] font-medium text-slate-400">Query Params (Optional)</label>
                    <button
                      type="button"
                      onClick={() => setCaseQueryParams([...caseQueryParams, { key: '', value: '' }])}
                      className="text-[11px] text-brand-400 hover:text-brand-300 font-semibold"
                    >
                      + Param
                    </button>
                  </div>
                  {caseQueryParams.map((p, idx) => (
                    <div key={idx} className="flex items-center gap-1.5">
                      <input
                        type="text"
                        placeholder="Key"
                        value={p.key}
                        onChange={(e) => {
                          const next = [...caseQueryParams];
                          next[idx].key = e.target.value;
                          setCaseQueryParams(next);
                        }}
                        className="flex-1 px-2 py-1 text-[11px] font-mono rounded bg-slate-950 border border-slate-800 text-slate-200"
                      />
                      <input
                        type="text"
                        placeholder="Value"
                        value={p.value}
                        onChange={(e) => {
                          const next = [...caseQueryParams];
                          next[idx].value = e.target.value;
                          setCaseQueryParams(next);
                        }}
                        className="flex-1 px-2 py-1 text-[11px] font-mono rounded bg-slate-950 border border-slate-800 text-slate-200"
                      />
                      <button
                        type="button"
                        onClick={() => setCaseQueryParams(caseQueryParams.filter((_, i) => i !== idx))}
                        className="p-1 text-slate-500 hover:text-rose-400"
                      >
                        <Trash2 className="w-3 h-3" />
                      </button>
                    </div>
                  ))}
                </div>
              </div>

              {['POST', 'PUT', 'PATCH', 'DELETE'].includes(caseMethod) && (
                <div className="sm:col-span-3">
                  <label className="block text-xs font-medium text-slate-400 mb-1">Request Body (Optional JSON)</label>
                  <textarea
                    rows={3}
                    value={caseBody}
                    onChange={(e) => setCaseBody(e.target.value)}
                    placeholder='{"name": "Jane Doe"}'
                    className="w-full p-3 text-xs font-mono rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                  />
                </div>
              )}
            </div>

            {/* Assertions Table */}
            <div className="space-y-3 pt-2">
              <div className="flex items-center justify-between">
                <label className="text-xs font-bold text-slate-200 uppercase font-mono tracking-wider">
                  Assertion Rules ({assertions.length})
                </label>
                <button
                  onClick={addAssertionRow}
                  className="flex items-center gap-1 text-xs text-brand-400 hover:text-brand-300 font-semibold"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Add Assertion</span>
                </button>
              </div>

              <div className="space-y-2">
                {assertions.map((a, idx) => (
                  <div key={idx} className="flex flex-wrap sm:flex-nowrap items-center gap-2 p-2.5 rounded-xl bg-slate-950 border border-slate-800 text-xs">
                    {/* Assertion Type */}
                    <select
                      value={a.type}
                      onChange={(e) => {
                        const updated = [...assertions];
                        const nextType = e.target.value;
                        updated[idx].type = nextType;
                        const allowedOps = OPERATORS_BY_TYPE[nextType] || OPERATORS_BY_TYPE.JSON_EQUALS;
                        if (!allowedOps.some(op => op.value === updated[idx].operator)) {
                          updated[idx].operator = allowedOps[0].value;
                        }
                        setAssertions(updated);
                      }}
                      className="px-2.5 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-slate-200 font-mono"
                    >
                      <option value="STATUS_CODE">Status Code</option>
                      <option value="RESPONSE_TIME">Response Time</option>
                      <option value="HEADER_EQUALS">Header Equals</option>
                      <option value="HEADER_EXISTS">Header Exists</option>
                      <option value="JSON_EQUALS">JSONPath Value</option>
                      <option value="JSON_EXISTS">JSONPath Exists</option>
                    </select>

                    {/* Target Property (if needed) */}
                    {['HEADER_EQUALS', 'HEADER_EXISTS', 'JSON_EQUALS', 'JSON_EXISTS'].includes(a.type) && (
                      <input
                        type="text"
                        placeholder={a.type.startsWith('JSON') ? '$.users[0].id' : 'Content-Type'}
                        value={a.targetProperty || ''}
                        onChange={(e) => {
                          const updated = [...assertions];
                          updated[idx].targetProperty = e.target.value;
                          setAssertions(updated);
                        }}
                        className="flex-1 min-w-[120px] px-2.5 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-slate-200 font-mono"
                      />
                    )}

                    {/* Operator */}
                    <select
                      value={a.operator}
                      onChange={(e) => {
                        const updated = [...assertions];
                        updated[idx].operator = e.target.value;
                        setAssertions(updated);
                      }}
                      className="px-2.5 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-slate-200 font-mono"
                    >
                      {(OPERATORS_BY_TYPE[a.type] || OPERATORS_BY_TYPE.JSON_EQUALS).map((op) => (
                        <option key={op.value} value={op.value}>
                          {op.label}
                        </option>
                      ))}
                    </select>

                    {/* Expected Value */}
                    {!['HEADER_EXISTS', 'JSON_EXISTS'].includes(a.type) && (
                      <input
                        type="text"
                        placeholder="Expected Value"
                        value={a.expectedValue}
                        onChange={(e) => {
                          const updated = [...assertions];
                          updated[idx].expectedValue = e.target.value;
                          setAssertions(updated);
                        }}
                        className="flex-1 min-w-[100px] px-2.5 py-1.5 rounded-lg bg-slate-900 border border-slate-800 text-slate-200 font-mono"
                      />
                    )}

                    <button
                      onClick={() => removeAssertionRow(idx)}
                      className="p-1.5 text-slate-500 hover:text-rose-400 transition-colors"
                    >
                      <Trash2 className="w-3.5 h-3.5" />
                    </button>
                  </div>
                ))}
              </div>

              <div className="flex justify-end pt-3">
                <button
                  onClick={handleAddTestCase}
                  disabled={!selectedSuite}
                  className="flex items-center gap-1.5 px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-500 text-white font-semibold text-xs shadow-md transition-all disabled:opacity-50"
                >
                  <Plus className="w-3.5 h-3.5" />
                  <span>Save Test Case to Suite</span>
                </button>
              </div>
            </div>
          </div>

          {/* Test Run Execution Results */}
          {testRunResult && (
            <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-5">
              <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-3 pb-3 border-b border-slate-800">
                <div className="flex items-center gap-3">
                  <div className={`p-2 rounded-xl ${
                    testRunResult.status === 'PASSED'
                      ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/30'
                      : 'bg-rose-500/10 text-rose-400 border border-rose-500/30'
                  }`}>
                    {testRunResult.status === 'PASSED' ? <CheckCircle2 className="w-5 h-5" /> : <XCircle className="w-5 h-5" />}
                  </div>
                  <div>
                    <h4 className="text-sm font-bold text-slate-100">
                      Suite Run: {testRunResult.status}
                    </h4>
                    <p className="text-xs text-slate-400 font-mono">
                      {testRunResult.passedAssertions}/{testRunResult.totalAssertions} assertions passed in {testRunResult.totalDurationMs} ms
                    </p>
                  </div>
                </div>

                <div className="flex items-center gap-2 text-xs font-mono">
                  <span className="px-2.5 py-1 rounded-md bg-emerald-500/10 text-emerald-400 font-semibold">
                    {testRunResult.passedTests} Tests Passed
                  </span>
                  {testRunResult.failedTests > 0 && (
                    <span className="px-2.5 py-1 rounded-md bg-rose-500/10 text-rose-400 font-semibold">
                      {testRunResult.failedTests} Tests Failed
                    </span>
                  )}
                </div>
              </div>

              {/* Individual Assertion Results */}
              <div className="space-y-2">
                {testRunResult.assertionResults?.map((res, i) => (
                  <div
                    key={i}
                    className={`p-3.5 rounded-xl border text-xs flex flex-col sm:flex-row sm:items-center justify-between gap-3 ${
                      res.passed
                        ? 'border-emerald-500/20 bg-emerald-500/5'
                        : 'border-rose-500/30 bg-rose-500/10'
                    }`}
                  >
                    <div className="flex items-center gap-3">
                      {res.passed ? (
                        <CheckCircle2 className="w-4 h-4 text-emerald-400 flex-shrink-0" />
                      ) : (
                        <XCircle className="w-4 h-4 text-rose-400 flex-shrink-0" />
                      )}
                      <div>
                        <span className="font-semibold text-slate-200 font-mono">
                          {res.assertionType} {res.targetProperty ? `(${res.targetProperty})` : ''}
                        </span>
                        <p className="text-[11px] text-slate-400 mt-0.5">{res.message}</p>
                      </div>
                    </div>

                    <div className="text-right font-mono text-[11px] flex-shrink-0">
                      <div><span className="text-slate-400">Expected:</span> <span className="text-slate-200">{res.expectedValue || 'Exists'}</span></div>
                      <div><span className="text-slate-400">Actual:</span> <span className={res.passed ? 'text-emerald-400 font-semibold' : 'text-rose-400 font-semibold'}>{res.actualValue}</span></div>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}

          {/* Recent Suite Run History */}
          {recentRuns.length > 0 && (
            <div className="p-5 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-3">
              <h4 className="text-xs font-mono font-bold text-slate-300 uppercase tracking-wider">
                Recent Test Runs (Click to Inspect)
              </h4>
              <div className="space-y-2">
                {recentRuns.map((run) => (
                  <button
                    key={run.id}
                    type="button"
                    onClick={() => setTestRunResult(run)}
                    className="w-full text-left flex items-center justify-between gap-3 p-3 rounded-xl bg-slate-950 border border-slate-800 hover:border-brand-500/40 text-xs transition-colors"
                  >
                    <div className="flex items-center gap-2 min-w-0">
                      <span className={`px-2 py-0.5 rounded text-[10px] font-mono font-bold ${
                        run.status === 'PASSED'
                          ? 'bg-emerald-500/10 text-emerald-400 border border-emerald-500/30'
                          : 'bg-rose-500/10 text-rose-400 border border-rose-500/30'
                      }`}>
                        {run.status}
                      </span>
                      <span className="font-semibold text-slate-200 truncate">{run.suiteName}</span>
                    </div>
                    <span className="text-[11px] font-mono text-slate-400 flex-shrink-0">
                      {run.passedAssertions}/{run.totalAssertions} assertions • {run.totalDurationMs} ms
                    </span>
                  </button>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* New Suite Modal */}
      {showNewSuiteModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-md p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4">
            <h3 className="text-base font-bold text-slate-100">Create New Test Suite</h3>

            <div className="space-y-3 text-xs">
              <div>
                <label className="block text-slate-400 font-medium mb-1">Suite Name</label>
                <input
                  type="text"
                  value={newSuiteName}
                  onChange={(e) => setNewSuiteName(e.target.value)}
                  placeholder="e.g. Critical User Service Regression Suite"
                  className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>

              <div>
                <label className="block text-slate-400 font-medium mb-1">Description (Optional)</label>
                <textarea
                  value={newSuiteDesc}
                  onChange={(e) => setNewSuiteDesc(e.target.value)}
                  rows={2}
                  placeholder="Automated assertions for status codes, latency, and schema integrity..."
                  className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                onClick={() => setShowNewSuiteModal(false)}
                className="px-4 py-2 rounded-lg text-xs font-semibold text-slate-400 hover:text-slate-200 transition-colors"
              >
                Cancel
              </button>
              <button
                onClick={handleCreateSuite}
                disabled={!newSuiteName.trim()}
                className="px-4 py-2 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold transition-colors disabled:opacity-50"
              >
                Create Suite
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete Suite Confirmation Modal */}
      {deleteSuiteTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-sm p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4 text-center">
            <div className="w-12 h-12 rounded-full bg-rose-500/10 text-rose-400 border border-rose-500/20 flex items-center justify-center mx-auto">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <h3 className="text-base font-bold text-slate-100">Delete Test Suite?</h3>
            <p className="text-xs text-slate-400 leading-relaxed">
              Permanently delete <strong>{deleteSuiteTarget.name}</strong> and its test cases?
            </p>
            <div className="flex items-center justify-center gap-3 pt-2">
              <button
                onClick={() => setDeleteSuiteTarget(null)}
                className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-400 hover:text-slate-200"
              >
                Cancel
              </button>
              <button
                onClick={handleConfirmDeleteSuite}
                className="px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white text-xs font-semibold transition-colors"
              >
                Delete
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
