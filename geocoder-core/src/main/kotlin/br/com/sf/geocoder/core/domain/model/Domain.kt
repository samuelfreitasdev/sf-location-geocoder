package br.com.sf.geocoder.core.domain.model

import java.time.Instant
import java.util.UUID

open class Coordinate(
	val lat: Double,
	val lng: Double,
) {
	// Value equality on the position only: subclasses (e.g. SuggestedCoordinate) compare equal to a plain
	// Coordinate at the same position, so `== Coordinate.EMPTY` and distinct-until-changed work on location.
	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is Coordinate) return false
		return lat.compareTo(other.lat) == 0 && lng.compareTo(other.lng) == 0
	}

	override fun hashCode(): Int = 31 * lat.hashCode() + lng.hashCode()

	override fun toString(): String = "Coordinate(lat=$lat, lng=$lng)"

	companion object {
		val EMPTY = Coordinate(0.0, 0.0)
	}
}

class SuggestedCoordinate(
	lat: Double,
	lng: Double,
	val confidence: Double,
) : Coordinate(lat = lat, lng = lng)

data class GeocoderSummary(
	val id: Long,
	val name: String,
	val nLocations: Int,
	val numEnqueuedRequests: Int,
	val numRunningRequests: Int,
	val numTerminatedRequests: Int,
	val numNotSolvedRequests: Int,
	val numSolverRequests: Int,
)

data class GeocoderProblem(
	val id: Long,
	val name: String = "",
	val points: List<Coordinate> = emptyList(),
)

data class GeocoderRequest(
	val requestKey: UUID,
	val problemId: Long,
	val solver: String,
	val status: SolverStatus,
)

data class GeocoderSolutionRequest(
	val solution: GeocoderSolution,
	val status: SolverStatus,
	val solverKey: UUID? = null,
) {
	companion object {
		val EMPTY =
			GeocoderSolutionRequest(
				GeocoderSolution(
					GeocoderProblem(
						-1,
						"",
						emptyList(),
					),
					Coordinate.EMPTY,
				),
				SolverStatus.NOT_SOLVED,
			)
	}
}

/**
 * Quality/performance indicators of a solver run. Every field is optional because not every solver can produce all of them.
 * Kept flat (no maps) so it serializes with Hazelcast's reflective compact serialization.
 *
 * @property confidence in [0, 1]: share of the observations explained by the estimate (solver specific, see each solver).
 * @property radius95Meters radius around the estimate holding the true location with 95% probability, when the solver can tell.
 * @property inliers observations supporting the estimate.
 * @property totalPoints observations given to the solver.
 * @property durationMs wall-clock time spent by the solver.
 */
data class SolverMetrics(
	val confidence: Double? = null,
	val radius95Meters: Double? = null,
	val inliers: Int? = null,
	val totalPoints: Int? = null,
	val durationMs: Long? = null,
) {
	companion object {
		fun of(
			suggested: SuggestedCoordinate,
			totalPoints: Int,
			radius95Meters: Double? = null,
		) = SolverMetrics(
			confidence = suggested.confidence,
			radius95Meters = radius95Meters,
			inliers = Math.round(suggested.confidence * totalPoints).toInt(),
			totalPoints = totalPoints,
		)
	}
}

/** Latest result of one solver for a problem, used to compare solvers side by side. */
data class SolverSolution(
	val problemId: Long,
	val solver: String,
	val status: SolverStatus,
	val coordinate: Coordinate,
	val metrics: SolverMetrics?,
	val updatedAt: Instant,
)

data class GeocoderSolution(
	val problem: GeocoderProblem,
	val suggestedCoordinate: Coordinate,
	val metrics: SolverMetrics? = null,
) {
	fun isEmpty() = suggestedCoordinate == Coordinate.EMPTY
}

enum class SolverStatus {
	ENQUEUED,
	NOT_SOLVED,
	RUNNING,
	TERMINATED,
}
