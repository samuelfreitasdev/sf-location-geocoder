<script setup lang="ts">
import { GeocoderPageLayout, GeocoderSolverPanelLayout } from '../../layout'
import { computed, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import SolverPanel from './SolverPanel.vue'
import {
	type GeocoderProblem,
	GeocoderSolution,
	type GeocoderSolutionRequest,
	type SolverRecommendation,
} from '../../api'
import { type AfterFetchContext, useFetch, useWebSocket } from '@vueuse/core'
import SolverMap from '../../views/GeocoderSolver/SolverMap.vue'
import SolverComparison from './SolverComparison.vue'
import NotFound from '../NotFound.vue'
import { useSolverComparison } from './useSolverComparison'
import { AddressSearch } from '../../components'
import { webSocketUrl } from '../../utils/webSocketUrl'

const route = useRoute()

const solverStatus = ref<string | null>(null)
const selectedSolver = ref<string>('')

const socketUrl = computed(() => webSocketUrl(`/ws/solution-state/${route.params.id}`, location))
const solutionPanelUrl = computed(() => `/api/solver/${route.params.id}/solution`)
const refetchSolution = ref(true)
const solverNamesUrl = ref('/api/solver/solver-names')

const problemUrl = computed(() => `/api/problems/${route.params.id}`)
const solveUrl = computed(() => `/api/solver/${route.params.id}/solve/${selectedSolver.value}`)
const terminateUrl = computed(() => `/api/solver/${route.params.id}/terminate`)
const cleanUrl = computed(() => `/api/solver/${route.params.id}/clean`)

const mapBox = ref<HTMLElement | null>(null)
const solverMap = ref<InstanceType<typeof SolverMap> | null>(null)

function focusSolvers() {
	mapBox.value?.scrollIntoView({ behavior: 'smooth', block: 'start' })
	solverMap.value?.fitSolvers()
}

const problemId = computed(() => String(route.params.id))

const { status, data: wsData, open: wsOpen } = useWebSocket<string>(socketUrl, { immediate: true })

const { data: problem, error: problemError } = useFetch(problemUrl, { immediate: true }).get().json<GeocoderProblem>()

const { execute: fetchProblem, data: solution } = useFetch(solutionPanelUrl, {
	refetch: refetchSolution,
	afterFetch: afterFetchSolution,
	immediate: true,
	timeout: 5000,
	updateDataOnError: true,
})
	.get()
	.json<GeocoderSolutionRequest>()

const { isFetching, data: solvers } = useFetch(solverNamesUrl, {
	initialData: [],
	immediate: true,
})
	.get()
	.json<string[]>()

const recommendationUrl = computed(() => `/api/problems/${route.params.id}/recommendation`)
const { data: recommendation } = useFetch(recommendationUrl, { immediate: true }).get().json<SolverRecommendation>()

const solverNames = computed(() => solvers.value ?? [])
const problemPoints = computed(() => problem.value?.points ?? [])
const { rows, consensus, runningAll, refresh, runAll, toggleVisible } = useSolverComparison(
	problemId,
	solverNames,
	problemPoints
)

const { data: solveStatus, execute: solve } = useFetch(solveUrl, {
	immediate: false,
	afterFetch: afterSolutionFetch,
})
	.post()
	.json<string>()

const { execute: terminate } = useFetch(terminateUrl, { immediate: false }).post().json<string>()
const { execute: clean } = useFetch(cleanUrl, { immediate: false }).post().json<string>()

function afterFetchSolution(ctx: AfterFetchContext<GeocoderSolutionRequest>) {
	refetchSolution.value = ctx.data?.status === 'ENQUEUED' || ctx.data?.status === 'RUNNING'
	solverStatus.value = ctx.data?.status || 'NOT_SOLVED'

	if (refetchSolution.value) {
		setTimeout(() => fetchProblem(), 5000)
	}

	return ctx
}

async function solveAction() {
	if (problem.value) {
		await solve()
		solverStatus.value = solveStatus.value || 'NOT_SOLVED'
		await fetchProblem()
	}
}

async function terminateAction() {
	if (problem.value) {
		await terminate()
		solverStatus.value = 'TERMINATED'
	}
}

async function cleanAction() {
	if (problem.value) {
		await clean()
		solverStatus.value = 'NOT_SOLVED'
	}
}

// start on the solver the evaluation recommends for this kind of problem, when it is available
const initialChoiceDone = ref(false)
watch([solvers, recommendation], () => {
	if (initialChoiceDone.value || !solvers.value?.length) return
	const suggested = recommendation.value?.solver
	selectedSolver.value = suggested && solvers.value.includes(suggested) ? suggested : solvers.value[0]
	// wait for the recommendation before settling, unless it failed to load
	if (recommendation.value) initialChoiceDone.value = true
})

// a solver finished (or was cleared): bring the comparison table up to date
watch(solverStatus, (status) => {
	if (status === 'TERMINATED' || status === 'NOT_SOLVED') refresh()
})

watch(wsData, () => {
	if (wsData.value) {
		const payload = JSON.parse(wsData.value)
		solution.value = payload.solution
		solverStatus.value = payload.status
	}
})

function afterSolutionFetch(ctx: AfterFetchContext) {
	wsOpen()
	return ctx
}
</script>

<template>
	<not-found v-if="problemError && !problem" />
	<geocoder-page-layout v-else :is-fetching="isFetching && !problem" :error="null">
		<geocoder-solver-panel-layout>
			<template #menu>
				<solver-panel
					v-model:selected-solver="selectedSolver"
					:solution="solution?.solution as GeocoderSolution"
					:problem="problem"
					:solvers="solvers || []"
					:recommendation="recommendation"
					:solver-status="solverStatus"
					:ws-status="status"
					@on-solve="solveAction"
					@on-terminate="terminateAction"
					@on-clear="cleanAction"
				/>
			</template>
			<template #main>
				<!-- desktop: map and comparison share the viewport, so the comparison is always in sight -->
				<div class="flex flex-col gap-3 lg:h-[calc(100vh-6.5rem)]">
					<div
						ref="mapBox"
						class="card-surface relative h-[55vh] min-h-[300px] shrink-0 overflow-hidden lg:h-auto lg:min-h-[220px] lg:flex-1"
					>
						<div class="absolute inset-x-3 top-3 z-[1000] pl-10 sm:max-w-md">
							<address-search @goto="(r) => solverMap?.flyTo(r)" />
						</div>
						<solver-map
							v-if="(problem?.points || []).length > 0"
							ref="solverMap"
							:solution="solution?.solution as GeocoderSolution"
							:problem="problem"
							:rows="rows"
							:consensus="consensus"
						/>
					</div>
					<solver-comparison
						:rows="rows"
						:consensus="consensus"
						:running-all="runningAll"
						:can-run="solverNames.length > 0 && problemPoints.length > 0"
						:n-points="problemPoints.length"
						@run-all="runAll"
						@toggle="toggleVisible"
						@focus="focusSolvers"
					/>
				</div>
			</template>
		</geocoder-solver-panel-layout>
	</geocoder-page-layout>
</template>
