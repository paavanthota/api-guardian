import React, { useEffect, useState } from 'react';
import {
  History,
  Trash2,
  RefreshCw,
  Send,
  Eye,
  Filter,
  AlertTriangle,
  ChevronLeft,
  ChevronRight,
  X,
  FileCode,
  Clock
} from 'lucide-react';
import { api } from '../services/api';
import { RequestHistoryItem, RequestExecution } from '../types';
import { StatusCodeBadge } from '../components/StatusCodeBadge';
import { JsonViewer } from '../components/JsonViewer';
import { PageId } from '../components/Sidebar';

interface Props {
  onLoadRequestInTester: (req: RequestExecution) => void;
  onNavigate: (page: PageId) => void;
}

export const HistoryPage: React.FC<Props> = ({ onLoadRequestInTester, onNavigate }) => {
  const [items, setItems] = useState<RequestHistoryItem[]>([]);
  const [totalPages, setTotalPages] = useState(0);
  const [totalElements, setTotalElements] = useState(0);
  const [page, setPage] = useState(0);
  const [pageSize] = useState(15);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // Filters
  const [filterMethod, setFilterMethod] = useState<string>('');
  const [filterStatus, setFilterStatus] = useState<string>('');
  const [filterErrorOnly, setFilterErrorOnly] = useState<boolean>(false);

  // Inspection Drawer
  const [selectedItem, setSelectedItem] = useState<RequestHistoryItem | null>(null);

  // Clear Confirmation Modal
  const [showClearModal, setShowClearModal] = useState(false);

  const loadHistory = async () => {
    try {
      setLoading(true);
      setError(null);
      const trimmedStatus = filterStatus.trim();
      const parsedStatus = trimmedStatus ? Number(trimmedStatus) : undefined;
      if (parsedStatus !== undefined && (Number.isNaN(parsedStatus) || parsedStatus < 100 || parsedStatus > 599)) {
        setError('Status code filter must be a valid HTTP status between 100 and 599.');
        setLoading(false);
        return;
      }
      const res = await api.getHistory(
        page,
        pageSize,
        filterMethod || undefined,
        parsedStatus,
        filterErrorOnly
      );
      setItems(res.content || []);
      setTotalPages(res.totalPages || 0);
      setTotalElements(res.totalElements || 0);
    } catch (e: any) {
      setItems([]);
      setTotalPages(0);
      setTotalElements(0);
      setError(e.message || 'Failed to load execution history');
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadHistory();
  }, [page, filterMethod, filterStatus, filterErrorOnly]);

  const handleDeleteItem = async (id: number) => {
    try {
      setError(null);
      await api.deleteHistoryItem(id);
      if (selectedItem?.id === id) setSelectedItem(null);
      loadHistory();
    } catch (err: any) {
      setError('Delete failed: ' + err.message);
    }
  };

  const handleClearHistory = async () => {
    try {
      setError(null);
      await api.clearHistory();
      setShowClearModal(false);
      setSelectedItem(null);
      loadHistory();
    } catch (err: any) {
      setError('Clear failed: ' + err.message);
    }
  };

  const handleReRun = (item: RequestHistoryItem) => {
    let headers: Record<string, string> | undefined;
    try {
      if (item.requestHeadersJson) headers = JSON.parse(item.requestHeadersJson);
    } catch (e) {}

    onLoadRequestInTester({
      method: item.method as any,
      url: item.url,
      headers,
      body: item.requestBody
    });
    onNavigate('tester');
  };

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-6">
      {/* Title & Clear History */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-100 tracking-tight">Request Execution History</h2>
          <p className="text-xs text-slate-400">
            Immutable audit log of all HTTP API requests executed via API Guardian ({totalElements} total).
          </p>
        </div>

        <div className="flex items-center gap-3">
          <button
            onClick={loadHistory}
            className="flex items-center gap-1.5 px-3 py-2 rounded-xl border border-slate-800 bg-slate-900/60 hover:bg-slate-800 text-xs text-slate-300 font-semibold transition-colors"
          >
            <RefreshCw className={`w-3.5 h-3.5 ${loading ? 'animate-spin' : ''}`} />
            <span>Refresh</span>
          </button>
          <button
            onClick={() => setShowClearModal(true)}
            disabled={totalElements === 0}
            className="flex items-center gap-1.5 px-3.5 py-2 rounded-xl bg-rose-500/10 hover:bg-rose-500/20 text-rose-300 border border-rose-500/30 text-xs font-semibold transition-colors disabled:opacity-40"
          >
            <Trash2 className="w-3.5 h-3.5" />
            <span>Clear History</span>
          </button>
        </div>
      </div>

      {error && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Filters Bar */}
      <div className="p-4 rounded-xl border border-slate-800 bg-slate-900/40 flex flex-wrap items-center gap-3 text-xs">
        <div className="flex items-center gap-1.5 text-slate-400 font-semibold">
          <Filter className="w-3.5 h-3.5 text-brand-400" />
          <span>Filter:</span>
        </div>

        <select
          value={filterMethod}
          onChange={(e) => {
            setFilterMethod(e.target.value);
            setPage(0);
          }}
          className="px-2.5 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono"
        >
          <option value="">All Methods</option>
          <option value="GET">GET</option>
          <option value="POST">POST</option>
          <option value="PUT">PUT</option>
          <option value="PATCH">PATCH</option>
          <option value="DELETE">DELETE</option>
          <option value="HEAD">HEAD</option>
          <option value="OPTIONS">OPTIONS</option>
        </select>

        <input
          type="number"
          placeholder="Status (e.g. 200)"
          value={filterStatus}
          onChange={(e) => {
            setFilterStatus(e.target.value);
            setPage(0);
          }}
          className="w-32 px-2.5 py-1.5 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono"
        />

        <label className="flex items-center gap-1.5 cursor-pointer text-slate-300">
          <input
            type="checkbox"
            checked={filterErrorOnly}
            onChange={(e) => {
              setFilterErrorOnly(e.target.checked);
              setPage(0);
            }}
            className="rounded border-slate-700 bg-slate-900 text-brand-600 focus:ring-0"
          />
          <span>Errors only (4xx & 5xx)</span>
        </label>
      </div>

      {/* History Table */}
      <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-4">
        {items.length > 0 ? (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs font-mono">
              <thead className="text-slate-400 border-b border-slate-800 bg-slate-950/40">
                <tr>
                  <th className="py-2.5 px-3">Method</th>
                  <th className="py-2.5 px-3">URL</th>
                  <th className="py-2.5 px-3">Status</th>
                  <th className="py-2.5 px-3">Latency</th>
                  <th className="py-2.5 px-3">Size</th>
                  <th className="py-2.5 px-3">Timestamp</th>
                  <th className="py-2.5 px-3 text-right">Actions</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-800/40">
                {items.map((item) => (
                  <tr key={item.id} className="hover:bg-slate-800/30 transition-colors">
                    <td className="py-3 px-3 font-bold text-slate-200">{item.method}</td>
                    <td className="py-3 px-3 max-w-sm truncate text-slate-300 font-sans">{item.url}</td>
                    <td className="py-3 px-3">
                      <StatusCodeBadge code={item.statusCode} text={item.statusText} size="sm" />
                    </td>
                    <td className="py-3 px-3 text-slate-400">{item.responseTimeMs} ms</td>
                    <td className="py-3 px-3 text-slate-400">{item.responseSizeBytes} B</td>
                    <td className="py-3 px-3 text-slate-400 font-sans">
                      {new Date(item.createdAt).toLocaleString()}
                    </td>
                    <td className="py-3 px-3 text-right space-x-2 font-sans">
                      <button
                        onClick={() => setSelectedItem(item)}
                        className="px-2 py-1 rounded bg-slate-800 hover:bg-slate-700 text-slate-300 text-[11px] font-semibold transition-colors"
                        title="Inspect request and response payload"
                      >
                        Inspect
                      </button>
                      <button
                        onClick={() => handleReRun(item)}
                        className="px-2 py-1 rounded bg-brand-600/20 hover:bg-brand-600/30 text-brand-300 border border-brand-500/30 text-[11px] font-semibold transition-colors"
                        title="Re-run in API Tester"
                      >
                        Re-run
                      </button>
                      <button
                        onClick={() => handleDeleteItem(item.id)}
                        className="p-1 rounded text-slate-500 hover:text-rose-400"
                        title="Delete record"
                      >
                        <Trash2 className="w-3.5 h-3.5 inline" />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="p-12 text-center text-slate-400 text-xs">
            No execution history records found matching criteria.
          </div>
        )}

        {/* Pagination Controls */}
        {totalPages > 1 && (
          <div className="flex items-center justify-between pt-3 border-t border-slate-800 text-xs">
            <span className="text-slate-400 font-mono">
              Page {page + 1} of {totalPages}
            </span>
            <div className="flex items-center gap-2">
              <button
                onClick={() => setPage((p) => Math.max(0, p - 1))}
                disabled={page === 0}
                className="p-1.5 rounded-lg border border-slate-800 bg-slate-900 text-slate-300 disabled:opacity-40"
              >
                <ChevronLeft className="w-4 h-4" />
              </button>
              <button
                onClick={() => setPage((p) => Math.min(totalPages - 1, p + 1))}
                disabled={page >= totalPages - 1}
                className="p-1.5 rounded-lg border border-slate-800 bg-slate-900 text-slate-300 disabled:opacity-40"
              >
                <ChevronRight className="w-4 h-4" />
              </button>
            </div>
          </div>
        )}
      </div>

      {/* Inspection Drawer / Modal */}
      {selectedItem && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-2xl max-h-[85vh] overflow-y-auto p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4">
            <div className="flex items-start justify-between gap-3 pb-3 border-b border-slate-800">
              <div className="flex items-center gap-2 min-w-0">
                <StatusCodeBadge code={selectedItem.statusCode} text={selectedItem.statusText} />
                <span className="font-mono text-sm font-bold text-slate-200 break-all">
                  {selectedItem.method} {selectedItem.url}
                </span>
              </div>
              <button
                onClick={() => setSelectedItem(null)}
                className="p-1 text-slate-400 hover:text-white flex-shrink-0"
              >
                <X className="w-5 h-5" />
              </button>
            </div>

            <div className="grid grid-cols-2 gap-3 text-xs font-mono bg-slate-950 p-3 rounded-xl border border-slate-800">
              <div><span className="text-slate-400">Response Latency:</span> <span className="text-cyan-400">{selectedItem.responseTimeMs} ms</span></div>
              <div><span className="text-slate-400">Payload Size:</span> <span className="text-slate-200">{selectedItem.responseSizeBytes} B</span></div>
              <div><span className="text-slate-400">Timestamp:</span> <span className="text-slate-200">{new Date(selectedItem.createdAt).toLocaleString()}</span></div>
              <div><span className="text-slate-400">Is Error:</span> <span className={selectedItem.isError ? 'text-rose-400' : 'text-emerald-400'}>{String(selectedItem.isError)}</span></div>
            </div>

            {selectedItem.requestBody && (
              <div className="space-y-1">
                <h4 className="text-xs font-bold text-slate-300 font-mono">Sanitized Request Body:</h4>
                <JsonViewer jsonString={selectedItem.requestBody} maxHeight="180px" />
              </div>
            )}

            <div className="space-y-1">
              <h4 className="text-xs font-bold text-slate-300 font-mono">Response Payload:</h4>
              <JsonViewer jsonString={selectedItem.responseBody || ''} maxHeight="280px" />
            </div>

            <div className="flex justify-end gap-2 pt-2">
              <button
                onClick={() => handleReRun(selectedItem)}
                className="px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold"
              >
                Load in API Tester
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Clear Confirmation Modal */}
      {showClearModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-sm p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4 text-center">
            <div className="w-12 h-12 rounded-full bg-rose-500/10 text-rose-400 border border-rose-500/20 flex items-center justify-center mx-auto">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <h3 className="text-base font-bold text-slate-100">Clear Execution History?</h3>
            <p className="text-xs text-slate-400 leading-relaxed">
              This will permanently delete all {totalElements} stored request and response records from the MySQL database. This action cannot be undone.
            </p>
            <div className="flex items-center justify-center gap-3 pt-2">
              <button
                onClick={() => setShowClearModal(false)}
                className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-400 hover:text-slate-200"
              >
                Cancel
              </button>
              <button
                onClick={handleClearHistory}
                className="px-4 py-2 rounded-xl bg-rose-600 hover:bg-rose-500 text-white text-xs font-semibold transition-colors"
              >
                Yes, Clear All
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
