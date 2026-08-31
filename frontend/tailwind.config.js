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
          // Tokens resolve from CSS variables so one [data-theme] flip re-themes the whole app (see index.css).
          night: {
            DEFAULT: 'rgb(var(--c-night) / <alpha-value>)',
            surface: 'rgb(var(--c-night-surface) / <alpha-value>)',
            elevated: 'rgb(var(--c-night-elevated) / <alpha-value>)',
          },
          edge: {
            subtle: 'var(--c-edge-subtle)',
            DEFAULT: 'var(--c-edge)',
          },
          accent: {
            DEFAULT: 'rgb(var(--c-accent) / <alpha-value>)',
            teal: 'rgb(var(--c-accent-teal) / <alpha-value>)',
          },
          success: 'rgb(var(--c-success) / <alpha-value>)',
          danger: 'rgb(var(--c-danger) / <alpha-value>)',
          warning: 'rgb(var(--c-warning) / <alpha-value>)',
          admin: 'rgb(var(--c-admin) / <alpha-value>)',
          ink: {
            DEFAULT: 'rgb(var(--c-ink) / <alpha-value>)',
            soft: 'rgb(var(--c-ink-soft) / <alpha-value>)',
            muted: 'rgb(var(--c-ink-muted) / <alpha-value>)',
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
