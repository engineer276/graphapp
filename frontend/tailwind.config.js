/** @type {import('tailwindcss').Config} */
module.exports = {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        primary: {
          50: '#eff6ff',
          100: '#dbeafe',
          200: '#bfdbfe',
          300: '#93c5fd',
          400: '#60a5fa',
          500: '#3b82f6',
          600: '#2563eb',
          700: '#1d4ed8',
          800: '#1e40af',
          900: '#1e3a8a',
        },
        surface: {
          DEFAULT: '#f8fafc',
          container: '#f1f5f9',
          'container-low': '#e2e8f0',
          'container-high': '#e2e8f0',
          variant: '#cbd5e1',
        },
        // Dark design system (GraphGen Studio) — shared app-wide tokens
        night: {
          DEFAULT: '#0F1220',
          surface: '#161A2C',
          elevated: '#1C2138',
        },
        edge: {
          subtle: 'rgba(255, 255, 255, 0.08)',
          DEFAULT: 'rgba(255, 255, 255, 0.12)',
        },
        accent: {
          DEFAULT: '#4F9DFF',
          teal: '#22D3EE',
        },
        success: '#34D399',
        danger: '#F87171',
        warning: '#FBBF24',
        ink: {
          DEFAULT: '#F3F4F6',
          soft: '#9CA3AF',
          muted: '#6B7280',
        },
      },
      fontFamily: {
        sans: ['Inter', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        mono: ['JetBrains Mono', 'ui-monospace', 'SFMono-Regular', 'monospace'],
      },
      borderRadius: {
        card: '16px',
        btn: '10px',
        input: '8px',
      },
      animation: {
        'pulse-slow': 'pulse 3s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        'pulse-primary': 'pulse-primary 2s ease-in-out infinite',
        'pulse-teal': 'pulse-teal 2s ease-in-out infinite',
      },
      keyframes: {
        'pulse-primary': {
          '0%, 100%': { boxShadow: '0 0 0 0 rgba(59, 130, 246, 0.4)' },
          '70%': { boxShadow: '0 0 0 10px rgba(59, 130, 246, 0)' },
        },
        'pulse-teal': {
          '0%, 100%': { boxShadow: '0 0 0 0 rgba(20, 184, 166, 0.5)' },
          '70%': { boxShadow: '0 0 0 12px rgba(20, 184, 166, 0)' },
        },
      },
    },
  },
  plugins: [],
};
