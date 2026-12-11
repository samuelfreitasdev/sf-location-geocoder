<script setup lang="ts">
import { GeocoderPageLayout } from '../../layout'
import { type GeocoderSummary, Page } from '../../api'

import { useFetch } from '@vueuse/core'
import { computed, ref } from 'vue'
import { useRoute } from 'vue-router'
import { AlertMessage, DeleteDialog, InputSearch, PaginatedTable } from '../../components'

const route = useRoute()

const url = computed(
	() => `/api/problems?page=${route.query.page || 0}&size=${route.query.size || 10}&q=${route.query.q || ''}`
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
	if (row.numEnqueuedRequests > 0) return { label: 'Na fila', cls: 'badge-warning' }
	if (row.numRunningRequests > 0) return { label: 'Executando', cls: 'badge-success' }
	return { label: 'Ocioso', cls: 'badge-ghost' }
}
</script>

<template>
	<geocoder-page-layout :is-fetching="!page && isFetching" :error="error && !page ? error : null">
		<alert-message
			v-if="removeError"
			:message="`Não foi possível excluir: ${selectedProblem?.name}`"
			variant="error"
			@close="removeError = false"
		/>

		<delete-dialog
			v-model:url="removeUrl"
			v-model:open="openRemove"
			:message="`Excluir “${selectedProblem?.name}” (id ${selectedProblem?.id})? Isso não pode ser desfeito.`"
			@success-remove="fetchProblems"
			@fail-remove="removeError = true"
		/>

		<div class="mb-4 flex flex-wrap items-end justify-between gap-3">
			<div>
				<h1 class="text-2xl font-semibold tracking-tight">Problemas</h1>
				<p class="text-sm opacity-70">
					{{ page?.totalElements ?? 0 }} no total · escolha um para rodar os solvers e comparar
				</p>
			</div>
			<router-link to="/problem/new" class="btn btn-primary btn-sm sm:hidden">Novo</router-link>
		</div>

		<div class="mb-4">
			<input-search :query="`${route.query.q || ''}`" />
		</div>

		<paginated-table :page="page" :loading="isFetching">
			<template #head>
				<th class="w-16">Id</th>
				<th>Nome</th>
				<th class="text-right">Pontos</th>
				<th class="text-right">Execuções</th>
				<th>Status</th>
				<th class="text-right">Ações</th>
			</template>

			<template #show="{ row }">
				<td class="opacity-60">{{ row.id }}</td>
				<td class="max-w-md font-medium">
					<router-link :to="`/solve/${row.id}`" class="link link-hover">{{
						row.name || '(sem nome)'
					}}</router-link>
				</td>
				<td class="text-right tabular-nums">{{ row.nlocations }}</td>
				<td class="text-right tabular-nums">{{ row.numSolverRequests }}</td>
				<td>
					<span class="badge badge-sm" :class="statusOf(row).cls">{{ statusOf(row).label }}</span>
				</td>
				<td>
					<div class="flex justify-end gap-1">
						<router-link :to="`/solve/${row.id}`" class="btn btn-primary btn-sm">Resolver</router-link>
						<router-link
							v-if="row.numSolverRequests === 0"
							:to="`/problem/${row.id}/edit`"
							class="btn btn-ghost btn-sm btn-circle"
							aria-label="Editar"
						>
							<v-icon name="md-edit-twotone" />
						</router-link>
						<router-link
							v-else
							:to="`/problem/${row.id}/copy`"
							class="btn btn-ghost btn-sm btn-circle"
							aria-label="Copiar"
						>
							<v-icon name="md-contentcopy" />
						</router-link>
						<button
							:disabled="row.numSolverRequests > 0"
							class="btn btn-ghost btn-sm btn-circle"
							aria-label="Excluir"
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
						row.name || '(sem nome)'
					}}</router-link>
					<span class="badge badge-sm shrink-0" :class="statusOf(row).cls">{{ statusOf(row).label }}</span>
				</div>
				<p class="mt-1 text-xs opacity-60">
					#{{ row.id }} · {{ row.nlocations }} pontos · {{ row.numSolverRequests }} execuções
				</p>
				<div class="mt-3 flex items-center gap-2">
					<router-link :to="`/solve/${row.id}`" class="btn btn-primary btn-sm grow">Resolver</router-link>
					<router-link
						v-if="row.numSolverRequests === 0"
						:to="`/problem/${row.id}/edit`"
						class="btn btn-sm btn-circle"
						aria-label="Editar"
					>
						<v-icon name="md-edit-twotone" />
					</router-link>
					<router-link
						v-else
						:to="`/problem/${row.id}/copy`"
						class="btn btn-sm btn-circle"
						aria-label="Copiar"
					>
						<v-icon name="md-contentcopy" />
					</router-link>
					<button
						:disabled="row.numSolverRequests > 0"
						class="btn btn-sm btn-circle"
						aria-label="Excluir"
						@click="showDeleteModal(row)"
					>
						<v-icon name="md-deleteoutline" />
					</button>
				</div>
			</template>
		</paginated-table>
	</geocoder-page-layout>
</template>
