package br.com.sf.geocoder.core.evaluation

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.GeocoderProblem
import br.com.sf.geocoder.core.domain.model.GeocoderSolution
import br.com.sf.geocoder.core.solver.SolverConfig
import br.com.sf.geocoder.core.solver.spi.Solver
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.lastOrNull
import kotlinx.coroutines.withTimeout
import java.time.Duration

/** A problem whose true location is known. */
data class EvaluationCase(
	val name: String,
	val problem: GeocoderProblem,
	val truth: Coordinate,
) {
	val category: ProblemCategory by lazy { ProblemClassifier.classify(problem.points) }
}

/** Result of one solver on one case. [errorMeters] is null when the solver failed or produced nothing. */
data class CaseResult(
	val caseName: String,
	val category: ProblemCategory,
	val solver: String,
	val errorMeters: Double?,
	val durationMs: Long,
)

/** Aggregated error of one solver. Failures count as misses and are reported apart from the error statistics. */
data class SolverScore(
	val solver: String,
	val cases: Int,
	val failures: Int,
	val meanErrorMeters: Double?,
	val medianErrorMeters: Double?,
	val worstErrorMeters: Double?,
	val meanDurationMs: Double,
)

data class CategoryScore(
	val category: ProblemCategory,
	val cases: Int,
	val scores: List<SolverScore>,
)

data class EvaluationReport(
	val results: List<CaseResult>,
	val overall: List<SolverScore>,
	val byCategory: List<CategoryScore>,
) {
	/** Solver with the lowest mean error among those without failures in [category]; null when there is no data. */
	fun bestFor(category: ProblemCategory): String? =
		byCategory
			.firstOrNull { it.category == category }
			?.scores
			?.filter { it.meanErrorMeters != null && it.failures == 0 }
			?.minByOrNull { it.meanErrorMeters!! }
			?.solver
}

class SolverEvaluator(
	private val solvers: Collection<Solver>,
	private val timeLimit: Duration = Duration.ofSeconds(30),
) {
	suspend fun evaluate(cases: List<EvaluationCase>): EvaluationReport {
		val results = cases.flatMap { case -> solvers.map { solver -> run(solver, case) } }
		val overall = scores(results)
		val byCategory =
			results
				.groupBy { it.category }
				.map { (category, rows) -> CategoryScore(category, rows.map { it.caseName }.distinct().size, scores(rows)) }
				.sortedBy { it.category.ordinal }
		return EvaluationReport(results, overall, byCategory)
	}

	private suspend fun run(
		solver: Solver,
		case: EvaluationCase,
	): CaseResult {
		val start = System.nanoTime()
		val solution =
			try {
				withTimeout(timeLimit.toMillis()) {
					solver.solve(GeocoderSolution(case.problem, Coordinate.EMPTY), SolverConfig(timeLimit)).lastOrNull()
				}
			} catch (_: TimeoutCancellationException) {
				null
			} catch (_: IllegalArgumentException) {
				null
			} catch (_: IllegalStateException) {
				null
			}
		val elapsed = (System.nanoTime() - start) / 1_000_000
		val error = solution?.takeUnless { it.isEmpty() }?.let { distanceMeters(it.suggestedCoordinate, case.truth) }
		return CaseResult(case.name, case.category, solver.name, error, elapsed)
	}

	private fun scores(rows: List<CaseResult>): List<SolverScore> =
		rows
			.groupBy { it.solver }
			.map { (solver, own) ->
				val errors = own.mapNotNull { it.errorMeters }.sorted()
				SolverScore(
					solver = solver,
					cases = own.size,
					failures = own.size - errors.size,
					meanErrorMeters = errors.takeIf { it.isNotEmpty() }?.average(),
					medianErrorMeters = errors.takeIf { it.isNotEmpty() }?.let { median(it) },
					worstErrorMeters = errors.lastOrNull(),
					meanDurationMs = own.map { it.durationMs }.average(),
				)
			}.sortedWith(compareBy(nullsLast()) { it.meanErrorMeters })

	private fun median(sorted: List<Double>): Double {
		val mid = sorted.size / 2
		return if (sorted.size % 2 == 1) sorted[mid] else (sorted[mid - 1] + sorted[mid]) / 2
	}
}
