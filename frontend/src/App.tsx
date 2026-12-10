import React, { useState, useEffect, useCallback, Suspense, lazy } from 'react';
import { Sidebar, PageId } from './components/Sidebar';
import { Header } from './components/Header';
import { api, getMockBaseUrl, loadAuthTokens } from './services/api';
import { HealthCheck, RequestExecution, ResponseExecution, RequestHistoryItem, TestAssertion } from './types';

const THEME_STORAGE_KEY = 'api_guardian_theme';

function loadInitialTheme(): boolean {
  try {
    const saved = localStorage.getItem(THEME_STORAGE_KEY);
    if (saved === 'light') return false;
    if (saved === 'dark') return true;
  } catch {
    // ignore storage access issues
  }
  return true;
}

const LandingPage = lazy(() => import('./pages/LandingPage').then(m => ({ default: m.LandingPage })));
const DashboardPage = lazy(() => import('./pages/DashboardPage').then(m => ({ default: m.DashboardPage })));
const ApiTesterPage = lazy(() => import('./pages/ApiTesterPage').then(m => ({ default: m.ApiTesterPage })));
const CollectionsPage = lazy(() => import('./pages/CollectionsPage').then(m => ({ default: m.CollectionsPage })));
const TestBuilderPage = lazy(() => import('./pages/TestBuilderPage').then(m => ({ default: m.TestBuilderPage })));
const AiDebuggerPage = lazy(() => import('./pages/AiDebuggerPage').then(m => ({ default: m.AiDebuggerPage })));
const AnalyticsPage = lazy(() => import('./pages/AnalyticsPage').then(m => ({ default: m.AnalyticsPage })));
const LearningCenterPage = lazy(() => import('./pages/LearningCenterPage').then(m => ({ default: m.LearningCenterPage })));
const HistoryPage = lazy(() => import('./pages/HistoryPage').then(m => ({ default: m.HistoryPage })));
const SettingsPage = lazy(() => import('./pages/SettingsPage').then(m => ({ default: m.SettingsPage })));

export const App: React.FC = () => {
  const [activePage, setActivePage] = useState<PageId>('dashboard');
  const [darkMode, setDarkMode] = useState<boolean>(loadInitialTheme);
  const [mobileMenuOpen, setMobileMenuOpen] = useState<boolean>(false);
  const [health, setHealth] = useState<HealthCheck | null>(null);
  const [healthLoading, setHealthLoading] = useState<boolean>(true);
  const [healthError, setHealthError] = useState<string | null>(null);

  // Cross-page state transfers
  const [testerInitialRequest, setTesterInitialRequest] = useState<RequestExecution | undefined>();
  const [debugInitialData, setDebugInitialData] = useState<
    { request?: RequestExecution; response?: ResponseExecution } | undefined
  >();
  const [testBuilderSuggestedAssertions, setTestBuilderSuggestedAssertions] = useState<TestAssertion[] | undefined>();
  const [testBuilderInitialRequest, setTestBuilderInitialRequest] = useState<RequestExecution | undefined>();

  const refreshHealth = useCallback(async () => {
    try {
      setHealthLoading(true);
      const data = await api.getHealth();
      setHealth(data);
      setHealthError(null);
      return data;
    } catch (err: any) {
      setHealth(null);
      setHealthError(err?.message || 'Backend health check failed');
      return null;
    } finally {
      setHealthLoading(false);
    }
  }, []);

  useEffect(() => {
    refreshHealth();
  }, [refreshHealth]);

  useEffect(() => {
    try {
      localStorage.setItem(THEME_STORAGE_KEY, darkMode ? 'dark' : 'light');
    } catch {
      // ignore storage errors
    }
    if (darkMode) {
      document.documentElement.classList.add('dark');
      document.documentElement.classList.remove('light');
    } else {
      document.documentElement.classList.remove('dark');
      document.documentElement.classList.add('light');
    }
  }, [darkMode]);

  const toggleTheme = () => setDarkMode(!darkMode);
  const mockBaseUrl = getMockBaseUrl(health);
  const needsAuthToken = Boolean(health?.authRequired) && !loadAuthTokens().apiToken;

  const getPageTitle = (page: PageId): { title: string; subtitle: string } => {
    switch (page) {
      case 'landing':
        return { title: 'Welcome to API Guardian', subtitle: 'AI-Powered API Testing & Observability Platform' };
      case 'dashboard':
        return { title: 'Observability Dashboard', subtitle: 'Live execution metrics, pass rates, and regression trends' };
      case 'tester':
        return { title: 'API Request Execution Engine', subtitle: 'Send HTTP requests via Spring Boot SSRF firewall' };
      case 'collections':
        return { title: 'API Collections', subtitle: 'Group and re-run structured API test workflows' };
      case 'test-builder':
        return { title: 'Automated Test Engine', subtitle: 'Status, latency, and JSONPath assertions' };
      case 'ai-debugger':
        return { title: 'AI Debugging Assistant', subtitle: 'Diagnose failures, root causes, and suggested fixes' };
      case 'analytics':
        return { title: 'Quality Analytics', subtitle: 'Real performance distributions from MySQL database' };
      case 'learning':
        return { title: 'API Learning Center', subtitle: 'Beginner-friendly API curriculum & interview preparation' };
      case 'history':
        return { title: 'Execution Audit Log', subtitle: 'Immutable history of all executed requests' };
      case 'settings':
        return { title: 'System Settings', subtitle: 'Database health, themes, and SSRF firewall configuration' };
      default:
        return { title: 'API Guardian', subtitle: '' };
    }
  };

  const { title, subtitle } = getPageTitle(activePage);

  return (
    <div className="flex h-screen w-screen overflow-hidden bg-slate-950 text-slate-100">
      {/* Sidebar Navigation */}
      <Sidebar
        activePage={activePage}
        onSelectPage={setActivePage}
        health={health}
        mobileOpen={mobileMenuOpen}
        onCloseMobile={() => setMobileMenuOpen(false)}
      />

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 overflow-hidden">
        <Header
          title={title}
          subtitle={subtitle}
          health={health}
          healthLoading={healthLoading}
          darkMode={darkMode}
          onToggleTheme={toggleTheme}
          onOpenMobileMenu={() => setMobileMenuOpen(true)}
        />

        <main className="flex-1 overflow-y-auto bg-slate-950/40">
          {needsAuthToken && activePage !== 'settings' && (
            <div className="mx-4 sm:mx-8 mt-4 p-3 rounded-xl border border-amber-500/30 bg-amber-500/10 text-amber-200 text-xs flex flex-wrap items-center justify-between gap-2">
              <span>
                This backend requires an API Access Token for protected endpoints. Configure it in System Settings to run tests and inspect history.
              </span>
              <button
                onClick={() => setActivePage('settings')}
                className="px-3 py-1 rounded-lg bg-amber-500/20 hover:bg-amber-500/30 text-amber-200 border border-amber-500/30 font-semibold"
              >
                Enter Token
              </button>
            </div>
          )}
          <Suspense
            fallback={
              <div className="p-8 text-xs font-mono text-slate-400">
                Loading workspace module...
              </div>
            }
          >
            {activePage === 'landing' && <LandingPage onNavigate={setActivePage} />}

            {activePage === 'dashboard' && (
              <DashboardPage
                health={health}
                healthLoading={healthLoading}
                healthError={healthError}
                onRefreshHealth={refreshHealth}
                onNavigate={setActivePage}
                onSelectHistoryForDebug={(item: RequestHistoryItem) => {
                  setDebugInitialData({
                    request: { method: item.method as any, url: item.url, body: item.requestBody },
                    response: {
                      statusCode: item.statusCode,
                      statusText: item.statusText || '',
                      headers: {},
                      body: item.responseBody || '',
                      durationMs: item.responseTimeMs,
                      sizeBytes: item.responseSizeBytes,
                      isError: item.isError,
                      errorMessage: item.errorMessage
                    }
                  });
                  setActivePage('ai-debugger');
                }}
              />
            )}

            {activePage === 'tester' && (
              <ApiTesterPage
                initialRequest={testerInitialRequest}
                mockBaseUrl={mockBaseUrl}
                onNavigate={setActivePage}
                onSendToAiDebugger={(req, res) => {
                  setDebugInitialData({ request: req, response: res });
                }}
                onSendToTestBuilder={async (res, req) => {
                  try {
                    const sug = await api.generateSuggestions({
                      name: req.url.split('/').pop() || 'Generated Test',
                      url: req.url,
                      method: req.method,
                      statusCode: res.statusCode,
                      durationMs: res.durationMs,
                      responseHeaders: res.headers,
                      responseBody: res.body
                    });
                    setTestBuilderSuggestedAssertions(sug.suggestedAssertions);
                    setTestBuilderInitialRequest(req);
                    setActivePage('test-builder');
                  } catch (err: any) {
                    setTestBuilderSuggestedAssertions(undefined);
                    setTestBuilderInitialRequest(req);
                    setActivePage('test-builder');
                  }
                }}
              />
            )}

            {activePage === 'collections' && (
              <CollectionsPage
                onLoadRequestInTester={(req) => {
                  setTesterInitialRequest(req);
                }}
                onNavigate={setActivePage}
              />
            )}

            {activePage === 'test-builder' && (
              <TestBuilderPage
                initialSuggestedAssertions={testBuilderSuggestedAssertions}
                initialRequestForTest={testBuilderInitialRequest}
                mockBaseUrl={mockBaseUrl}
              />
            )}

            {activePage === 'ai-debugger' && (
              <AiDebuggerPage
                initialDebugData={debugInitialData}
                health={health}
                mockBaseUrl={mockBaseUrl}
                onNavigate={setActivePage}
                onLoadRequestInTester={(req) => {
                  setTesterInitialRequest(req);
                }}
              />
            )}

            {activePage === 'analytics' && <AnalyticsPage />}

            {activePage === 'learning' && (
              <LearningCenterPage
                onLoadRequestInTester={(req) => {
                  setTesterInitialRequest(req);
                }}
                onNavigate={setActivePage}
              />
            )}

            {activePage === 'history' && (
              <HistoryPage
                onLoadRequestInTester={(req) => {
                  setTesterInitialRequest(req);
                }}
                onNavigate={setActivePage}
              />
            )}

            {activePage === 'settings' && (
              <SettingsPage
                darkMode={darkMode}
                onToggleTheme={toggleTheme}
                health={health}
                healthLoading={healthLoading}
                healthError={healthError}
                onRefreshHealth={refreshHealth}
              />
            )}
          </Suspense>
        </main>
      </div>
    </div>
  );
};
