/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: '#7C3AED',
        secondary: '#A78BFA',
        cta: '#F43F5E',
        background: '#0F0F23',
        text: '#E2E8F0',
        card: {
          DEFAULT: 'rgba(124, 58, 237, 0.1)',
          hover: 'rgba(124, 58, 237, 0.2)'
        },
        poker: {
          red: '#EF4444',
          black: '#1F2937',
          table: '#0D4F3C',
          felt: '#166534',
          gold: '#FBBF24'
        }
      },
      fontFamily: {
        gaming: ['"Russo One"', 'sans-serif'],
        body: ['"Chakra Petch"', 'sans-serif']
      },
      animation: {
        'glow': 'glow 2s ease-in-out infinite alternate',
        'deal': 'deal 0.5s ease-out',
        'flip': 'flip 0.6s ease-in-out',
        'pulse-neon': 'pulse-neon 2s ease-in-out infinite',
      },
      keyframes: {
        glow: {
          '0%': { boxShadow: '0 0 5px #7C3AED, 0 0 10px #7C3AED' },
          '100%': { boxShadow: '0 0 20px #7C3AED, 0 0 30px #7C3AED' }
        },
        deal: {
          '0%': { transform: 'translateY(-100px) rotateY(180deg)', opacity: '0' },
          '100%': { transform: 'translateY(0) rotateY(0)', opacity: '1' }
        },
        flip: {
          '0%': { transform: 'rotateY(180deg)' },
          '100%': { transform: 'rotateY(0)' }
        },
        'pulse-neon': {
          '0%, 100%': { boxShadow: '0 0 5px #7C3AED, 0 0 10px #7C3AED' },
          '50%': { boxShadow: '0 0 20px #7C3AED, 0 0 40px #7C3AED' }
        }
      },
      backgroundImage: {
        'poker-table': 'radial-gradient(ellipse at center, #166534 0%, #0D4F3C 50%, #052e16 100%)'
      }
    }
  },
  plugins: []
}
