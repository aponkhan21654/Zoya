import { PersonaConfig } from '../types';

export class GeminiLiveService {
  private ws: WebSocket | null = null;
  private isConnected = false;

  constructor(
    private onAudioChunk: (rawBytes: Uint8Array) => void,
    private onTranscript: (text: string) => void,
    private onToolCall: (name: string, args: Record<string, any>, callId: string) => void,
    private onInterrupted: () => void,
    private onConnectionChange: (connected: boolean) => void
  ) {}

  connect(apiKey: string, persona: PersonaConfig) {
    if (!apiKey) {
      this.onConnectionChange(false);
      return;
    }

    this.disconnect();

    const url = `wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1alpha.GenerativeService.BidiGenerateContent?key=${apiKey}`;

    try {
      this.ws = new WebSocket(url);

      this.ws.onopen = () => {
        this.isConnected = true;
        this.onConnectionChange(true);
        this.sendSetup(persona);
      };

      this.ws.onmessage = (event) => {
        this.handleMessage(event.data);
      };

      this.ws.onclose = () => {
        this.isConnected = false;
        this.onConnectionChange(false);
      };

      this.ws.onerror = (err) => {
        console.error('Gemini Live WS Error:', err);
        this.isConnected = false;
        this.onConnectionChange(false);
      };
    } catch (err) {
      console.error('Failed to create WebSocket:', err);
      this.onConnectionChange(false);
    }
  }

  private sendSetup(persona: PersonaConfig) {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) return;

    const setupMsg = {
      setup: {
        model: 'models/gemini-2.0-flash-exp',
        generationConfig: {
          responseModalities: ['AUDIO'],
          speechConfig: {
            voiceConfig: {
              prebuiltVoiceConfig: {
                voiceName: 'Aoede'
              }
            }
          }
        },
        systemInstruction: {
          parts: [
            {
              text: `${persona.systemPrompt}\n\nCRITICAL VOICE INSTRUCTIONS:
- You are speaking directly via live voice. Keep responses short, sassy, and punchy (1-2 sentences).
- When the user asks to open an app, search something, make a call, control volume/torch/music, IMMEDIATELY call the appropriate tool!`
            }
          ]
        },
        tools: [
          {
            functionDeclarations: [
              {
                name: 'openApp',
                description: 'Launches an app or service on the user device (e.g. YouTube, WhatsApp, Spotify, Instagram, Chrome, Maps).',
                parameters: {
                  type: 'OBJECT',
                  properties: {
                    appName: { type: 'STRING', description: 'Name of the app to launch' }
                  },
                  required: ['appName']
                }
              },
              {
                name: 'searchApp',
                description: 'Searches inside a specific app (YouTube, Spotify, Maps) or web for a query.',
                parameters: {
                  type: 'OBJECT',
                  properties: {
                    app: { type: 'STRING', description: 'App to search in, like youtube, spotify, maps' },
                    query: { type: 'STRING', description: 'Search terms' }
                  },
                  required: ['app', 'query']
                }
              },
              {
                name: 'makeWhatsAppCall',
                description: 'Initiates a WhatsApp communication or call with a contact.',
                parameters: {
                  type: 'OBJECT',
                  properties: {
                    contactName: { type: 'STRING', description: 'Contact name' }
                  },
                  required: ['contactName']
                }
              },
              {
                name: 'systemControl',
                description: 'Controls device settings: volume_up, volume_down, mute, flashlight, play, pause, next, battery.',
                parameters: {
                  type: 'OBJECT',
                  properties: {
                    action: { type: 'STRING', description: 'Action keyword' }
                  },
                  required: ['action']
                }
              },
              {
                name: 'setTimer',
                description: 'Sets a countdown timer.',
                parameters: {
                  type: 'OBJECT',
                  properties: {
                    seconds: { type: 'INTEGER', description: 'Duration in seconds' },
                    label: { type: 'STRING', description: 'Label for timer' }
                  },
                  required: ['seconds']
                }
              }
            ]
          }
        ]
      }
    };

    this.ws.send(JSON.stringify(setupMsg));
  }

  sendAudioChunk(pcm16: Uint8Array) {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) return;

    let binary = '';
    const bytes = new Uint8Array(pcm16.buffer, pcm16.byteOffset, pcm16.byteLength);
    const len = bytes.byteLength;
    for (let i = 0; i < len; i++) {
      binary += String.fromCharCode(bytes[i]);
    }
    const base64Audio = btoa(binary);

    const msg = {
      realtimeInput: {
        mediaChunks: [
          {
            mimeType: 'audio/pcm;rate=16000',
            data: base64Audio
          }
        ]
      }
    };

    this.ws.send(JSON.stringify(msg));
  }

  sendToolResponse(callId: string, name: string, outputResult: string) {
    if (!this.ws || this.ws.readyState !== WebSocket.OPEN) return;

    const respMsg = {
      toolResponse: {
        functionResponses: [
          {
            id: callId,
            name: name,
            response: {
              output: {
                result: outputResult
              }
            }
          }
        ]
      }
    };

    this.ws.send(JSON.stringify(respMsg));
  }

  private handleMessage(dataStr: string) {
    try {
      const data = JSON.parse(dataStr);

      if (data.serverContent) {
        if (data.serverContent.interrupted) {
          this.onInterrupted();
          return;
        }

        if (data.serverContent.modelTurn?.parts) {
          for (const part of data.serverContent.modelTurn.parts) {
            if (part.inlineData?.data) {
              const binary = atob(part.inlineData.data);
              const bytes = new Uint8Array(binary.length);
              for (let i = 0; i < binary.length; i++) {
                bytes[i] = binary.charCodeAt(i);
              }
              this.onAudioChunk(bytes);
            }
            if (part.text) {
              this.onTranscript(part.text);
            }
          }
        }
      }

      if (data.toolCall?.functionCalls) {
        for (const fn of data.toolCall.functionCalls) {
          const callId = fn.id || `call_${Date.now()}`;
          this.onToolCall(fn.name, fn.args || {}, callId);
        }
      }
    } catch (e) {
      console.error('Error parsing live WS message:', e);
    }
  }

  disconnect() {
    this.isConnected = false;
    if (this.ws) {
      this.ws.close();
      this.ws = null;
    }
  }
}
