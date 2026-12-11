<script setup lang="ts">
import { AddressSearch, AlertMessage } from '../../../components'
import { t } from '../../../i18n'
import { computed, ref, toRefs } from 'vue'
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

const pointsMap = ref<InstanceType<typeof GeocoderPointsMap> | null>(null)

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
		...{ points: byLatitude(copy) },
	}
}

function byLatitude(points: Coordinate[]) {
	return [...points].sort((a, b) => a.lat - b.lat)
}

function pointKey(point: Coordinate) {
	return `${point.lat.toFixed(4)}-${point.lng.toFixed(4)}}`
}
</script>

<template>
	<div>
		<alert-message v-if="persistError" :message="t('editor.saveError')" variant="error" @close="errorClose" />
		<alert-message v-if="successPersist" :message="t('editor.saved')" variant="success" @close="successClose" />

		<div class="mb-4 flex items-center justify-between gap-3">
			<h1 class="text-2xl font-semibold tracking-tight">{{ title }}</h1>
			<div class="flex gap-2">
				<router-link to="/" class="btn btn-ghost btn-sm">{{ t('common.cancel') }}</router-link>
				<button class="btn btn-primary btn-sm" :disabled="isUpdating" @click="() => persist()">
					{{ t('common.save') }}<span v-if="isUpdating" class="loading loading-bars loading-xs"></span>
				</button>
			</div>
		</div>

		<div class="grid gap-4 lg:grid-cols-[minmax(0,5fr)_minmax(0,7fr)]">
			<!-- on small screens the map comes first: it is the easiest way to add points -->
			<div class="card-surface relative order-1 overflow-hidden lg:order-2">
				<div class="absolute inset-x-3 top-3 z-[1000] pl-10">
					<address-search
						can-add
						@goto="(r) => pointsMap?.flyTo(r)"
						@add="
							(r) => {
								addPoint({ lat: r.lat, lng: r.lng })
								pointsMap?.flyTo(r)
							}
						"
					/>
				</div>
				<div class="h-[55vh] min-h-[320px] lg:h-[calc(100vh-11rem)]">
					<geocoder-points-map
						ref="pointsMap"
						:points="problem.points"
						@add-point="addPoint"
						@remove-point="removePoint"
						@move-point="movePoint"
					/>
				</div>
			</div>

			<div class="card-surface order-2 space-y-4 p-4 lg:order-1">
				<label class="form-control w-full">
					<span class="label-text mb-1 font-medium">{{ t('editor.name') }}</span>
					<input v-model="problem.name" name="name" class="input input-bordered w-full" />
				</label>

				<div class="flex items-center justify-between">
					<span class="font-medium">{{ t('editor.points', { n: problem.points.length }) }}</span>
					<button class="btn btn-sm" @click="addEmptyPoint">
						<v-icon name="md-addcircle" /> {{ t('editor.add') }}
					</button>
				</div>
				<p class="-mt-2 text-xs opacity-60">{{ t('editor.hint') }}</p>

				<div class="max-h-[50vh] overflow-auto rounded-lg border border-base-300 lg:max-h-[calc(100vh-24rem)]">
					<table class="table table-sm table-pin-rows">
						<thead>
							<tr>
								<th>{{ t('editor.latitude') }}</th>
								<th>{{ t('editor.longitude') }}</th>
								<th class="w-10"></th>
							</tr>
						</thead>
						<tbody>
							<tr v-for="point in byLatitude(problem.points)" :key="pointKey(point)">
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
										:aria-label="t('editor.removePoint')"
										@click="removePoint(point)"
									>
										<v-icon name="md-deleteoutline" />
									</button>
								</td>
							</tr>
							<tr v-if="problem.points.length === 0">
								<td colspan="3" class="py-6 text-center text-sm opacity-60">
									{{ t('editor.noPoints') }}
								</td>
							</tr>
						</tbody>
					</table>
				</div>
			</div>
		</div>
	</div>
</template>
