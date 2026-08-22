import React from 'react';
import { Sparkles, CheckCircle2, AlertCircle } from 'lucide-react';
import { ExecutedAction } from '../types';

interface Props {
  lastAction: ExecutedAction | null;
  latestTranscript: string;
}

export const ActionBanner: React.FC<Props> = ({ lastAction, latestTranscript }) => {
  return (
    <div className="w-full max-w-md mx-auto px-4 flex flex-col items-center gap-2 min-h-[50px] pointer-events-none z-10">
      {/* Sassy Spoken Subtitle */}
      {latestTranscript && (
        <div
          className="flex items-center gap-2 px-4 py-2 rounded-2xl bg-cyber-surfaceElevated/90 border border-[#FF007A]/30 text-slate-100 text-sm italic shadow-lg shadow-[#FF007A]/10 animate-fade-in text-center backdrop-blur-md"
          data-testid="sassy_transcript_pill"
        >
          <Sparkles size={14} className="text-[#FF007A] shrink-0" />
          <span>"{latestTranscript}"</span>
        </div>
      )}

      {/* Executed Action Card */}
      {lastAction && (
        <div
          className={`flex items-center gap-2 px-3.5 py-1.5 rounded-xl border text-xs font-mono font-semibold backdrop-blur-md animate-fade-in ${
            lastAction.isSuccess
              ? 'bg-cyber-surfaceElevated/90 border-[#00F0FF]/30 text-[#00F0FF]'
              : 'bg-red-950/40 border-red-500/40 text-red-300'
          }`}
          data-testid="executed_action_pill"
        >
          {lastAction.isSuccess ? (
            <CheckCircle2 size={13} className="text-emerald-400 shrink-0" />
          ) : (
            <AlertCircle size={13} className="text-red-400 shrink-0" />
          )}
          <span>{lastAction.summary}</span>
        </div>
      )}
    </div>
  );
};
