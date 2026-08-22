import React, { useState } from 'react';
import { X, Key, Lock, Eye, EyeOff, ShieldCheck } from 'lucide-react';

interface Props {
  isOpen: boolean;
  currentKey: string;
  onSaveKey: (key: string) => void;
  onClose: () => void;
}

export const ApiKeyModal: React.FC<Props> = ({ isOpen, currentKey, onSaveKey, onClose }) => {
  const [keyInput, setKeyInput] = useState(currentKey);
  const [showKey, setShowKey] = useState(false);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-center justify-center p-4">
      <div className="w-full max-w-md bg-[#0F131D] border border-cyber-border rounded-2xl p-5">
        <div className="flex items-center justify-between pb-3 border-b border-white/10">
          <div className="flex items-center gap-2">
            <Key size={18} className="text-[#00F0FF]" />
            <h3 className="text-base font-mono font-bold text-slate-100">GEMINI NEURAL LINK</h3>
          </div>
          <button onClick={onClose} className="p-1 rounded-lg text-slate-400 hover:text-white">
            <X size={18} />
          </button>
        </div>

        <div className="mt-4 space-y-3">
          <p className="text-xs text-slate-300">
            Configure your Gemini API Key for direct Multimodal Live WebSocket audio streaming & system tool execution.
          </p>

          <div className="relative">
            <input
              type={showKey ? 'text' : 'password'}
              value={keyInput}
              onChange={(e) => setKeyInput(e.target.value)}
              placeholder="AIzaSy..."
              className="w-full pl-3 pr-10 py-2.5 rounded-xl bg-[#181E2E] border border-cyber-border focus:border-[#00F0FF] outline-none text-slate-100 text-sm font-mono placeholder:text-slate-600"
              data-testid="api_key_input"
            />
            <button
              type="button"
              onClick={() => setShowKey(!showKey)}
              className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-white"
            >
              {showKey ? <EyeOff size={16} /> : <Eye size={16} />}
            </button>
          </div>

          <div className="p-3 rounded-xl bg-[#181E2E] border border-white/5 flex items-start gap-2.5 text-[11px] text-slate-400">
            <ShieldCheck size={16} className="text-[#00F0FF] shrink-0 mt-0.5" />
            <span>
              Keys are securely stored in your browser session and used only for direct client-side Gemini Multimodal Live API calls.
            </span>
          </div>
        </div>

        <div className="mt-5 flex gap-2">
          <button
            onClick={onClose}
            className="flex-1 py-2 rounded-xl bg-slate-800 text-slate-300 text-xs font-mono font-semibold hover:bg-slate-700 transition-all"
          >
            Cancel
          </button>
          <button
            onClick={() => {
              onSaveKey(keyInput.trim());
              onClose();
            }}
            className="flex-1 py-2 rounded-xl bg-[#00F0FF] text-black text-xs font-mono font-bold hover:bg-[#00F0FF]/90 transition-all"
            data-testid="save_api_key_button"
          >
            Save Neural Key
          </button>
        </div>
      </div>
    </div>
  );
};
