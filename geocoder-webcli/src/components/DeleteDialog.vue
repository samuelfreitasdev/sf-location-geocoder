<script setup lang="ts">
import { computed, ref, toRefs, watch } from 'vue'
import { useFetch } from '@vueuse/core'
import { t } from '../i18n'

const props = defineProps<{
	open: boolean
	message: string
	url: string
}>()

const emit = defineEmits<{
	(e: 'update:url', val: string): void
	(e: 'update:open', val: boolean): void
	(e: 'successRemove'): void
	(e: 'failRemove', val: unknown): void
}>()

const { open, message, url } = toRefs(props)

const modalRef = ref<HTMLDialogElement | null>(null)

const openedModal = computed({
	get: () => open.value,
	set: (val) => emit('update:open', val),
})

const removeUrl = computed({
	get: () => url.value,
	set: (val) => emit('update:url', val),
})

const {
	isFetching: isRemoving,
	error: removeError,
	execute: remove,
} = useFetch(removeUrl, { immediate: false }).delete()

async function removeAction() {
	await remove()
	openedModal.value = false
	emit('successRemove')
}

watch(openedModal, (opened) => {
	if (opened) {
		modalRef?.value?.showModal()
	} else {
		modalRef?.value?.close()
	}
})

watch(removeError, (error) => {
	if (error) {
		emit('failRemove', error)
	}
})
</script>

<template>
	<dialog id="delete_modal" ref="modalRef" class="modal modal-bottom sm:modal-middle" @close="openedModal = false">
		<div class="modal-box">
			<h3 class="text-lg font-bold text-warning">{{ t('problems.deleteTitle') }}</h3>
			<p class="py-4 text-sm">{{ message }}</p>
			<div class="modal-action">
				<button class="btn btn-ghost" @click="openedModal = false">{{ t('common.cancel') }}</button>
				<button :disabled="isRemoving" class="btn btn-error" @click="removeAction">
					{{ t('common.delete') }} <span v-if="isRemoving" class="loading loading-bars loading-xs"></span>
				</button>
			</div>
		</div>
		<form method="dialog" class="modal-backdrop"><button>close</button></form>
	</dialog>
</template>
