package br.com.sf.geocoder.solver.geomedian

import br.com.sf.geocoder.core.domain.model.Coordinate
import br.com.sf.geocoder.core.domain.model.SuggestedCoordinate
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Estimates the delivery coordinate as the geometric median (the point minimizing the sum of
 * distances to all observations), computed with Weiszfeld's algorithm in a local metric plane.
 *
 * It is a parameter-free, robust baseline: its breakdown point is 50%, so a minority of wrong
 * geocodings cannot drag the estimate arbitrarily far (unlike the arithmetic mean).
 * Deterministic: starts from the centroid and uses no random numbers.
 */
class GeometricMedian(
	private val maxIterations: Int = 200,
	private val toleranceMeters: Double = 1e-4,
) {
	fun solve(points: List<Coordinate>): SuggestedCoordinate {
		val valid = points.filter { it.lat.isFinite() && it.lng.isFinite() }
		if (valid.isEmpty()) return SuggestedCoordinate(0.0, 0.0, 0.0)
		if (valid.size == 1) return SuggestedCoordinate(valid[0].lat, valid[0].lng, 1.0)

		val projection = Projection.around(valid)
		val xs = DoubleArray(valid.size) { projection.x(valid[it]) }
		val ys = DoubleArray(valid.size) { projection.y(valid[it]) }

		var x = xs.average()
		var y = ys.average()
		for (iteration in 0 until maxIterations) {
			var sw = 0.0
			var sx = 0.0
			var sy = 0.0
			for (i in xs.indices) {
				// guard against a zero distance (estimate sitting exactly on an observation)
				val w = 1.0 / max(dist(xs[i] - x, ys[i] - y), EPS)
				sw += w
				sx += w * xs[i]
				sy += w * ys[i]
			}
			val nx = sx / sw
			val ny = sy / sw
			val moved = dist(nx - x, ny - y)
			x = nx
			y = ny
			if (moved < toleranceMeters) break
		}

		// confidence: share of observations within twice the median distance to the estimate
		val d = DoubleArray(xs.size) { dist(xs[it] - x, ys[it] - y) }.also { it.sort() }
		val median = if (d.size % 2 == 1) d[d.size / 2] else (d[d.size / 2 - 1] + d[d.size / 2]) / 2
		val limit = max(2 * median, MIN_LIMIT_METERS)
		val confidence = d.count { it <= limit }.toDouble() / d.size
		return SuggestedCoordinate(projection.lat(y), projection.lng(x), confidence)
	}

	private fun dist(
		a: Double,
		b: Double,
	) = sqrt(a * a + b * b)

	companion object {
		private const val EPS = 1e-9
		private const val MIN_LIMIT_METERS = 1.0
	}
}
