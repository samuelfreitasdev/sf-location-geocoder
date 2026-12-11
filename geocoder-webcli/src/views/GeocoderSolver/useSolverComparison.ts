import { computed, onScopeDispose, ref, type Ref } from 'vue'
import { useFetch } from '@vueuse/core'
import type { Coordinate, SolverSolution } from '../../api'
import { centroid, medianCoordinate, metersBetween } from '../../utils/geo'

// Okabe-Ito palette: distinguishable under the common forms of color blindness
export const SOLVER_COLORS = ['#E69F00', '#56B4E9', '#009E73', '#D55E00', '#0072B2', '#CC79A7', '#F0E442', '#666666']

export type ComparisonRow = SolverSolution & {
	color: string
	visible: boolean
	/** Distance to the median of all solver estimates. */
	distToConsensus: number | null
	/** Distance to the plain centroid of the observed points (what a naive average would give). */
	distToCentroid: number | null
}

const POLL_INTERVAL_MS = 1500
const POLL_TIMEOUT_MS = 120_000

export function useSolverComparison(
	problemId: Ref<string | number>,
	solverNames: Ref<string[]>,
	points: Ref<Coordinate[]>
) {
	const url = computed(() => `/api/solver-history/${problemId.value}/comparison`)
	const { data, execute } = useFetch(url, { immediate: true }).get().json<SolverSolution[]>()

	const hidden = ref<Set<string>>(new Set())
	const runningAll = ref(false)
	let disposed = false
	onScopeDispose(() => (disposed = true))

	const consensus = computed(() => medianCoordinate((data.value ?? []).map((s) => s.coordinate)))
	const pointsCentroid = computed(() => centroid(points.value))

	const rows = computed<ComparisonRow[]>(() => {
		const entries = [...(data.value ?? [])].sort((a, b) => a.solver.localeCompare(b.solver))
		return entries.map((entry) => {
			// color by position among all known solvers so it stays stable when only some have run
			const colorIndex = Math.max(solverNames.value.indexOf(entry.solver), 0)
			return {
				...entry,
				color: SOLVER_COLORS[colorIndex % SOLVER_COLORS.length],
				visible: !hidden.value.has(entry.solver),
				distToConsensus: consensus.value ? metersBetween(entry.coordinate, consensus.value) : null,
				distToCentroid: pointsCentroid.value ? metersBetween(entry.coordinate, pointsCentroid.value) : null,
			}
		})
	})

	function toggleVisible(solver: string) {
		const next = new Set(hidden.value)
		if (!next.delete(solver)) next.add(solver)
		hidden.value = next
	}

	async function refresh() {
		await execute()
	}

	/** Enqueues every solver and polls until each one has stored a fresh, terminated result. */
	async function runAll() {
		if (runningAll.value || solverNames.value.length === 0) return
		runningAll.value = true
		try {
			const before = new Map((data.value ?? []).map((s) => [s.solver, s.updatedAt]))
			await Promise.all(
				solverNames.value.map((name) =>
					fetch(`/api/solver/${problemId.value}/solve/${encodeURIComponent(name)}`, { method: 'POST' })
				)
			)
			const deadline = Date.now() + POLL_TIMEOUT_MS
			while (!disposed && Date.now() < deadline) {
				await execute()
				const current = data.value ?? []
				const allDone = solverNames.value.every((name) =>
					current.some(
						(s) => s.solver === name && s.status === 'TERMINATED' && s.updatedAt !== before.get(name)
					)
				)
				if (allDone) return
				await new Promise((resolve) => setTimeout(resolve, POLL_INTERVAL_MS))
			}
		} finally {
			runningAll.value = false
		}
	}

	return { rows, consensus, pointsCentroid, runningAll, refresh, runAll, toggleVisible }
}
