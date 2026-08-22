import React from 'react';
import { X, Check, Volume2, Sliders } from 'lucide-react';
import { PersonaConfig, PERSONAS } from '../types';

interface Props {
  isOpen: boolean;
  currentPersona: PersonaConfig;
  pitch: number;
  speed: number;
  onSelectPersona: (persona: PersonaConfig) => void;
  onChangePitch: (val: number) => void;
  onChangeSpeed: (val: number) => void;
  onTestVoice: () => void;
  onClose: () => void;
}

export const PersonalityModal: React.FC<Props> = ({
  isOpen,
  currentPersona,
  pitch,
  speed,
  onSelectPersona,
  onChangePitch,
  onChangeSpeed,
  onTestVoice,
  onClose
}) => {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="w-full max-w-lg bg-[#0F131D] border border-cyber-border rounded-t-3xl sm:rounded-2xl p-5 max-h-[85vh] overflow-y-auto">
        <div className="flex items-center justify-between pb-3 border-b border-white/10">
          <div>
            <h3 className="text-base font-mono font-bold text-[#00F0FF] tracking-wider">
              ZOYA PERSONALITY MATRIX
            </h3>
            <p className="text-xs text-slate-400">Tune voice attitude and conversation protocols</p>
          </div>
          <button onClick={onClose} className="p-1 rounded-lg text-slate-400 hover:text-white">
            <X size={18} />
          </button>
        </div>

        <div className="mt-4 flex items-center justify-between">
          <span className="text-xs font-mono text-slate-400 font-semibold">PERSONA STYLES</span>
          <button
            onClick={onTestVoice}
            className="flex items-center gap-1.5 px-3 py-1 rounded-lg bg-[#FF007A] hover:bg-[#FF007A]/80 text-white text-xs font-bold font-mono transition-all"
            data-testid="test_voice_button"
          >
            <Volume2 size={13} />
            Test Voice
          </button>
        </div>

        {/* Persona Options */}
        <div className="mt-3 space-y-2.5">
          {PERSONAS.map((p) => {
            const isSelected = p.id === currentPersona.id;
            return (
              <div
                key={p.id}
                onClick={() => onSelectPersona(p)}
                className={`p-3.5 rounded-xl border cursor-pointer transition-all ${
                  isSelected
                    ? 'bg-[#222B40] border-[#FF007A]'
                    : 'bg-[#181E2E] border-white/5 hover:border-white/20'
                }`}
                data-testid={`persona_option_${p.id}`}
              >
                <div className="flex items-center justify-between">
                  <div>
                    <h4
                      className={`text-sm font-bold ${
                        isSelected ? 'text-[#FF007A]' : 'text-slate-200'
                      }`}
                    >
                      {p.title}
                    </h4>
                    <p className="text-xs text-slate-400 mt-0.5">{p.subtitle}</p>
                  </div>
                  {isSelected && (
                    <span className="w-6 h-6 rounded-full bg-[#FF007A] flex items-center justify-center text-white">
                      <Check size={14} />
                    </span>
                  )}
                </div>
              </div>
            );
          })}
        </div>

        {/* Voice Modulation Sliders */}
        <div className="mt-5 p-4 rounded-xl bg-[#181E2E] border border-white/10 space-y-4">
          <div>
            <div className="flex justify-between text-xs font-mono mb-1.5">
              <span className="text-slate-300 font-bold">VOICE PITCH</span>
              <span className="text-[#00F0FF]">{pitch.toFixed(2)}x</span>
            </div>
            <input
              type="range"
              min="0.8"
              max="1.5"
              step="0.05"
              value={pitch}
              onChange={(e) => onChangePitch(parseFloat(e.target.value))}
              className="w-full accent-[#00F0FF] bg-[#222B40] h-1.5 rounded-lg appearance-none cursor-pointer"
            />
          </div>

          <div>
            <div className="flex justify-between text-xs font-mono mb-1.5">
              <span className="text-slate-300 font-bold">SPEECH RATE</span>
              <span className="text-[#FF007A]">{speed.toFixed(2)}x</span>
            </div>
            <input
              type="range"
              min="0.8"
              max="1.4"
              step="0.05"
              value={speed}
              onChange={(e) => onChangeSpeed(parseFloat(e.target.value))}
              className="w-full accent-[#FF007A] bg-[#222B40] h-1.5 rounded-lg appearance-none cursor-pointer"
            />
          </div>
        </div>

        <button
          onClick={onClose}
          className="mt-5 w-full py-2.5 rounded-xl bg-[#00F0FF] text-black font-mono font-bold text-sm tracking-wider hover:bg-[#00F0FF]/90 transition-all"
        >
          APPLY MATRIX
        </button>
      </div>
    </div>
  );
};
