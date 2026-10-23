import {
  ApiResponse,
  Collection,
  HealthCheck,
  RequestExecution,
  RequestHistoryItem,
  ResponseExecution,
  SavedRequest,
  TestSuite,
  TestRunResult,
  AiAnalysis,
  AnalyticsSummary,
  LearningTopic
} from '../types';

const API_BASE = import.meta.env.VITE_API_URL || '/api/v1';

async function fetchJson<T>(url: string, options?: RequestInit): Promise<T> {
  const res = await fetch(`${API_BASE}${url}`, {
    ...options,
    headers: {
      'Content-Type': 'application/json',
      ...(options?.headers || {})
    }
  });

  const json: ApiResponse<T> = await res.json();
  if (!json.success && json.error) {
    throw new Error(json.error.message || 'API request failed');
  }
  return json.data;
}

export const api = {
  // Health
  getHealth: () => fetchJson<HealthCheck>('/health'),

  // Execution
  executeRequest: (data: RequestExecution) =>
    fetchJson<ResponseExecution>('/requests/execute', {
      method: 'POST',
      body: JSON.stringify(data)
    }),

  // Collections
  getCollections: () => fetchJson<Collection[]>('/collections'),
  getCollection: (id: number) => fetchJson<Collection>(`/collections/${id}`),
  createCollection: (data: { name: string; description?: string }) =>
    fetchJson<Collection>('/collections', {
      method: 'POST',
      body: JSON.stringify(data)
    }),
  updateCollection: (id: number, data: { name: string; description?: string }) =>
    fetchJson<Collection>(`/collections/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    }),
  deleteCollection: (id: number) =>
    fetchJson<{ deleted: boolean; id: number }>(`/collections/${id}`, {
      method: 'DELETE'
    }),

  // Saved Requests
  getCollectionRequests: (collectionId: number) =>
    fetchJson<SavedRequest[]>(`/collections/${collectionId}/requests`),
  saveRequest: (data: Partial<SavedRequest>) =>
    fetchJson<SavedRequest>('/collections/requests', {
      method: 'POST',
      body: JSON.stringify(data)
    }),
  updateSavedRequest: (id: number, data: Partial<SavedRequest>) =>
    fetchJson<SavedRequest>(`/collections/requests/${id}`, {
      method: 'PUT',
      body: JSON.stringify(data)
    }),
  deleteSavedRequest: (id: number) =>
    fetchJson<{ deleted: boolean; id: number }>(`/collections/requests/${id}`, {
      method: 'DELETE'
    }),

  // Test Suites
  getSuites: () => fetchJson<TestSuite[]>('/tests/suites'),
  getSuite: (id: number) => fetchJson<TestSuite>(`/tests/suites/${id}`),
  createSuite: (data: Partial<TestSuite>) =>
    fetchJson<TestSuite>('/tests/suites', {
      method: 'POST',
      body: JSON.stringify(data)
    }),
  deleteSuite: (id: number) =>
    fetchJson<{ deleted: boolean; id: number }>(`/tests/suites/${id}`, {
      method: 'DELETE'
    }),
  runSuite: (id: number) =>
    fetchJson<TestRunResult>(`/tests/suites/${id}/run`, {
      method: 'POST'
    }),
  getTestRuns: (page = 0, size = 20) =>
    fetchJson<{ content: TestRunResult[]; totalPages: number; totalElements: number }>(
      `/tests/runs?page=${page}&size=${size}`
    ),
  getTestRun: (id: number) => fetchJson<TestRunResult>(`/tests/runs/${id}`),
  generateSuggestions: (data: any) =>
    fetchJson<{ suggestedName: string; suggestedAssertions: any[]; rationale: string }>(
      '/tests/generate-suggestions',
      {
        method: 'POST',
        body: JSON.stringify(data)
      }
    ),

  // AI Assistant
  analyzeWithAi: (data: {
    statusCode?: number;
    errorMessage?: string;
    method?: string;
    url?: string;
    requestHeaders?: Record<string, string>;
    requestBody?: string;
    responseBody?: string;
    beginnerFriendly?: boolean;
  }) =>
    fetchJson<AiAnalysis>('/ai/analyze', {
      method: 'POST',
      body: JSON.stringify(data)
    }),
  getAiStatus: () =>
    fetchJson<{ provider: string; fallbackActive: boolean }>('/ai/status'),

  // Analytics
  getAnalyticsSummary: () => fetchJson<AnalyticsSummary>('/analytics/summary'),

  // History
  getHistory: (page = 0, size = 20, method?: string, statusCode?: number, errorOnly?: boolean) => {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (method) params.append('method', method);
    if (statusCode !== undefined) params.append('statusCode', String(statusCode));
    if (errorOnly) params.append('errorOnly', 'true');
    return fetchJson<{ content: RequestHistoryItem[]; totalPages: number; totalElements: number }>(
      `/history?${params.toString()}`
    );
  },
  getHistoryItem: (id: number) => fetchJson<RequestHistoryItem>(`/history/${id}`),
  deleteHistoryItem: (id: number) =>
    fetchJson<{ deleted: boolean; id: number }>(`/history/${id}`, {
      method: 'DELETE'
    }),
  clearHistory: () =>
    fetchJson<{ cleared: boolean; count: number }>('/history', {
      method: 'DELETE'
    }),

  // Learning Center
  getLearningTopics: () => fetchJson<LearningTopic[]>('/learning/topics'),
  getLearningTopic: (id: string) => fetchJson<LearningTopic>(`/learning/topics/${id}`)
};
