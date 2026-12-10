import {
  ApiResponse,
  Collection,
  HealthCheck,
  RequestExecution,
  RequestHistoryItem,
  ResponseExecution,
  SavedRequest,
  TestSuite,
  TestCase,
  TestRunResult,
  AiAnalysis,
  AiAnalysisHistoryItem,
  AnalyticsSummary,
  LearningTopic,
  ClientDefaultSettings
} from '../types';

const rawApiBase = (import.meta.env.VITE_API_URL || '/api/v1').trim().replace(/\/+$/, '');
export const API_BASE = rawApiBase.endsWith('/api/v1') ? rawApiBase : `${rawApiBase}/api/v1`;
export const BACKEND_ORIGIN = API_BASE.replace(/\/api\/v1$/, '');

const SETTINGS_STORAGE_KEY = 'api_guardian_client_defaults';
const AUTH_TOKEN_STORAGE_KEY = 'api_guardian_auth_tokens';

export interface AuthTokenSettings {
  apiToken: string;
  adminToken: string;
}

export function loadAuthTokens(): AuthTokenSettings {
  try {
    const raw = typeof sessionStorage !== 'undefined' ? sessionStorage.getItem(AUTH_TOKEN_STORAGE_KEY) : null;
    if (!raw) return { apiToken: '', adminToken: '' };
    const parsed = JSON.parse(raw);
    return {
      apiToken: typeof parsed.apiToken === 'string' ? parsed.apiToken : '',
      adminToken: typeof parsed.adminToken === 'string' ? parsed.adminToken : ''
    };
  } catch {
    return { apiToken: '', adminToken: '' };
  }
}

export function saveAuthTokens(tokens: AuthTokenSettings): void {
  if (typeof sessionStorage === 'undefined') return;
  sessionStorage.setItem(
    AUTH_TOKEN_STORAGE_KEY,
    JSON.stringify({
      apiToken: tokens.apiToken.trim(),
      adminToken: tokens.adminToken.trim()
    })
  );
}

export function clearAuthTokens(): void {
  if (typeof sessionStorage === 'undefined') return;
  sessionStorage.removeItem(AUTH_TOKEN_STORAGE_KEY);
}

export const DEFAULT_CLIENT_SETTINGS: ClientDefaultSettings = {
  defaultTimeoutMs: 10000,
  defaultContentType: 'application/json',
  defaultAccept: 'application/json'
};

export function loadClientSettings(): ClientDefaultSettings {
  try {
    const raw = localStorage.getItem(SETTINGS_STORAGE_KEY);
    if (!raw) return DEFAULT_CLIENT_SETTINGS;
    const parsed = JSON.parse(raw);
    return {
      defaultTimeoutMs:
        typeof parsed.defaultTimeoutMs === 'number' && parsed.defaultTimeoutMs >= 500
          ? parsed.defaultTimeoutMs
          : DEFAULT_CLIENT_SETTINGS.defaultTimeoutMs,
      defaultContentType:
        typeof parsed.defaultContentType === 'string' && parsed.defaultContentType.trim()
          ? parsed.defaultContentType.trim()
          : DEFAULT_CLIENT_SETTINGS.defaultContentType,
      defaultAccept:
        typeof parsed.defaultAccept === 'string' && parsed.defaultAccept.trim()
          ? parsed.defaultAccept.trim()
          : DEFAULT_CLIENT_SETTINGS.defaultAccept
    };
  } catch {
    return DEFAULT_CLIENT_SETTINGS;
  }
}

export function saveClientSettings(settings: ClientDefaultSettings): void {
  localStorage.setItem(SETTINGS_STORAGE_KEY, JSON.stringify(settings));
}

export function getMockBaseUrl(health?: HealthCheck | null): string {
  if (health?.mockBaseUrl) {
    return health.mockBaseUrl.replace(/\/+$/, '');
  }
  if (BACKEND_ORIGIN) {
    return `${BACKEND_ORIGIN}/api/v1/mock`;
  }
  if (typeof window !== 'undefined' && (window.location.hostname === 'localhost' || window.location.hostname === '127.0.0.1')) {
    return 'http://localhost:8081/api/v1/mock';
  }
  return '';
}

export async function fetchJson<T>(
  url: string,
  options?: RequestInit & { timeoutMs?: number }
): Promise<T> {
  const endpoint = `${API_BASE}${url}`;
  const controller = new AbortController();
  const timeoutMs = options?.timeoutMs ?? 15000;
  const timer = setTimeout(() => controller.abort(), timeoutMs);
  const { apiToken, adminToken } = loadAuthTokens();
  const authHeaders: Record<string, string> = {};
  if (apiToken) {
    authHeaders['X-API-Guardian-Token'] = apiToken;
  }
  if (adminToken) {
    authHeaders['X-Admin-Token'] = adminToken;
  }

  let res: Response;
  try {
    res = await fetch(endpoint, {
      ...options,
      signal: options?.signal ?? controller.signal,
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders,
        ...(options?.headers || {})
      }
    });
  } catch (err: any) {
    clearTimeout(timer);
    if (err?.name === 'AbortError') {
      throw new Error(`Request timed out after ${timeoutMs}ms while contacting backend (${endpoint}).`);
    }
    throw new Error(`Unable to reach backend API at ${endpoint}. Ensure the Spring Boot server is running and CORS/VITE_API_URL are configured.`);
  } finally {
    clearTimeout(timer);
  }

  const contentType = (res.headers.get('content-type') || '').toLowerCase();
  const rawText = await res.text();

  if (!contentType.includes('application/json')) {
    const snippet = rawText.replace(/\s+/g, ' ').trim().slice(0, 120);
    throw new Error(
      `Backend API unavailable or returned non-JSON response (HTTP ${res.status} from ${endpoint}).` +
        (snippet ? ` Response: "${snippet}"` : '')
    );
  }

  let json: ApiResponse<T>;
  try {
    json = JSON.parse(rawText);
  } catch {
    throw new Error(`Received invalid JSON from backend (HTTP ${res.status} at ${endpoint}).`);
  }

  if (!res.ok || !json.success) {
    throw new Error(json?.error?.message || `API request failed with HTTP ${res.status}`);
  }

  return json.data;
}

export const api = {
  // Health
  getHealth: () => fetchJson<HealthCheck>('/health', { timeoutMs: 15000 }),

  // Execution
  executeRequest: (data: RequestExecution) =>
    fetchJson<ResponseExecution>('/requests/execute', {
      method: 'POST',
      body: JSON.stringify(data),
      timeoutMs: Math.max(15000, (data.timeoutMs ?? 10000) + 5000)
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

  // Test Suites & Cases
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
  addTestCase: (suiteId: number, data: Partial<TestCase>) =>
    fetchJson<TestCase>(`/tests/suites/${suiteId}/cases`, {
      method: 'POST',
      body: JSON.stringify(data)
    }),
  deleteTestCase: (id: number) =>
    fetchJson<{ deleted: boolean; id: number }>(`/tests/cases/${id}`, {
      method: 'DELETE'
    }),
  runSuite: (id: number) =>
    fetchJson<TestRunResult>(`/tests/suites/${id}/run`, {
      method: 'POST',
      timeoutMs: 45000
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
      body: JSON.stringify(data),
      timeoutMs: 25000
    }),
  getAiStatus: () =>
    fetchJson<{ provider: string; fallbackActive: boolean }>('/ai/status'),
  getAiHistory: () => fetchJson<AiAnalysisHistoryItem[]>('/ai/history'),

  // Analytics
  getAnalyticsSummary: (range: '24h' | '7d' | '30d' | 'all' = 'all') =>
    fetchJson<AnalyticsSummary>(`/analytics/summary?range=${encodeURIComponent(range)}`),

  // History
  getHistory: (page = 0, size = 20, method?: string, statusCode?: number, errorOnly?: boolean) => {
    const params = new URLSearchParams({ page: String(page), size: String(size) });
    if (method) params.append('method', method);
    if (statusCode !== undefined && !Number.isNaN(statusCode)) params.append('statusCode', String(statusCode));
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
    fetchJson<{ cleared: boolean; count: number }>('/history?confirm=true', {
      method: 'DELETE',
      headers: { 'X-Confirm-Purge': 'true' }
    }),

  // Learning Center
  getLearningTopics: () => fetchJson<LearningTopic[]>('/learning/topics'),
  getLearningTopic: (id: string) => fetchJson<LearningTopic>(`/learning/topics/${id}`)
};
