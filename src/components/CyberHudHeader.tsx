import React from 'react';
import { Sparkles, Zap, History, Key, Activity, Wifi, Radio } from 'lucide-react';
import { VoiceSessionState, PersonaConfig } from '../types';

interface Props {
  sessionState: VoiceSessionState;
  currentPersona: PersonaConfig;
  onOpenPersona: () => void;
  onOpenDeck: () => void;
  onOpenHistory: () => void;
  onOpenApiKey: () => void;
}

export const CyberHudHeader: React.FC<Props> = ({
  sessionState,
  currentPersona,
  onOpenPersona,
  onOpenDeck,
  onOpenHistory,
  onOpenApiKey
}) => {
  const getStatusColor = () => {
    switch (sessionState) {
      case 'CONNECTING':
        return 'text-amber-400 border-amber-400/40 bg-amber-400/10';
      case 'LISTENING':
        return 'text-[#00F0FF] border-[#00F0FF]/40 bg-[#00F0FF]/10';
      case 'SPEAKING':
        return 'text-[#FF007A] border-[#FF007A]/40 bg-[#FF007A]/10';
      case 'THINKING':
        return 'text-[#9D00FF] border-[#9D00FF]/40 bg-[#9D00FF]/10';
      case 'ERROR':
        return 'text-red-400 border-red-400/40 bg-red-400/10';
      default:
        return 'text-purple-400 border-purple-400/40 bg-purple-400/10';
    }
  };

  return (
    <header className="w-full max-w-lg mx-auto px-4 pt-4 pb-2 z-20">
      <div className="flex items-center justify-between">
        {/* Brand & Persona Pill */}
        <button
          onClick={onOpenPersona}
          className="flex items-center gap-2 px-3 py-1.5 rounded-full bg-cyber-surfaceVariant/80 border border-cyber-borderSubtle hover:border-[#FF007A]/50 transition-all text-left"
          data-testid="persona_selector_pill"
        >
          <span className="w-2 h-2 rounded-full bg-[#FF007A] animate-pulse" />
          <span className="font-mono font-black text-xs tracking-widest text-slate-100">
            ZOYA
          </span>
          <span className="font-mono text-[11px] text-[#00F0FF] font-medium hidden xs:inline">
            // {currentPersona.title}
          </span>
        </button>

        {/* Quick Icon Actions */}
        <div className="flex items-center gap-1.5">
          <button
            onClick={onOpenDeck}
            title="System Automation Deck"
            className="p-2 rounded-full bg-cyber-surfaceVariant/80 border border-cyber-borderSubtle hover:border-[#00F0FF]/50 text-[#00F0FF] transition-all"
            data-testid="deck_button"
          >
            <Zap size={16} />
          </button>

          <button
            onClick={onOpenHistory}
            title="Neural Action Logs"
            className="p-2 rounded-full bg-cyber-surfaceVariant/80 border border-cyber-borderSubtle hover:border-slate-400 text-slate-300 transition-all"
            data-testid="history_button"
          >
            <History size={16} />
          </button>

          <button
            onClick={onOpenApiKey}
            title="Gemini API Key"
            className="p-2 rounded-full bg-cyber-surfaceVariant/80 border border-cyber-borderSubtle hover:border-[#9D00FF]/50 text-[#9D00FF] transition-all"
            data-testid="settings_button"
          >
            <Key size={16} />
          </button>
        </div>
      </div>

      {/* Futuristic Telemetry Sub-bar */}
      <div className="flex items-center justify-between mt-2.5 px-1">
        <div
          className={`flex items-center gap-1.5 px-2.5 py-0.5 rounded-full border text-[10px] font-mono font-bold tracking-wider ${getStatusColor()}`}
        >
          <span className="w-1.5 h-1.5 rounded-full bg-current" />
          {sessionState}
        </div>

        <div className="flex items-center gap-2 text-[10px] font-mono text-slate-500">
          <span className="flex items-center gap-1">
            <Radio size={10} className="text-[#00F0FF]" />
            PCM16 16kHz
          </span>
          <span>•</span>
          <span>24kHz RAW</span>
        </div>
      </div>
    </header>
  );
};
