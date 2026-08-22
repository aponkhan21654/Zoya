import React from 'react';
import { X, Trash2, CheckCircle, AlertTriangle, History } from 'lucide-react';
import { ExecutedAction } from '../types';

interface Props {
  isOpen: boolean;
  history: ExecutedAction[];
  onClear: () => void;
  onClose: () => void;
}

export const ActionHistoryModal: React.FC<Props> = ({ isOpen, history, onClear, onClose }) => {
  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="w-full max-w-lg bg-[#0F131D] border border-cyber-border rounded-t-3xl sm:rounded-2xl p-5 max-h-[85vh] flex flex-col">
        <div className="flex items-center justify-between pb-3 border-b border-white/10">
          <div>
            <h3 className="text-base font-mono font-bold text-[#00F0FF] tracking-wider">
              NEURAL LOGS & ACTIONS
            </h3>
            <p className="text-xs text-slate-400">{history.length} events logged</p>
          </div>
          <div className="flex items-center gap-2">
            {history.length > 0 && (
              <button
                onClick={onClear}
                title="Clear Logs"
                className="p-1.5 rounded-lg text-red-400 hover:bg-red-950/40 transition-all"
              >
                <Trash2 size={16} />
              </button>
            )}
            <button onClick={onClose} className="p-1 rounded-lg text-slate-400 hover:text-white">
              <X size={18} />
            </button>
          </div>
        </div>

        <div className="mt-4 flex-1 overflow-y-auto space-y-2.5 pr-1">
          {history.length === 0 ? (
            <div className="py-16 text-center text-slate-500">
              <History size={36} className="mx-auto mb-2 opacity-50" />
              <p className="text-sm">No neural actions recorded yet.</p>
              <p className="text-xs mt-1">Talk to Zoya to see real-time tool automation.</p>
            </div>
          ) : (
            history.map((act) => (
              <div
                key={act.id}
                className="p-3.5 rounded-xl bg-[#181E2E] border border-white/5 space-y-1.5"
              >
                <div className="flex items-center justify-between">
                  <div className="flex items-center gap-1.5">
                    {act.isSuccess ? (
                      <CheckCircle size={14} className="text-emerald-400" />
                    ) : (
                      <AlertTriangle size={14} className="text-red-400" />
                    )}
                    <span className="font-mono text-xs font-bold text-[#00F0FF]">
                      {act.toolName}
                    </span>
                  </div>
                  <span className="font-mono text-[10px] text-slate-500">
                    {new Date(act.timestamp).toLocaleTimeString()}
                  </span>
                </div>

                <div className="text-xs font-semibold text-slate-200">{act.summary}</div>

                {act.sassyComment && (
                  <div className="text-xs text-[#FF007A] italic">"{act.sassyComment}"</div>
                )}

                <div className="text-[11px] font-mono text-slate-400">{act.result}</div>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
};
