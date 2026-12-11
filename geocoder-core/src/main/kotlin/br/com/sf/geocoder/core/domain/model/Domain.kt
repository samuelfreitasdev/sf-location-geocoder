package br.com.sf.geocoder.core.domain.model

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

data class GeocoderSolution(
	val problem: GeocoderProblem,
	val suggestedCoordinate: Coordinate,
) {
	fun isEmpty() = suggestedCoordinate == Coordinate.EMPTY
}

enum class SolverStatus {
	ENQUEUED,
	NOT_SOLVED,
	RUNNING,
	TERMINATED,
}
