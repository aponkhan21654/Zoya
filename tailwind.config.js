/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        cyber: {
          bg: '#07090E',
          surface: '#0F131D',
          surfaceVariant: '#181E2E',
          surfaceElevated: '#222B40',
          cyan: '#00F0FF',
          cyanGlow: 'rgba(0, 240, 255, 0.4)',
          magenta: '#FF007A',
          magentaGlow: 'rgba(255, 0, 122, 0.4)',
          violet: '#9D00FF',
          violetGlow: 'rgba(157, 0, 255, 0.3)',
          border: 'rgba(0, 240, 255, 0.2)',
          borderSubtle: 'rgba(255, 255, 255, 0.1)',
        }
      },
      fontFamily: {
        mono: ['JetBrains Mono', 'Fira Code', 'Courier New', 'monospace'],
        sans: ['Inter', 'system-ui', 'sans-serif'],
      },
      animation: {
        'pulse-slow': 'pulse 3s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        'spin-slow': 'spin 12s linear infinite',
        'spin-fast': 'spin 1.2s linear infinite',
      }
    },
  },
  plugins: [],
}
