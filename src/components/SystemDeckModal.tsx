import React from 'react';
import {
  X,
  Volume2,
  VolumeX,
  Flashlight,
  Play,
  SkipForward,
  Camera,
  Battery,
  Phone,
  Music,
  Tv,
  Home
} from 'lucide-react';

interface Props {
  isOpen: boolean;
  onTriggerAction: (action: string) => void;
  onClose: () => void;
}

export const SystemDeckModal: React.FC<Props> = ({ isOpen, onTriggerAction, onClose }) => {
  if (!isOpen) return null;

  const actions = [
    { label: 'Vol Up', icon: Volume2, color: 'text-[#00F0FF]', act: 'volume_up' },
    { label: 'Vol Down', icon: Volume2, color: 'text-[#00F0FF]', act: 'volume_down' },
    { label: 'Mute', icon: VolumeX, color: 'text-[#9D00FF]', act: 'mute' },
    { label: 'Flashlight', icon: Flashlight, color: 'text-[#FF007A]', act: 'flashlight' },
    { label: 'Play / Pause', icon: Play, color: 'text-[#00F0FF]', act: 'play' },
    { label: 'Next Track', icon: SkipForward, color: 'text-[#00F0FF]', act: 'next' },
    { label: 'Camera', icon: Camera, color: 'text-[#FF007A]', act: 'camera' },
    { label: 'Battery Check', icon: Battery, color: 'text-emerald-400', act: 'battery' },
    { label: 'YouTube', icon: Tv, color: 'text-red-500', act: 'open_youtube' },
    { label: 'WhatsApp', icon: Phone, color: 'text-emerald-400', act: 'open_whatsapp' },
    { label: 'Spotify', icon: Music, color: 'text-green-400', act: 'open_spotify' },
    { label: 'Home Screen', icon: Home, color: 'text-amber-400', act: 'home' }
  ];

  return (
    <div className="fixed inset-0 bg-black/80 backdrop-blur-sm z-50 flex items-end sm:items-center justify-center p-0 sm:p-4">
      <div className="w-full max-w-lg bg-[#0F131D] border border-cyber-border rounded-t-3xl sm:rounded-2xl p-5 max-h-[85vh] overflow-y-auto">
        <div className="flex items-center justify-between pb-3 border-b border-white/10">
          <div>
            <h3 className="text-base font-mono font-bold text-[#00F0FF] tracking-wider">
              NEURAL SYSTEM DECK
            </h3>
            <p className="text-xs text-slate-400">Direct hardware & application triggers</p>
          </div>
          <button onClick={onClose} className="p-1 rounded-lg text-slate-400 hover:text-white">
            <X size={18} />
          </button>
        </div>

        {/* Telemetry quick bar */}
        <div className="grid grid-cols-2 gap-3 mt-4">
          <div className="p-3 rounded-xl bg-[#181E2E] border border-white/10 flex items-center gap-3">
            <div className="p-2 rounded-lg bg-emerald-500/10 text-emerald-400">
              <Battery size={20} />
            </div>
            <div>
              <div className="text-[10px] font-mono text-slate-400">BATTERY</div>
              <div className="text-base font-mono font-bold text-slate-100">88% (Normal)</div>
            </div>
          </div>

          <div className="p-3 rounded-xl bg-[#181E2E] border border-white/10 flex items-center gap-3">
            <div className="p-2 rounded-lg bg-[#00F0FF]/10 text-[#00F0FF]">
              <Volume2 size={20} />
            </div>
            <div>
              <div className="text-[10px] font-mono text-slate-400">AUDIO OUT</div>
              <div className="text-base font-mono font-bold text-slate-100">PCM16 • Ready</div>
            </div>
          </div>
        </div>

        {/* Grid of system shortcuts */}
        <div className="grid grid-cols-3 gap-2.5 mt-4">
          {actions.map((item) => {
            const Icon = item.icon;
            return (
              <button
                key={item.act}
                onClick={() => {
                  onTriggerAction(item.act);
                  onClose();
                }}
                className="flex flex-col items-center justify-center p-3.5 rounded-xl bg-[#181E2E] border border-white/5 hover:border-[#00F0FF]/40 active:scale-95 transition-all text-center"
              >
                <Icon size={20} className={`${item.color} mb-1.5`} />
                <span className="text-xs font-medium text-slate-200">{item.label}</span>
              </button>
            );
          })}
        </div>
      </div>
    </div>
  );
};
