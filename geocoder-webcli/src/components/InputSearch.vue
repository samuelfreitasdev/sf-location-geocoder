<script setup lang="ts">
import { ref, toRefs, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../i18n'

const props = defineProps<{
	query: string
}>()

const { query } = toRefs(props)
const content = ref<string>(query.value)

const router = useRouter()
const route = useRoute()

watch(query, (q) => (content.value = q))

function clear() {
	content.value = ''
	search('')
}

function search(q: string) {
	// a new search always goes back to the first page
	router.push({ query: { ...route.query, q, page: 0 } })
}
</script>

<template>
	<label class="input input-bordered flex w-full items-center gap-2 sm:max-w-sm">
		<v-icon name="md-search" class="opacity-60" />
		<input
			v-model="content"
			type="search"
			class="grow"
			:placeholder="t('problems.search')"
			@keydown.enter="search(content)"
		/>
		<button v-if="content" class="btn btn-ghost btn-xs btn-circle" aria-label="Limpar" @click="clear">
			<v-icon name="md-close" />
		</button>
	</label>
</template>
