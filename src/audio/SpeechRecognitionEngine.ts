export class SpeechRecognitionEngine {
  private recognition: any = null;
  private isListening = false;

  constructor(
    private onResult: (text: string) => void,
    private onPartial: (text: string) => void,
    private onError: (err: any) => void
  ) {
    const SpeechRecognition = (window as any).SpeechRecognition || (window as any).webkitSpeechRecognition;
    if (SpeechRecognition) {
      this.recognition = new SpeechRecognition();
      this.recognition.continuous = true;
      this.recognition.interimResults = true;
      this.recognition.lang = 'en-US';

      this.recognition.onresult = (event: any) => {
        let interim = '';
        let final = '';

        for (let i = event.resultIndex; i < event.results.length; i++) {
          const transcript = event.results[i][0].transcript;
          if (event.results[i].isFinal) {
            final += transcript;
          } else {
            interim += transcript;
          }
        }

        if (final) {
          this.onResult(final.trim());
        } else if (interim) {
          this.onPartial(interim.trim());
        }
      };

      this.recognition.onerror = (event: any) => {
        this.onError(event.error);
      };
    }
  }

  start() {
    if (!this.recognition || this.isListening) return;
    try {
      this.recognition.start();
      this.isListening = true;
    } catch (_) {}
  }

  stop() {
    if (!this.recognition) return;
    try {
      this.recognition.stop();
    } catch (_) {}
    this.isListening = false;
  }
}
