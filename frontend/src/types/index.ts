export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'PATCH' | 'DELETE' | 'HEAD' | 'OPTIONS';

export interface RequestExecution {
  method: HttpMethod;
  url: string;
  headers?: Record<string, string>;
  queryParams?: Record<string, string>;
  body?: string;
  timeoutMs?: number;
}

export interface ResponseExecution {
  statusCode: number;
  statusText: string;
  headers: Record<string, string>;
  body: string;
  durationMs: number;
  sizeBytes: number;
  isError: boolean;
  errorMessage?: string;
  historyId?: number;
}

export interface ApiResponse<T> {
  success: boolean;
  data: T;
  error?: {
    code: string;
    message: string;
    details?: string;
  };
  timestamp: string;
}

export interface Collection {
  id: number;
  name: string;
  description: string;
  isDemo: boolean;
  createdAt: string;
  updatedAt: string;
  requestCount: number;
}

export interface SavedRequest {
  id: number;
  collectionId?: number;
  name: string;
  method: HttpMethod;
  url: string;
  headers?: Record<string, string>;
  queryParams?: Record<string, string>;
  body?: string;
  description?: string;
  createdAt: string;
}

export interface TestAssertion {
  id?: number;
  type: string;
  targetProperty?: string;
  operator: string;
  expectedValue: string;
}

export interface TestCase {
  id?: number;
  testSuiteId?: number;
  name: string;
  method: HttpMethod;
  url: string;
  headers?: Record<string, string>;
  queryParams?: Record<string, string>;
  body?: string;
  executionOrder?: number;
  assertions?: TestAssertion[];
}

export interface TestSuite {
  id: number;
  collectionId?: number;
  name: string;
  description?: string;
  createdAt: string;
  updatedAt: string;
  casesCount: number;
  testCases?: TestCase[];
}

export interface TestAssertionResult {
  id?: number;
  testCaseId?: number;
  testCaseName: string;
  assertionType: string;
  targetProperty?: string;
  operator: string;
  expectedValue: string;
  actualValue: string;
  passed: boolean;
  message: string;
}

export interface TestRunResult {
  id: number;
  testSuiteId?: number;
  suiteName: string;
  totalTests: number;
  passedTests: number;
  failedTests: number;
  totalAssertions: number;
  passedAssertions: number;
  failedAssertions: number;
  totalDurationMs: number;
  status: 'PASSED' | 'FAILED' | 'ERROR' | 'RUNNING';
  createdAt: string;
  assertionResults?: TestAssertionResult[];
}

export interface AiAnalysis {
  providerUsed: string;
  fallbackActive: boolean;
  summary: string;
  likelyCauses: string[];
  suggestedFixes: string[];
  beginnerExplanation: string;
  correctedRequest?: RequestExecution;
  suggestedAssertions?: TestAssertion[];
  confidenceScore?: number;
  confidenceDisclaimer?: string;
}

export interface AiAnalysisHistoryItem {
  id: number;
  statusCode?: number;
  errorMessage?: string;
  requestUrl?: string;
  providerUsed: string;
  summary: string;
  likelyCauses: string[];
  suggestedFixes: string[];
  beginnerExplanation?: string;
  correctedRequest?: RequestExecution;
  suggestedAssertions?: TestAssertion[];
  confidenceScore?: number;
  createdAt: string;
}

export interface AnalyticsSummary {
  range?: string;
  totalRequests: number;
  passRate: number;
  failedCount: number;
  avgResponseTimeMs: number;
  medianResponseTimeMs: number;
  totalTestRuns?: number;
  totalAssertionsEvaluated?: number;
  totalAssertionsPassed?: number;
  assertionPassRate?: number;
  statusDistribution: Record<string, number>;
  methodDistribution: Record<string, number>;
  slowestEndpoints: Array<{
    url: string;
    method: string;
    avgTimeMs: number;
    count: number;
  }>;
  timeline: Array<{
    date: string;
    total: number;
    passed: number;
    failed: number;
    avgTimeMs: number;
  }>;
}

export interface LearningTopic {
  id: string;
  title: string;
  category: string;
  plainExplanation: string;
  analogy: string;
  practicalExample: string;
  tryItEndpoint?: string;
  tryItMethod?: HttpMethod;
  commonMistakes: string[];
  interviewQuestions: string[];
}

export interface HealthCheck {
  status: string;
  backend?: string;
  database: string;
  databaseProduct?: string;
  aiProvider: string;
  aiFallbackActive: boolean;
  aiConfigured?: boolean;
  aiStatus?: string;
  loopbackTestingAllowed: boolean;
  authRequired?: boolean;
  adminAuthRequired?: boolean;
  rateLimitEnabled?: boolean;
  flywayVersion?: string;
  allowedPorts?: number[];
  mockBaseUrl?: string;
  version: string;
  timestamp: string;
}

export interface ClientDefaultSettings {
  defaultTimeoutMs: number;
  defaultContentType: string;
  defaultAccept: string;
}

export interface RequestHistoryItem {
  id: number;
  method: string;
  url: string;
  requestHeadersJson?: string;
  requestBody?: string;
  statusCode: number;
  statusText?: string;
  responseHeadersJson?: string;
  responseBody?: string;
  responseTimeMs: number;
  responseSizeBytes: number;
  isError: boolean;
  errorMessage?: string;
  createdAt: string;
}
