import React, { useState, useEffect, useRef, useCallback } from 'react';
import { VoiceSessionState, PersonaConfig, PERSONAS, ExecutedAction } from './types';
import { ReactiveAmbientOrb } from './components/ReactiveAmbientOrb';
import { CyberHudHeader } from './components/CyberHudHeader';
import { ActionBanner } from './components/ActionBanner';
import { PersonalityModal } from './components/PersonalityModal';
import { SystemDeckModal } from './components/SystemDeckModal';
import { ActionHistoryModal } from './components/ActionHistoryModal';
import { ApiKeyModal } from './components/ApiKeyModal';
import { BottomControls } from './components/BottomControls';
import { AudioRecorder } from './audio/AudioRecorder';
import { AudioPlayer } from './audio/AudioPlayer';
import { SpeechRecognitionEngine } from './audio/SpeechRecognitionEngine';
import { SassySpeechSynthesizer } from './audio/SassySpeechSynthesizer';
import { GeminiLiveService } from './services/GeminiLiveService';
import { GeminiRestService } from './services/GeminiRestService';
import { SystemAutomationBridge } from './services/SystemAutomationBridge';

export function App() {
  const [sessionState, setSessionState] = useState<VoiceSessionState>('IDLE');
  const [currentPersona, setCurrentPersona] = useState<PersonaConfig>(PERSONAS[0]);
  const [pitch, setPitch] = useState<number>(PERSONAS[0].pitch);
  const [speed, setSpeed] = useState<number>(PERSONAS[0].speed);
  const [inputAmplitude, setInputAmplitude] = useState<number>(0);
  const [outputAmplitude, setOutputAmplitude] = useState<number>(0);
  const [latestTranscript, setLatestTranscript] = useState<string>('');
  const [lastAction, setLastAction] = useState<ExecutedAction | null>(null);
  const [history, setHistory] = useState<ExecutedAction[]>([]);
  const [apiKey, setApiKey] = useState<string>(() => {
    return localStorage.getItem('ZOYA_GEMINI_API_KEY') || (import.meta as any).env?.VITE_GEMINI_API_KEY || '';
  });

  // Modal States
  const [showPersonaModal, setShowPersonaModal] = useState<boolean>(false);
  const [showDeckModal, setShowDeckModal] = useState<boolean>(false);
  const [showHistoryModal, setShowHistoryModal] = useState<boolean>(false);
  const [showApiKeyModal, setShowApiKeyModal] = useState<boolean>(false);

  // Engine refs
  const audioRecorderRef = useRef<AudioRecorder | null>(null);
  const audioPlayerRef = useRef<AudioPlayer | null>(null);
  const speechRecognizerRef = useRef<SpeechRecognitionEngine | null>(null);
  const speechSynthRef = useRef<SassySpeechSynthesizer | null>(null);
  const geminiLiveRef = useRef<GeminiLiveService | null>(null);
  const geminiRestRef = useRef<GeminiRestService>(new GeminiRestService());
  const systemBridgeRef = useRef<SystemAutomationBridge>(new SystemAutomationBridge());

  const transcriptTimeoutRef = useRef<number | null>(null);
  const conversationHistoryRef = useRef<{ role: string; text: string }[]>([]);

  const showSubtitle = useCallback((text: string) => {
    setLatestTranscript(text);
    if (transcriptTimeoutRef.current) {
      clearTimeout(transcriptTimeoutRef.current);
    }
    transcriptTimeoutRef.current = window.setTimeout(() => {
      setLatestTranscript('');
    }, 7000);
  }, []);

  const handleLogAction = useCallback((act: ExecutedAction) => {
    setLastAction(act);
    setHistory((prev) => [act, ...prev.slice(0, 49)]);
  }, []);

  const executeSystemTool = useCallback(
    async (name: string, args: Record<string, any>): Promise<ExecutedAction> => {
      let action: ExecutedAction;
      if (name === 'openApp') {
        action = await systemBridgeRef.current.openApp(args.appName || 'YouTube');
      } else if (name === 'searchApp') {
        action = await systemBridgeRef.current.searchApp(args.app || 'web', args.query || '');
      } else if (name === 'makeWhatsAppCall') {
        action = await systemBridgeRef.current.makeWhatsAppCall(args.contactName || 'WhatsApp');
      } else if (name === 'setTimer') {
        action = await systemBridgeRef.current.setTimer(args.seconds || 60, args.label || 'Timer');
      } else {
        action = await systemBridgeRef.current.systemControl(args.action || name);
      }
      handleLogAction(action);
      return action;
    },
    [handleLogAction]
  );

  const speakReply = useCallback(
    (text: string) => {
      showSubtitle(text);
      setSessionState('SPEAKING');
      speechSynthRef.current?.speak(text, pitch, speed);
    },
    [pitch, speed, showSubtitle]
  );

  const processUserSpeechPrompt = useCallback(
    async (speechText: string) => {
      showSubtitle(speechText);
      setSessionState('THINKING');
      systemBridgeRef.current.vibrate(30);

      const result = await geminiRestRef.current.sendPrompt(
        apiKey,
        currentPersona,
        speechText,
        conversationHistoryRef.current
      );

      if (result.functionCall) {
        const action = await executeSystemTool(result.functionCall.name, result.functionCall.args);
        const reply = action.sassyComment || result.text || 'Done, handsome.';
        conversationHistoryRef.current.push({ role: 'user', text: speechText });
        conversationHistoryRef.current.push({ role: 'assistant', text: reply });
        speakReply(reply);
      } else {
        conversationHistoryRef.current.push({ role: 'user', text: speechText });
        conversationHistoryRef.current.push({ role: 'assistant', text: result.text });
        speakReply(result.text);
      }
    },
    [apiKey, currentPersona, executeSystemTool, speakReply, showSubtitle]
  );

  useEffect(() => {
    audioPlayerRef.current = new AudioPlayer(
      (amp) => setOutputAmplitude(amp),
      () => {
        setSessionState((prev) => (prev === 'SPEAKING' ? 'IDLE' : prev));
      }
    );

    speechSynthRef.current = new SassySpeechSynthesizer(
      (amp) => setOutputAmplitude(amp),
      () => {
        setSessionState((prev) => (prev === 'SPEAKING' ? 'IDLE' : prev));
      }
    );

    speechRecognizerRef.current = new SpeechRecognitionEngine(
      (finalText) => {
        processUserSpeechPrompt(finalText);
      },
      (partial) => {
        setLatestTranscript(partial);
      },
      (err) => {
        console.warn('Speech Recog error:', err);
      }
    );

    geminiLiveRef.current = new GeminiLiveService(
      (audioBytes) => {
        setSessionState('SPEAKING');
        audioPlayerRef.current?.enqueuePcm16(audioBytes);
      },
      (transcript) => {
        showSubtitle(transcript);
      },
      async (toolName, args, callId) => {
        const action = await executeSystemTool(toolName, args);
        geminiLiveRef.current?.sendToolResponse(callId, toolName, action.result);
      },
      () => {
        // Interrupted
        audioPlayerRef.current?.stopAndFlush();
        setSessionState('LISTENING');
      },
      (connected) => {
        if (connected) {
          setSessionState('LISTENING');
        }
      }
    );

    audioRecorderRef.current = new AudioRecorder(
      (chunk) => {
        geminiLiveRef.current?.sendAudioChunk(chunk);
      },
      (amp) => setInputAmplitude(amp),
      () => {
        // Barge-in: if user talks while Zoya is speaking, interrupt!
        setSessionState((curr) => {
          if (curr === 'SPEAKING') {
            audioPlayerRef.current?.stopAndFlush();
            speechSynthRef.current?.stop();
            return 'LISTENING';
          }
          return curr;
        });
      }
    );

    return () => {
      audioRecorderRef.current?.stop();
      audioPlayerRef.current?.release();
      speechSynthRef.current?.stop();
      speechRecognizerRef.current?.stop();
      geminiLiveRef.current?.disconnect();
    };
  }, [processUserSpeechPrompt, executeSystemTool, showSubtitle]);

  const handleToggleVoice = async () => {
    systemBridgeRef.current.vibrate(50);

    if (sessionState === 'LISTENING' || sessionState === 'SPEAKING') {
      audioRecorderRef.current?.stop();
      audioPlayerRef.current?.stopAndFlush();
      speechSynthRef.current?.stop();
      speechRecognizerRef.current?.stop();
      geminiLiveRef.current?.disconnect();
      setSessionState('IDLE');
      setInputAmplitude(0);
      setOutputAmplitude(0);
      return;
    }

    if (apiKey) {
      setSessionState('CONNECTING');
      geminiLiveRef.current?.connect(apiKey, currentPersona);
      await audioRecorderRef.current?.start();
      setSessionState('LISTENING');
    } else {
      // Browser Speech recognizer fallback
      setSessionState('LISTENING');
      speechRecognizerRef.current?.start();
      await audioRecorderRef.current?.start();
    }
  };

  const handleTestVoice = () => {
    const lines = [
      "Hey handsome! I'm Zoya. What kind of trouble are we getting into today?",
      "System online and locked in, babe. What do you need done?",
      "I'm ready whenever you are. Try not to keep me waiting too long!"
    ];
    const picked = lines[Math.floor(Math.random() * lines.length)];
    speakReply(picked);
  };

  const handleSaveApiKey = (key: string) => {
    setApiKey(key);
    localStorage.setItem('ZOYA_GEMINI_API_KEY', key);
    systemBridgeRef.current.vibrate(40);
  };

  return (
    <div className="relative min-h-screen bg-[#07090E] text-slate-100 flex flex-col justify-between overflow-hidden cyber-grid">
      {/* Top HUD Header */}
      <CyberHudHeader
        sessionState={sessionState}
        currentPersona={currentPersona}
        onOpenPersona={() => setShowPersonaModal(true)}
        onOpenDeck={() => setShowDeckModal(true)}
        onOpenHistory={() => setShowHistoryModal(true)}
        onOpenApiKey={() => setShowApiKeyModal(true)}
      />

      {/* Subtitles & Action Notification Pill */}
      <ActionBanner lastAction={lastAction} latestTranscript={latestTranscript} />

      {/* Main Center Responsive Orb */}
      <main className="flex-1 flex flex-col items-center justify-center relative z-10 my-auto">
        <ReactiveAmbientOrb
          sessionState={sessionState}
          inputAmplitude={inputAmplitude}
          outputAmplitude={outputAmplitude}
          onClick={handleToggleVoice}
        />

        <div className="mt-4 text-center">
          <p className="font-mono text-xs tracking-widest font-black uppercase text-slate-400">
            {sessionState === 'IDLE' && 'TAP ORB TO COMMENCE'}
            {sessionState === 'CONNECTING' && 'ESTABLISHING NEURAL LINK...'}
            {sessionState === 'LISTENING' && 'ZOYA IS LISTENING...'}
            {sessionState === 'THINKING' && 'PROCESSING INTENT...'}
            {sessionState === 'SPEAKING' && 'ZOYA IS SPEAKING'}
            {sessionState === 'ERROR' && 'NEURAL LINK BLIP'}
          </p>
        </div>
      </main>

      {/* Bottom Command Deck & Quick Suggestions */}
      <BottomControls
        sessionState={sessionState}
        onToggleVoice={handleToggleVoice}
        onQuickPrompt={processUserSpeechPrompt}
        onOpenDeck={() => setShowDeckModal(true)}
        onOpenPersona={() => setShowPersonaModal(true)}
      />

      {/* Modals */}
      <PersonalityModal
        isOpen={showPersonaModal}
        currentPersona={currentPersona}
        pitch={pitch}
        speed={speed}
        onSelectPersona={(p) => {
          setCurrentPersona(p);
          setPitch(p.pitch);
          setSpeed(p.speed);
        }}
        onChangePitch={(val) => setPitch(val)}
        onChangeSpeed={(val) => setSpeed(val)}
        onTestVoice={handleTestVoice}
        onClose={() => setShowPersonaModal(false)}
      />

      <SystemDeckModal
        isOpen={showDeckModal}
        onTriggerAction={(act) => {
          if (act.startsWith('open_')) {
            const app = act.replace('open_', '');
            executeSystemTool('openApp', { appName: app });
          } else {
            executeSystemTool('systemControl', { action: act });
          }
        }}
        onClose={() => setShowDeckModal(false)}
      />

      <ActionHistoryModal
        isOpen={showHistoryModal}
        history={history}
        onClear={() => setHistory([])}
        onClose={() => setShowHistoryModal(false)}
      />

      <ApiKeyModal
        isOpen={showApiKeyModal}
        currentKey={apiKey}
        onSaveKey={handleSaveApiKey}
        onClose={() => setShowApiKeyModal(false)}
      />
    </div>
  );
}
