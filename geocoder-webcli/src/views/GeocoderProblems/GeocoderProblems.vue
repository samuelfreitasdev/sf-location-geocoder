<script setup lang="ts">
import { GeocoderPageLayout } from '../../layout'
import { type GeocoderSummary, Page } from '../../api'

import { useFetch } from '@vueuse/core'
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { t } from '../../i18n'
import { problemsUrl } from '../../utils/problemsUrl'
import { AlertMessage, DeleteDialog, InputSearch, PaginatedTable } from '../../components'

const route = useRoute()

const url = computed(() =>
	problemsUrl(`${route.query.page || 0}`, `${route.query.size || 10}`, `${route.query.q || ''}`)
)

const {
	isFetching,
	error,
	data: page,
	execute: fetchProblems,
} = useFetch(url, { refetch: true }).get().json<Page<GeocoderSummary>>()

const selectedProblem = ref<GeocoderSummary | null>(null)

const openRemove = ref<boolean>(false)
const removeUrl = computed(() => `/api/problems/${selectedProblem.value?.id}`)
const removeError = ref(false)

const showDeleteModal = (instance: GeocoderSummary) => {
	selectedProblem.value = instance
	openRemove.value = true
}

function statusOf(row: GeocoderSummary) {
	if (row.numEnqueuedRequests > 0) return { label: t('problems.status.enqueued'), cls: 'badge-warning' }
	if (row.numRunningRequests > 0) return { label: t('problems.status.running'), cls: 'badge-success' }
	return { label: t('problems.status.idle'), cls: 'badge-ghost' }
}
</script>

<template>
	<geocoder-page-layout :is-fetching="!page && isFetching" :error="error && !page ? error : null">
		<alert-message
			v-if="removeError"
			:message="t('problems.deleteError', { name: selectedProblem?.name ?? '' })"
			variant="error"
			@close="removeError = false"
		/>

		<delete-dialog
			:url="removeUrl"
			v-model:open="openRemove"
			:message="t('problems.deleteMessage', { name: selectedProblem?.name ?? '', id: selectedProblem?.id ?? 0 })"
			@success-remove="fetchProblems"
			@fail-remove="removeError = true"
		/>

		<div class="mb-4 flex flex-wrap items-end justify-between gap-3">
			<div>
				<h1 class="text-2xl font-semibold tracking-tight">{{ t('problems.title') }}</h1>
				<p class="text-sm opacity-70">
					{{ t('problems.subtitle', { n: page?.totalElements ?? 0 }) }}
				</p>
			</div>
			<router-link to="/problem/new" class="btn btn-primary btn-sm sm:hidden">{{
				t('nav.newShort')
			}}</router-link>
		</div>

		<div class="mb-4">
			<input-search :query="`${route.query.q || ''}`" />
		</div>

		<paginated-table :page="page" :loading="isFetching">
			<template #head>
				<th class="w-16">{{ t('problems.id') }}</th>
				<th>{{ t('problems.name') }}</th>
				<th class="text-right">{{ t('problems.points') }}</th>
				<th class="text-right">{{ t('problems.runs') }}</th>
				<th>{{ t('problems.status') }}</th>
				<th class="text-right">{{ t('problems.actions') }}</th>
			</template>

			<template #show="{ row }">
				<td class="opacity-60">{{ row.id }}</td>
				<td class="max-w-md font-medium">
					<router-link :to="`/solve/${row.id}`" class="link link-hover">{{
						row.name || t('common.noName')
					}}</router-link>
				</td>
				<td class="text-right tabular-nums">{{ row.nLocations }}</td>
				<td class="text-right tabular-nums">{{ row.numSolverRequests }}</td>
				<td>
					<span class="badge badge-sm" :class="statusOf(row).cls">{{ statusOf(row).label }}</span>
				</td>
				<td>
					<div class="flex justify-end gap-1">
						<router-link :to="`/solve/${row.id}`" class="btn btn-primary btn-sm">{{
							t('problems.solve')
						}}</router-link>
						<router-link
							v-if="row.numSolverRequests === 0"
							:to="`/problem/${row.id}/edit`"
							class="btn btn-ghost btn-sm btn-circle"
							:aria-label="t('common.edit')"
						>
							<v-icon name="md-edit-twotone" />
						</router-link>
						<router-link
							v-else
							:to="`/problem/${row.id}/copy`"
							class="btn btn-ghost btn-sm btn-circle"
							:aria-label="t('common.copy')"
						>
							<v-icon name="md-contentcopy" />
						</router-link>
						<button
							:disabled="row.numSolverRequests > 0"
							class="btn btn-ghost btn-sm btn-circle"
							:aria-label="t('common.delete')"
							@click="showDeleteModal(row)"
						>
							<v-icon name="md-deleteoutline" />
						</button>
					</div>
				</td>
			</template>

			<template #card="{ row }">
				<div class="flex items-start justify-between gap-3">
					<router-link :to="`/solve/${row.id}`" class="font-medium leading-snug">{{
						row.name || t('common.noName')
					}}</router-link>
					<span class="badge badge-sm shrink-0" :class="statusOf(row).cls">{{ statusOf(row).label }}</span>
				</div>
				<p class="mt-1 text-xs opacity-60">
					{{
						t('problems.cardMeta', { id: row.id, points: row.nLocations ?? 0, runs: row.numSolverRequests })
					}}
				</p>
				<div class="mt-3 flex items-center gap-2">
					<router-link :to="`/solve/${row.id}`" class="btn btn-primary btn-sm grow">{{
						t('problems.solve')
					}}</router-link>
					<router-link
						v-if="row.numSolverRequests === 0"
						:to="`/problem/${row.id}/edit`"
						class="btn btn-sm btn-circle"
						:aria-label="t('common.edit')"
					>
						<v-icon name="md-edit-twotone" />
					</router-link>
					<router-link
						v-else
						:to="`/problem/${row.id}/copy`"
						class="btn btn-sm btn-circle"
						:aria-label="t('common.copy')"
					>
						<v-icon name="md-contentcopy" />
					</router-link>
					<button
						:disabled="row.numSolverRequests > 0"
						class="btn btn-sm btn-circle"
						:aria-label="t('common.delete')"
						@click="showDeleteModal(row)"
					>
						<v-icon name="md-deleteoutline" />
					</button>
				</div>
			</template>
		</paginated-table>
	</geocoder-page-layout>
</template>
