package br.com.sf.geocoder.core.evaluation

import br.com.sf.geocoder.core.domain.model.Coordinate

data class SolverRecommendation(
	val category: ProblemCategory,
	/** Best solver for the category according to the evaluation; null when the evaluation has no data for it. */
	val solver: String?,
	/** Mean error, in meters, of [solver] on the evaluated cases of the same category. */
	val expectedErrorMeters: Double?,
	/** Number of evaluated cases the choice is based on. */
	val basedOnCases: Int,
)

/** Suggests a solver for a problem: classifies its shape and picks the solver that did best on that shape. */
class SolverRecommender(
	private val report: EvaluationReport,
	private val fallback: String? = null,
) {
	fun recommend(points: List<Coordinate>): SolverRecommendation {
		val category = ProblemClassifier.classify(points)
		val best = report.bestFor(category)
		val score = report.byCategory.firstOrNull { it.category == category }
		val chosen = best ?: report.overall.firstOrNull { it.failures == 0 }?.solver ?: fallback
		val expected = score?.scores?.firstOrNull { it.solver == chosen }?.meanErrorMeters
		return SolverRecommendation(category, chosen, expected, score?.cases ?: 0)
	}
}
