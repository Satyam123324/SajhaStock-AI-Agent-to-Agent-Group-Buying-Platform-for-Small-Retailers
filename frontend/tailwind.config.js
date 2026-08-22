/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      colors: {
        brand: {
          50: '#eef7f0',
          100: '#d6ecdb',
          200: '#aedcb9',
          300: '#7cc48f',
          400: '#4ea968',
          500: '#2f8f4e',
          600: '#22733d',
          700: '#1c5c32',
          800: '#184a2a',
          900: '#123a21',
        },
        accent: {
          400: '#f6a94a',
          500: '#ef8f22',
          600: '#d9781a',
        },
      },
      fontFamily: {
        sans: ['Inter', 'system-ui', 'Segoe UI', 'Roboto', 'sans-serif'],
      },
      boxShadow: {
        card: '0 1px 3px rgba(16,24,40,0.06), 0 1px 2px rgba(16,24,40,0.10)',
        soft: '0 8px 24px rgba(16,24,40,0.08)',
      },
    },
  },
  plugins: [],
}
