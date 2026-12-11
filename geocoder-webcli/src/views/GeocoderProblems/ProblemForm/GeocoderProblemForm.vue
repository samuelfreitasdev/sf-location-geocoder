<script setup lang="ts">
import { AlertMessage } from '../../../components'
import { computed, toRefs } from 'vue'
import { sortBy } from 'lodash'
import type { Coordinate, EditableProblem } from '../../../api'
import { useFetch, useVModels } from '@vueuse/core'
import GeocoderPointsMap from './GeocoderPointsMap.vue'

const props = defineProps<{
	persistUrl: string
	problem: EditableProblem
	title: string
}>()

const emit = defineEmits<{
	(e: 'update:problem', val: EditableProblem): void
}>()

const { persistUrl } = toRefs(props)

const { problem } = useVModels(props, emit)

const fetcher = useFetch(persistUrl, { immediate: false })
const creationMethod = computed(() => !persistUrl.value?.endsWith('update'))
const {
	isFetching: isUpdating,
	execute: persist,
	error: persistError,
	statusCode: updateCode,
} = creationMethod.value ? fetcher.post(problem) : fetcher.put(problem)
const successPersist = computed(() => (updateCode.value || 0) >= 200 && (updateCode.value || 0) < 300)

function errorClose() {
	persistError.value = null
}

function successClose() {
	updateCode.value = null
}

function addPoint(point: Coordinate) {
	const newPoints = problem.value.points.concat(point)
	problem.value = {
		...problem.value,
		...{ points: newPoints },
	}
}

function addEmptyPoint() {
	addPoint({ lat: 0, lng: 0 })
}

function removePoint(point: Coordinate) {
	const newPoints = problem.value.points.filter((p) => p !== point)
	problem.value = {
		...problem.value,
		...{ points: newPoints },
	}
}

function movePoint(prev: Coordinate, updated: Coordinate) {
	const idx = problem.value.points.findIndex((p) => p === prev)
	const copy = [...problem.value.points]
	copy.splice(idx, 1, updated)
	problem.value = {
		...problem.value,
		...{ points: sortBy(copy, (it) => it.lat) },
	}
}

function pointKey(point: Coordinate) {
	return `${point.lat.toFixed(4)}-${point.lng.toFixed(4)}}`
}
</script>

<template>
	<div>
		<alert-message
			v-if="persistError"
			message="Não foi possível salvar o problema"
			variant="error"
			@close="errorClose"
		/>
		<alert-message v-if="successPersist" message="Problema salvo" variant="success" @close="successClose" />

		<div class="mb-4 flex items-center justify-between gap-3">
			<h1 class="text-2xl font-semibold tracking-tight">{{ title }}</h1>
			<div class="flex gap-2">
				<router-link to="/" class="btn btn-ghost btn-sm">Cancelar</router-link>
				<button class="btn btn-primary btn-sm" :disabled="isUpdating" @click="() => persist()">
					Salvar<span v-if="isUpdating" class="loading loading-bars loading-xs"></span>
				</button>
			</div>
		</div>

		<div class="grid gap-4 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
			<!-- on small screens the map comes first: it is the easiest way to add points -->
			<div class="card-surface order-1 overflow-hidden lg:order-2">
				<div class="h-[55vh] min-h-[320px] lg:h-[calc(100vh-11rem)]">
					<geocoder-points-map
						:points="problem.points"
						@add-point="addPoint"
						@remove-point="removePoint"
						@move-point="movePoint"
					/>
				</div>
			</div>

			<div class="card-surface order-2 space-y-4 p-4 lg:order-1">
				<label class="form-control w-full">
					<span class="label-text mb-1 font-medium">Nome</span>
					<input v-model="problem.name" name="name" class="input input-bordered w-full" />
				</label>

				<div class="flex items-center justify-between">
					<span class="font-medium">Pontos ({{ problem.points.length }})</span>
					<button class="btn btn-sm" @click="addEmptyPoint"><v-icon name="md-addcircle" /> Adicionar</button>
				</div>
				<p class="-mt-2 text-xs opacity-60">Clique no mapa para adicionar pontos.</p>

				<div class="max-h-[50vh] overflow-auto rounded-lg border border-base-300 lg:max-h-[calc(100vh-24rem)]">
					<table class="table table-sm table-pin-rows">
						<thead>
							<tr>
								<th>Latitude</th>
								<th>Longitude</th>
								<th class="w-10"></th>
							</tr>
						</thead>
						<tbody>
							<tr v-for="point in sortBy(problem.points, (it) => it.lat)" :key="pointKey(point)">
								<td>
									<input
										v-model.number="point.lat"
										class="input input-bordered input-sm w-full min-w-24"
									/>
								</td>
								<td>
									<input
										v-model.number="point.lng"
										class="input input-bordered input-sm w-full min-w-24"
									/>
								</td>
								<td>
									<button
										class="btn btn-ghost btn-sm btn-circle"
										aria-label="Remover ponto"
										@click="removePoint(point)"
									>
										<v-icon name="md-deleteoutline" />
									</button>
								</td>
							</tr>
							<tr v-if="problem.points.length === 0">
								<td colspan="3" class="py-6 text-center text-sm opacity-60">Nenhum ponto ainda.</td>
							</tr>
						</tbody>
					</table>
				</div>
			</div>
		</div>
	</div>
</template>
