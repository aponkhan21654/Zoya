export class AudioPlayer {
  private audioContext: AudioContext | null = null;
  private analyser: AnalyserNode | null = null;
  private queue: Float32Array[] = [];
  private isPlaying = false;
  private sampleRate = 24000;
  private currentSource: AudioBufferSourceNode | null = null;
  private animationFrameId: number | null = null;

  constructor(
    private onAmplitude: (amp: number) => void,
    private onPlaybackEnd: () => void
  ) {}

  private init() {
    if (!this.audioContext || this.audioContext.state === 'closed') {
      this.audioContext = new (window.AudioContext || (window as any).webkitAudioContext)({
        sampleRate: this.sampleRate
      });
      this.analyser = this.audioContext.createAnalyser();
      this.analyser.fftSize = 256;
      this.analyser.smoothingTimeConstant = 0.8;
      this.analyser.connect(this.audioContext.destination);
    }
  }

  enqueuePcm16(rawBytes: Uint8Array) {
    this.init();
    if (this.audioContext?.state === 'suspended') {
      this.audioContext.resume();
    }

    const int16 = new Int16Array(rawBytes.buffer, rawBytes.byteOffset, rawBytes.byteLength / 2);
    const float32 = new Float32Array(int16.length);
    for (let i = 0; i < int16.length; i++) {
      float32[i] = int16[i] / 32768.0;
    }

    this.queue.push(float32);

    if (!this.isPlaying) {
      this.playNextChunk();
      this.startAmplitudeLoop();
    }
  }

  private playNextChunk() {
    if (this.queue.length === 0) {
      this.isPlaying = false;
      this.onAmplitude(0);
      this.stopAmplitudeLoop();
      this.onPlaybackEnd();
      return;
    }

    if (!this.audioContext || !this.analyser) return;

    this.isPlaying = true;
    const chunk = this.queue.shift()!;
    const buffer = this.audioContext.createBuffer(1, chunk.length, this.sampleRate);
    buffer.getChannelData(0).set(chunk);

    const source = this.audioContext.createBufferSource();
    source.buffer = buffer;
    source.connect(this.analyser);
    this.currentSource = source;

    source.onended = () => {
      this.playNextChunk();
    };

    source.start(0);
  }

  private startAmplitudeLoop() {
    this.stopAmplitudeLoop();
    const update = () => {
      if (!this.isPlaying || !this.analyser) {
        this.onAmplitude(0);
        return;
      }
      const data = new Uint8Array(this.analyser.frequencyBinCount);
      this.analyser.getByteFrequencyData(data);
      let sum = 0;
      for (let i = 0; i < data.length; i++) {
        sum += data[i];
      }
      const avg = sum / (data.length * 255);
      this.onAmplitude(Math.min(1, avg * 2.5));
      this.animationFrameId = requestAnimationFrame(update);
    };
    update();
  }

  private stopAmplitudeLoop() {
    if (this.animationFrameId !== null) {
      cancelAnimationFrame(this.animationFrameId);
      this.animationFrameId = null;
    }
  }

  /**
   * Immediate Barge-in interruption: stops current sound and purges pending queue
   */
  stopAndFlush() {
    this.queue = [];
    this.isPlaying = false;
    this.stopAmplitudeLoop();
    this.onAmplitude(0);

    if (this.currentSource) {
      try {
        this.currentSource.stop();
        this.currentSource.disconnect();
      } catch (_) {}
      this.currentSource = null;
    }
  }

  release() {
    this.stopAndFlush();
    if (this.audioContext && this.audioContext.state !== 'closed') {
      this.audioContext.close();
      this.audioContext = null;
    }
  }
}
