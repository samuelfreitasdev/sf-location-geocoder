<script setup lang="ts">
import { computed, ref } from 'vue'
import { useFetch } from '@vueuse/core'
import type { EvaluationReport, SolverScore } from '../../api'
import { t } from '../../i18n'
import { formatDuration, formatMeters } from '../../utils/format'

const refresh = ref(false)
const url = computed(() => `/api/evaluation?refresh=${refresh.value}`)
const { data: report, isFetching, error, execute } = useFetch(url, { immediate: true }).get().json<EvaluationReport>()

async function rerun() {
	refresh.value = true
	await execute()
	refresh.value = false
}

const best = computed(() => report.value?.overall.find((s) => s.failures === 0)?.solver)
const worstOfAll = computed(() => Math.max(...(report.value?.overall.map((s) => s.worstErrorMeters ?? 0) ?? [1]), 1))

function width(score: SolverScore) {
	return `${Math.max(2, ((score.meanErrorMeters ?? 0) / worstOfAll.value) * 100)}%`
}

/** Cells of the category matrix: best solver of each category in bold. */
const solverNames = computed(() => report.value?.overall.map((s) => s.solver) ?? [])
function cell(category: string, solver: string) {
	return report.value?.byCategory.find((c) => c.category === category)?.scores.find((s) => s.solver === solver)
}
const bestByCategory = computed(() => {
	const map: Record<string, string> = {}
	for (const category of report.value?.byCategory ?? []) {
		const winner = category.scores.find((s) => s.failures === 0 && s.meanErrorMeters != null)
		if (winner) map[category.category] = winner.solver
	}
	return map
})
</script>

<template>
	<div class="mx-auto max-w-6xl space-y-6 px-3 py-6 sm:px-6">
		<div class="flex flex-wrap items-end justify-between gap-3">
			<div>
				<h1 class="text-2xl font-semibold tracking-tight">{{ t('eval.title') }}</h1>
				<p class="text-sm opacity-70">
					{{
						t('eval.subtitle', {
							n: report?.results.length ? new Set(report.results.map((r) => r.caseName)).size : 0,
						})
					}}
				</p>
			</div>
			<button class="btn btn-sm btn-outline" :disabled="isFetching" @click="rerun">
				{{ t('eval.rerun') }}
				<span v-if="isFetching" class="loading loading-bars loading-xs"></span>
			</button>
		</div>

		<div v-if="error && !report" class="alert alert-error">{{ t('common.loadError') }}</div>

		<template v-if="report">
			<section class="card-surface p-4">
				<h2 class="mb-3 font-semibold">{{ t('eval.overall') }}</h2>
				<div class="overflow-x-auto">
					<table class="table table-sm">
						<thead>
							<tr>
								<th>{{ t('solver.solver') }}</th>
								<th class="min-w-40">{{ t('eval.mean') }}</th>
								<th>{{ t('eval.median') }}</th>
								<th>{{ t('eval.worst') }}</th>
								<th>{{ t('eval.failures') }}</th>
								<th>{{ t('solver.time') }}</th>
							</tr>
						</thead>
						<tbody>
							<tr v-for="score in report.overall" :key="score.solver">
								<td class="font-medium">
									{{ score.solver }}
									<span v-if="score.solver === best" class="badge badge-success badge-sm ml-1"
										>★</span
									>
								</td>
								<td>
									<div class="flex items-center gap-2">
										<div class="h-2 flex-1 rounded bg-base-200">
											<div class="h-2 rounded bg-primary" :style="{ width: width(score) }"></div>
										</div>
										<span class="w-16 text-right font-mono text-xs">{{
											formatMeters(score.meanErrorMeters)
										}}</span>
									</div>
								</td>
								<td class="font-mono text-xs">{{ formatMeters(score.medianErrorMeters) }}</td>
								<td class="font-mono text-xs">{{ formatMeters(score.worstErrorMeters) }}</td>
								<td>{{ score.failures }}</td>
								<td class="font-mono text-xs">
									{{ formatDuration(Math.round(score.meanDurationMs)) }}
								</td>
							</tr>
						</tbody>
					</table>
				</div>
			</section>

			<section class="card-surface p-4">
				<h2 class="font-semibold">{{ t('eval.byCategory') }}</h2>
				<p class="mb-3 text-sm opacity-70">{{ t('eval.byCategoryHint') }}</p>
				<div class="overflow-x-auto">
					<table class="table table-sm">
						<thead>
							<tr>
								<th>{{ t('eval.category') }}</th>
								<th>{{ t('eval.cases') }}</th>
								<th v-for="name in solverNames" :key="name">{{ name.replace('Solver', '') }}</th>
							</tr>
						</thead>
						<tbody>
							<tr v-for="category in report.byCategory" :key="category.category">
								<td>
									<div class="font-medium">{{ t(`category.${category.category}`) }}</div>
									<div class="text-xs opacity-60">{{ t(`category.${category.category}.hint`) }}</div>
								</td>
								<td>{{ category.cases }}</td>
								<td
									v-for="name in solverNames"
									:key="name"
									class="font-mono text-xs"
									:class="bestByCategory[category.category] === name ? 'font-bold text-success' : ''"
								>
									{{ formatMeters(cell(category.category, name)?.meanErrorMeters) }}
								</td>
							</tr>
						</tbody>
					</table>
				</div>
			</section>
		</template>
	</div>
</template>
