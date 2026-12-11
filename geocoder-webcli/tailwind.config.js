import { createRequire } from 'node:module'

// the package is ESM ("type": "module") and daisyUI 4 ships CommonJS
const require = createRequire(import.meta.url)

/** @type {import('tailwindcss').Config} */
export default {
	content: ['./index.html', './src/**/*.{vue,js,ts,jsx,tsx}'],
	theme: {
		extend: {},
	},
	plugins: [require('daisyui')],

	// daisyUI config (optional)
	daisyui: {
		styled: true,
		themes: [
			{
				light: {
					...require('daisyui/src/theming/themes')['light'],
					primary: '#4f46e5',
					'primary-content': '#ffffff',
					secondary: '#0ea5e9',
					accent: '#14b8a6',
					'base-100': '#ffffff',
					'base-200': '#f4f5fb',
					'base-300': '#e3e6f2',
					'--rounded-box': '1rem',
					'--rounded-btn': '0.6rem',
				},
				dark: {
					...require('daisyui/src/theming/themes')['dark'],
					primary: '#818cf8',
					'primary-content': '#0b1020',
					secondary: '#38bdf8',
					accent: '#2dd4bf',
					'base-100': '#161a2b',
					'base-200': '#0f1220',
					'base-300': '#232842',
					'--rounded-box': '1rem',
					'--rounded-btn': '0.6rem',
				},
			},
		],
		base: true,
		utils: true,
		logs: true,
		rtl: false,
		prefix: '',
		darkTheme: 'dark',
	},
}
