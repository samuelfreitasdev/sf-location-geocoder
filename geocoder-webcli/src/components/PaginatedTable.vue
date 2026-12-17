<script setup lang="ts" generic="T extends { id: number }">
import type { Page } from '../api'
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { t } from '../i18n'

const props = defineProps<{
	page: Page<T> | null
	loading?: boolean
}>()

const router = useRouter()
const route = useRoute()

const pageSizes = [5, 10, 25]
const pageSize = ref(Number(route.query.size) || 10)

watch(pageSize, (size) => {
	router.push({ query: { ...route.query, size, page: 0 } })
})

const rows = computed(() => props.page?.content ?? [])
const current = computed(() => props.page?.number ?? 0)
const totalPages = computed(() => Math.max(props.page?.totalPages ?? 1, 1))

function paginate(page: number) {
	router.push({ query: { ...route.query, page } })
}
</script>

<template>
	<div class="card-surface overflow-hidden">
		<!-- desktop / tablet: table -->
		<div class="hidden overflow-x-auto md:block">
			<table class="table">
				<thead>
					<tr>
						<slot name="head"></slot>
					</tr>
				</thead>
				<tbody>
					<tr v-for="row in rows" :key="row.id" class="hover">
						<slot name="show" :row="row"></slot>
					</tr>
				</tbody>
			</table>
		</div>

		<!-- mobile: cards -->
		<ul class="divide-y divide-base-300 md:hidden">
			<li v-for="row in rows" :key="row.id" class="p-4">
				<slot name="card" :row="row"></slot>
			</li>
		</ul>

		<div v-if="rows.length === 0" class="p-10 text-center text-sm opacity-60">
			<span v-if="loading" class="loading loading-dots loading-md"></span>
			<span v-else>{{ t('problems.empty') }}</span>
		</div>

		<div class="flex flex-wrap items-center justify-between gap-3 border-t border-base-300 p-3 text-sm">
			<label class="flex items-center gap-2">
				<span class="hidden opacity-70 sm:inline">{{ t('problems.perPage') }}</span>
				<select v-model="pageSize" class="select select-sm">
					<option v-for="size in pageSizes" :key="size" :value="size">{{ size }}</option>
				</select>
			</label>
			<div class="flex items-center gap-2">
				<span class="opacity-70">{{ current + 1 }} / {{ totalPages }}</span>
				<div class="join">
					<button
						class="btn join-item btn-sm"
						:disabled="page?.first"
						:aria-label="t('pagination.first')"
						@click="paginate(0)"
					>
						«
					</button>
					<button
						class="btn join-item btn-sm"
						:disabled="page?.first"
						:aria-label="t('pagination.previous')"
						@click="paginate(Math.max(current - 1, 0))"
					>
						‹
					</button>
					<button
						class="btn join-item btn-sm"
						:disabled="page?.last"
						:aria-label="t('pagination.next')"
						@click="paginate(current + 1)"
					>
						›
					</button>
					<button
						class="btn join-item btn-sm"
						:disabled="page?.last"
						:aria-label="t('pagination.last')"
						@click="paginate(totalPages - 1)"
					>
						»
					</button>
				</div>
			</div>
		</div>
	</div>
</template>
