export class AudioRecorder {
  private audioContext: AudioContext | null = null;
  private mediaStream: MediaStream | null = null;
  private processor: ScriptProcessorNode | null = null;
  private source: MediaStreamAudioSourceNode | null = null;
  private isRecording = false;

  constructor(
    private onAudioChunk: (pcm16Data: Uint8Array) => void,
    private onAmplitude: (amp: number) => void,
    private onVoiceDetected: () => void
  ) {}

  async start(): Promise<boolean> {
    if (this.isRecording) return true;

    try {
      this.mediaStream = await navigator.mediaDevices.getUserMedia({
        audio: {
          echoCancellation: true,
          noiseSuppression: true,
          autoGainControl: true,
          sampleRate: 16000
        }
      });

      this.audioContext = new (window.AudioContext || (window as any).webkitAudioContext)({
        sampleRate: 16000
      });

      this.source = this.audioContext.createMediaStreamSource(this.mediaStream);
      // ScriptProcessor for PCM extraction
      this.processor = this.audioContext.createScriptProcessor(2048, 1, 1);

      this.processor.onaudioprocess = (e) => {
        if (!this.isRecording) return;
        const inputData = e.inputBuffer.getChannelData(0);

        // Compute RMS amplitude
        let sum = 0;
        const pcm16 = new Int16Array(inputData.length);
        for (let i = 0; i < inputData.length; i++) {
          const s = Math.max(-1, Math.min(1, inputData[i]));
          pcm16[i] = s < 0 ? s * 0x8000 : s * 0x7fff;
          sum += s * s;
        }

        const rms = Math.sqrt(sum / inputData.length);
        const normAmp = Math.min(1, rms * 4.5);
        this.onAmplitude(normAmp);

        if (normAmp > 0.12) {
          this.onVoiceDetected();
        }

        // Convert Int16Array to byte buffer
        const uint8 = new Uint8Array(pcm16.buffer);
        this.onAudioChunk(uint8);
      };

      this.source.connect(this.processor);
      this.processor.connect(this.audioContext.destination);

      this.isRecording = true;
      return true;
    } catch (err) {
      console.error('Failed to start AudioRecorder:', err);
      this.stop();
      return false;
    }
  }

  stop() {
    this.isRecording = false;
    this.onAmplitude(0);

    if (this.processor) {
      this.processor.disconnect();
      this.processor = null;
    }
    if (this.source) {
      this.source.disconnect();
      this.source = null;
    }
    if (this.mediaStream) {
      this.mediaStream.getTracks().forEach((track) => track.stop());
      this.mediaStream = null;
    }
    if (this.audioContext && this.audioContext.state !== 'closed') {
      this.audioContext.close();
      this.audioContext = null;
    }
  }
}
