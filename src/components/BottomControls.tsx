import React from 'react';
import { Mic, MicOff, Sparkles, Sliders, Zap } from 'lucide-react';
import { VoiceSessionState } from '../types';

interface Props {
  sessionState: VoiceSessionState;
  onToggleVoice: () => void;
  onQuickPrompt: (prompt: string) => void;
  onOpenDeck: () => void;
  onOpenPersona: () => void;
}

export const BottomControls: React.FC<Props> = ({
  sessionState,
  onToggleVoice,
  onQuickPrompt,
  onOpenDeck,
  onOpenPersona
}) => {
  const suggestions = [
    'Open YouTube',
    'Play Synthwave',
    'Volume 80%',
    'Flashlight on',
    'Tell me a joke'
  ];

  const getButtonText = () => {
    switch (sessionState) {
      case 'LISTENING':
        return 'TAP TO STOP';
      case 'SPEAKING':
        return 'INTERRUPT';
      case 'CONNECTING':
        return 'LINKING...';
      case 'THINKING':
        return 'THINKING...';
      default:
        return 'TALK TO ZOYA';
    }
  };

  const isLive = sessionState === 'LISTENING' || sessionState === 'SPEAKING';

  return (
    <div className="w-full max-w-lg mx-auto px-4 pb-6 pt-2 space-y-3.5 z-20">
      {/* Quick Suggestion Bubbles */}
      <div className="flex items-center justify-center gap-2 overflow-x-auto py-1 no-scrollbar">
        {suggestions.slice(0, 3).map((sug) => (
          <button
            key={sug}
            onClick={() => onQuickPrompt(sug)}
            className="px-3 py-1.5 rounded-full bg-[#181E2E]/80 border border-white/5 hover:border-[#00F0FF]/40 text-[11px] font-medium text-slate-300 hover:text-white transition-all whitespace-nowrap backdrop-blur-md active:scale-95"
            data-testid={`quick_suggestion_${sug.toLowerCase().replace(/ /g, '_')}`}
          >
            {sug}
          </button>
        ))}
      </div>

      {/* Main Bottom Control Deck */}
      <div className="flex items-center justify-between gap-3">
        {/* Persona Drawer Trigger */}
        <button
          onClick={onOpenPersona}
          title="Personality Matrix"
          className="p-3.5 rounded-2xl bg-[#181E2E] border border-cyber-borderSubtle hover:border-[#FF007A]/50 text-[#FF007A] active:scale-90 transition-all shrink-0"
          data-testid="bottom_persona_button"
        >
          <Sliders size={20} />
        </button>

        {/* Central Master Voice Action Button */}
        <button
          onClick={onToggleVoice}
          className={`flex-1 py-3.5 px-6 rounded-2xl border font-mono font-black text-sm tracking-widest flex items-center justify-center gap-2.5 transition-all shadow-lg active:scale-95 ${
            sessionState === 'LISTENING'
              ? 'bg-[#00F0FF] text-black border-[#00F0FF] glow-cyan'
              : sessionState === 'SPEAKING'
              ? 'bg-[#FF007A] text-white border-[#FF007A] glow-magenta'
              : 'bg-[#222B40] text-slate-100 border-[#00F0FF]/30 hover:border-[#00F0FF] hover:glow-cyan'
          }`}
          data-testid="main_voice_action_button"
        >
          {sessionState === 'LISTENING' ? (
            <MicOff size={18} />
          ) : (
            <Mic size={18} className={isLive ? '' : 'text-[#00F0FF]'} />
          )}
          <span>{getButtonText()}</span>
        </button>

        {/* System Deck Hub Trigger */}
        <button
          onClick={onOpenDeck}
          title="System Deck"
          className="p-3.5 rounded-2xl bg-[#181E2E] border border-cyber-borderSubtle hover:border-[#00F0FF]/50 text-[#00F0FF] active:scale-90 transition-all shrink-0"
          data-testid="bottom_deck_button"
        >
          <Zap size={20} />
        </button>
      </div>
    </div>
  );
};
