<script setup lang="ts">
import { computed, ref, toRefs } from 'vue'
import { type GeocoderProblem, type GeocoderSolution, type SolverRecommendation } from '../../api'
import { until } from '@vueuse/core'
import { t } from '../../i18n'
import { formatCoordinate, formatDuration, formatMeters, formatPercent } from '../../utils/format'

const props = defineProps<{
	solution: GeocoderSolution | null | undefined
	problem: GeocoderProblem | null
	solverStatus: string | null
	wsStatus: string | null
	selectedSolver: string
	solvers: string[]
	recommendation?: SolverRecommendation | null
}>()

const emit = defineEmits<{
	(e: 'onSolve'): void
	(e: 'onTerminate'): void
	(e: 'onClear'): void
	(e: 'update:selectedSolver', val: string): void
}>()

const { problem, solverStatus, wsStatus, selectedSolver, solvers } = toRefs(props)

const editorSelectedSolver = computed({
	get: () => selectedSolver.value,
	set: (val) => emit('update:selectedSolver', val),
})

// an unsolved problem carries the (0, 0) placeholder coordinate
const hasResult = computed(
	() =>
		!!props.solution &&
		(props.solution.suggestedCoordinate.lat !== 0 || props.solution.suggestedCoordinate.lng !== 0)
)

const isRunning = computed(() => ['ENQUEUED', 'RUNNING'].includes(solverStatus.value || ''))
const isWsConnected = computed(() => wsStatus.value === 'OPEN')

const waitingTermination = ref(false)
const waitingClear = ref(false)

async function wrapperTermination() {
	waitingTermination.value = true
	emit('onTerminate')
	await until(solverStatus).toMatch((v) => v === 'TERMINATED')
	waitingTermination.value = false
}

async function wrapperClear() {
	waitingClear.value = true
	emit('onClear')
	await until(solverStatus).toMatch((v) => v === 'NOT_SOLVED')
	waitingClear.value = false
}
</script>

<template>
	<div class="card-surface space-y-4 p-4">
		<div>
			<router-link to="/" class="text-xs opacity-60 hover:opacity-100">{{ t('solver.back') }}</router-link>
			<h1 class="mt-1 text-lg font-semibold leading-snug">{{ problem?.name }}</h1>
			<div class="mt-2 flex flex-wrap items-center gap-2">
				<span v-if="solverStatus" class="badge badge-outline">{{ solverStatus }}</span>
				<span class="badge" :class="isWsConnected ? 'badge-success' : 'badge-error'">
					{{ isWsConnected ? t('solver.live') : t('solver.offline') }}
				</span>
				<span class="badge badge-ghost">{{ t('common.points', { n: problem?.points?.length ?? 0 }) }}</span>
			</div>
		</div>

		<label class="form-control w-full">
			<span class="label-text mb-1 font-medium">{{ t('solver.solver') }}</span>
			<select v-model="editorSelectedSolver" :disabled="!isWsConnected" class="select select-bordered w-full">
				<option v-for="solver in solvers" :key="solver" :value="solver">{{ solver }}</option>
			</select>
		</label>

		<div
			v-if="recommendation?.solver"
			class="flex items-center justify-between gap-2 rounded-xl border border-primary/30 bg-primary/5 p-2 text-sm"
		>
			<div class="min-w-0">
				<p class="text-xs font-medium uppercase tracking-wide opacity-60">{{ t('solver.suggested') }}</p>
				<p class="truncate font-medium">{{ recommendation.solver }}</p>
				<p class="text-xs opacity-60">
					{{
						t('solver.suggestedWhy', {
							category: t(`category.${recommendation.category}`),
							error: formatMeters(recommendation.expectedErrorMeters),
							n: recommendation.basedOnCases,
						})
					}}
				</p>
			</div>
			<button
				class="btn btn-primary btn-outline btn-xs"
				:disabled="editorSelectedSolver === recommendation.solver"
				@click="editorSelectedSolver = recommendation.solver"
			>
				{{ t('solver.useSuggested') }}
			</button>
		</div>

		<div class="grid grid-cols-3 gap-2">
			<button class="btn btn-primary btn-sm" :disabled="!isWsConnected || isRunning" @click="$emit('onSolve')">
				{{ t('solver.solve') }}
				<span v-if="isRunning" class="loading loading-bars loading-xs"></span>
			</button>
			<button
				:disabled="!isWsConnected || !isRunning || waitingTermination"
				class="btn btn-warning btn-sm"
				@click="wrapperTermination"
			>
				{{ t('solver.stop') }}
				<span v-if="waitingTermination" class="loading loading-bars loading-xs"></span>
			</button>
			<button
				:disabled="!isWsConnected || isRunning || waitingClear"
				class="btn btn-ghost btn-sm"
				@click="wrapperClear"
			>
				{{ t('common.clear') }}
				<span v-if="waitingClear" class="loading loading-bars loading-xs"></span>
			</button>
		</div>

		<div v-if="solution && hasResult" class="rounded-xl bg-base-200 p-3">
			<p class="text-xs font-medium uppercase tracking-wide opacity-60">{{ t('solver.result') }}</p>
			<p class="mt-1 font-mono text-sm">
				{{ formatCoordinate(solution.suggestedCoordinate.lat) }},
				{{ formatCoordinate(solution.suggestedCoordinate.lng) }}
			</p>
			<dl v-if="solution.metrics" class="mt-3 grid grid-cols-2 gap-x-3 gap-y-2 text-sm">
				<div>
					<dt class="text-xs opacity-60">{{ t('solver.confidence') }}</dt>
					<dd class="font-medium">{{ formatPercent(solution.metrics.confidence) }}</dd>
				</div>
				<div>
					<dt class="text-xs opacity-60">{{ t('solver.inliers') }}</dt>
					<dd class="font-medium">
						{{ solution.metrics.inliers ?? '—' }} / {{ solution.metrics.totalPoints ?? '—' }}
					</dd>
				</div>
				<div>
					<dt class="text-xs opacity-60">{{ t('solver.radius') }}</dt>
					<dd class="font-medium">{{ formatMeters(solution.metrics.radius95Meters) }}</dd>
				</div>
				<div>
					<dt class="text-xs opacity-60">{{ t('solver.time') }}</dt>
					<dd class="font-medium">{{ formatDuration(solution.metrics.durationMs) }}</dd>
				</div>
			</dl>
		</div>

		<details class="rounded-xl border border-base-300">
			<summary class="cursor-pointer select-none px-3 py-2 text-sm font-medium">
				{{ t('solver.observed', { n: problem?.points?.length ?? 0 }) }}
			</summary>
			<div class="max-h-64 overflow-auto">
				<table class="table table-xs table-pin-rows">
					<thead>
						<tr>
							<th>#</th>
							<th>{{ t('editor.latitude') }}</th>
							<th>{{ t('editor.longitude') }}</th>
						</tr>
					</thead>
					<tbody class="font-mono">
						<tr v-for="(point, index) in problem?.points || []" :key="index">
							<td>{{ index }}</td>
							<td>{{ formatCoordinate(point.lat) }}</td>
							<td>{{ formatCoordinate(point.lng) }}</td>
						</tr>
					</tbody>
				</table>
			</div>
		</details>
	</div>
</template>
