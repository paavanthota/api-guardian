import React, { useState, useEffect } from 'react';
import { Sidebar, PageId } from './components/Sidebar';
import { Header } from './components/Header';
import { LandingPage } from './pages/LandingPage';
import { DashboardPage } from './pages/DashboardPage';
import { ApiTesterPage } from './pages/ApiTesterPage';
import { CollectionsPage } from './pages/CollectionsPage';
import { TestBuilderPage } from './pages/TestBuilderPage';
import { AiDebuggerPage } from './pages/AiDebuggerPage';
import { AnalyticsPage } from './pages/AnalyticsPage';
import { LearningCenterPage } from './pages/LearningCenterPage';
import { HistoryPage } from './pages/HistoryPage';
import { SettingsPage } from './pages/SettingsPage';
import { api } from './services/api';
import { HealthCheck, RequestExecution, ResponseExecution, RequestHistoryItem, TestAssertion } from './types';

export const App: React.FC = () => {
  const [activePage, setActivePage] = useState<PageId>('dashboard');
  const [darkMode, setDarkMode] = useState<boolean>(true);
  const [health, setHealth] = useState<HealthCheck | null>(null);

  // Cross-page state transfers
  const [testerInitialRequest, setTesterInitialRequest] = useState<RequestExecution | undefined>();
  const [debugInitialData, setDebugInitialData] = useState<
    { request?: RequestExecution; response?: ResponseExecution } | undefined
  >();
  const [testBuilderSuggestedAssertions, setTestBuilderSuggestedAssertions] = useState<TestAssertion[] | undefined>();
  const [testBuilderInitialRequest, setTestBuilderInitialRequest] = useState<any>();

  useEffect(() => {
    // Initial health check
    api.getHealth().then(setHealth).catch(console.error);

    // Apply dark mode class to html element
    if (darkMode) {
      document.documentElement.classList.add('dark');
      document.documentElement.classList.remove('light');
    } else {
      document.documentElement.classList.remove('dark');
      document.documentElement.classList.add('light');
    }
  }, [darkMode]);

  const toggleTheme = () => setDarkMode(!darkMode);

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
        aiFallbackActive={health?.aiFallbackActive}
      />

      {/* Main Content Area */}
      <div className="flex-1 flex flex-col min-w-0 overflow-hidden">
        <Header
          title={title}
          subtitle={subtitle}
          health={health}
          darkMode={darkMode}
          onToggleTheme={toggleTheme}
        />

        <main className="flex-1 overflow-y-auto bg-slate-950/40">
          {activePage === 'landing' && <LandingPage onNavigate={setActivePage} />}

          {activePage === 'dashboard' && (
            <DashboardPage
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
              onNavigate={setActivePage}
              onSendToAiDebugger={(req, res) => {
                setDebugInitialData({ request: req, response: res });
              }}
              onSendToTestBuilder={(res, req) => {
                // Auto generate test suggestions
                api.generateSuggestions({
                  name: req.url.split('/').pop() || 'Generated Test',
                  url: req.url,
                  method: req.method,
                  statusCode: res.statusCode,
                  durationMs: res.durationMs,
                  responseHeaders: res.headers,
                  responseBody: res.body
                }).then(sug => {
                  setTestBuilderSuggestedAssertions(sug.suggestedAssertions);
                  setTestBuilderInitialRequest(req);
                });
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
            />
          )}

          {activePage === 'ai-debugger' && (
            <AiDebuggerPage
              initialDebugData={debugInitialData}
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
            <SettingsPage darkMode={darkMode} onToggleTheme={toggleTheme} />
          )}
        </main>
      </div>
    </div>
  );
};
