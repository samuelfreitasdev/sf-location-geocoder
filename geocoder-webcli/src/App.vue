<script lang="ts" setup>
import { useColorMode } from '@vueuse/core'
import { LOCALES, locale, setLocale, t } from './i18n'

// follows the OS preference until the user picks a theme; the choice is persisted by vueuse
const mode = useColorMode({
	attribute: 'data-theme',
	modes: { light: 'light', dark: 'dark' },
	emitAuto: true,
	initialValue: 'auto',
})

function toggleTheme() {
	mode.value = mode.value === 'dark' ? 'light' : 'dark'
}
</script>

<template>
	<div class="flex min-h-screen flex-col bg-gradient-to-b from-base-200 to-base-300/60">
		<header class="navbar sticky top-0 z-[1100] border-b border-base-300 bg-base-100/90 px-3 backdrop-blur sm:px-6">
			<div class="flex-1">
				<router-link to="/" class="flex items-center gap-2 text-lg font-semibold tracking-tight">
					<span class="grid h-8 w-8 place-items-center rounded-lg bg-primary text-primary-content">
						<svg viewBox="0 0 24 24" class="h-5 w-5 fill-current" aria-hidden="true">
							<path
								d="M12 2a7 7 0 0 0-7 7c0 5.25 7 13 7 13s7-7.75 7-13a7 7 0 0 0-7-7zm0 9.5A2.5 2.5 0 1 1 12 6.5a2.5 2.5 0 0 1 0 5z"
							/>
						</svg>
					</span>
					<span>Geocoder</span>
				</router-link>
			</div>
			<nav class="flex items-center gap-1">
				<router-link to="/" class="btn btn-ghost btn-sm">{{ t('nav.problems') }}</router-link>
				<router-link to="/evaluation" class="btn btn-ghost btn-sm">{{ t('nav.evaluation') }}</router-link>
				<router-link to="/problem/new" class="btn btn-primary btn-sm hidden sm:inline-flex">
					{{ t('nav.new') }}
				</router-link>
				<div class="join" role="group" :aria-label="t('nav.language')">
					<button
						v-for="l in LOCALES"
						:key="l.code"
						class="btn join-item btn-xs"
						:class="locale === l.code ? 'btn-primary' : 'btn-ghost'"
						:title="l.label"
						@click="setLocale(l.code)"
					>
						{{ l.flag }}
					</button>
				</div>
				<button class="btn btn-ghost btn-sm btn-circle" :aria-label="t('nav.theme')" @click="toggleTheme">
					<svg viewBox="0 0 24 24" class="h-5 w-5 fill-current" aria-hidden="true">
						<path
							d="M12 3a9 9 0 1 0 9 9c0-.46-.04-.92-.1-1.36a5.39 5.39 0 0 1-4.4 2.26 5.4 5.4 0 0 1-5.4-5.4c0-1.81.89-3.42 2.26-4.4A9.1 9.1 0 0 0 12 3z"
						/>
					</svg>
				</button>
				<a
					href="https://github.com/samuelfreitasdev/sf-location-geocoder"
					class="btn btn-ghost btn-sm btn-circle"
					aria-label="GitHub"
					target="_blank"
					rel="noopener"
				>
					<v-icon name="fa-github" scale="1.25" />
				</a>
			</nav>
		</header>

		<div class="flex-1">
			<router-view></router-view>
		</div>

		<footer class="px-4 py-4 text-center text-xs opacity-60">sf-location-geocoder</footer>
	</div>
</template>
