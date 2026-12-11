import { fileURLToPath, URL } from 'node:url'

import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueJsx from '@vitejs/plugin-vue-jsx'
import tailwindcss from '@tailwindcss/vite'

// the API the dev server proxies to (the app runs on 8080 unless SERVER_PORT says otherwise)
const api = process.env.API_TARGET ?? 'http://localhost:8080'

// https://vitejs.dev/config/
export default defineConfig({
	server: {
		port: 3000,
		proxy: {
			'/api/': {
				target: `${api}/`,
				changeOrigin: true,
				secure: false,
			},
			'/ws/': {
				target: `${api.replace(/^http/, 'ws')}/`,
				changeOrigin: true,
				secure: false,
				ws: true,
			},
		},
	},
	plugins: [vue(), vueJsx(), tailwindcss()],
	optimizeDeps: {
		exclude: ['oh-vue-icons/icons'],
	},
	resolve: {
		alias: {
			'@': fileURLToPath(new URL('./src', import.meta.url)),
		},
	},
})
