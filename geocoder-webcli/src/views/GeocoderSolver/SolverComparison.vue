<script setup lang="ts">
import { computed, ref } from 'vue'
import type { Coordinate } from '../../api'
import type { ComparisonRow } from './useSolverComparison'
import { t } from '../../i18n'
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
const open = ref(true)
const view = ref<'table' | 'charts'>('table')

function valueOf(row: ComparisonRow, key: SortKey): number | string {
	if (key === 'solver') return row.solver
	if (key === 'distToConsensus' || key === 'distToCentroid') return row[key] ?? Infinity
	return row.metrics?.[key] ?? Infinity
}

// the estimate closest to the consensus of all solvers
const best = computed(() => {
	const ranked = props.rows.filter((r) => r.distToConsensus != null)
	if (ranked.length < 2) return null
	return ranked.reduce((a, b) => ((a.distToConsensus ?? Infinity) <= (b.distToConsensus ?? Infinity) ? a : b)).solver
})

const maxDistance = computed(() => Math.max(1e-9, ...props.rows.map((r) => r.distToConsensus ?? 0)))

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
	{ name: t('compare.chartDistance'), data: chartRows.value.map((r) => Number((r.distToConsensus ?? 0).toFixed(2))) },
])
const durationSeries = computed(() => [
	{ name: t('compare.chartTime'), data: chartRows.value.map((r) => r.metrics?.durationMs ?? 0) },
])

const headers = computed<{ key: SortKey; label: string; tip: string }[]>(() => [
	{ key: 'distToConsensus', label: t('compare.deltaConsensus'), tip: t('compare.tipConsensus') },
	{ key: 'distToCentroid', label: t('compare.deltaMean'), tip: t('compare.tipMean') },
	{ key: 'confidence', label: t('solver.confidence'), tip: t('compare.tipConfidence') },
	{ key: 'radius95Meters', label: t('solver.radius'), tip: t('compare.tipRadius') },
	{ key: 'durationMs', label: t('solver.time'), tip: t('compare.tipTime') },
])
</script>

<template>
	<div class="card-surface flex min-h-0 flex-col overflow-hidden lg:max-h-[46%]">
		<div class="flex flex-wrap items-center justify-between gap-2 border-b border-base-300 bg-base-100 px-4 py-3">
			<button class="flex min-w-0 items-center gap-2 text-left" @click="open = !open">
				<span class="text-xs opacity-60">{{ open ? '▾' : '▸' }}</span>
				<span class="min-w-0">
					<span class="block text-base font-semibold leading-tight">{{ t('compare.title') }}</span>
					<span v-if="consensus" class="block truncate text-xs opacity-70">
						{{
							t('compare.consensus', {
								coord: `${formatCoordinate(consensus.lat)}, ${formatCoordinate(consensus.lng)}`,
								n: nPoints,
							})
						}}
					</span>
				</span>
			</button>
			<div class="flex items-center gap-2">
				<!-- collapsed: keep the solvers visible as colored chips -->
				<div v-if="!open" class="hidden gap-1 sm:flex">
					<span v-for="row in sortedRows" :key="row.solver" class="badge badge-outline gap-1 text-xs">
						<span class="inline-block h-2 w-2 rounded-full" :style="`background: ${row.color}`"></span>
						{{ row.solver.replace('Solver', '') }}
					</span>
				</div>
				<button v-if="rows.length > 0" class="btn btn-ghost btn-sm" @click="emit('focus')">
					{{ t('compare.showOnMap') }}
				</button>
				<button class="btn btn-primary btn-sm" :disabled="!canRun || runningAll" @click="emit('runAll')">
					{{ t('compare.runAll') }}
					<span v-if="runningAll" class="loading loading-bars loading-xs"></span>
				</button>
			</div>
		</div>

		<div v-show="open" class="min-h-0 space-y-4 overflow-y-auto p-4">
			<p v-if="rows.length === 0" class="rounded-xl bg-base-200 p-4 text-sm opacity-80">
				{{ t('compare.empty') }}
			</p>

			<template v-else>
				<div v-if="rows.length > 1" role="tablist" class="tabs tabs-boxed hidden w-fit md:inline-flex">
					<button role="tab" class="tab" :class="{ 'tab-active': view === 'table' }" @click="view = 'table'">
						{{ t('compare.tabTable') }}
					</button>
					<button
						role="tab"
						class="tab"
						:class="{ 'tab-active': view === 'charts' }"
						@click="view = 'charts'"
					>
						{{ t('compare.tabCharts') }}
					</button>
				</div>

				<!-- mobile: one card per solver -->
				<ul class="space-y-2 md:hidden">
					<li v-for="row in sortedRows" :key="row.solver" class="rounded-xl border border-base-300 p-3">
						<div class="flex items-center justify-between gap-2">
							<label class="flex items-center gap-2 font-medium">
								<input
									type="checkbox"
									class="checkbox checkbox-sm"
									:checked="row.visible"
									:style="`accent-color: ${row.color}`"
									:aria-label="t('compare.show', { solver: row.solver })"
									@change="emit('toggle', row.solver)"
								/>
								<span
									class="inline-block h-3 w-3 rounded-full"
									:style="`background: ${row.color}`"
								></span>
								{{ row.solver }}
							</label>
							<span class="badge badge-outline badge-sm">{{ row.status }}</span>
						</div>
						<p class="mt-1 font-mono text-xs opacity-70">
							{{ formatCoordinate(row.coordinate.lat) }}, {{ formatCoordinate(row.coordinate.lng) }}
						</p>
						<dl class="mt-2 grid grid-cols-3 gap-2 text-xs">
							<div>
								<dt class="opacity-60">{{ t('compare.deltaConsensus') }}</dt>
								<dd class="font-medium">{{ formatMeters(row.distToConsensus) }}</dd>
							</div>
							<div>
								<dt class="opacity-60">{{ t('solver.confidence') }}</dt>
								<dd class="font-medium">{{ formatPercent(row.metrics?.confidence) }}</dd>
							</div>
							<div>
								<dt class="opacity-60">{{ t('solver.time') }}</dt>
								<dd class="font-medium">{{ formatDuration(row.metrics?.durationMs) }}</dd>
							</div>
						</dl>
					</li>
				</ul>

				<!-- tablet / desktop: sortable table -->
				<div v-show="view === 'table'" class="hidden overflow-x-auto md:block">
					<table class="table table-sm whitespace-nowrap">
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
								<th>{{ t('compare.status') }}</th>
								<th>{{ t('editor.latitude') }}</th>
								<th>{{ t('editor.longitude') }}</th>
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
								<th>{{ t('solver.inliers') }}</th>
							</tr>
						</thead>
						<tbody>
							<tr v-for="row in sortedRows" :key="row.solver" class="hover">
								<td>
									<input
										type="checkbox"
										class="checkbox checkbox-xs"
										:checked="row.visible"
										:style="`accent-color: ${row.color}`"
										:aria-label="t('compare.show', { solver: row.solver })"
										@change="emit('toggle', row.solver)"
									/>
								</td>
								<td class="font-medium">
									<span
										class="mr-2 inline-block h-3 w-3 rounded-full align-middle"
										:style="`background: ${row.color}`"
									></span>
									{{ row.solver }}
									<span
										v-if="row.solver === best"
										class="tooltip ml-1 text-warning"
										:data-tip="t('compare.best')"
										>★</span
									>
								</td>
								<td>
									<span class="badge badge-outline badge-sm">{{ row.status }}</span>
								</td>
								<td class="font-mono">{{ formatCoordinate(row.coordinate.lat) }}</td>
								<td class="font-mono">{{ formatCoordinate(row.coordinate.lng) }}</td>
								<td class="min-w-28">
									{{ formatMeters(row.distToConsensus) }}
									<progress
										class="progress progress-primary block h-1 w-full"
										:value="row.distToConsensus ?? 0"
										:max="maxDistance"
									></progress>
								</td>
								<td>{{ formatMeters(row.distToCentroid) }}</td>
								<td>{{ formatPercent(row.metrics?.confidence) }}</td>
								<td>{{ formatMeters(row.metrics?.radius95Meters) }}</td>
								<td>{{ formatDuration(row.metrics?.durationMs) }}</td>
								<td>
									{{ row.metrics?.inliers ?? '—'
									}}<span v-if="row.metrics?.totalPoints != null">
										/ {{ row.metrics.totalPoints }}</span
									>
								</td>
							</tr>
						</tbody>
					</table>
				</div>

				<div
					v-if="rows.length > 1"
					:class="view === 'charts' ? 'grid' : 'hidden md:hidden'"
					class="grid-cols-1 gap-4 xl:grid-cols-2"
				>
					<apexchart
						type="bar"
						height="220"
						:options="barOptions(t('compare.chartDistance'), 'm')"
						:series="distanceSeries"
					/>
					<apexchart
						type="bar"
						height="220"
						:options="barOptions(t('compare.chartTime'), 'ms')"
						:series="durationSeries"
					/>
				</div>
			</template>
		</div>
	</div>
</template>
