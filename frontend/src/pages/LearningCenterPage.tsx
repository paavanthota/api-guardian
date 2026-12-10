import React, { useEffect, useState } from 'react';
import {
  GraduationCap,
  Lightbulb,
  BookOpen,
  Send,
  AlertCircle,
  HelpCircle,
  ChevronRight,
  Code2,
  Sparkles
} from 'lucide-react';
import { api } from '../services/api';
import { LearningTopic, RequestExecution, HttpMethod } from '../types';
import { PageId } from '../components/Sidebar';

interface Props {
  onLoadRequestInTester: (req: RequestExecution) => void;
  onNavigate: (page: PageId) => void;
}

export const LearningCenterPage: React.FC<Props> = ({
  onLoadRequestInTester,
  onNavigate
}) => {
  const [topics, setTopics] = useState<LearningTopic[]>([]);
  const [selectedTopic, setSelectedTopic] = useState<LearningTopic | null>(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState<string | null>(null);

  useEffect(() => {
    api
      .getLearningTopics()
      .then((data) => {
        setTopics(data);
        setError(null);
        if (data.length > 0) setSelectedTopic(data[0]);
      })
      .catch((err: any) => setError(err.message || 'Failed to load learning topics'))
      .finally(() => setLoading(false));
  }, []);

  const handleTryIt = (endpoint?: string, method?: HttpMethod) => {
    if (!endpoint) return;
    onLoadRequestInTester({
      method: method || 'GET',
      url: endpoint
    });
    onNavigate('tester');
  };

  return (
    <div className="p-4 sm:p-8 max-w-7xl mx-auto space-y-8">
      {/* Page Header */}
      <div className="space-y-1">
        <div className="flex items-center gap-2">
          <GraduationCap className="w-5 h-5 text-brand-400" />
          <h2 className="text-xl font-bold text-slate-100 tracking-tight">API Learning Center & Interview Academy</h2>
        </div>
        <p className="text-xs text-slate-400">
          Plain-English explanations, real-world analogies, practical examples, interactive "Try it yourself" actions, and essential interview Q&A.
        </p>
      </div>

      {error && (
        <div className="p-4 rounded-xl border border-rose-500/30 bg-rose-500/10 text-rose-300 text-xs flex items-center gap-3">
          <AlertCircle className="w-4 h-4 flex-shrink-0" />
          <span>{error}</span>
        </div>
      )}

      {/* Main Grid: Topic Selector + Content Inspector */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: List of 12 Topics */}
        <div className="space-y-2">
          <h3 className="text-xs font-mono font-bold text-slate-400 uppercase tracking-wider px-1">
            Core Curriculum ({topics.length})
          </h3>
          <div className="space-y-1.5 max-h-[720px] overflow-y-auto pr-1">
            {topics.map((topic, idx) => {
              const isSelected = selectedTopic?.id === topic.id;
              return (
                <button
                  key={topic.id}
                  onClick={() => setSelectedTopic(topic)}
                  className={`w-full text-left p-3.5 rounded-xl border transition-all flex items-center justify-between ${
                    isSelected
                      ? 'border-brand-500/50 bg-slate-900 shadow-md text-slate-100'
                      : 'border-slate-800 bg-slate-950/60 hover:bg-slate-900/40 text-slate-400 hover:text-slate-200'
                  }`}
                >
                  <div className="flex items-center gap-3">
                    <span className="text-[11px] font-mono font-bold text-brand-400 w-5">
                      {String(idx + 1).padStart(2, '0')}
                    </span>
                    <div>
                      <div className="text-xs font-semibold text-slate-200">{topic.title}</div>
                      <div className="text-[10px] text-slate-400 font-mono mt-0.5">{topic.category}</div>
                    </div>
                  </div>
                  <ChevronRight className={`w-4 h-4 ${isSelected ? 'text-brand-400' : 'text-slate-400'}`} />
                </button>
              );
            })}
          </div>
        </div>

        {/* Right Column: Deep-Dive Card */}
        <div className="lg:col-span-2 space-y-6">
          {selectedTopic ? (
            <div className="p-8 rounded-2xl border border-slate-800 bg-slate-900/40 space-y-6">
              {/* Topic Header */}
              <div className="pb-4 border-b border-slate-800 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
                <div>
                  <span className="text-[11px] font-mono font-bold text-brand-400 uppercase tracking-wider">
                    {selectedTopic.category}
                  </span>
                  <h3 className="text-2xl font-bold text-slate-100 mt-1">{selectedTopic.title}</h3>
                </div>

                {selectedTopic.tryItEndpoint && (
                  <button
                    onClick={() => handleTryIt(selectedTopic.tryItEndpoint, selectedTopic.tryItMethod)}
                    className="flex items-center gap-2 px-4 py-2 rounded-xl bg-brand-600 hover:bg-brand-500 text-white text-xs font-semibold shadow-md shadow-brand-600/20 transition-all hover:scale-105"
                  >
                    <Send className="w-3.5 h-3.5" />
                    <span>Try it in API Tester</span>
                  </button>
                )}
              </div>

              {/* 1. Plain Explanation */}
              <div className="space-y-2">
                <h4 className="text-xs font-bold text-slate-300 uppercase tracking-wider font-mono flex items-center gap-2">
                  <BookOpen className="w-4 h-4 text-cyan-400" />
                  <span>Plain-Language Explanation</span>
                </h4>
                <p className="text-sm text-slate-300 leading-relaxed font-sans">
                  {selectedTopic.plainExplanation}
                </p>
              </div>

              {/* 2. Real-World Analogy */}
              <div className="p-4 rounded-xl border border-amber-500/30 bg-amber-500/10 space-y-2">
                <div className="flex items-center gap-2 text-xs font-bold text-amber-300">
                  <Lightbulb className="w-4 h-4 text-amber-400" />
                  <span>Real-World Analogy</span>
                </div>
                <p className="text-xs text-amber-200/90 leading-relaxed">
                  {selectedTopic.analogy}
                </p>
              </div>

              {/* 3. Practical Example Code */}
              <div className="space-y-2">
                <h4 className="text-xs font-bold text-slate-300 uppercase tracking-wider font-mono flex items-center gap-2">
                  <Code2 className="w-4 h-4 text-indigo-400" />
                  <span>Practical Example</span>
                </h4>
                <pre className="p-4 rounded-xl border border-slate-800 bg-slate-950 text-xs font-mono text-cyan-300 overflow-x-auto">
                  <code>{selectedTopic.practicalExample}</code>
                </pre>
              </div>

              {/* 4. Common Mistakes */}
              {selectedTopic.commonMistakes && selectedTopic.commonMistakes.length > 0 && (
                <div className="space-y-2">
                  <h4 className="text-xs font-bold text-slate-300 uppercase tracking-wider font-mono flex items-center gap-2">
                    <AlertCircle className="w-4 h-4 text-rose-400" />
                    <span>Common Beginner Mistakes</span>
                  </h4>
                  <ul className="space-y-1.5 text-xs text-slate-300">
                    {selectedTopic.commonMistakes.map((mistake, i) => (
                      <li key={i} className="flex items-start gap-2">
                        <span className="text-rose-400 mt-0.5">•</span>
                        <span>{mistake}</span>
                      </li>
                    ))}
                  </ul>
                </div>
              )}

              {/* 5. Interview Questions & What to Say */}
              {selectedTopic.interviewQuestions && selectedTopic.interviewQuestions.length > 0 && (
                <div className="p-5 rounded-xl border border-emerald-500/30 bg-emerald-500/5 space-y-3">
                  <h4 className="text-xs font-bold text-emerald-300 uppercase tracking-wider font-mono flex items-center gap-2">
                    <Sparkles className="w-4 h-4 text-emerald-400" />
                    <span>Interview Preparation Questions</span>
                  </h4>
                  <div className="space-y-2">
                    {selectedTopic.interviewQuestions.map((q, i) => (
                      <div key={i} className="text-xs text-slate-300 flex items-start gap-2 font-medium">
                        <span className="text-emerald-400 font-mono font-bold">Q{i + 1}:</span>
                        <span>{q}</span>
                      </div>
                    ))}
                  </div>
                </div>
              )}
            </div>
          ) : (
            <div className="p-12 text-center text-slate-400 text-xs">
              Select a topic on the left to begin learning!
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
