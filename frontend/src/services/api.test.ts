import { describe, it, expect, vi, beforeEach, afterEach } from 'vitest';
import {
  fetchJson,
  loadClientSettings,
  saveClientSettings,
  DEFAULT_CLIENT_SETTINGS,
  loadAuthTokens,
  saveAuthTokens,
  clearAuthTokens,
  api
} from './api';

describe('API Client Safe JSON Parsing & Settings Persistence', () => {
  const originalFetch = globalThis.fetch;

  beforeEach(() => {
    const store: Record<string, string> = {};
    const sessionStore: Record<string, string> = {};
    vi.stubGlobal('localStorage', {
      getItem: (k: string) => (k in store ? store[k] : null),
      setItem: (k: string, v: string) => {
        store[k] = String(v);
      },
      removeItem: (k: string) => {
        delete store[k];
      }
    });
    vi.stubGlobal('sessionStorage', {
      getItem: (k: string) => (k in sessionStore ? sessionStore[k] : null),
      setItem: (k: string, v: string) => {
        sessionStore[k] = String(v);
      },
      removeItem: (k: string) => {
        delete sessionStore[k];
      }
    });
  });

  afterEach(() => {
    globalThis.fetch = originalFetch;
    vi.unstubAllGlobals();
  });

  it('throws descriptive error on non-JSON 404 text/plain response instead of SyntaxError', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue(
      new Response('The page could not be found\n\nNOT_FOUND\n', {
        status: 404,
        headers: { 'Content-Type': 'text/plain; charset=utf-8' }
      })
    );

    await expect(fetchJson('/health')).rejects.toThrow(
      /non-JSON response \(HTTP 404/i
    );
  });

  it('unwraps valid ApiResponse JSON envelope', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ success: true, data: { status: 'UP' }, error: null }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' }
      })
    );

    const data = await fetchJson<{ status: string }>('/health');
    expect(data.status).toBe('UP');
  });

  it('surfaces backend error message when success is false', async () => {
    globalThis.fetch = vi.fn().mockResolvedValue(
      new Response(
        JSON.stringify({
          success: false,
          data: null,
          error: { code: 'DUPLICATE_COLLECTION', message: 'Collection already exists' }
        }),
        {
          status: 409,
          headers: { 'Content-Type': 'application/json' }
        }
      )
    );

    await expect(fetchJson('/collections')).rejects.toThrow('Collection already exists');
  });

  it('persists and loads client default settings via localStorage', () => {
    expect(loadClientSettings()).toEqual(DEFAULT_CLIENT_SETTINGS);

    saveClientSettings({
      defaultTimeoutMs: 5000,
      defaultContentType: 'application/vnd.api+json',
      defaultAccept: 'application/json'
    });

    expect(loadClientSettings()).toEqual({
      defaultTimeoutMs: 5000,
      defaultContentType: 'application/vnd.api+json',
      defaultAccept: 'application/json'
    });
  });

  it('attaches stored auth tokens and confirmation header on clearHistory', async () => {
    saveAuthTokens({ apiToken: 'tok-123', adminToken: 'adm-456' });
    expect(loadAuthTokens()).toEqual({ apiToken: 'tok-123', adminToken: 'adm-456' });

    const fetchMock = vi.fn().mockResolvedValue(
      new Response(JSON.stringify({ success: true, data: { cleared: true, count: 2 } }), {
        status: 200,
        headers: { 'Content-Type': 'application/json' }
      })
    );
    globalThis.fetch = fetchMock;

    await api.clearHistory();
    expect(fetchMock).toHaveBeenCalledTimes(1);
    const [calledUrl, calledInit] = fetchMock.mock.calls[0];
    expect(calledUrl).toContain('/history?confirm=true');
    expect((calledInit.headers as Record<string, string>)['X-API-Guardian-Token']).toBe('tok-123');
    expect((calledInit.headers as Record<string, string>)['X-Admin-Token']).toBe('adm-456');
    expect((calledInit.headers as Record<string, string>)['X-Confirm-Purge']).toBe('true');

    clearAuthTokens();
    expect(loadAuthTokens()).toEqual({ apiToken: '', adminToken: '' });
  });
});
