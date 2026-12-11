<script setup lang="ts">
import { AlertMessage } from '../components'
import { t } from '../i18n'

defineProps<{
	isFetching: boolean | null
	error: unknown | null
}>()
</script>

<template>
	<main class="mx-auto w-full max-w-[1600px] px-3 py-4 sm:px-6 sm:py-6">
		<div v-if="isFetching" class="grid place-items-center py-24">
			<span class="loading loading-ring loading-lg text-primary"></span>
		</div>
		<alert-message v-else-if="error" :message="t('common.loadError')" variant="error" />
		<slot v-else></slot>
	</main>
</template>
