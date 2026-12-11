<script setup lang="ts">
import { ref } from 'vue'
import { locale, t } from '../i18n'
import { type AddressResult, searchAddress } from '../utils/geocode'

withDefaults(defineProps<{ canAdd?: boolean }>(), { canAdd: false })

const emit = defineEmits<{
	(e: 'goto', val: AddressResult): void
	(e: 'add', val: AddressResult): void
}>()

const query = ref('')
const results = ref<AddressResult[]>([])
const loading = ref(false)
const message = ref<string | null>(null)
let controller: AbortController | null = null

async function search() {
	controller?.abort()
	controller = new AbortController()
	loading.value = true
	message.value = null
	try {
		results.value = await searchAddress(query.value, locale.value, controller.signal)
		if (results.value.length === 0 && query.value.trim().length >= 3) message.value = t('address.none')
	} catch (e) {
		if ((e as Error).name !== 'AbortError') message.value = t('address.error')
	} finally {
		loading.value = false
	}
}

function pick(result: AddressResult) {
	emit('goto', result)
	results.value = []
}
</script>

<template>
	<div class="relative w-full">
		<label class="input input-bordered flex w-full items-center gap-2 bg-base-100/90 shadow-sm backdrop-blur">
			<svg viewBox="0 0 24 24" class="h-4 w-4 shrink-0 fill-current opacity-60" aria-hidden="true">
				<path
					d="M15.5 14h-.79l-.28-.27A6.47 6.47 0 0 0 16 9.5 6.5 6.5 0 1 0 9.5 16c1.61 0 3.09-.59 4.23-1.57l.27.28v.79l5 4.99L20.49 19l-4.99-5zm-6 0C7.01 14 5 11.99 5 9.5S7.01 5 9.5 5 14 7.01 14 9.5 11.99 14 9.5 14z"
				/>
			</svg>
			<input
				v-model="query"
				type="search"
				class="grow"
				:placeholder="t('address.placeholder')"
				@keydown.enter.prevent="search"
			/>
			<span v-if="loading" class="loading loading-spinner loading-xs"></span>
			<button v-else class="btn btn-primary btn-xs" @click="search">{{ t('address.search') }}</button>
		</label>

		<ul
			v-if="results.length || message"
			class="absolute z-[1000] mt-1 max-h-72 w-full overflow-auto rounded-xl border border-base-300 bg-base-100 shadow-xl"
		>
			<li v-if="message" class="p-3 text-sm opacity-70">{{ message }}</li>
			<li
				v-for="r in results"
				:key="`${r.lat},${r.lng}`"
				class="flex items-center gap-2 border-b border-base-300 p-2 last:border-0"
			>
				<button class="grow text-left text-sm leading-snug hover:text-primary" @click="pick(r)">
					{{ r.label }}
				</button>
				<button v-if="canAdd" class="btn btn-ghost btn-xs shrink-0" @click="emit('add', r)">
					{{ t('address.addPoint') }}
				</button>
			</li>
		</ul>
	</div>
</template>
