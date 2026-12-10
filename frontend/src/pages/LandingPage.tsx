import React from 'react';
import {
  ShieldCheck,
  Send,
  Bot,
  BarChart3,
  CheckCircle2,
  Lock,
  ArrowRight,
  Database,
  Server,
  Layers,
  Sparkles,
  Zap
} from 'lucide-react';
import { PageId } from '../components/Sidebar';

interface Props {
  onNavigate: (page: PageId) => void;
}

export const LandingPage: React.FC<Props> = ({ onNavigate }) => {
  return (
    <div className="p-4 sm:p-8 max-w-6xl mx-auto space-y-12 pb-16">
      {/* Hero Section */}
      <div className="text-center space-y-6 pt-4">
        <div className="inline-flex items-center gap-2 px-3 py-1 rounded-full border border-brand-500/30 bg-brand-500/10 text-brand-300 text-xs font-semibold">
          <Sparkles className="w-3.5 h-3.5" />
          <span>Production-Ready API Testing & AI Observability Platform</span>
        </div>

        <h1 className="text-4xl sm:text-5xl font-extrabold text-slate-100 tracking-tight leading-tight max-w-4xl mx-auto">
          Test APIs with confidence.
          <br />
          <span className="bg-gradient-to-r from-brand-400 via-indigo-300 to-cyan-400 bg-clip-text text-transparent">
            Debug failures instantly with AI.
          </span>
        </h1>

        <p className="text-base sm:text-lg text-slate-400 max-w-2xl mx-auto leading-relaxed">
          API Guardian combines an enterprise Spring Boot 3 backend, strict SSRF firewall protection,
          automated regression suites, and provider-agnostic AI diagnostics to make API testing fast, reliable, and accessible.
        </p>

        <div className="flex flex-wrap items-center justify-center gap-4 pt-2">
          <button
            onClick={() => onNavigate('tester')}
            className="flex items-center gap-2 px-6 py-3 rounded-xl bg-brand-600 hover:bg-brand-500 text-white font-semibold shadow-lg shadow-brand-600/25 transition-all hover:scale-[1.02]"
          >
            <span>Launch API Tester</span>
            <Send className="w-4 h-4" />
          </button>
          <button
            onClick={() => onNavigate('dashboard')}
            className="flex items-center gap-2 px-6 py-3 rounded-xl bg-slate-900 hover:bg-slate-800 text-slate-200 border border-slate-800 font-semibold transition-all hover:scale-[1.02]"
          >
            <span>Open Dashboard</span>
            <ArrowRight className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Feature Highlights Grid */}
      <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 hover:border-brand-500/40 transition-all group">
          <div className="w-12 h-12 rounded-xl bg-brand-500/10 border border-brand-500/20 flex items-center justify-center text-brand-400 mb-4 group-hover:scale-110 transition-transform">
            <Send className="w-6 h-6" />
          </div>
          <h3 className="text-lg font-bold text-slate-100 mb-2">Interactive API Execution</h3>
          <p className="text-sm text-slate-400 leading-relaxed">
            Execute GET, POST, PUT, PATCH, and DELETE requests with custom query parameters, headers, and request bodies. Inspect headers, payload size, and exact latency.
          </p>
        </div>

        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 hover:border-cyan-500/40 transition-all group">
          <div className="w-12 h-12 rounded-xl bg-cyan-500/10 border border-cyan-500/20 flex items-center justify-center text-cyan-400 mb-4 group-hover:scale-110 transition-transform">
            <Bot className="w-6 h-6" />
          </div>
          <h3 className="text-lg font-bold text-slate-100 mb-2">AI Debugging & Fallback</h3>
          <p className="text-sm text-slate-400 leading-relaxed">
            Diagnose 4xx and 5xx errors with beginner-friendly explanations, root-cause hypotheses, and corrected requests. Uses real LLMs or deterministic fallback with transparent indicators.
          </p>
        </div>

        <div className="p-6 rounded-2xl border border-slate-800 bg-slate-900/40 hover:border-emerald-500/40 transition-all group">
          <div className="w-12 h-12 rounded-xl bg-emerald-500/10 border border-emerald-500/20 flex items-center justify-center text-emerald-400 mb-4 group-hover:scale-110 transition-transform">
            <Lock className="w-6 h-6" />
          </div>
          <h3 className="text-lg font-bold text-slate-100 mb-2">Enterprise SSRF Shield</h3>
          <p className="text-sm text-slate-400 leading-relaxed">
            Server-side DNS resolution checks prevent DNS rebinding, block loopback (127.0.0.1), private RFC 1918 subnets, and cloud metadata endpoints (169.254.169.254).
          </p>
        </div>
      </div>

      {/* Architecture Overview Diagram */}
      <div className="p-8 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-6">
        <div className="flex items-center gap-2">
          <Layers className="w-5 h-5 text-brand-400" />
          <h2 className="text-xl font-bold text-slate-100">End-to-End System Architecture</h2>
        </div>
        <p className="text-sm text-slate-400">
          API Guardian separates concerns into a clean multi-tier architecture. The React frontend never touches external targets directly; all requests flow through the hardened Java Spring Boot proxy engine.
        </p>

        {/* Visual Flow diagram */}
        <div className="grid grid-cols-1 md:grid-cols-4 gap-4 pt-2">
          <div className="p-4 rounded-xl border border-slate-800 bg-slate-950 flex flex-col items-center text-center space-y-2">
            <div className="w-10 h-10 rounded-lg bg-sky-500/10 text-sky-400 flex items-center justify-center font-bold">1</div>
            <span className="font-semibold text-slate-200 text-sm">React 18 + Vite SPA</span>
            <p className="text-xs text-slate-400">TypeScript UI with Tailwind CSS, Lucide icons, and Recharts</p>
          </div>

          <div className="p-4 rounded-xl border border-brand-500/40 bg-slate-950 flex flex-col items-center text-center space-y-2">
            <div className="w-10 h-10 rounded-lg bg-brand-500/10 text-brand-400 flex items-center justify-center font-bold">2</div>
            <span className="font-semibold text-slate-200 text-sm">Spring Boot 3 Proxy</span>
            <p className="text-xs text-slate-400">SSRF firewall, URL validation, and HTTP dispatch via Java HttpClient</p>
          </div>

          <div className="p-4 rounded-xl border border-slate-800 bg-slate-950 flex flex-col items-center text-center space-y-2">
            <div className="w-10 h-10 rounded-lg bg-cyan-500/10 text-cyan-400 flex items-center justify-center font-bold">3</div>
            <span className="font-semibold text-slate-200 text-sm">MySQL 9 & Flyway</span>
            <p className="text-xs text-slate-400">Relational storage for collections, history, suites, and audit logs</p>
          </div>

          <div className="p-4 rounded-xl border border-slate-800 bg-slate-950 flex flex-col items-center text-center space-y-2">
            <div className="w-10 h-10 rounded-lg bg-emerald-500/10 text-emerald-400 flex items-center justify-center font-bold">4</div>
            <span className="font-semibold text-slate-200 text-sm">AI Diagnostic Engine</span>
            <p className="text-xs text-slate-400">Sanitizes secrets, diagnoses root causes, and suggests test assertions</p>
          </div>
        </div>
      </div>

      {/* Guided Workflow Section */}
      <div className="p-8 rounded-2xl border border-slate-800 bg-slate-900/30 space-y-6">
        <h2 className="text-xl font-bold text-slate-100 flex items-center gap-2">
          <Zap className="w-5 h-5 text-amber-400" />
          <span>Recommended Demonstration Workflow</span>
        </h2>
        <div className="space-y-4">
          <div className="flex items-start gap-4 p-4 rounded-xl bg-slate-950/60 border border-slate-800/80">
            <span className="w-7 h-7 rounded-full bg-brand-600/20 text-brand-400 font-mono text-xs flex items-center justify-center flex-shrink-0 font-bold">01</span>
            <div>
              <h4 className="text-sm font-semibold text-slate-200">Explore Collections</h4>
              <p className="text-xs text-slate-400 mt-0.5">Open <strong>Collections</strong> to see the pre-seeded Mock User Management suite with 6 ready-to-test endpoints.</p>
            </div>
          </div>

          <div className="flex items-start gap-4 p-4 rounded-xl bg-slate-950/60 border border-slate-800/80">
            <span className="w-7 h-7 rounded-full bg-brand-600/20 text-brand-400 font-mono text-xs flex items-center justify-center flex-shrink-0 font-bold">02</span>
            <div>
              <h4 className="text-sm font-semibold text-slate-200">Execute API Requests</h4>
              <p className="text-xs text-slate-400 mt-0.5">Send a request in the <strong>API Tester</strong>, inspect real-time response headers, timing, and copy formatted JSON.</p>
            </div>
          </div>

          <div className="flex items-start gap-4 p-4 rounded-xl bg-slate-950/60 border border-slate-800/80">
            <span className="w-7 h-7 rounded-full bg-brand-600/20 text-brand-400 font-mono text-xs flex items-center justify-center flex-shrink-0 font-bold">03</span>
            <div>
              <h4 className="text-sm font-semibold text-slate-200">AI Debugging & Test Generation</h4>
              <p className="text-xs text-slate-400 mt-0.5">Trigger <strong>AI Debugging</strong> on a 400 or 500 error to receive root-cause explanations and 1-click suggested fixes.</p>
            </div>
          </div>

          <div className="flex items-start gap-4 p-4 rounded-xl bg-slate-950/60 border border-slate-800/80">
            <span className="w-7 h-7 rounded-full bg-brand-600/20 text-brand-400 font-mono text-xs flex items-center justify-center flex-shrink-0 font-bold">04</span>
            <div>
              <h4 className="text-sm font-semibold text-slate-200">Inspect Real Analytics</h4>
              <p className="text-xs text-slate-400 mt-0.5">Visit <strong>Analytics</strong> to see real execution timelines, pass/fail trends, and status distributions computed from MySQL.</p>
            </div>
          </div>
        </div>
      </div>
    </div>
  );
};
