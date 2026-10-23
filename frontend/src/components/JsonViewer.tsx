import React, { useState } from 'react';
import { Check, Copy } from 'lucide-react';

interface Props {
  jsonString: string;
  maxHeight?: string;
}

export const JsonViewer: React.FC<Props> = ({ jsonString, maxHeight = '450px' }) => {
  const [copied, setCopied] = useState(false);

  let formatted = jsonString;
  let isValid = false;

  try {
    if (jsonString && (jsonString.startsWith('{') || jsonString.startsWith('['))) {
      const parsed = JSON.parse(jsonString);
      formatted = JSON.stringify(parsed, null, 2);
      isValid = true;
    }
  } catch (e) {
    isValid = false;
  }

  const handleCopy = () => {
    navigator.clipboard.writeText(formatted);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  };

  return (
    <div className="relative group rounded-lg overflow-hidden border border-slate-800 bg-slate-950/70 dark:bg-slate-950/80">
      <div className="flex items-center justify-between px-3 py-1.5 border-b border-slate-800/80 bg-slate-900/40 text-xs text-slate-400">
        <span className="font-mono">{isValid ? 'JSON (Formatted)' : 'Raw Output'}</span>
        <button
          onClick={handleCopy}
          className="flex items-center gap-1.5 px-2 py-0.5 rounded bg-slate-800 hover:bg-slate-700 text-slate-200 transition-colors"
          title="Copy payload to clipboard"
        >
          {copied ? (
            <>
              <Check className="w-3.5 h-3.5 text-emerald-400" />
              <span className="text-emerald-400">Copied</span>
            </>
          ) : (
            <>
              <Copy className="w-3.5 h-3.5" />
              <span>Copy</span>
            </>
          )}
        </button>
      </div>
      <pre
        className="p-4 text-xs font-mono text-slate-300 overflow-auto selection:bg-brand-500/40"
        style={{ maxHeight }}
      >
        <code>{formatted || '<Empty Response>'}</code>
      </pre>
    </div>
  );
};
