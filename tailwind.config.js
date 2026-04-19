/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{vue,js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      colors: {
        primary: {
          DEFAULT: '#005ea1',
          container: '#2178c3',
        },
        secondary: '#585e6c',
        tertiary: '#b51822',
        surface: {
          DEFAULT: '#f7f9fc',
          container: {
            DEFAULT: '#eceef1',
            low: '#f2f4f7',
            high: '#e6e8eb',
          },
        },
        outline: {
          variant: '#c0c7d3',
        },
      },
      fontFamily: {
        sans: ['Inter', 'PingFang SC', 'ui-sans-serif', 'system-ui', 'sans-serif'],
        headline: ['Manrope', 'PingFang SC', 'sans-serif'],
      },
    },
  },
  plugins: [],
}
