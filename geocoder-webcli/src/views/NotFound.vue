<script setup lang="ts">
import { t } from '../i18n'
</script>

<template>
	<main class="mx-auto grid max-w-xl place-items-center px-4 py-24 text-center">
		<p class="text-6xl font-bold text-primary">404</p>
		<h1 class="mt-4 text-2xl font-semibold">{{ t('notFound.title') }}</h1>
		<p class="mt-2 text-sm opacity-70">{{ t('notFound.text') }}</p>
		<router-link to="/" class="btn btn-primary mt-6">{{ t('notFound.back') }}</router-link>
	</main>
</template>
