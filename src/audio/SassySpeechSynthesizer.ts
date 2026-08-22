export class SassySpeechSynthesizer {
  private synth = typeof window !== 'undefined' ? window.speechSynthesis : null;
  private voices: SpeechSynthesisVoice[] = [];
  private isSpeaking = false;
  private animFrame: number | null = null;

  constructor(
    private onAmplitude: (amp: number) => void,
    private onEnd: () => void
  ) {
    if (this.synth) {
      this.loadVoices();
      if (typeof window !== 'undefined' && window.speechSynthesis) {
        window.speechSynthesis.onvoiceschanged = () => this.loadVoices();
      }
    }
  }

  private loadVoices() {
    if (this.synth) {
      this.voices = this.synth.getVoices();
    }
  }

  speak(text: String, pitch = 1.15, rate = 1.05) {
    if (!this.synth) return;
    this.stop();

    const cleanText = text.replace(/[*_#`~]/g, '');
    const utterance = new SpeechSynthesisUtterance(cleanText);

    // Pick crisp female voice
    const femaleVoice = this.voices.find(
      (v) =>
        (v.name.toLowerCase().includes('female') ||
          v.name.toLowerCase().includes('samantha') ||
          v.name.toLowerCase().includes('google us english') ||
          v.name.toLowerCase().includes('victoria') ||
          v.name.toLowerCase().includes('karen') ||
          v.name.toLowerCase().includes('zira')) &&
        v.lang.startsWith('en')
    ) || this.voices.find((v) => v.lang.startsWith('en'));

    if (femaleVoice) {
      utterance.voice = femaleVoice;
    }

    utterance.pitch = pitch;
    utterance.rate = rate;

    utterance.onstart = () => {
      this.isSpeaking = true;
      this.startAmplitudeSimulation();
    };

    utterance.onend = () => {
      this.isSpeaking = false;
      this.stopAmplitudeSimulation();
      this.onAmplitude(0);
      this.onEnd();
    };

    utterance.onerror = () => {
      this.isSpeaking = false;
      this.stopAmplitudeSimulation();
      this.onAmplitude(0);
      this.onEnd();
    };

    this.synth.speak(utterance);
  }

  private startAmplitudeSimulation() {
    this.stopAmplitudeSimulation();
    let step = 0;
    const loop = () => {
      if (!this.isSpeaking) {
        this.onAmplitude(0);
        return;
      }
      const amp = (Math.sin(step) + 1) * 0.35 + Math.random() * 0.3;
      this.onAmplitude(Math.min(1, Math.max(0.15, amp)));
      step += 0.25;
      this.animFrame = requestAnimationFrame(loop);
    };
    loop();
  }

  private stopAmplitudeSimulation() {
    if (this.animFrame !== null) {
      cancelAnimationFrame(this.animFrame);
      this.animFrame = null;
    }
  }

  stop() {
    this.isSpeaking = false;
    this.stopAmplitudeSimulation();
    this.onAmplitude(0);
    if (this.synth) {
      this.synth.cancel();
    }
  }
}
