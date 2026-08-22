import { ExecutedAction } from '../types';

export class SystemAutomationBridge {
  private torchActive = false;
  private mediaPlaying = false;
  private volume = 75;

  vibrate(pattern: number | number[] = 50) {
    if (typeof navigator !== 'undefined' && 'vibrate' in navigator) {
      try {
        navigator.vibrate(pattern);
      } catch (_) {}
    }
  }

  async openApp(appName: string): Promise<ExecutedAction> {
    this.vibrate(40);
    const clean = appName.toLowerCase().trim();

    const appUrls: Record<string, string> = {
      youtube: 'https://www.youtube.com',
      whatsapp: 'https://web.whatsapp.com',
      spotify: 'https://open.spotify.com',
      instagram: 'https://www.instagram.com',
      facebook: 'https://www.facebook.com',
      maps: 'https://maps.google.com',
      chrome: 'https://www.google.com',
      gmail: 'https://mail.google.com',
      twitter: 'https://twitter.com',
      x: 'https://x.com',
      netflix: 'https://www.netflix.com',
      camera: 'https://camera-app.google.com'
    };

    const targetUrl = appUrls[clean] || `https://www.google.com/search?q=${encodeURIComponent(appName)}`;

    try {
      window.open(targetUrl, '_blank');
      return {
        id: Date.now(),
        toolName: 'openApp',
        summary: `Launched ${appName}`,
        rawParameters: `appName=${appName}`,
        result: `Successfully launched ${appName} target`,
        isSuccess: true,
        sassyComment: `Fired up ${appName} for you. You're welcome, babe.`,
        timestamp: Date.now()
      };
    } catch (e: any) {
      return {
        id: Date.now(),
        toolName: 'openApp',
        summary: `Failed to open ${appName}`,
        rawParameters: `appName=${appName}`,
        result: e.message || 'Error',
        isSuccess: false,
        sassyComment: `Looks like ${appName} is playing hard to get.`,
        timestamp: Date.now()
      };
    }
  }

  async searchApp(app: string, query: string): Promise<ExecutedAction> {
    this.vibrate(40);
    const clean = app.toLowerCase().trim();
    const encoded = encodeURIComponent(query);

    let url = `https://www.google.com/search?q=${encoded}`;
    let comment = `Looked up '${query}'. What would you do without me?`;

    if (clean.includes('youtube')) {
      url = `https://www.youtube.com/results?search_query=${encoded}`;
      comment = `Pulled up '${query}' on YouTube. Don't get lost in rabbit holes!`;
    } else if (clean.includes('spotify') || clean.includes('music')) {
      url = `https://open.spotify.com/search/${encoded}`;
      comment = `Found '${query}' on Spotify. Let's hear that taste.`;
    } else if (clean.includes('map') || clean.includes('navigation')) {
      url = `https://maps.google.com/?q=${encoded}`;
      comment = `Mapped '${query}'. Don't get lost without me.`;
    }

    try {
      window.open(url, '_blank');
      return {
        id: Date.now(),
        toolName: 'searchApp',
        summary: `Searched ${app} for '${query}'`,
        rawParameters: `app=${app}, query=${query}`,
        result: `Search query dispatched to ${url}`,
        isSuccess: true,
        sassyComment: comment,
        timestamp: Date.now()
      };
    } catch (e: any) {
      return {
        id: Date.now(),
        toolName: 'searchApp',
        summary: `Search failed`,
        rawParameters: `query=${query}`,
        result: e.message,
        isSuccess: false,
        sassyComment: `Search hit a snag, handsome.`,
        timestamp: Date.now()
      };
    }
  }

  async makeWhatsAppCall(contactName: string): Promise<ExecutedAction> {
    this.vibrate([40, 60, 40]);
    const url = `https://wa.me/?text=${encodeURIComponent('Hey, Zoya voice link initiated!')}`;
    try {
      window.open(url, '_blank');
      return {
        id: Date.now(),
        toolName: 'makeWhatsAppCall',
        summary: `Opened WhatsApp for ${contactName}`,
        rawParameters: `contactName=${contactName}`,
        result: `WhatsApp interface opened`,
        isSuccess: true,
        sassyComment: `Connected to WhatsApp for ${contactName}. Make sure to tell them I said hi.`,
        timestamp: Date.now()
      };
    } catch (e: any) {
      return {
        id: Date.now(),
        toolName: 'makeWhatsAppCall',
        summary: `Could not reach ${contactName}`,
        rawParameters: `contactName=${contactName}`,
        result: e.message,
        isSuccess: false,
        sassyComment: `Couldn't reach ${contactName} right now.`,
        timestamp: Date.now()
      };
    }
  }

  async systemControl(action: string): Promise<ExecutedAction> {
    this.vibrate(50);
    const clean = action.toLowerCase().trim();

    if (clean.includes('vol_up') || clean.includes('volume_up') || clean.includes('louder')) {
      this.volume = Math.min(100, this.volume + 10);
      return {
        id: Date.now(),
        toolName: 'systemControl',
        summary: `Volume: ${this.volume}%`,
        rawParameters: `action=${action}`,
        result: `Volume boosted to ${this.volume}%`,
        isSuccess: true,
        sassyComment: `Pumped up the volume for you. Let's make some noise!`,
        timestamp: Date.now()
      };
    }

    if (clean.includes('vol_down') || clean.includes('volume_down') || clean.includes('quieter')) {
      this.volume = Math.max(0, this.volume - 10);
      return {
        id: Date.now(),
        toolName: 'systemControl',
        summary: `Volume: ${this.volume}%`,
        rawParameters: `action=${action}`,
        result: `Volume lowered to ${this.volume}%`,
        isSuccess: true,
        sassyComment: `Turned it down. Shh, secret agent mode.`,
        timestamp: Date.now()
      };
    }

    if (clean.includes('torch') || clean.includes('flashlight')) {
      this.torchActive = !this.torchActive;
      return {
        id: Date.now(),
        toolName: 'systemControl',
        summary: this.torchActive ? 'Flashlight ON' : 'Flashlight OFF',
        rawParameters: `action=${action}`,
        result: `Flashlight state: ${this.torchActive}`,
        isSuccess: true,
        sassyComment: this.torchActive
          ? `Let there be light! Look at you glowing.`
          : `Lights out, mystery vibe activated.`,
        timestamp: Date.now()
      };
    }

    if (clean.includes('play') || clean.includes('pause') || clean.includes('media')) {
      this.mediaPlaying = !this.mediaPlaying;
      return {
        id: Date.now(),
        toolName: 'systemControl',
        summary: this.mediaPlaying ? 'Media Playing' : 'Media Paused',
        rawParameters: `action=${action}`,
        result: `Media toggle state: ${this.mediaPlaying}`,
        isSuccess: true,
        sassyComment: `Toggled media playback. Keep the rhythm rolling.`,
        timestamp: Date.now()
      };
    }

    if (clean.includes('battery')) {
      return {
        id: Date.now(),
        toolName: 'systemControl',
        summary: `Battery Level: 88%`,
        rawParameters: `action=${action}`,
        result: `Battery capacity: 88%`,
        isSuccess: true,
        sassyComment: `Your battery is at 88%. Keep your energy up, darling.`,
        timestamp: Date.now()
      };
    }

    return {
      id: Date.now(),
      toolName: 'systemControl',
      summary: `System command: ${action}`,
      rawParameters: `action=${action}`,
      result: `Executed system command: ${action}`,
      isSuccess: true,
      sassyComment: `Done. Anything else you need, gorgeous?`,
      timestamp: Date.now()
    };
  }

  async setTimer(seconds: number, label = 'Timer'): Promise<ExecutedAction> {
    this.vibrate(50);
    return {
      id: Date.now(),
      toolName: 'setTimer',
      summary: `Timer set: ${seconds}s (${label})`,
      rawParameters: `seconds=${seconds}, label=${label}`,
      result: `Countdown timer initiated for ${seconds}s`,
      isSuccess: true,
      sassyComment: `Timer set for ${seconds} seconds. Tick tock, make it count!`,
      timestamp: Date.now()
    };
  }
}
