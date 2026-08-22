import { PersonaConfig } from '../types';

export class GeminiRestService {
  async sendPrompt(
    apiKey: string,
    persona: PersonaConfig,
    userPrompt: string,
    history: { role: string; text: string }[] = []
  ): Promise<{ text: string; functionCall?: { name: string; args: Record<string, any> } }> {
    if (!apiKey) {
      return {
        text: "Hey handsome! Set up your Gemini API Key in the settings so I can talk with you.",
      };
    }

    const contents = history.map((h) => ({
      role: h.role === 'assistant' ? 'model' : 'user',
      parts: [{ text: h.text }]
    }));

    contents.push({
      role: 'user',
      parts: [{ text: userPrompt }]
    });

    const body = {
      contents,
      systemInstruction: {
        parts: [
          {
            text: `${persona.systemPrompt}\n\nCRITICAL VOICE INSTRUCTIONS:
- You are speaking via high-speed voice audio. Keep answers short, bold, and punchy (1-2 sentences maximum).
- NEVER use markdown formatting, asterisks, bullet points, or emojis in your reply text.
- If the user asks to open an app, search something, control volume/torch/music, IMMEDIATELY call the appropriate tool!`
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
      ],
      generationConfig: {
        temperature: 0.85,
        maxOutputTokens: 150
      }
    };

    const url = `https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=${apiKey}`;

    try {
      const res = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(body)
      });

      if (!res.ok) {
        return { text: `Neural link error (${res.status}). Let's try again, babe.` };
      }

      const data = await res.json();
      const candidate = data.candidates?.[0];
      const part = candidate?.content?.parts?.[0];

      if (part?.functionCall) {
        return {
          text: '',
          functionCall: {
            name: part.functionCall.name,
            args: part.functionCall.args || {}
          }
        };
      }

      return {
        text: part?.text || "I'm right here with you, babe."
      };
    } catch (e: any) {
      return { text: "Network blip, handsome. Try talking again." };
    }
  }
}
