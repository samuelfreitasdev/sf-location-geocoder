import js from '@eslint/js'
import skipFormatting from '@vue/eslint-config-prettier/skip-formatting'
import { defineConfigWithVueTs, vueTsConfigs } from '@vue/eslint-config-typescript'
import pluginVue from 'eslint-plugin-vue'
import { globalIgnores } from 'eslint/config'

export default defineConfigWithVueTs(
	globalIgnores(['dist/**', 'public/**', 'node_modules/**', 'src/api/generated/**']),
	js.configs.recommended,
	pluginVue.configs['flat/essential'],
	vueTsConfigs.recommended,
	skipFormatting
)
