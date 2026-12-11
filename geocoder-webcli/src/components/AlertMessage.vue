<script setup lang="ts">
import { ref, toRefs } from 'vue'
import { t } from '../i18n'
import { TransitionPresets, useTransition } from '@vueuse/core'

const props = withDefaults(
	defineProps<{
		message: string
		variant?: 'info' | 'success' | 'warning' | 'error'
		closable?: boolean
	}>(),
	{
		variant: 'info',
		closable: true,
	}
)

const emit = defineEmits<{
	(e: 'close'): void
}>()

const { variant } = toRefs(props)

const isOpen = ref(true)
const source = ref(1)

// fades the toast out and closes it
const opacity = useTransition(source, {
	duration: 4000,
	transition: TransitionPresets.easeInOutCubic,
	onFinished() {
		closeAlert()
	},
})

const alerts = {
	info: 'alert-info',
	success: 'alert-success',
	warning: 'alert-warning',
	error: 'alert-error',
} as const

function closeAlert() {
	isOpen.value = false
	emit('close')
}
</script>

<template>
	<div
		v-if="isOpen"
		role="alert"
		:class="`alert ${alerts[variant]} fixed bottom-4 left-1/2 z-[1200] w-[min(92vw,28rem)] -translate-x-1/2 shadow-lg`"
		:style="{ opacity }"
	>
		<span class="text-sm">{{ message }}</span>
		<button
			v-if="closable"
			class="btn btn-xs btn-circle btn-ghost"
			:aria-label="t('common.close')"
			@click="closeAlert()"
		>
			✕
		</button>
	</div>
</template>
