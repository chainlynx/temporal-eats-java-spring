/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{ts,tsx}'],
  theme: {
    extend: {
      fontFamily: {
        // Inter for body, JetBrains Mono for IDs / technical bits
        sans: ['Inter', 'system-ui', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'ui-monospace', 'monospace'],
      },
      colors: {
        // Core surfaces — deep navy leaning blue-black. Not generic AI purple.
        ink: {
          950: '#07091a',
          900: '#0c1024',
          800: '#141a33',
          700: '#1e2644',
          600: '#2a3358',
          500: '#3d4874',
          400: '#5c6a9c',
          300: '#8a95be',
          200: '#b7bfd9',
          100: '#e6eaf5',
        },
        // Warm accent for "live / in-progress" — food-delivery energy
        ember: {
          400: '#ffb25e',
          500: '#ff8a3d',
          600: '#f26a1b',
        },
        // Magenta — reserved exclusively for Nexus markers so the cross-namespace
        // call visually pops out of the pipeline
        nexus: {
          400: '#e879ff',
          500: '#c53dff',
          600: '#a020eb',
        },
        // Semantic
        success: '#3ee1a3',
        warn: '#ffd166',
        danger: '#ff5f7a',
      },
      boxShadow: {
        'glow-ember': '0 0 24px -4px rgba(255, 138, 61, 0.45)',
        'glow-nexus': '0 0 24px -4px rgba(197, 61, 255, 0.5)',
        'glow-success': '0 0 20px -4px rgba(62, 225, 163, 0.45)',
        'card': '0 1px 0 0 rgba(255,255,255,0.04) inset, 0 20px 40px -24px rgba(0,0,0,0.6)',
      },
      animation: {
        'pulse-slow': 'pulse 2.2s cubic-bezier(0.4, 0, 0.6, 1) infinite',
        'shimmer': 'shimmer 2.4s linear infinite',
        'fade-in': 'fadeIn 240ms ease-out',
        'slide-up': 'slideUp 260ms cubic-bezier(0.2, 0.7, 0.3, 1)',
      },
      keyframes: {
        shimmer: {
          '0%': { backgroundPosition: '-200% 0' },
          '100%': { backgroundPosition: '200% 0' },
        },
        fadeIn: {
          '0%': { opacity: '0' },
          '100%': { opacity: '1' },
        },
        slideUp: {
          '0%': { opacity: '0', transform: 'translateY(8px)' },
          '100%': { opacity: '1', transform: 'translateY(0)' },
        },
      },
      backgroundImage: {
        'grid-faint':
          'linear-gradient(rgba(255,255,255,0.025) 1px, transparent 1px), linear-gradient(90deg, rgba(255,255,255,0.025) 1px, transparent 1px)',
      },
      backgroundSize: {
        'grid-24': '24px 24px',
      },
    },
  },
  plugins: [],
};
