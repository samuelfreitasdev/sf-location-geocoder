<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Coordinate } from '../../api'
import type { ComparisonRow } from './useSolverComparison'
import { formatCoordinate, formatDuration, formatMeters, formatPercent } from '../../utils/format'

const props = defineProps<{
	rows: ComparisonRow[]
	consensus: Coordinate | null
	runningAll: boolean
	canRun: boolean
	nPoints: number
}>()

const emit = defineEmits<{
	(e: 'runAll'): void
	(e: 'toggle', solver: string): void
	(e: 'focus'): void
}>()

type SortKey = 'solver' | 'distToConsensus' | 'distToCentroid' | 'confidence' | 'radius95Meters' | 'durationMs'
const sortKey = ref<SortKey>('solver')

function valueOf(row: ComparisonRow, key: SortKey): number | string {
	if (key === 'solver') return row.solver
	if (key === 'distToConsensus' || key === 'distToCentroid') return row[key] ?? Infinity
	return row.metrics?.[key] ?? Infinity
}

// confidence is better when higher; every other numeric column is better when lower
const sortedRows = computed(() =>
	[...props.rows].sort((a, b) => {
		const x = valueOf(a, sortKey.value)
		const y = valueOf(b, sortKey.value)
		const cmp = typeof x === 'string' ? x.localeCompare(y as string) : (x as number) - (y as number)
		return sortKey.value === 'confidence' ? -cmp : cmp
	})
)

const chartRows = computed(() => props.rows)
const chartColors = computed(() => chartRows.value.map((r) => r.color))
const chartCategories = computed(() => chartRows.value.map((r) => r.solver))

function barOptions(title: string, unit: string) {
	return {
		chart: { toolbar: { show: false }, animations: { enabled: false }, foreColor: 'currentColor' },
		plotOptions: { bar: { horizontal: true, distributed: true, barHeight: '70%' } },
		colors: chartColors.value,
		legend: { show: false },
		title: { text: title, style: { fontSize: '13px' } },
		xaxis: { categories: chartCategories.value },
		dataLabels: { enabled: true, formatter: (v: number) => `${v} ${unit}` },
		tooltip: { y: { formatter: (v: number) => `${v} ${unit}` } },
	}
}

const distanceSeries = computed(() => [
	{ name: 'Distância ao consenso', data: chartRows.value.map((r) => Number((r.distToConsensus ?? 0).toFixed(2))) },
])
const durationSeries = computed(() => [
	{ name: 'Duração', data: chartRows.value.map((r) => r.metrics?.durationMs ?? 0) },
])

const headers: { key: SortKey; label: string; tip: string }[] = [
	{ key: 'distToConsensus', label: 'Δ consenso', tip: 'Distância até a mediana das estimativas de todos os solvers' },
	{ key: 'distToCentroid', label: 'Δ média', tip: 'Distância até a média simples dos pontos observados' },
	{
		key: 'confidence',
		label: 'Confiança',
		tip: 'Definida por cada solver; compare com cautela entre métodos diferentes',
	},
	{ key: 'radius95Meters', label: 'Raio 95%', tip: 'Incerteza estimada (só solvers probabilísticos informam)' },
	{ key: 'durationMs', label: 'Tempo', tip: 'Tempo de execução do solver' },
]
</script>

<template>
	<div class="space-y-3">
		<div class="flex items-center justify-between">
			<div>
				<h2 class="text-lg">Comparação de solvers</h2>
				<p v-if="consensus" class="text-xs opacity-70">
					Consenso (mediana dos solvers): {{ formatCoordinate(consensus.lat) }},
					{{ formatCoordinate(consensus.lng) }} · {{ nPoints }} pontos observados
				</p>
			</div>
			<button v-if="rows.length > 0" class="btn btn-sm btn-ghost ml-auto mr-2" @click="emit('focus')">
				Zoom nos solvers
			</button>
			<button class="btn btn-sm btn-primary" :disabled="!canRun || runningAll" @click="emit('runAll')">
				Run all
				<span v-if="runningAll" class="loading loading-bars loading-xs"></span>
			</button>
		</div>

		<p v-if="rows.length === 0" class="text-sm opacity-70">
			Nenhum solver executado ainda. Use "Run all" para rodar todos e comparar.
		</p>

		<div v-else class="overflow-x-auto">
			<table class="table table-zebra table-sm w-full whitespace-nowrap">
				<thead>
					<tr>
						<th class="w-8"></th>
						<th>
							<button
								class="link link-hover"
								:class="{ 'font-bold': sortKey === 'solver' }"
								@click="sortKey = 'solver'"
							>
								Solver
							</button>
						</th>
						<th>Status</th>
						<th>Latitude</th>
						<th>Longitude</th>
						<th v-for="h in headers" :key="h.key">
							<span class="tooltip tooltip-bottom" :data-tip="h.tip">
								<button
									class="link link-hover"
									:class="{ 'font-bold': sortKey === h.key }"
									@click="sortKey = h.key"
								>
									{{ h.label }}
								</button>
							</span>
						</th>
						<th>Inliers</th>
					</tr>
				</thead>
				<tbody>
					<tr v-for="row in sortedRows" :key="row.solver">
						<td>
							<input
								type="checkbox"
								class="checkbox checkbox-xs"
								:checked="row.visible"
								:style="`accent-color: ${row.color}`"
								:aria-label="`Mostrar ${row.solver} no mapa`"
								@change="emit('toggle', row.solver)"
							/>
						</td>
						<td>
							<span
								class="inline-block w-3 h-3 rounded-full mr-2 align-middle"
								:style="`background: ${row.color}`"
							></span>
							{{ row.solver }}
						</td>
						<td>
							<span class="badge badge-outline badge-sm">{{ row.status }}</span>
						</td>
						<td class="font-mono">{{ formatCoordinate(row.coordinate.lat) }}</td>
						<td class="font-mono">{{ formatCoordinate(row.coordinate.lng) }}</td>
						<td>{{ formatMeters(row.distToConsensus) }}</td>
						<td>{{ formatMeters(row.distToCentroid) }}</td>
						<td>{{ formatPercent(row.metrics?.confidence) }}</td>
						<td>{{ formatMeters(row.metrics?.radius95Meters) }}</td>
						<td>{{ formatDuration(row.metrics?.durationMs) }}</td>
						<td>
							{{ row.metrics?.inliers ?? '—'
							}}<span v-if="row.metrics?.totalPoints != null"> / {{ row.metrics.totalPoints }}</span>
						</td>
					</tr>
				</tbody>
			</table>
		</div>

		<div v-if="rows.length > 1" class="grid grid-cols-1 xl:grid-cols-2 gap-4">
			<apexchart
				type="bar"
				height="220"
				:options="barOptions('Distância ao consenso', 'm')"
				:series="distanceSeries"
			/>
			<apexchart
				type="bar"
				height="220"
				:options="barOptions('Tempo de execução', 'ms')"
				:series="durationSeries"
			/>
		</div>
	</div>
</template>
