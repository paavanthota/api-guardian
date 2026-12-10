import React, { useEffect, useState } from 'react';
import {
  FolderKanban,
  Plus,
  Trash2,
  Edit2,
  Send,
  Sparkles,
  ChevronRight,
  FolderOpen,
  Check,
  X,
  Layers,
  AlertTriangle,
  Play
} from 'lucide-react';
import { api } from '../services/api';
import { Collection, SavedRequest, RequestExecution, ResponseExecution } from '../types';
import { StatusCodeBadge } from '../components/StatusCodeBadge';
import { PageId } from '../components/Sidebar';

interface Props {
  onLoadRequestInTester: (req: RequestExecution) => void;
  onNavigate: (page: PageId) => void;
}

export const CollectionsPage: React.FC<Props> = ({ onLoadRequestInTester, onNavigate }) => {
  const [collections, setCollections] = useState<Collection[]>([]);
  const [selectedCollection, setSelectedCollection] = useState<Collection | null>(null);
  const [requests, setRequests] = useState<SavedRequest[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  // New Collection Modal State
  const [showNewModal, setShowNewModal] = useState(false);
  const [newCollName, setNewCollName] = useState('');
  const [newCollDesc, setNewCollDesc] = useState('');

  // Edit Collection State
  const [editingId, setEditingId] = useState<number | null>(null);
  const [editName, setEditName] = useState('');
  const [editDesc, setEditDesc] = useState('');

  // Delete Confirmation State
  const [deleteTarget, setDeleteTarget] = useState<Collection | null>(null);

  // Collection Runner State
  const [runningCollection, setRunningCollection] = useState(false);
  const [runResults, setRunResults] = useState<Array<{ req: SavedRequest; res?: ResponseExecution; err?: string }>>([]);

  // Edit Saved Request Modal State
  const [editingRequest, setEditingRequest] = useState<SavedRequest | null>(null);
  const [editReqName, setEditReqName] = useState('');
  const [editReqMethod, setEditReqMethod] = useState<SavedRequest['method']>('GET');
  const [editReqUrl, setEditReqUrl] = useState('');
  const [editReqDesc, setEditReqDesc] = useState('');

  const loadCollections = async () => {
    try {
      setLoading(true);
      setError(null);
      const data = await api.getCollections();
      setCollections(data);
      if (data.length > 0 && !selectedCollection) {
        setSelectedCollection(data[0]);
        loadRequests(data[0].id);
      } else if (selectedCollection) {
        const refreshed = data.find(c => c.id === selectedCollection.id) || data[0] || null;
        setSelectedCollection(refreshed);
        if (refreshed) {
          loadRequests(refreshed.id);
        } else {
          setRequests([]);
        }
      }
    } catch (e: any) {
      setError(e.message || 'Failed to load collections');
    } finally {
      setLoading(false);
    }
  };

  const loadRequests = async (collId: number) => {
    try {
      const reqs = await api.getCollectionRequests(collId);
      setRequests(reqs);
    } catch (e: any) {
      setError(e.message || 'Failed to load saved requests');
    }
  };

  useEffect(() => {
    loadCollections();
  }, []);

  const handleSelectCollection = (coll: Collection) => {
    setSelectedCollection(coll);
    setRunResults([]);
    loadRequests(coll.id);
  };

  const handleCreateCollection = async () => {
    if (!newCollName.trim()) return;
    try {
      setError(null);
      await api.createCollection({ name: newCollName.trim(), description: newCollDesc.trim() });
      setNewCollName('');
      setNewCollDesc('');
      setShowNewModal(false);
      await loadCollections();
    } catch (err: any) {
      setError('Error creating collection: ' + err.message);
    }
  };

  const confirmDeleteCollection = async () => {
    if (!deleteTarget) return;
    try {
      setError(null);
      await api.deleteCollection(deleteTarget.id);
      if (selectedCollection?.id === deleteTarget.id) {
        setSelectedCollection(null);
        setRequests([]);
      }
      setDeleteTarget(null);
      await loadCollections();
    } catch (err: any) {
      setError('Error deleting collection: ' + err.message);
      setDeleteTarget(null);
    }
  };

  const handleUpdateCollection = async (id: number) => {
    if (!editName.trim()) {
      setError('Collection name cannot be empty.');
      return;
    }
    try {
      setError(null);
      await api.updateCollection(id, { name: editName.trim(), description: editDesc.trim() });
      setEditingId(null);
      await loadCollections();
    } catch (err: any) {
      setError('Error updating collection: ' + err.message);
    }
  };

  const handleDeleteRequest = async (id: number) => {
    try {
      setError(null);
      await api.deleteSavedRequest(id);
      if (selectedCollection) await loadRequests(selectedCollection.id);
      await loadCollections();
    } catch (err: any) {
      setError('Error deleting saved request: ' + err.message);
    }
  };

  const openEditRequestModal = (req: SavedRequest) => {
    setEditingRequest(req);
    setEditReqName(req.name);
    setEditReqMethod(req.method);
    setEditReqUrl(req.url);
    setEditReqDesc(req.description || '');
  };

  const handleSaveEditedRequest = async () => {
    if (!editingRequest || !editReqName.trim() || !editReqUrl.trim()) return;
    try {
      setError(null);
      await api.updateSavedRequest(editingRequest.id, {
        collectionId: editingRequest.collectionId,
        name: editReqName.trim(),
        method: editReqMethod,
        url: editReqUrl.trim(),
        headers: editingRequest.headers,
        queryParams: editingRequest.queryParams,
        body: editingRequest.body,
        description: editReqDesc.trim()
      });
      setEditingRequest(null);
      if (selectedCollection) await loadRequests(selectedCollection.id);
    } catch (err: any) {
      setError('Error updating saved request: ' + err.message);
    }
  };

  const handleRunInTester = (savedReq: SavedRequest) => {
    onLoadRequestInTester({
      method: savedReq.method,
      url: savedReq.url,
      headers: savedReq.headers,
      queryParams: savedReq.queryParams,
      body: savedReq.body
    });
    onNavigate('tester');
  };

  const handleRunCollection = async () => {
    if (requests.length === 0) return;
    setRunningCollection(true);
    setRunResults([]);
    setError(null);
    const results: Array<{ req: SavedRequest; res?: ResponseExecution; err?: string }> = [];
    for (const req of requests) {
      try {
        const res = await api.executeRequest({
          method: req.method,
          url: req.url,
          headers: req.headers,
          queryParams: req.queryParams,
          body: req.body
        });
        results.push({ req, res });
      } catch (err: any) {
        results.push({ req, err: err.message || 'Execution failed' });
      }
      setRunResults([...results]);
    }
    setRunningCollection(false);
  };

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-6">
      {/* Title & Action */}
      <div className="flex flex-col sm:flex-row items-start sm:items-center justify-between gap-4">
        <div>
          <h2 className="text-xl font-bold text-slate-100 tracking-tight">API Collections</h2>
          <p className="text-xs text-slate-400">
            Group, organize, and re-run your saved API requests into structured workflows.
          </p>
        </div>
        <button
          onClick={() => setShowNewModal(true)}
          className="flex items-center gap-2 px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-500 text-white font-semibold text-xs shadow-md shadow-brand-600/20 transition-all"
        >
          <Plus className="w-3.5 h-3.5" />
          <span>New Collection</span>
        </button>
      </div>

      {error && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertTriangle className="w-4 h-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Main Grid: Collections Sidebar + Requests List */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left: Collections List */}
        <div className="space-y-3">
          <h3 className="text-xs font-mono font-bold text-slate-400 uppercase tracking-wider px-1">
            Collections ({collections.length})
          </h3>

          <div className="space-y-2">
            {collections.map((coll) => {
              const isSelected = selectedCollection?.id === coll.id;
              const isEditing = editingId === coll.id;

              return (
                <div
                  key={coll.id}
                  onClick={() => !isEditing && handleSelectCollection(coll)}
                  className={`p-4 rounded-xl border transition-all cursor-pointer ${
                    isSelected
                      ? 'border-brand-500/50 bg-slate-900/90 shadow-md'
                      : 'border-slate-800 bg-slate-950 hover:bg-slate-900/40'
                  }`}
                >
                  {isEditing ? (
                    <div className="space-y-2 text-xs" onClick={(e) => e.stopPropagation()}>
                      <input
                        type="text"
                        value={editName}
                        onChange={(e) => setEditName(e.target.value)}
                        className="w-full px-2 py-1 rounded bg-slate-900 border border-slate-700 text-slate-100 font-semibold"
                      />
                      <input
                        type="text"
                        value={editDesc}
                        onChange={(e) => setEditDesc(e.target.value)}
                        placeholder="Description..."
                        className="w-full px-2 py-1 rounded bg-slate-900 border border-slate-700 text-slate-300"
                      />
                      <div className="flex gap-2 justify-end pt-1">
                        <button
                          onClick={() => setEditingId(null)}
                          className="p-1 text-slate-400 hover:text-slate-200"
                        >
                          <X className="w-4 h-4" />
                        </button>
                        <button
                          onClick={() => handleUpdateCollection(coll.id)}
                          className="p-1 text-emerald-400 hover:text-emerald-300 font-bold"
                        >
                          <Check className="w-4 h-4" />
                        </button>
                      </div>
                    </div>
                  ) : (
                    <div>
                      <div className="flex items-center justify-between">
                        <div className="flex items-center gap-2">
                          <FolderOpen className={`w-4 h-4 ${isSelected ? 'text-brand-400' : 'text-slate-400'}`} />
                          <span className="font-semibold text-sm text-slate-200">{coll.name}</span>
                        </div>
                        {coll.isDemo && (
                          <span className="flex items-center gap-1 text-[10px] font-mono font-semibold px-2 py-0.5 rounded-full bg-cyan-500/10 text-cyan-400 border border-cyan-500/30">
                            <Sparkles className="w-3 h-3" />
                            <span>DEMO</span>
                          </span>
                        )}
                      </div>

                      {coll.description && (
                        <p className="text-xs text-slate-400 mt-1 line-clamp-2">{coll.description}</p>
                      )}

                      <div className="flex items-center justify-between mt-3 pt-2 border-t border-slate-800/60 text-[11px] text-slate-400 font-mono">
                        <span>{coll.requestCount} requests</span>
                        {!coll.isDemo && (
                          <div className="flex items-center gap-2" onClick={(e) => e.stopPropagation()}>
                            <button
                              onClick={() => {
                                setEditingId(coll.id);
                                setEditName(coll.name);
                                setEditDesc(coll.description || '');
                              }}
                              className="text-slate-400 hover:text-slate-200"
                              title="Edit Collection"
                            >
                              <Edit2 className="w-3 h-3" />
                            </button>
                            <button
                              onClick={() => setDeleteTarget(coll)}
                              className="text-slate-400 hover:text-rose-400"
                              title="Delete Collection"
                            >
                              <Trash2 className="w-3 h-3" />
                            </button>
                          </div>
                        )}
                      </div>
                    </div>
                  )}
                </div>
              );
            })}
          </div>
        </div>

        {/* Right: Saved Requests in Selected Collection */}
        <div className="lg:col-span-2 space-y-4">
          <div className="flex flex-wrap items-center justify-between gap-3 pb-2 border-b border-slate-800">
            <div>
              <h3 className="text-base font-bold text-slate-100">
                {selectedCollection?.name || 'Select a collection'}
              </h3>
              <p className="text-xs text-slate-400">{selectedCollection?.description}</p>
            </div>
            {selectedCollection && (
              <div className="flex items-center gap-3">
                <span className="text-xs font-mono text-brand-400 font-semibold">
                  {requests.length} saved requests
                </span>
                {requests.length > 0 && (
                  <button
                    onClick={handleRunCollection}
                    disabled={runningCollection}
                    className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-600 hover:bg-emerald-500 text-white text-xs font-semibold transition-colors disabled:opacity-50"
                  >
                    <Play className={`w-3.5 h-3.5 ${runningCollection ? 'animate-spin' : ''}`} />
                    <span>{runningCollection ? 'Running...' : 'Run Collection'}</span>
                  </button>
                )}
              </div>
            )}
          </div>

          {runResults.length > 0 && (
            <div className="p-4 rounded-xl border border-slate-800 bg-slate-900/40 space-y-2">
              <div className="text-xs font-mono font-bold text-slate-300 uppercase">
                Collection Run Results ({runResults.length}/{requests.length})
              </div>
              <div className="space-y-1.5">
                {runResults.map((entry) => (
                  <div key={entry.req.id} className="flex items-center justify-between gap-2 text-xs p-2 rounded-lg bg-slate-950 border border-slate-800">
                    <span className="text-slate-200 truncate">{entry.req.method} {entry.req.name}</span>
                    {entry.res ? (
                      <div className="flex items-center gap-2 flex-shrink-0">
                        <StatusCodeBadge code={entry.res.statusCode} size="sm" />
                        <span className="text-[11px] font-mono text-slate-400">{entry.res.durationMs}ms</span>
                      </div>
                    ) : (
                      <span className="text-rose-400 text-[11px] font-mono">{entry.err}</span>
                    )}
                  </div>
                ))}
              </div>
            </div>
          )}

          {requests.length > 0 ? (
            <div className="space-y-3">
              {requests.map((req) => (
                <div
                  key={req.id}
                  className="p-4 rounded-xl border border-slate-800 bg-slate-900/40 hover:border-slate-700 transition-all flex flex-col sm:flex-row sm:items-center justify-between gap-4"
                >
                  <div className="space-y-1 max-w-xl">
                    <div className="flex items-center gap-2.5">
                      <span className="font-mono text-xs font-bold px-2 py-0.5 rounded bg-slate-800 text-brand-300 border border-slate-700">
                        {req.method}
                      </span>
                      <h4 className="text-sm font-semibold text-slate-200">{req.name}</h4>
                    </div>
                    <p className="text-xs font-mono text-slate-400 truncate">{req.url}</p>
                    {req.description && (
                      <p className="text-xs text-slate-400 font-sans">{req.description}</p>
                    )}
                  </div>

                  <div className="flex items-center gap-2 flex-shrink-0">
                    <button
                      onClick={() => handleRunInTester(req)}
                      className="flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold shadow-sm transition-colors"
                      title="Load and execute in API Tester"
                    >
                      <Send className="w-3.5 h-3.5" />
                      <span>Run in Tester</span>
                    </button>
                    {!selectedCollection?.isDemo && (
                      <>
                        <button
                          onClick={() => openEditRequestModal(req)}
                          className="p-2 rounded-lg text-slate-400 hover:text-slate-200 hover:bg-slate-800 transition-colors"
                          title="Edit saved request"
                        >
                          <Edit2 className="w-3.5 h-3.5" />
                        </button>
                        <button
                          onClick={() => handleDeleteRequest(req.id)}
                          className="p-2 rounded-lg text-slate-500 hover:text-rose-400 hover:bg-slate-800 transition-colors"
                          title="Delete saved request"
                        >
                          <Trash2 className="w-3.5 h-3.5" />
                        </button>
                      </>
                    )}
                  </div>
                </div>
              ))}
            </div>
          ) : (
            <div className="p-12 text-center border border-dashed border-slate-800 rounded-2xl space-y-3">
              <FolderOpen className="w-10 h-10 text-slate-400 mx-auto" />
              <p className="text-sm text-slate-300 font-medium">No saved requests in this collection.</p>
              <p className="text-xs text-slate-400 max-w-md mx-auto">
                Go to the API Tester, build a request, and click the Save icon to store it here.
              </p>
              <button
                onClick={() => onNavigate('tester')}
                className="inline-flex items-center gap-2 px-4 py-2 rounded-xl bg-slate-800 hover:bg-slate-700 text-xs font-semibold text-slate-200 transition-colors"
              >
                <span>Go to API Tester</span>
                <Send className="w-3.5 h-3.5" />
              </button>
            </div>
          )}
        </div>
      </div>

      {/* New Collection Modal */}
      {showNewModal && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-md p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4">
            <h3 className="text-base font-bold text-slate-100">Create New Collection</h3>

            <div className="space-y-3 text-xs">
              <div>
                <label className="block text-slate-400 font-medium mb-1">Collection Name</label>
                <input
                  type="text"
                  value={newCollName}
                  onChange={(e) => setNewCollName(e.target.value)}
                  placeholder="e.g. Authentication & Token Suite"
                  className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>

              <div>
                <label className="block text-slate-400 font-medium mb-1">Description (Optional)</label>
                <textarea
                  value={newCollDesc}
                  onChange={(e) => setNewCollDesc(e.target.value)}
                  rows={2}
                  placeholder="Description of the APIs in this collection..."
                  className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>
            </div>

            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                onClick={() => setShowNewModal(false)}
                className="px-4 py-2 rounded-lg text-xs font-semibold text-slate-400 hover:text-slate-200 transition-colors"
              >
                Cancel
              </button>
              <button
                onClick={handleCreateCollection}
                disabled={!newCollName.trim()}
                className="px-4 py-2 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold transition-colors disabled:opacity-50"
              >
                Create Collection
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Edit Saved Request Modal */}
      {editingRequest && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-md p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4">
            <h3 className="text-base font-bold text-slate-100">Edit Saved Request</h3>
            <div className="space-y-3 text-xs">
              <div>
                <label className="block text-slate-400 font-medium mb-1">Request Name</label>
                <input
                  type="text"
                  value={editReqName}
                  onChange={(e) => setEditReqName(e.target.value)}
                  className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 focus:outline-none focus:border-brand-500"
                />
              </div>
              <div className="grid grid-cols-3 gap-2">
                <div>
                  <label className="block text-slate-400 font-medium mb-1">Method</label>
                  <select
                    value={editReqMethod}
                    onChange={(e) => setEditReqMethod(e.target.value as SavedRequest['method'])}
                    className="w-full px-2.5 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono"
                  >
                    <option value="GET">GET</option>
                    <option value="POST">POST</option>
                    <option value="PUT">PUT</option>
                    <option value="PATCH">PATCH</option>
                    <option value="DELETE">DELETE</option>
                    <option value="HEAD">HEAD</option>
                    <option value="OPTIONS">OPTIONS</option>
                  </select>
                </div>
                <div className="col-span-2">
                  <label className="block text-slate-400 font-medium mb-1">URL</label>
                  <input
                    type="text"
                    value={editReqUrl}
                    onChange={(e) => setEditReqUrl(e.target.value)}
                    className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200 font-mono"
                  />
                </div>
              </div>
              <div>
                <label className="block text-slate-400 font-medium mb-1">Description</label>
                <textarea
                  rows={2}
                  value={editReqDesc}
                  onChange={(e) => setEditReqDesc(e.target.value)}
                  className="w-full px-3 py-2 rounded-lg bg-slate-950 border border-slate-800 text-slate-200"
                />
              </div>
            </div>
            <div className="flex items-center justify-end gap-2 pt-2">
              <button
                onClick={() => setEditingRequest(null)}
                className="px-4 py-2 rounded-lg text-xs font-semibold text-slate-400 hover:text-slate-200"
              >
                Cancel
              </button>
              <button
                onClick={handleSaveEditedRequest}
                disabled={!editReqName.trim() || !editReqUrl.trim()}
                className="px-4 py-2 rounded-lg bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold disabled:opacity-50"
              >
                Save Changes
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Delete Collection Confirmation Modal */}
      {deleteTarget && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 backdrop-blur-sm p-4">
          <div className="w-full max-w-sm p-6 rounded-2xl border border-slate-800 bg-slate-900 shadow-2xl space-y-4 text-center">
            <div className="w-12 h-12 rounded-full bg-rose-500/10 text-rose-400 border border-rose-500/20 flex items-center justify-center mx-auto">
              <AlertTriangle className="w-6 h-6" />
            </div>
            <h3 className="text-base font-bold text-slate-100">Delete Collection?</h3>
            <p className="text-xs text-slate-400 leading-relaxed">
              Delete <strong>{deleteTarget.name}</strong>? Saved requests inside it will be detached.
            </p>
            <div className="flex items-center justify-center gap-3 pt-2">
              <button
                onClick={() => setDeleteTarget(null)}
                className="px-4 py-2 rounded-xl text-xs font-semibold text-slate-400 hover:text-slate-200"
              >
                Cancel
              </button>
              <button
                onClick={confirmDeleteCollection}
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
